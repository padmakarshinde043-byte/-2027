package com.bachatgat.app.data.export

import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import com.bachatgat.app.data.local.SavingGroupEntity
import com.bachatgat.app.data.local.TransactionEntity
import com.bachatgat.app.data.model.MemberFinancials
import com.bachatgat.app.data.model.PeriodSummary
import com.bachatgat.app.data.model.TransactionType
import com.bachatgat.app.ui.i18n.AppStrings
import java.io.OutputStream
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object ReportGenerator {

    private val marathiLocale = Locale.Builder()
        .setLanguage("mr")
        .setRegion("IN")
        .setUnicodeLocaleKeyword("nu", "latn")
        .build()
    private val indianNumberLocale = Locale.Builder().setLanguage("en").setRegion("IN").build()
    private val dateFormatter = SimpleDateFormat("dd MMM yyyy", marathiLocale)

    private fun toEnglishDigits(text: String): String {
        val sb = StringBuilder(text.length)
        for (ch in text) {
            if (ch in '\u0966'..'\u096F') {
                sb.append(('0'.code + (ch.code - '\u0966'.code)).toChar())
            } else {
                sb.append(ch)
            }
        }
        return sb.toString()
    }

    fun formatRupees(amount: Double): String {
        val formatter = NumberFormat.getNumberInstance(indianNumberLocale)
        formatter.maximumFractionDigits = 2
        formatter.minimumFractionDigits = if (amount % 1.0 == 0.0) 0 else 2
        return "₹${toEnglishDigits(formatter.format(amount))}"
    }

    fun formatDate(millis: Long): String = toEnglishDigits(dateFormatter.format(Date(millis)))

    /**
     * Generates a formatted multi-page PDF statement using Android's native PdfDocument API.
     */
    fun writePdfReport(
        outputStream: OutputStream,
        group: SavingGroupEntity,
        periodLabel: String,
        summary: PeriodSummary,
        members: List<MemberFinancials>,
        transactions: List<TransactionEntity>,
        memberNames: Map<String, String>,
        strings: AppStrings,
        logoBitmap: Bitmap? = null
    ) {
        val document = PdfDocument()
        val pageWidth = 595 // A4 width in PostScript points
        val pageHeight = 842 // A4 height in points
        val margin = 36f
        val contentWidth = pageWidth - margin * 2

        val headerBgPaint = Paint().apply { color = Color.parseColor("#FFF4D4") }
        val sectionBgPaint = Paint().apply { color = Color.parseColor("#E1F5FE") }
        val dividerPaint = Paint().apply {
            color = Color.parseColor("#EDD9A3")
            strokeWidth = 1f
        }
        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#1A73E8")
            textSize = 16.5f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val subtitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#566375")
            textSize = 10.5f
        }
        val sectionPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#1A73E8")
            textSize = 12.5f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#1F2937")
            textSize = 10f
        }
        val boldPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#1F2937")
            textSize = 10f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val positivePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#169C5E")
            textSize = 10f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.RIGHT
        }
        val negativePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#EF7A14")
            textSize = 10f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.RIGHT
        }
        val rightLabelPaint = Paint(labelPaint).apply { textAlign = Paint.Align.RIGHT }

        var pageNumber = 1
        var page = document.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create())
        var canvas = page.canvas
        var y = 0f

        fun startNewPage() {
            document.finishPage(page)
            pageNumber++
            page = document.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create())
            canvas = page.canvas
            y = margin
        }

        fun ensureSpace(neededHeight: Float) {
            if (y + neededHeight > pageHeight - margin) {
                startNewPage()
            }
        }

        // Top Banner
        canvas.drawRect(0f, 0f, pageWidth.toFloat(), 94f, headerBgPaint)
        val textStartX = if (logoBitmap != null) {
            val destRect = RectF(margin, 19f, margin + 56f, 75f)
            canvas.drawBitmap(logoBitmap, null, destRect, Paint(Paint.FILTER_BITMAP_FLAG))
            margin + 68f
        } else {
            margin
        }
        canvas.drawText(group.name, textStartX, 36f, titlePaint)
        canvas.drawText(
            "${strings.splashMotto} • $periodLabel",
            textStartX,
            56f,
            subtitlePaint
        )
        canvas.drawText(
            "${strings.generatedOn}: ${formatDate(System.currentTimeMillis())}",
            textStartX,
            74f,
            subtitlePaint
        )
        y = 114f

        // Financial Summary Section
        canvas.drawRect(margin, y - 14f, margin + contentWidth, y + 6f, sectionBgPaint)
        canvas.drawText(strings.financialSummary, margin + 8f, y, sectionPaint)
        y += 22f

        val summaryRows = listOf(
            strings.totalCorpus to formatRupees(summary.totalGroupCorpus),
            strings.cashInHand to formatRupees(summary.cashInHand),
            strings.bankBalance to formatRupees(summary.netBankBalance),
            strings.outstandingLoans to formatRupees(summary.outstandingLoans),
            strings.monthlySavings to formatRupees(summary.totalSavings),
            strings.loansDisbursed to formatRupees(summary.totalLoansDisbursed),
            strings.loanRepayments to formatRupees(summary.totalLoanRepayments),
            strings.interestEarned to formatRupees(summary.totalInterestEarned),
            strings.lateFees to formatRupees(summary.totalLateFees),
            strings.externalBorrowing to formatRupees(summary.totalExternalBorrowing),
            strings.otherExpenses to formatRupees(summary.totalOtherExpenses)
        )

        summaryRows.forEachIndexed { idx, (label, value) ->
            ensureSpace(18f)
            canvas.drawText(label, margin + 6f, y, if (idx < 4) boldPaint else labelPaint)
            canvas.drawText(value, margin + contentWidth - 6f, y, rightLabelPaint)
            y += 16f
            canvas.drawLine(margin, y - 4f, margin + contentWidth, y - 4f, dividerPaint)
            y += 4f
        }

        // Member Balances Section
        y += 14f
        ensureSpace(50f)
        canvas.drawRect(margin, y - 14f, margin + contentWidth, y + 6f, sectionBgPaint)
        canvas.drawText("${strings.membersTab} (${members.size})", margin + 8f, y, sectionPaint)
        y += 22f

        if (members.isEmpty()) {
            canvas.drawText(strings.noMembersYet, margin + 6f, y, labelPaint)
            y += 18f
        } else {
            canvas.drawText(strings.memberName, margin + 6f, y, boldPaint)
            canvas.drawText(strings.totalSavings, margin + 310f, y, boldPaint)
            canvas.drawText(strings.activeLoan, margin + 430f, y, boldPaint)
            y += 14f
            canvas.drawLine(margin, y - 4f, margin + contentWidth, y - 4f, dividerPaint)
            y += 6f

            members.forEach { member ->
                ensureSpace(18f)
                canvas.drawText(member.name.take(32), margin + 6f, y, labelPaint)
                canvas.drawText(formatRupees(member.totalSavings), margin + 310f, y, labelPaint)
                canvas.drawText(formatRupees(member.activeLoanBalance), margin + 430f, y, labelPaint)
                y += 16f
            }
        }

        // Transactions Section
        y += 14f
        ensureSpace(50f)
        canvas.drawRect(margin, y - 14f, margin + contentWidth, y + 6f, sectionBgPaint)
        canvas.drawText("${strings.transactionsTab} (${transactions.size})", margin + 8f, y, sectionPaint)
        y += 22f

        if (transactions.isEmpty()) {
            canvas.drawText(strings.noTransactionsYet, margin + 6f, y, labelPaint)
        } else {
            canvas.drawText(strings.date, margin + 6f, y, boldPaint)
            canvas.drawText(strings.category, margin + 92f, y, boldPaint)
            canvas.drawText(strings.memberAndNote, margin + 235f, y, boldPaint)
            canvas.drawText(strings.amount, margin + contentWidth - 6f, y, Paint(boldPaint).apply { textAlign = Paint.Align.RIGHT })
            y += 14f
            canvas.drawLine(margin, y - 4f, margin + contentWidth, y - 4f, dividerPaint)
            y += 6f

            transactions.forEach { tx ->
                ensureSpace(20f)
                val type = runCatching { TransactionType.valueOf(tx.type) }.getOrDefault(TransactionType.MONTHLY_SAVING)
                val memberName = tx.memberId?.let { memberNames[it] }.orEmpty()
                val detail = buildString {
                    if (memberName.isNotBlank()) append(memberName)
                    if (tx.note.isNotBlank()) {
                        if (isNotEmpty()) append(" • ")
                        append(tx.note)
                    }
                }.ifBlank { "-" }.take(28)

                canvas.drawText(formatDate(tx.dateMillis), margin + 6f, y, labelPaint)
                canvas.drawText(strings.transactionTypeLabel(type).take(20), margin + 92f, y, labelPaint)
                canvas.drawText(detail, margin + 235f, y, labelPaint)
                val signedAmount = (if (type.isCashInflow) "+" else "-") + formatRupees(tx.amount)
                canvas.drawText(
                    signedAmount,
                    margin + contentWidth - 6f,
                    y,
                    if (type.isCashInflow) positivePaint else negativePaint
                )
                y += 16f
            }
        }

        document.finishPage(page)
        document.writeTo(outputStream)
        document.close()
    }

    /**
     * Generates a multi-sheet Excel SpreadsheetML workbook (.xls) with Marathi banking sheet names.
     */
    fun generateExcelWorkbookXml(
        group: SavingGroupEntity,
        periodLabel: String,
        summary: PeriodSummary,
        members: List<MemberFinancials>,
        transactions: List<TransactionEntity>,
        memberNames: Map<String, String>,
        strings: AppStrings
    ): String {
        fun esc(value: String): String = value
            .replace("&", "&amp;")
            .replace("<", "&lt;")
            .replace(">", "&gt;")
            .replace("\"", "&quot;")
            .replace("'", "&apos;")

        fun row(cells: List<Pair<String, Boolean>>, styleId: String? = null): String {
            val styleAttr = styleId?.let { """ ss:StyleID="$it"""" }.orEmpty()
            val body = cells.joinToString("") { (text, isNumber) ->
                val type = if (isNumber) "Number" else "String"
                """<Cell$styleAttr><Data ss:Type="$type">${esc(text)}</Data></Cell>"""
            }
            return "<Row>$body</Row>"
        }

        val summarySheetRows = buildString {
            appendLine(row(listOf(group.name to false, periodLabel to false), "Header"))
            appendLine(row(listOf(strings.generatedOn to false, formatDate(System.currentTimeMillis()) to false)))
            appendLine("<Row/>")
            appendLine(row(listOf(strings.metric to false, strings.amount to false), "Header"))
            val items = listOf(
                strings.totalCorpus to summary.totalGroupCorpus,
                strings.cashInHand to summary.cashInHand,
                strings.bankBalance to summary.netBankBalance,
                strings.outstandingLoans to summary.outstandingLoans,
                strings.monthlySavings to summary.totalSavings,
                strings.loansDisbursed to summary.totalLoansDisbursed,
                strings.loanRepayments to summary.totalLoanRepayments,
                strings.interestEarned to summary.totalInterestEarned,
                strings.lateFees to summary.totalLateFees,
                strings.bankDeposits to summary.totalBankDeposits,
                strings.bankWithdrawals to summary.totalBankWithdrawals,
                strings.externalBorrowing to summary.totalExternalBorrowing,
                strings.otherExpenses to summary.totalOtherExpenses,
                strings.otherIncome to summary.totalOtherIncome
            )
            items.forEach { (k, v) ->
                appendLine(row(listOf(k to false, String.format(Locale.US, "%.2f", v) to true)))
            }
        }

        val memberSheetRows = buildString {
            appendLine(
                row(
                    listOf(
                        strings.memberName to false,
                        strings.phone to false,
                        strings.memberEmail to false,
                        strings.role to false,
                        strings.totalSavings to false,
                        strings.loansDisbursed to false,
                        strings.loanRepayments to false,
                        strings.activeLoan to false,
                        strings.interestEarned to false,
                        strings.lateFees to false
                    ),
                    "Header"
                )
            )
            members.forEach { m ->
                appendLine(
                    row(
                        listOf(
                            m.name to false,
                            m.phone to false,
                            m.email to false,
                            strings.roleLabel(m.role) to false,
                            String.format(Locale.US, "%.2f", m.totalSavings) to true,
                            String.format(Locale.US, "%.2f", m.totalLoanTaken) to true,
                            String.format(Locale.US, "%.2f", m.totalLoanRepaid) to true,
                            String.format(Locale.US, "%.2f", m.activeLoanBalance) to true,
                            String.format(Locale.US, "%.2f", m.totalInterestPaid) to true,
                            String.format(Locale.US, "%.2f", m.totalLateFees) to true
                        )
                    )
                )
            }
        }

        val txSheetRows = buildString {
            appendLine(
                row(
                    listOf(
                        strings.date to false,
                        strings.category to false,
                        strings.memberName to false,
                        strings.direction to false,
                        strings.amount to false,
                        strings.note to false
                    ),
                    "Header"
                )
            )
            transactions.forEach { tx ->
                val type = runCatching { TransactionType.valueOf(tx.type) }.getOrDefault(TransactionType.MONTHLY_SAVING)
                appendLine(
                    row(
                        listOf(
                            formatDate(tx.dateMillis) to false,
                            strings.transactionTypeLabel(type) to false,
                            tx.memberId?.let { memberNames[it] }.orEmpty() to false,
                            (if (type.isCashInflow) strings.inflow else strings.outflow) to false,
                            String.format(Locale.US, "%.2f", tx.amount) to true,
                            tx.note to false
                        )
                    )
                )
            }
        }

        return """
<?xml version="1.0" encoding="UTF-8"?>
<?mso-application progid="Excel.Sheet"?>
<Workbook xmlns="urn:schemas-microsoft-com:office:spreadsheet"
 xmlns:ss="urn:schemas-microsoft-com:office:spreadsheet">
 <Styles>
  <Style ss:ID="Header">
   <Font ss:Bold="1" ss:Color="#FFFFFF"/>
   <Interior ss:Color="#1A73E8" ss:Pattern="Solid"/>
  </Style>
 </Styles>
 <Worksheet ss:Name="गोषवारा">
  <Table>
   $summarySheetRows
  </Table>
 </Worksheet>
 <Worksheet ss:Name="सभासद_खाते">
  <Table>
   $memberSheetRows
  </Table>
 </Worksheet>
 <Worksheet ss:Name="रोजकीर्द">
  <Table>
   $txSheetRows
  </Table>
 </Worksheet>
</Workbook>
        """.trimIndent()
    }
}
