package com.bachatgat.app.data.export

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.os.Bundle
import android.os.CancellationSignal
import android.os.ParcelFileDescriptor
import android.print.PageRange
import android.print.PrintAttributes
import android.print.PrintDocumentAdapter
import android.print.PrintDocumentInfo
import android.print.PrintManager
import com.bachatgat.app.data.model.MasterRegisterCalculator
import com.bachatgat.app.data.model.MasterRegisterMemberRow
import com.bachatgat.app.data.model.MasterRegisterSnapshot
import java.io.FileOutputStream
import java.io.OutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Generates authentic A4 Landscape (842 x 595 pt) PDF, Direct Android Print output,
 * and merged-header Excel (.xls) workbooks for the 23-column Bachat Gat Master Register
 * ("जमा - खर्च पुस्तक व खाते वही").
 */
object MasterRegisterExporter {

    private const val PAGE_WIDTH = 842 // A4 Landscape width in PostScript points
    private const val PAGE_HEIGHT = 595 // A4 Landscape height in PostScript points
    private const val MARGIN_X = 18f
    private const val MARGIN_TOP = 16f
    private const val MARGIN_BOTTOM = 16f
    private const val CONTENT_WIDTH = PAGE_WIDTH - MARGIN_X * 2f // 806f

    private val shortDateFmt = SimpleDateFormat("dd/MM/yyyy", Locale.US)

    private fun fmtDate(millis: Long): String = shortDateFmt.format(Date(millis))

    private fun fmtVal(amount: Double): String = MasterRegisterCalculator.formatCompactAmount(amount)

    /**
     * Column widths summing to exactly 806f across all 23 columns.
     */
    private val COL_WIDTHS = floatArrayOf(
        19f, // 1: अ.क्र.
        77f, // 2: सभासदाचे नांव
        31f, // 3: मासिक बचत
        29f, // 4: जा. बचत
        34f, // 5: कर्ज परतफेड
        29f, // 6: व्याज
        26f, // 7: दंड
        29f, // 8: इतर जमा
        35f, // 9: एकूण ३ ते ८
        34f, // 10: दिलेले कर्ज
        31f, // 11: बचतपरत/व्याज
        34f, // 12: एकूण (10 ते 11)
        32f, // 13: शेरा
        35f, // 14: एकूण बचत
        29f, // 15: जा. बचत
        31f, // 16: बचत परत
        37f, // 17: घेतलेले कर्ज
        36f, // 18: परतफेड कर्ज
        37f, // 19: कर्ज बाकी (17-18)
        32f, // 20: व्याज
        27f, // 21: दंड
        29f, // 22: इतर जमा
        73f  // 23: हजर सभासदांची सही
    )

    private val COL_SUB_HEADERS = arrayOf(
        arrayOf("अ.", "क्र."),
        arrayOf("सभासदाचे नांव", ""),
        arrayOf("मासिक", "बचत"),
        arrayOf("जा.", "बचत"),
        arrayOf("कर्ज", "परतफेड"),
        arrayOf("व्याज", ""),
        arrayOf("दंड", ""),
        arrayOf("इतर", "जमा"),
        arrayOf("एकूण", "३ ते ८"),
        arrayOf("दिलेले", "कर्ज"),
        arrayOf("बचतपरत", "/व्याज"),
        arrayOf("एकूण", "(10 ते 11)"),
        arrayOf("शेरा", ""),
        arrayOf("एकूण", "बचत"),
        arrayOf("जा.", "बचत"),
        arrayOf("बचत", "परत"),
        arrayOf("घेतलेले", "कर्ज"),
        arrayOf("परतफेड", "कर्ज"),
        arrayOf("कर्ज बाकी", "(17-18)"),
        arrayOf("व्याज", ""),
        arrayOf("दंड", ""),
        arrayOf("इतर", "जमा"),
        arrayOf("हजर", "सभासदांची सही")
    )

    private val MARATHI_NUMBERS = arrayOf(
        "१", "२", "३", "४", "५", "६", "७", "८", "९", "१०", "११", "१२",
        "१३", "१४", "१५", "१६", "१७", "१८", "१९", "२०", "२१", "२२", "२३"
    )

