package com.bachatgat.app.data.export

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import com.bachatgat.app.data.local.SavingGroupEntity
import com.bachatgat.app.data.model.MonthlyDashboardSnapshot
import com.bachatgat.app.ui.i18n.AppStrings
import com.bachatgat.app.ui.viewmodel.BachatGatViewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Formats an original, clean cooperative-society monthly summary for WhatsApp / text sharing.
 * Uses English digits (0-9) consistently throughout.
 */
object MonthlyWhatsAppFormatter {

    private val reportDateFormat = SimpleDateFormat("dd-MM-yyyy", Locale.US)

    fun formatTodayDate(): String = reportDateFormat.format(Date())

    fun buildMonthlySummaryText(
        group: SavingGroupEntity,
        snapshot: MonthlyDashboardSnapshot,
        strings: AppStrings
    ): String {
        val sb = StringBuilder()
        val fmt = ReportGenerator::formatRupees

        sb.appendLine("*${group.name}*")
        sb.appendLine("${strings.monthlyReportTitle} — ${snapshot.marathiMonthYearLabel}")
        sb.appendLine("${strings.reportGeneratedDateLabel} ${formatTodayDate()}")
        sb.appendLine("------------------------------")

        // Fund Flow Summary (original wording & structure)
        sb.appendLine("*${strings.flowSectionTitle}*")
        sb.appendLine("• ${strings.flowOpeningBalance}: ${fmt(snapshot.openingLiquidBalance)}")
        sb.appendLine("• ${strings.flowMonthlyInflow}: ${fmt(snapshot.monthlyTotalInflow)}")
        sb.appendLine(
            "  (${strings.colSaving}: ${fmt(snapshot.monthlySavingsInflow)} | " +
                "${strings.colPrincipal}: ${fmt(snapshot.monthlyPrincipalInflow)} | " +
                "${strings.colInterest}: ${fmt(snapshot.monthlyInterestInflow)} | " +
                "${strings.colFine}: ${fmt(snapshot.monthlyFineInflow)} | " +
                "${strings.otherIncome}: ${fmt(snapshot.monthlyOtherInflow)})"
        )
        sb.appendLine("• ${strings.flowTotalAvailable}: ${fmt(snapshot.totalAvailableFunds)}")
        sb.appendLine("• ${strings.flowMonthlyDisbursed}: ${fmt(snapshot.monthlyDisbursedAmount)}")
        sb.appendLine("• ${strings.flowMonthlyOtherExpense}: ${fmt(snapshot.monthlyOtherOutflow)}")
        sb.appendLine("• ${strings.flowTotalOutflow}: ${fmt(snapshot.monthlyTotalOutflow)}")
        sb.appendLine("*• ${strings.flowClosingBalance}: ${fmt(snapshot.closingLiquidBalance)}*")
        sb.appendLine("------------------------------")

        // Group Totals snapshot
        sb.appendLine("${strings.groupTotalCorpusStrip}: ${fmt(snapshot.totalGroupCorpus)}")
        sb.appendLine("${strings.groupTotalLoansStrip}: ${fmt(snapshot.totalActiveLoansAmount)}")
        if (snapshot.totalExternalInvestmentBalance > 0.0) {
            sb.appendLine("${strings.tileExternalInvestments}: ${fmt(snapshot.totalExternalInvestmentBalance)}")
        }
        if (snapshot.totalExternalBorrowingBalance > 0.0) {
            sb.appendLine("${strings.tileExternalBorrowings}: ${fmt(snapshot.totalExternalBorrowingBalance)}")
        }
        if (snapshot.monthlyExternalInvestmentInterestInflow > 0.0) {
            sb.appendLine("• गुंतवणूक व्याज उत्पन्न: ${fmt(snapshot.monthlyExternalInvestmentInterestInflow)}")
        }
        if (snapshot.monthlyExternalBorrowingInterestOutflow > 0.0) {
            sb.appendLine("• बाह्य कर्ज व्याज खर्च: ${fmt(snapshot.monthlyExternalBorrowingInterestOutflow)}")
        }
        sb.appendLine("${strings.perMemberShareStrip}: ${fmt(snapshot.perMemberShare)}")
        sb.appendLine()

        // Savings Collected
        if (snapshot.paidSavings.isNotEmpty()) {
            sb.appendLine("*${strings.paidSavingsSectionTitle} (${snapshot.paidSavings.size}):*")
            snapshot.paidSavings.forEachIndexed { idx, row ->
                val finePart = if (row.finePaid > 0.0) ", ${strings.colFine}: ${fmt(row.finePaid)}" else ""
                sb.appendLine("${idx + 1}. ${row.memberName} — ${strings.colSaving}: ${fmt(row.amountPaid)}$finePart")
            }
            sb.appendLine("${strings.colTotalRow}: ${fmt(snapshot.paidSavings.sumOf { it.amountPaid })}")
            sb.appendLine()
        }

        // Pending Savings
        if (snapshot.pendingSavings.isNotEmpty()) {
            sb.appendLine("*${strings.pendingSavingsSectionTitle} (${snapshot.pendingSavings.size}):*")
            snapshot.pendingSavings.forEachIndexed { idx, row ->
                sb.appendLine("${idx + 1}. ${row.memberName} — ${fmt(row.expectedAmount)}")
            }
            sb.appendLine()
        }

        // Loan EMIs Paid (with % and remaining balance)
        if (snapshot.paidEmis.isNotEmpty()) {
            sb.appendLine("*${strings.paidEmiSectionTitle} (${snapshot.paidEmis.size}):*")
            snapshot.paidEmis.forEachIndexed { idx, row ->
                val rateStr = BachatGatViewModel.formatRate(row.interestRatePercent)
                val finePart = if (row.finePaid > 0.0) ", ${strings.colFine}: ${fmt(row.finePaid)}" else ""
                sb.appendLine(
                    "${idx + 1}. ${row.memberName} ($rateStr) — " +
                        "${strings.colPrincipal}: ${fmt(row.principalPaid)}, " +
                        "${strings.colInterest}: ${fmt(row.interestPaid)}$finePart, " +
                        "${strings.colRemainingLoan}: ${fmt(row.remainingLoanAfterPayment)}"
                )
            }
            sb.appendLine(
                "${strings.colTotalRow}: ${strings.colPrincipal} ${fmt(snapshot.paidEmis.sumOf { it.principalPaid })} | " +
                    "${strings.colInterest} ${fmt(snapshot.paidEmis.sumOf { it.interestPaid })} | " +
                    "${strings.colRemainingLoan} ${fmt(snapshot.paidEmis.sumOf { it.remainingLoanAfterPayment })}"
            )
            sb.appendLine()
        }

        // Loans Disbursed in Month
        if (snapshot.monthlyDisbursementItems.isNotEmpty()) {
            sb.appendLine("*${strings.monthlyDisbursementsTitle} (${snapshot.monthlyDisbursementItems.size}):*")
            snapshot.monthlyDisbursementItems.forEachIndexed { idx, item ->
                val rateStr = BachatGatViewModel.formatRate(item.interestRatePercent)
                sb.appendLine("${idx + 1}. ${item.memberName} — ${fmt(item.amount)} ($rateStr)")
            }
            sb.appendLine("${strings.colTotalRow}: ${fmt(snapshot.monthlyDisbursedAmount)}")
            sb.appendLine()
        }

        return sb.toString().trimEnd()
    }

    fun shareSummaryText(
        context: Context,
        message: String,
        chooserTitle: String
    ) {
        val whatsappIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, message)
            setPackage("com.whatsapp")
        }
        try {
            context.startActivity(whatsappIntent)
        } catch (_: ActivityNotFoundException) {
            val genericIntent = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_TEXT, message)
            }
            context.startActivity(Intent.createChooser(genericIntent, chooserTitle))
        }
    }
}