    fun writeMasterRegisterPdf(
        outputStream: OutputStream,
        snapshot: MasterRegisterSnapshot
    ) {
        val document = PdfDocument()

        val borderPaint = Paint().apply {
            color = Color.BLACK
            strokeWidth = 0.65f
            style = Paint.Style.STROKE
        }
        val thickBorderPaint = Paint().apply {
            color = Color.BLACK
            strokeWidth = 1.15f
            style = Paint.Style.STROKE
        }
        val headerFillPaint = Paint().apply {
            color = Color.parseColor("#F5F2EA")
            style = Paint.Style.FILL
        }
        val totalFillPaint = Paint().apply {
            color = Color.parseColor("#EFE9D8")
            style = Paint.Style.FILL
        }
        val zebraFillPaint = Paint().apply {
            color = Color.parseColor("#FAFAF7")
            style = Paint.Style.FILL
        }

        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            textSize = 14.5f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        val metaBoldPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            textSize = 8.5f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val headerCenterPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            textSize = 6.3f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        val groupHeaderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            textSize = 7.4f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        val cellCenterPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            textSize = 6.4f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        val cellLeftPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            textSize = 6.6f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.LEFT
        }
        val cellRightPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            textSize = 6.3f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.RIGHT
        }
        val summaryLabelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            textSize = 6.3f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.LEFT
        }

        // Precompute column X positions
        val colX = FloatArray(COL_WIDTHS.size + 1)
        colX[0] = MARGIN_X
        for (i in COL_WIDTHS.indices) {
            colX[i + 1] = colX[i] + COL_WIDTHS[i]
        }

        // Determine rows per page: up to 17 rows fit cleanly on page 1 alongside the 178pt bottom ledger
        val singlePageMaxRows = 17
        val continuationPageMaxRows = 28

        val chunks = mutableListOf<List<MasterRegisterMemberRow>>()
        if (snapshot.rows.size <= singlePageMaxRows) {
            chunks.add(snapshot.rows)
        } else {
            var idx = 0
            while (idx < snapshot.rows.size) {
                val remaining = snapshot.rows.size - idx
                val take = if (remaining <= singlePageMaxRows) remaining else continuationPageMaxRows
                chunks.add(snapshot.rows.subList(idx, (idx + take).coerceAtMost(snapshot.rows.size)))
                idx += take
            }
            // If last chunk has > 17 rows, add an empty overflow page for the bottom ledger so nothing clips
            if (chunks.last().size > singlePageMaxRows) {
                chunks.add(emptyList())
            }
        }

        fun drawHeader(canvas: Canvas, pageNo: Int, totalPages: Int): Float {
            var y = MARGIN_TOP + 10f
            canvas.drawText("जमा - खर्च पुस्तक व खाते वही", MARGIN_X, y, metaBoldPaint)
            canvas.drawText(
                snapshot.groupName,
                PAGE_WIDTH / 2f,
                y + 6f,
                titlePaint
            )
            val rightColX = PAGE_WIDTH - MARGIN_X - 205f
            canvas.drawText("महिना : ${snapshot.marathiMonthLabel}", rightColX, y, metaBoldPaint)
            canvas.drawText("अखेर : ${fmtDate(snapshot.asOfDateMillis)}", PAGE_WIDTH - MARGIN_X - 92f, y, metaBoldPaint)

            y += 12f
            canvas.drawText("सभेची तारीख : ${fmtDate(snapshot.meetingDateMillis)}", MARGIN_X, y, metaBoldPaint)
            canvas.drawText("स्थापना दिनांक : ${fmtDate(snapshot.establishmentDateMillis)}", rightColX, y, metaBoldPaint)
            if (totalPages > 1) {
                canvas.drawText("पान $pageNo / $totalPages", PAGE_WIDTH - MARGIN_X - 42f, y, metaBoldPaint)
            }
            return y + 6f
        }

        fun drawTableHeaders(canvas: Canvas, topY: Float): Float {
            val groupH = 13f
            val subH = 22f
            val numH = 11f
            val totalHeaderH = groupH + subH + numH

            canvas.drawRect(MARGIN_X, topY, colX.last(), topY + totalHeaderH, headerFillPaint)
            canvas.drawRect(MARGIN_X, topY, colX.last(), topY + totalHeaderH, thickBorderPaint)

            // Horizontal divider lines
            // Group-level divider only under cols 2..11 (indices 2..11) and cols 13..21 (indices 13..21)
            canvas.drawLine(colX[2], topY + groupH, colX[12], topY + groupH, borderPaint)
            canvas.drawLine(colX[13], topY + groupH, colX[22], topY + groupH, borderPaint)
            canvas.drawLine(MARGIN_X, topY + groupH + subH, colX.last(), topY + groupH + subH, borderPaint)

            // Vertical lines
            for (i in 1 until COL_WIDTHS.size) {
                val startY = when (i) {
                    in 3..8, 10, 11, 14, 15, in 17..21 -> topY + groupH
                    else -> topY
                }
                canvas.drawLine(colX[i], startY, colX[i], topY + totalHeaderH, borderPaint)
            }

            // Group header text
            fun drawCenteredGroup(startCol: Int, endColExclusive: Int, text: String) {
                val cx = (colX[startCol] + colX[endColExclusive]) / 2f
                canvas.drawText(text, cx, topY + 9.5f, groupHeaderPaint)
            }
            drawCenteredGroup(2, 9, "जमा")
            drawCenteredGroup(9, 12, "नावे")
            drawCenteredGroup(13, 16, "आज अखेर बचत")
            drawCenteredGroup(16, 22, "आज अखेर अर्थ सहाय्य")

            // Sub-column headers
            for (i in COL_WIDTHS.indices) {
                val cx = (colX[i] + colX[i + 1]) / 2f
                val isTall = i in listOf(0, 1, 12, 22)
                val baseTop = if (isTall) topY else topY + groupH
                val boxH = if (isTall) groupH + subH else subH
                val lines = COL_SUB_HEADERS[i]
                if (lines[1].isEmpty()) {
                    canvas.drawText(lines[0], cx, baseTop + boxH / 2f + 2.2f, headerCenterPaint)
                } else {
                    canvas.drawText(lines[0], cx, baseTop + boxH / 2f - 1.5f, headerCenterPaint)
                    canvas.drawText(lines[1], cx, baseTop + boxH / 2f + 6.5f, headerCenterPaint)
                }
                // Column number row (१..२३)
                canvas.drawText(MARATHI_NUMBERS[i], cx, topY + groupH + subH + 8f, headerCenterPaint)
            }

            return topY + totalHeaderH
        }

        fun drawMemberRow(
            canvas: Canvas,
            topY: Float,
            rowH: Float,
            row: MasterRegisterMemberRow?,
            displayIndex: Int,
            isTotal: Boolean = false
        ) {
            if (isTotal) {
                canvas.drawRect(MARGIN_X, topY, colX.last(), topY + rowH, totalFillPaint)
            } else if (displayIndex % 2 == 1) {
                canvas.drawRect(MARGIN_X, topY, colX.last(), topY + rowH, zebraFillPaint)
            }
            canvas.drawRect(MARGIN_X, topY, colX.last(), topY + rowH, if (isTotal) thickBorderPaint else borderPaint)
            for (i in 1 until COL_WIDTHS.size) {
                canvas.drawLine(colX[i], topY, colX[i], topY + rowH, borderPaint)
            }
            val textY = topY + rowH * 0.72f

            fun drawNum(colIdx: Int, value: Double) {
                val text = if (isTotal || kotlin.math.abs(value) >= 0.005) fmtVal(value) else ""
                if (text.isNotEmpty()) {
                    canvas.drawText(text, colX[colIdx + 1] - 2f, textY, cellRightPaint)
                }
            }

            if (isTotal) {
                val t = snapshot.totals
                canvas.drawText("एकूण :", colX[1] + COL_WIDTHS[1] - 4f, textY, cellRightPaint)
                drawNum(2, t.monthSaving)
                drawNum(3, t.monthExtraSaving)
                drawNum(4, t.monthLoanRepaid)
                drawNum(5, t.monthInterest)
                drawNum(6, t.monthFine)
                drawNum(7, t.monthOtherInflow)
                drawNum(8, t.monthInflowTotal)
                drawNum(9, t.monthLoanDisbursed)
                drawNum(10, t.monthSavingRefund)
                drawNum(11, t.monthOutflowTotal)
                drawNum(13, t.cumTotalSaving)
                drawNum(14, t.cumExtraSaving)
                drawNum(15, t.cumSavingRefund)
                drawNum(16, t.cumLoanTaken)
                drawNum(17, t.cumLoanRepaid)
                drawNum(18, t.cumLoanBalance)
                drawNum(19, t.cumInterest)
                drawNum(20, t.cumFine)
                drawNum(21, t.cumOtherInflow)
            } else if (row != null) {
                canvas.drawText("${row.srNo}", (colX[0] + colX[1]) / 2f, textY, cellCenterPaint)
                canvas.drawText(row.memberName.take(16), colX[1] + 2.5f, textY, cellLeftPaint)
                drawNum(2, row.monthSaving)
                drawNum(3, row.monthExtraSaving)
                drawNum(4, row.monthLoanRepaid)
                drawNum(5, row.monthInterest)
                drawNum(6, row.monthFine)
                drawNum(7, row.monthOtherInflow)
                drawNum(8, row.monthInflowTotal)
                drawNum(9, row.monthLoanDisbursed)
                drawNum(10, row.monthSavingRefund)
                drawNum(11, row.monthOutflowTotal)
                if (row.remarks.isNotBlank()) {
                    canvas.drawText(row.remarks.take(6), colX[12] + 2f, textY, cellLeftPaint)
                }
                drawNum(13, row.cumTotalSaving)
                drawNum(14, row.cumExtraSaving)
                drawNum(15, row.cumSavingRefund)
                drawNum(16, row.cumLoanTaken)
                drawNum(17, row.cumLoanRepaid)
                drawNum(18, row.cumLoanBalance)
                drawNum(19, row.cumInterest)
                drawNum(20, row.cumFine)
                drawNum(21, row.cumOtherInflow)
                // Col 23 stays blank for physical signature
            } else {
                // Blank numbered row up to 17 for clean printed register aesthetic
                canvas.drawText("${displayIndex + 1}", (colX[0] + colX[1]) / 2f, textY, cellCenterPaint)
            }
        }

        fun drawBottomLedger(canvas: Canvas, topY: Float) {
            val boxH = 166f
            val x0 = MARGIN_X
            // 4 sections across 806f:
            // Sec1 (Attendance & Arrears): 178f
            // Sec2 (Monthly Cashbook): 262f
            // Sec3 (Cumulative Inflow — जमा | रुपये | पैसे): 183f
            // Sec4 (Cumulative Outflow — खर्च तपशील | रुपये | पैसे): 183f
            val x1 = x0 + 178f
            val x2 = x1 + 262f
            val x3 = x2 + 183f
            val x4 = colX.last()

            canvas.drawRect(x0, topY, x4, topY + boxH, thickBorderPaint)
            canvas.drawLine(x1, topY, x1, topY + boxH, thickBorderPaint)
            canvas.drawLine(x2, topY, x2, topY + boxH, thickBorderPaint)
            canvas.drawLine(x3, topY, x3, topY + boxH, thickBorderPaint)

            val att = snapshot.attendanceArrears
            val cb = snapshot.monthlyCashbook
            val bs = snapshot.balanceSheet

            // --- Section 1: Attendance & Arrears (6 rows) ---
            val s1Mid = x0 + 96f
            val s1RowH = boxH / 6f
            for (r in 1..5) {
                canvas.drawLine(x0, topY + r * s1RowH, x1, topY + r * s1RowH, borderPaint)
            }
            canvas.drawLine(s1Mid, topY + s1RowH, s1Mid, topY + boxH, borderPaint)

            fun drawKv(leftX: Float, rightX: Float, rowIdx: Int, rowH: Float, label: String, value: String) {
                val ty = topY + rowIdx * rowH + rowH * 0.66f
                canvas.drawText(label, leftX + 3f, ty, summaryLabelPaint)
                canvas.drawText(value, rightX - 3f, ty, cellRightPaint)
            }
            drawKv(x0, x1, 0, s1RowH, "हजर सभासद :", "${att.presentMembers}")
            drawKv(x0, s1Mid, 1, s1RowH, "गैरहजर सभासद :", "${att.absentMembers}")
            drawKv(s1Mid, x1, 1, s1RowH, "व्याज :", fmtVal(att.arrearsInterest))
            drawKv(x0, s1Mid, 2, s1RowH, "गटातील शिल्लक :", fmtVal(att.groupAvailableBalance))
            drawKv(s1Mid, x1, 2, s1RowH, "बचत :", fmtVal(att.arrearsSaving))
            drawKv(x0, s1Mid, 3, s1RowH, "थकबाकी रुपये :", fmtVal(att.arrearsTotal))
            drawKv(s1Mid, x1, 3, s1RowH, "दंड :", fmtVal(att.arrearsFine))
            drawKv(s1Mid, x1, 4, s1RowH, "एकूण थकबाकी :", fmtVal(att.arrearsTotal))
            drawKv(s1Mid, x1, 5, s1RowH, "परतफेड :", fmtVal(att.arrearsRepayment))

            // --- Section 2: Monthly Cashbook (मागील शिल्लक ते अखेर शिल्लक, 6 rows) ---
            val s2Col1End = x1 + 112f
            val s2Col2End = x1 + 224f // last 38f for बँक बचत खाते शिल्लक
            val s2RowH = boxH / 6f
            canvas.drawRect(x1, topY, x2, topY + s2RowH, headerFillPaint)
            for (r in 1..5) {
                canvas.drawLine(x1, topY + r * s2RowH, x2, topY + r * s2RowH, borderPaint)
            }
            canvas.drawLine(s2Col1End, topY + s2RowH, s2Col1End, topY + boxH, borderPaint)
            canvas.drawLine(s2Col2End, topY, s2Col2End, topY + boxH, borderPaint)

            drawKv(x1, s2Col2End, 0, s2RowH, "मागील शिल्लक :", fmtVal(cb.openingCashBalance))
            canvas.drawText("बँक बचत", (s2Col2End + x2) / 2f, topY + 11f, headerCenterPaint)
            canvas.drawText("खाते", (s2Col2End + x2) / 2f, topY + 19f, headerCenterPaint)
            canvas.drawText(fmtVal(cb.closingBankBalance), x2 - 3f, topY + s2RowH * 2f + 12f, cellRightPaint)

            drawKv(x1, s2Col1End, 1, s2RowH, "बँकेतून काढलेले", fmtVal(cb.monthBankWithdrawal))
            drawKv(x1, s2Col1End, 2, s2RowH, "बँक/उसने कर्ज", fmtVal(cb.monthBankLoanReceived))
            drawKv(x1, s2Col1End, 3, s2RowH, "इतर जमा / व्याज", fmtVal(cb.monthGroupOtherIncome + cb.monthBankInterestReceived))
            drawKv(x1, s2Col1End, 4, s2RowH, "जमा रक्कम (९)", fmtVal(cb.monthMemberInflowCol9))
            drawKv(x1, s2Col1End, 5, s2RowH, "एकूण :", fmtVal(cb.inflowGrandTotal))

            drawKv(s2Col1End, s2Col2End, 1, s2RowH, "बँकेत भरलेले", fmtVal(cb.monthBankDeposit))
            drawKv(s2Col1End, s2Col2End, 2, s2RowH, "बँक कर्ज परतफेड", fmtVal(cb.monthBankLoanRepaid))
            drawKv(s2Col1End, s2Col2End, 3, s2RowH, "गटाचा खर्च/व्याज", fmtVal(cb.monthGroupExpense + cb.monthBankInterestPaid))
            drawKv(s2Col1End, s2Col2End, 4, s2RowH, "दिलेले कर्ज/परत", fmtVal(cb.monthMemberOutflowCol12))
            drawKv(s2Col1End, s2Col2End, 5, s2RowH, "अखेर शिल्लक", fmtVal(cb.closingCashBalance))

            // --- Sections 3 & 4: Cumulative Double-Entry Balance Sheet (11 rows incl. header & total) ---
            val bsRows = 11
            val bsRowH = boxH / bsRows
            canvas.drawRect(x2, topY, x4, topY + bsRowH, headerFillPaint)
            canvas.drawRect(x2, topY + (bsRows - 1) * bsRowH, x4, topY + boxH, totalFillPaint)

            fun drawBalanceSheetSide(
                startX: Float,
                endX: Float,
                headerTitle: String,
                items: List<Pair<String, Double?>>,
                grandTotal: Double
            ) {
                val paiseColW = 24f
                val rupeeColW = 46f
                val rupeeX = endX - paiseColW - rupeeColW
                val paiseX = endX - paiseColW

                canvas.drawLine(rupeeX, topY, rupeeX, topY + boxH, borderPaint)
                canvas.drawLine(paiseX, topY, paiseX, topY + boxH, borderPaint)

                for (r in 1 until bsRows) {
                    canvas.drawLine(startX, topY + r * bsRowH, endX, topY + r * bsRowH, borderPaint)
                }

                // Header
                val hY = topY + bsRowH * 0.72f
                canvas.drawText(headerTitle, startX + 3f, hY, summaryLabelPaint)
                canvas.drawText("रुपये", (rupeeX + paiseX) / 2f, hY, headerCenterPaint)
                canvas.drawText("पैसे", (paiseX + endX) / 2f, hY, headerCenterPaint)

                // Body rows (1..9)
                items.take(9).forEachIndexed { idx, (label, amount) ->
                    val ty = topY + (idx + 1) * bsRowH + bsRowH * 0.72f
                    canvas.drawText(label, startX + 3f, ty, summaryLabelPaint)
                    if (amount != null) {
                        val (rs, ps) = MasterRegisterCalculator.splitRupeesAndPaise(amount)
                        canvas.drawText(rs, paiseX - 2.5f, ty, cellRightPaint)
                        canvas.drawText(ps, endX - 2.5f, ty, cellRightPaint)
                    }
                }

                // Grand Total row (row 10)
                val totY = topY + (bsRows - 1) * bsRowH + bsRowH * 0.72f
                canvas.drawText("एकूण", startX + 3f, totY, summaryLabelPaint)
                val (totRs, totPs) = MasterRegisterCalculator.splitRupeesAndPaise(grandTotal)
                canvas.drawText(totRs, paiseX - 2.5f, totY, cellRightPaint)
                canvas.drawText(totPs, endX - 2.5f, totY, cellRightPaint)
            }

            drawBalanceSheetSide(
                startX = x2,
                endX = x3,
                headerTitle = "जमा (आज अखेर)",
                items = listOf(
                    "आरंभी शिल्लक :" to bs.openingBalance,
                    "सभासद बचत : (14)" to bs.cumMemberSaving14,
                    "जास्तीची बचत : (15)" to bs.cumMemberExtraSaving15,
                    "कर्ज परतफेड : (18)" to bs.cumMemberLoanRepaid18,
                    "सभासद व्याज : (20)" to bs.cumMemberInterest20,
                    "सभासद दंड : (21)" to bs.cumMemberFine21,
                    "बँक/उसने कर्ज घेतले :" to bs.cumBankLoanTaken,
                    "बँक व्याज मिळाले :" to bs.cumBankInterestReceived,
                    "इतर जमा : (22)" to (bs.cumMemberOtherInflow22 + bs.cumGroupOtherIncome)
                ),
                grandTotal = bs.inflowGrandTotal
            )

            drawBalanceSheetSide(
                startX = x3,
                endX = x4,
                headerTitle = "जमा (खर्च तपशील)",
                items = listOf(
                    "येणे कर्ज बाकी (माहिती):" to bs.cumReceivableYene,
                    "सभासद बचत परत : (16)" to bs.cumMemberSavingRefund16,
                    "गटाचा खर्च :" to bs.cumGroupExpense,
                    "सभासद कर्ज दिले : (17)" to bs.cumMemberLoanDisbursed17,
                    "बँक बचत खाते शिल्लक :" to bs.cumBankAccountBalance,
                    "बँक व्याज (भरलेले) :" to bs.cumBankInterestPaid,
                    "बँकेचे कर्ज परतफेड :" to bs.cumBankLoanRepaid,
                    "" to null,
                    "रोख शिल्लक :" to bs.cumCashInHand
                ),
                grandTotal = bs.outflowGrandTotal
            )

            // Signature line at bottom right
            canvas.drawText(
                "अध्यक्ष / सचिव    सही शिक्का",
                x4 - 115f,
                topY + boxH + 13f,
                metaBoldPaint
            )
        }

        val totalPages = chunks.size
        chunks.forEachIndexed { pageIndex, chunk ->
            val page = document.startPage(
                PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageIndex + 1).create()
            )
            val canvas = page.canvas
            val isLastPage = pageIndex == totalPages - 1

            var y = drawHeader(canvas, pageIndex + 1, totalPages)
            if (chunk.isNotEmpty() || !isLastPage || totalPages == 1) {
                y = drawTableHeaders(canvas, y)
                val rowH = 14.5f
                val minRowsToDraw = if (totalPages == 1) maxOf(chunk.size, 17) else chunk.size
                for (i in 0 until minRowsToDraw) {
                    val row = chunk.getOrNull(i)
                    drawMemberRow(canvas, y, rowH, row, i, isTotal = false)
                    y += rowH
                }
                if (isLastPage) {
                    drawMemberRow(canvas, y, 15.5f, null, minRowsToDraw, isTotal = true)
                    y += 15.5f
                }
            }

            if (isLastPage) {
                val ledgerTop = maxOf(y + 8f, PAGE_HEIGHT - MARGIN_BOTTOM - 182f)
                drawBottomLedger(canvas, ledgerTop)
            }

            document.finishPage(page)
        }

        document.writeTo(outputStream)
        document.close()
    }

    /**
     * Launches Android's native PrintManager dialog with A4 Landscape pre-selected.
     */
    fun printMasterRegister(
        context: Context,
        snapshot: MasterRegisterSnapshot
    ) {
        val printManager = context.getSystemService(Context.PRINT_SERVICE) as? PrintManager ?: return
        val jobName = "${snapshot.groupName} - ${snapshot.marathiMonthLabel}"
        val adapter = object : PrintDocumentAdapter() {
            override fun onLayout(
                oldAttributes: PrintAttributes?,
                newAttributes: PrintAttributes,
                cancellationSignal: CancellationSignal?,
                callback: LayoutResultCallback,
                extras: Bundle?
            ) {
                if (cancellationSignal?.isCanceled == true) {
                    callback.onLayoutCancelled()
                    return
                }
                val info = PrintDocumentInfo.Builder("jama_kharch_${snapshot.yearMonthKey}.pdf")
                    .setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT)
                    .setPageCount(PrintDocumentInfo.PAGE_COUNT_UNKNOWN)
                    .build()
                callback.onLayoutFinished(info, true)
            }

            override fun onWrite(
                pages: Array<out PageRange>?,
                destination: ParcelFileDescriptor,
                cancellationSignal: CancellationSignal?,
                callback: WriteResultCallback
            ) {
                if (cancellationSignal?.isCanceled == true) {
                    callback.onWriteCancelled()
                    return
                }
                runCatching {
                    FileOutputStream(destination.fileDescriptor).use { out ->
                        writeMasterRegisterPdf(out, snapshot)
                    }
                }.onSuccess {
                    callback.onWriteFinished(arrayOf(PageRange.ALL_PAGES))
                }.onFailure { err ->
                    callback.onWriteFailed(err.message ?: "Print error")
                }
            }
        }

        val attrs = PrintAttributes.Builder()
            .setMediaSize(PrintAttributes.MediaSize.ISO_A4.asLandscape())
            .setMinMargins(PrintAttributes.Margins.NO_MARGINS)
            .build()
        printManager.print(jobName, adapter, attrs)
    }

    /**
     * Generates a Landscape-configured Excel SpreadsheetML (.xls) file mirroring the exact
     * 23-column structure with merged group headers + bottom financial summary & balance sheet.
     */
    fun generateMasterRegisterExcelXml(snapshot: MasterRegisterSnapshot): String {
        fun esc(v: String): String = v
            .replace("&", "&amp;")
            .replace("<", "&lt;")
            .replace(">", "&gt;")
            .replace("\"", "&quot;")
            .replace("'", "&apos;")

        fun cellStr(text: String, style: String = "Cell", mergeAcross: Int = 0, mergeDown: Int = 0): String {
            val ma = if (mergeAcross > 0) """ ss:MergeAcross="$mergeAcross"""" else ""
            val md = if (mergeDown > 0) """ ss:MergeDown="$mergeDown"""" else ""
            return """<Cell ss:StyleID="$style"$ma$md><Data ss:Type="String">${esc(text)}</Data></Cell>"""
        }

        fun cellNum(value: Double, style: String = "Num"): String {
            val formatted = String.format(Locale.US, "%.2f", value)
            return """<Cell ss:StyleID="$style"><Data ss:Type="Number">$formatted</Data></Cell>"""
        }

        val rowsXml = buildString {
            // Title & Meta Rows
            appendLine(
                "<Row>" +
                    cellStr("जमा - खर्च पुस्तक व खाते वही", "Meta", mergeAcross = 5) +
                    cellStr(snapshot.groupName, "Title", mergeAcross = 10) +
                    cellStr("महिना : ${snapshot.marathiMonthLabel} | अखेर : ${fmtDate(snapshot.asOfDateMillis)}", "Meta", mergeAcross = 5) +
                    "</Row>"
            )
            appendLine(
                "<Row>" +
                    cellStr("सभेची तारीख : ${fmtDate(snapshot.meetingDateMillis)}", "Meta", mergeAcross = 5) +
                    cellStr(snapshot.bankName, "Meta", mergeAcross = 10) +
                    cellStr("स्थापना दिनांक : ${fmtDate(snapshot.establishmentDateMillis)}", "Meta", mergeAcross = 5) +
                    "</Row>"
            )

            // Group Header Row (Merged across)
            appendLine(
                "<Row>" +
                    cellStr("अ.क्र.", "GroupHdr") +
                    cellStr("सभासदाचे नांव", "GroupHdr") +
                    cellStr("जमा", "GroupHdr", mergeAcross = 6) +
                    cellStr("नावे", "GroupHdr", mergeAcross = 2) +
                    cellStr("शेरा", "GroupHdr") +
                    cellStr("आज अखेर बचत", "GroupHdr", mergeAcross = 2) +
                    cellStr("आज अखेर अर्थ सहाय्य", "GroupHdr", mergeAcross = 5) +
                    cellStr("हजर सभासदांची सही", "GroupHdr") +
                    "</Row>"
            )

            // Sub-Header Row
            val subTitles = listOf(
                "अ.क्र.", "सभासदाचे नांव",
                "मासिक बचत", "जा. बचत", "कर्ज परतफेड", "व्याज", "दंड", "इतर जमा", "एकूण ३ ते ८",
                "दिलेले कर्ज", "बचतपरत/व्याज", "एकूण (10 ते 11)", "शेरा",
                "एकूण बचत", "जा. बचत", "बचत परत",
                "घेतलेले कर्ज", "परतफेड कर्ज", "कर्ज बाकी (17-18)", "व्याज", "दंड", "इतर जमा",
                "हजर सभासदांची सही"
            )
            appendLine("<Row>" + subTitles.joinToString("") { cellStr(it, "SubHdr") } + "</Row>")
            appendLine("<Row>" + MARATHI_NUMBERS.joinToString("") { cellStr(it, "SubHdr") } + "</Row>")

            // Member Rows
            snapshot.rows.forEach { r ->
                appendLine(
                    "<Row>" +
                        cellStr("${r.srNo}", "Center") +
                        cellStr(r.memberName, "Cell") +
                        cellNum(r.monthSaving) +
                        cellNum(r.monthExtraSaving) +
                        cellNum(r.monthLoanRepaid) +
                        cellNum(r.monthInterest) +
                        cellNum(r.monthFine) +
                        cellNum(r.monthOtherInflow) +
                        cellNum(r.monthInflowTotal, "NumBold") +
                        cellNum(r.monthLoanDisbursed) +
                        cellNum(r.monthSavingRefund) +
                        cellNum(r.monthOutflowTotal, "NumBold") +
                        cellStr(r.remarks, "Cell") +
                        cellNum(r.cumTotalSaving) +
                        cellNum(r.cumExtraSaving) +
                        cellNum(r.cumSavingRefund) +
                        cellNum(r.cumLoanTaken) +
                        cellNum(r.cumLoanRepaid) +
                        cellNum(r.cumLoanBalance, "NumBold") +
                        cellNum(r.cumInterest) +
                        cellNum(r.cumFine) +
                        cellNum(r.cumOtherInflow) +
                        cellStr("", "Cell") +
                        "</Row>"
                )
            }

            // Grand Total Row
            val t = snapshot.totals
            appendLine(
                "<Row>" +
                    cellStr("", "Total") +
                    cellStr("एकूण :", "Total") +
                    cellNum(t.monthSaving, "TotalNum") +
                    cellNum(t.monthExtraSaving, "TotalNum") +
                    cellNum(t.monthLoanRepaid, "TotalNum") +
                    cellNum(t.monthInterest, "TotalNum") +
                    cellNum(t.monthFine, "TotalNum") +
                    cellNum(t.monthOtherInflow, "TotalNum") +
                    cellNum(t.monthInflowTotal, "TotalNum") +
                    cellNum(t.monthLoanDisbursed, "TotalNum") +
                    cellNum(t.monthSavingRefund, "TotalNum") +
                    cellNum(t.monthOutflowTotal, "TotalNum") +
                    cellStr("", "Total") +
                    cellNum(t.cumTotalSaving, "TotalNum") +
                    cellNum(t.cumExtraSaving, "TotalNum") +
                    cellNum(t.cumSavingRefund, "TotalNum") +
                    cellNum(t.cumLoanTaken, "TotalNum") +
                    cellNum(t.cumLoanRepaid, "TotalNum") +
                    cellNum(t.cumLoanBalance, "TotalNum") +
                    cellNum(t.cumInterest, "TotalNum") +
                    cellNum(t.cumFine, "TotalNum") +
                    cellNum(t.cumOtherInflow, "TotalNum") +
                    cellStr("", "Total") +
                    "</Row>"
            )

            appendLine("<Row/>")

            // Bottom Ledger Tables
            val att = snapshot.attendanceArrears
            val cb = snapshot.monthlyCashbook
            val bs = snapshot.balanceSheet

            appendLine(
                "<Row>" +
                    cellStr("सभेची हजेरी व थकबाकी", "GroupHdr", mergeAcross = 3) +
                    cellStr("मासिक रोख पुस्तक (मागील ते अखेर शिल्लक)", "GroupHdr", mergeAcross = 5) +
                    cellStr("आज अखेर जमा (रुपये | पैसे)", "GroupHdr", mergeAcross = 5) +
                    cellStr("आज अखेर खर्च व शिल्लक (रुपये | पैसे)", "GroupHdr", mergeAcross = 5) +
                    "</Row>"
            )

            val leftAttRows = listOf(
                "हजर सभासद" to att.presentMembers.toDouble(),
                "गैरहजर सभासद" to att.absentMembers.toDouble(),
                "गटातील शिल्लक रुपये" to att.groupAvailableBalance,
                "थकबाकी - बचत" to att.arrearsSaving,
                "थकबाकी - व्याज" to att.arrearsInterest,
                "थकबाकी - दंड" to att.arrearsFine,
                "एकूण थकबाकी" to att.arrearsTotal,
                "महिन्याची परतफेड" to att.arrearsRepayment,
                "बँक बचत खाते शिल्लक" to cb.closingBankBalance,
                "" to 0.0
            )
            val cashbookRows = listOf(
                Triple("मागील रोख शिल्लक", cb.openingCashBalance, "बँकेत भरलेले" to cb.monthBankDeposit),
                Triple("बँकेतून काढलेले", cb.monthBankWithdrawal, "बँक कर्ज परतफेड" to cb.monthBankLoanRepaid),
                Triple("बँक / उसने कर्ज मिळाले", cb.monthBankLoanReceived, "बँक व्याज भरलेले" to cb.monthBankInterestPaid),
                Triple("इतर जमा / बँक व्याज", cb.monthGroupOtherIncome + cb.monthBankInterestReceived, "गटाचा खर्च" to cb.monthGroupExpense),
                Triple("सभासद जमा (९)", cb.monthMemberInflowCol9, "दिलेले कर्ज व बचत परत (१२)" to cb.monthMemberOutflowCol12),
                Triple("एकूण जमा", cb.inflowGrandTotal, "अखेर रोख शिल्लक" to cb.closingCashBalance),
                Triple("", 0.0, "एकूण खर्च व शिल्लक" to cb.outflowGrandTotal),
                Triple("", 0.0, "" to 0.0),
                Triple("", 0.0, "" to 0.0),
                Triple("", 0.0, "" to 0.0)
            )
            val bsLeftRows = listOf(
                "आरंभी शिल्लक" to bs.openingBalance,
                "सभासद बचत (14)" to bs.cumMemberSaving14,
                "जास्तीची बचत (15)" to bs.cumMemberExtraSaving15,
                "सभासद कर्ज परतफेड (18)" to bs.cumMemberLoanRepaid18,
                "सभासद व्याज (20)" to bs.cumMemberInterest20,
                "सभासद दंड (21)" to bs.cumMemberFine21,
                "बँक / उसने कर्ज घेतले" to bs.cumBankLoanTaken,
                "बँक व्याज मिळाले" to bs.cumBankInterestReceived,
                "इतर जमा (22)" to (bs.cumMemberOtherInflow22 + bs.cumGroupOtherIncome),
                "एकूण जमा" to bs.inflowGrandTotal
            )
            val bsRightRows = listOf(
                "येणे कर्ज बाकी (माहिती)" to bs.cumReceivableYene,
                "सभासद बचत परत (16)" to bs.cumMemberSavingRefund16,
                "गटाचा खर्च" to bs.cumGroupExpense,
                "सभासद कर्ज दिले (17)" to bs.cumMemberLoanDisbursed17,
                "बँक बचत खाते शिल्लक" to bs.cumBankAccountBalance,
                "बँक व्याज भरलेले" to bs.cumBankInterestPaid,
                "बँकेचे कर्ज परतफेड" to bs.cumBankLoanRepaid,
                "रोख शिल्लक" to bs.cumCashInHand,
                "" to 0.0,
                "एकूण खर्च व शिल्लक" to bs.outflowGrandTotal
            )

            for (i in 0 until 10) {
                val isLast = i == 9
                val st = if (isLast) "Total" else "Cell"
                val numSt = if (isLast) "TotalNum" else "Num"
                val (aLbl, aVal) = leftAttRows[i]
                val (cInLbl, cInVal, cOutPair) = cashbookRows[i]
                val (bInLbl, bInVal) = bsLeftRows[i]
                val (bOutLbl, bOutVal) = bsRightRows[i]
                val (bInRs, bInPs) = MasterRegisterCalculator.splitRupeesAndPaise(bInVal)
                val (bOutRs, bOutPs) = MasterRegisterCalculator.splitRupeesAndPaise(bOutVal)

                appendLine(
                    "<Row>" +
                        cellStr(aLbl, "Cell", mergeAcross = 2) +
                        cellNum(aVal, "Num") +
                        cellStr(cInLbl, "Cell", mergeAcross = 1) +
                        cellNum(cInVal, "Num") +
                        cellStr(cOutPair.first, "Cell", mergeAcross = 1) +
                        cellNum(cOutPair.second, "Num") +
                        cellStr(bInLbl, st, mergeAcross = 3) +
                        cellStr(if (bInLbl.isNotEmpty()) bInRs else "", numSt) +
                        cellStr(if (bInLbl.isNotEmpty()) bInPs else "", numSt) +
                        cellStr(bOutLbl, st, mergeAcross = 3) +
                        cellStr(if (bOutLbl.isNotEmpty()) bOutRs else "", numSt) +
                        cellStr(if (bOutLbl.isNotEmpty()) bOutPs else "", numSt) +
                        "</Row>"
                )
            }
        }

        return """
<?xml version="1.0" encoding="UTF-8"?>
<?mso-application progid="Excel.Sheet"?>
<Workbook xmlns="urn:schemas-microsoft-com:office:spreadsheet"
 xmlns:x="urn:schemas-microsoft-com:office:excel"
 xmlns:ss="urn:schemas-microsoft-com:office:spreadsheet">
 <Styles>
  <Style ss:ID="Title">
   <Font ss:Bold="1" ss:Size="14" ss:Color="#1F2937"/>
   <Alignment ss:Horizontal="Center" ss:Vertical="Center"/>
  </Style>
  <Style ss:ID="Meta">
   <Font ss:Bold="1" ss:Size="10" ss:Color="#1F2937"/>
   <Alignment ss:Horizontal="Left" ss:Vertical="Center"/>
  </Style>
  <Style ss:ID="GroupHdr">
   <Font ss:Bold="1" ss:Size="10" ss:Color="#111827"/>
   <Interior ss:Color="#EFE6CE" ss:Pattern="Solid"/>
   <Alignment ss:Horizontal="Center" ss:Vertical="Center" ss:WrapText="1"/>
   <Borders>
    <Border ss:Position="Bottom" ss:LineStyle="Continuous" ss:Weight="1"/>
    <Border ss:Position="Left" ss:LineStyle="Continuous" ss:Weight="1"/>
    <Border ss:Position="Right" ss:LineStyle="Continuous" ss:Weight="1"/>
    <Border ss:Position="Top" ss:LineStyle="Continuous" ss:Weight="1"/>
   </Borders>
  </Style>
  <Style ss:ID="SubHdr">
   <Font ss:Bold="1" ss:Size="9" ss:Color="#111827"/>
   <Interior ss:Color="#F7F3E8" ss:Pattern="Solid"/>
   <Alignment ss:Horizontal="Center" ss:Vertical="Center" ss:WrapText="1"/>
   <Borders>
    <Border ss:Position="Bottom" ss:LineStyle="Continuous" ss:Weight="1"/>
    <Border ss:Position="Left" ss:LineStyle="Continuous" ss:Weight="1"/>
    <Border ss:Position="Right" ss:LineStyle="Continuous" ss:Weight="1"/>
    <Border ss:Position="Top" ss:LineStyle="Continuous" ss:Weight="1"/>
   </Borders>
  </Style>
  <Style ss:ID="Cell">
   <Font ss:Bold="1" ss:Size="9"/>
   <Borders>
    <Border ss:Position="Bottom" ss:LineStyle="Continuous" ss:Weight="1"/>
    <Border ss:Position="Left" ss:LineStyle="Continuous" ss:Weight="1"/>
    <Border ss:Position="Right" ss:LineStyle="Continuous" ss:Weight="1"/>
    <Border ss:Position="Top" ss:LineStyle="Continuous" ss:Weight="1"/>
   </Borders>
  </Style>
  <Style ss:ID="Center">
   <Font ss:Bold="1" ss:Size="9"/>
   <Alignment ss:Horizontal="Center"/>
   <Borders>
    <Border ss:Position="Bottom" ss:LineStyle="Continuous" ss:Weight="1"/>
    <Border ss:Position="Left" ss:LineStyle="Continuous" ss:Weight="1"/>
    <Border ss:Position="Right" ss:LineStyle="Continuous" ss:Weight="1"/>
    <Border ss:Position="Top" ss:LineStyle="Continuous" ss:Weight="1"/>
   </Borders>
  </Style>
  <Style ss:ID="Num">
   <Font ss:Bold="1" ss:Size="9"/>
   <Alignment ss:Horizontal="Right"/>
   <Borders>
    <Border ss:Position="Bottom" ss:LineStyle="Continuous" ss:Weight="1"/>
    <Border ss:Position="Left" ss:LineStyle="Continuous" ss:Weight="1"/>
    <Border ss:Position="Right" ss:LineStyle="Continuous" ss:Weight="1"/>
    <Border ss:Position="Top" ss:LineStyle="Continuous" ss:Weight="1"/>
   </Borders>
  </Style>
  <Style ss:ID="NumBold">
   <Font ss:Bold="1" ss:Size="9" ss:Color="#1A73E8"/>
   <Alignment ss:Horizontal="Right"/>
   <Borders>
    <Border ss:Position="Bottom" ss:LineStyle="Continuous" ss:Weight="1"/>
    <Border ss:Position="Left" ss:LineStyle="Continuous" ss:Weight="1"/>
    <Border ss:Position="Right" ss:LineStyle="Continuous" ss:Weight="1"/>
    <Border ss:Position="Top" ss:LineStyle="Continuous" ss:Weight="1"/>
   </Borders>
  </Style>
  <Style ss:ID="Total">
   <Font ss:Bold="1" ss:Size="9"/>
   <Interior ss:Color="#EFE6CE" ss:Pattern="Solid"/>
   <Borders>
    <Border ss:Position="Bottom" ss:LineStyle="Continuous" ss:Weight="2"/>
    <Border ss:Position="Left" ss:LineStyle="Continuous" ss:Weight="1"/>
    <Border ss:Position="Right" ss:LineStyle="Continuous" ss:Weight="1"/>
    <Border ss:Position="Top" ss:LineStyle="Continuous" ss:Weight="1"/>
   </Borders>
  </Style>
  <Style ss:ID="TotalNum">
   <Font ss:Bold="1" ss:Size="9"/>
   <Interior ss:Color="#EFE6CE" ss:Pattern="Solid"/>
   <Alignment ss:Horizontal="Right"/>
   <Borders>
    <Border ss:Position="Bottom" ss:LineStyle="Continuous" ss:Weight="2"/>
    <Border ss:Position="Left" ss:LineStyle="Continuous" ss:Weight="1"/>
    <Border ss:Position="Right" ss:LineStyle="Continuous" ss:Weight="1"/>
    <Border ss:Position="Top" ss:LineStyle="Continuous" ss:Weight="1"/>
   </Borders>
  </Style>
 </Styles>
 <Worksheet ss:Name="जमा_खर्च_खाते_वही">
  <Table>
   $rowsXml
  </Table>
  <WorksheetOptions xmlns="urn:schemas-microsoft-com:office:excel">
   <PageSetup>
    <Layout x:Orientation="Landscape"/>
   </PageSetup>
  </WorksheetOptions>
 </Worksheet>
</Workbook>
        """.trimIndent()
    }
}
