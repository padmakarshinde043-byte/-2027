package com.bachatgat.app.data.model

import kotlinx.serialization.Serializable
import java.util.Calendar
import java.util.Locale
import kotlin.math.roundToInt

@Serializable
enum class TransactionType(
    val isCashInflow: Boolean,
    val requiresMember: Boolean
) {
    MONTHLY_SAVING(isCashInflow = true, requiresMember = true),
    EXTRA_SAVING(isCashInflow = true, requiresMember = true),
    SAVING_REFUND(isCashInflow = false, requiresMember = true),
    LOAN_DISBURSED(isCashInflow = false, requiresMember = true),
    LOAN_REPAYMENT(isCashInflow = true, requiresMember = true),
    LOAN_INTEREST(isCashInflow = true, requiresMember = true),
    LATE_FEE(isCashInflow = true, requiresMember = true),
    BANK_DEPOSIT(isCashInflow = false, requiresMember = false),
    BANK_WITHDRAWAL(isCashInflow = true, requiresMember = false),
    BANK_LOAN_REPAYMENT(isCashInflow = false, requiresMember = false),
    BANK_INTEREST_RECEIVED(isCashInflow = true, requiresMember = false),
    BANK_INTEREST_PAID(isCashInflow = false, requiresMember = false),
    OTHER_EXPENSE(isCashInflow = false, requiresMember = false),
    OTHER_INCOME(isCashInflow = true, requiresMember = false),
    EXTERNAL_BORROWING(isCashInflow = true, requiresMember = false),
    EXTERNAL_INVESTMENT_DISBURSED(isCashInflow = false, requiresMember = false),
    EXTERNAL_INVESTMENT_PRINCIPAL_RETURN(isCashInflow = true, requiresMember = false),
    EXTERNAL_INVESTMENT_INTEREST(isCashInflow = true, requiresMember = false)
}

enum class PeriodFilter {
    THIS_MONTH,
    LAST_3_MONTHS,
    THIS_YEAR,
    ALL_TIME
}

enum class AppLanguage(val code: String, val nativeName: String) {
    ENGLISH("en", "English"),
    MARATHI("mr", "मराठी");

    companion object {
        fun fromCode(code: String?): AppLanguage =
            entries.firstOrNull { it.code == code } ?: MARATHI
    }
}

enum class MemberRole {
    PRESIDENT,
    SECRETARY,
    TREASURER,
    MEMBER
}

enum class OfficerRole {
    PRESIDENT,
    SECRETARY
}

enum class DashboardMode {
    VIEW_INFO,
    ENTER_DATA
}

enum class DashboardDetailPage {
    PENDING_SAVINGS,
    PENDING_EMI,
    ALL_ACTIVE_LOANS,
    MEMBER_LOANS,
    LOAN_REQUEST_RISK,
    GROUP_RULES_NOTICES,
    EXTERNAL_BORROWINGS,
    EXTERNAL_INVESTMENTS,
    MASTER_REGISTER,
    CONSOLIDATED_OPENING,
    MONTHLY_REPORT,
    MONTHLY_DISBURSEMENTS,
    MONTHLY_OTHER_EXPENSES,
    MONTHLY_OTHER_INCOME,
    GOVT_SCHEMES,
    ABOUT_US,
    CONTACT_US
}

enum class LoanRiskLevel {
    NONE,
    MODERATE,
    HIGH
}

data class PeriodSummary(
    val totalSavings: Double = 0.0,
    val totalExtraSavings: Double = 0.0,
    val totalSavingRefunds: Double = 0.0,
    val totalLoansDisbursed: Double = 0.0,
    val totalLoanRepayments: Double = 0.0,
    val totalInterestEarned: Double = 0.0,
    val totalLateFees: Double = 0.0,
    val totalBankDeposits: Double = 0.0,
    val totalBankWithdrawals: Double = 0.0,
    val totalBankLoanRepayments: Double = 0.0,
    val totalBankInterestReceived: Double = 0.0,
    val totalBankInterestPaid: Double = 0.0,
    val totalOtherExpenses: Double = 0.0,
    val totalOtherIncome: Double = 0.0,
    val totalExternalBorrowing: Double = 0.0,
    val totalExternalInvestmentDisbursed: Double = 0.0,
    val totalExternalInvestmentReturned: Double = 0.0,
    val totalExternalInvestmentInterest: Double = 0.0,
    val transactionCount: Int = 0
) {
    val cashInHand: Double
        get() = (totalSavings + totalExtraSavings + totalLoanRepayments + totalInterestEarned + totalLateFees +
            totalBankWithdrawals + totalOtherIncome + totalExternalBorrowing + totalBankInterestReceived +
            totalExternalInvestmentReturned + totalExternalInvestmentInterest) -
            (totalLoansDisbursed + totalSavingRefunds + totalBankDeposits + totalOtherExpenses +
                totalBankLoanRepayments + totalBankInterestPaid + totalExternalInvestmentDisbursed)

    val netBankBalance: Double
        get() = totalBankDeposits - totalBankWithdrawals

    val totalLiquidFunds: Double
        get() = cashInHand + netBankBalance

    val outstandingLoans: Double
        get() = (totalLoansDisbursed - totalLoanRepayments).coerceAtLeast(0.0)

    val outstandingExternalInvestments: Double
        get() = (totalExternalInvestmentDisbursed - totalExternalInvestmentReturned).coerceAtLeast(0.0)

    val totalGroupCorpus: Double
        get() = totalLiquidFunds + outstandingLoans + outstandingExternalInvestments

    val totalInflow: Double
        get() = totalSavings + totalExtraSavings + totalLoanRepayments + totalInterestEarned +
            totalLateFees + totalOtherIncome + totalExternalBorrowing + totalBankInterestReceived +
            totalExternalInvestmentReturned + totalExternalInvestmentInterest

    val totalOutflow: Double
        get() = totalLoansDisbursed + totalSavingRefunds + totalOtherExpenses +
            totalBankLoanRepayments + totalBankInterestPaid + totalExternalInvestmentDisbursed
}

data class MemberFinancials(
    val memberId: String,
    val name: String,
    val phone: String,
    val email: String = "",
    val role: MemberRole,
    val joinedAt: Long,
    val totalSavings: Double,
    val totalLoanTaken: Double,
    val totalLoanRepaid: Double,
    val totalInterestPaid: Double,
    val totalLateFees: Double,
    val transactionCount: Int
) {
    val activeLoanBalance: Double
        get() = (totalLoanTaken - totalLoanRepaid).coerceAtLeast(0.0)
}

data class MonthlyBatchMemberRow(
    val memberId: String,
    val memberName: String,
    val activeLoanId: String?,
    val activeLoanRemaining: Double,
    val activeLoanRatePercent: Double,
    val suggestedMonthlyInterest: Double,
    val savingAmount: Double,
    val principalPaid: Double,
    val interestPaid: Double,
    val finePaid: Double,
    val hasExistingMonthEntry: Boolean,
    val isHalfMonthInterestApplied: Boolean = false
)

data class BatchMemberEntryInput(
    val memberId: String,
    val activeLoanId: String?,
    val savingAmount: Double,
    val principalPaid: Double,
    val interestPaid: Double,
    val finePaid: Double
)

data class ActiveLoanItem(
    val loanId: String,
    val memberId: String,
    val memberName: String,
    val originalPrincipal: Double,
    val remainingPrincipal: Double,
    val interestRatePercent: Double,
    val expectedMonthlyInterest: Double,
    val disbursedAtMillis: Long,
    val dueDateLabel: String,
    val isHalfMonthInterestApplied: Boolean = false
)

data class PendingSavingRow(
    val memberId: String,
    val memberName: String,
    val expectedAmount: Double,
    val calculatedFine: Double,
    val daysLate: Int
)

data class PaidSavingRow(
    val memberId: String,
    val memberName: String,
    val amountPaid: Double,
    val finePaid: Double,
    val dateMillis: Long
)

data class PendingEmiRow(
    val loanId: String,
    val memberId: String,
    val memberName: String,
    val remainingLoan: Double,
    val interestRatePercent: Double,
    val expectedInterest: Double,
    val calculatedFine: Double,
    val daysLate: Int,
    val isHalfMonthInterestApplied: Boolean = false
)

data class PaidEmiRow(
    val loanId: String?,
    val memberId: String,
    val memberName: String,
    val principalPaid: Double,
    val interestPaid: Double,
    val finePaid: Double,
    val interestRatePercent: Double,
    val dateMillis: Long,
    val remainingLoanAfterPayment: Double = 0.0
)

data class MonthlyDisbursementRow(
    val id: String,
    val memberId: String,
    val memberName: String,
    val amount: Double,
    val interestRatePercent: Double,
    val dateMillis: Long,
    val note: String
)

data class MonthlyLedgerItemRow(
    val id: String,
    val title: String,
    val amount: Double,
    val dateMillis: Long
)

data class MemberLoanHistoryRow(
    val id: String,
    val monthLabel: String,
    val loanAmountRef: Double,
    val principalPaid: Double,
    val interestRatePercent: Double,
    val interestPaid: Double,
    val finePaid: Double,
    val dateMillis: Long
)

data class MemberLoanRiskRow(
    val memberId: String,
    val memberName: String,
    val totalActiveLoan: Double,
    val riskPercent: Double,
    val riskLevel: LoanRiskLevel
)

data class PendingLoanRequestItem(
    val requestId: String,
    val memberId: String,
    val memberName: String,
    val requestedAmount: Double,
    val interestRatePercent: Double,
    val requestedAtMillis: Long,
    val note: String
)

data class MonthlyDashboardSnapshot(
    val year: Int = 2026,
    val monthIndex: Int = 0, // 0..11
    val yearMonthKey: String = "",
    val marathiMonthYearLabel: String = "",
    val totalGroupCorpus: Double = 0.0,
    val perMemberShare: Double = 0.0,
    val availableBalance: Double = 0.0,
    val totalActiveLoansAmount: Double = 0.0,
    val activeLoansCount: Int = 0,
    val monthlyDisbursedAmount: Double = 0.0,
    val monthlyDisbursedCount: Int = 0,
    val monthlyExpenseAmount: Double = 0.0,
    val monthlyExpenseCount: Int = 0,
    val monthlyIncomeAmount: Double = 0.0,
    val monthlyIncomeCount: Int = 0,
    val openingLiquidBalance: Double = 0.0,
    val monthlySavingsInflow: Double = 0.0,
    val monthlyPrincipalInflow: Double = 0.0,
    val monthlyInterestInflow: Double = 0.0,
    val monthlyFineInflow: Double = 0.0,
    val monthlyOtherInflow: Double = 0.0,
    val monthlyTotalInflow: Double = 0.0,
    val totalAvailableFunds: Double = 0.0,
    val monthlyOtherOutflow: Double = 0.0,
    val monthlyTotalOutflow: Double = 0.0,
    val closingLiquidBalance: Double = 0.0,
    val monthlyDisbursementItems: List<MonthlyDisbursementRow> = emptyList(),
    val monthlyExpenseItems: List<MonthlyLedgerItemRow> = emptyList(),
    val monthlyIncomeItems: List<MonthlyLedgerItemRow> = emptyList(),
    val pendingSavings: List<PendingSavingRow> = emptyList(),
    val paidSavings: List<PaidSavingRow> = emptyList(),
    val pendingEmis: List<PendingEmiRow> = emptyList(),
    val paidEmis: List<PaidEmiRow> = emptyList(),
    val allActiveLoans: List<ActiveLoanItem> = emptyList(),
    val pendingLoanRequests: List<PendingLoanRequestItem> = emptyList(),
    val riskRows: List<MemberLoanRiskRow> = emptyList(),
    val totalExternalBorrowingBalance: Double = 0.0,
    val activeExternalBorrowingsCount: Int = 0,
    val totalExternalInvestmentBalance: Double = 0.0,
    val activeExternalInvestmentsCount: Int = 0,
    val monthlyExternalInvestmentInterestInflow: Double = 0.0,
    val monthlyExternalBorrowingInterestOutflow: Double = 0.0
)

object LoanInterestCalculator {
    fun dayOfMonthFromMillis(millis: Long): Int {
        val cal = Calendar.getInstance().apply { timeInMillis = millis }
        return cal.get(Calendar.DAY_OF_MONTH)
    }

    fun yearMonthFromMillis(millis: Long): String {
        val cal = Calendar.getInstance().apply { timeInMillis = millis }
        return String.format(
            Locale.US,
            "%04d-%02d",
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH) + 1
        )
    }

    fun isHalfMonthDisbursement(
        disbursedAtMillis: Long,
        targetYearMonthKey: String
    ): Boolean {
        if (targetYearMonthKey.isBlank()) return false
        return yearMonthFromMillis(disbursedAtMillis) == targetYearMonthKey &&
            dayOfMonthFromMillis(disbursedAtMillis) >= 16
    }

    fun calculateFullMonthlyInterest(
        principalOrRemaining: Double,
        interestRatePercent: Double
    ): Double {
        if (principalOrRemaining <= 0.0 || interestRatePercent <= 0.0) return 0.0
        return ((principalOrRemaining * interestRatePercent) / 100.0).roundToInt().toDouble()
    }

    fun calculateExpectedInterestForMonth(
        remainingPrincipal: Double,
        interestRatePercent: Double,
        disbursedAtMillis: Long,
        targetYearMonthKey: String
    ): Double {
        if (remainingPrincipal <= 0.0 || interestRatePercent <= 0.0) return 0.0
        val fullMonthlyInterest = (remainingPrincipal * interestRatePercent) / 100.0
        val raw = if (isHalfMonthDisbursement(disbursedAtMillis, targetYearMonthKey)) {
            fullMonthlyInterest / 2.0
        } else {
            fullMonthlyInterest
        }
        return raw.roundToInt().toDouble()
    }
}

object ExternalInterestCalculator {
    const val BASIS_MONTHLY = "MONTHLY"
    const val BASIS_ANNUAL = "ANNUAL"

    const val INTERVAL_MONTHLY = "MONTHLY"
    const val INTERVAL_QUARTERLY = "QUARTERLY"
    const val INTERVAL_CUSTOM_DAYS = "CUSTOM_DAYS"

    fun calculateSuggestedInterest(
        remainingPrincipal: Double,
        interestRatePercent: Double,
        rateBasis: String = BASIS_MONTHLY,
        intervalType: String = INTERVAL_MONTHLY,
        customDays: Int = 30
    ): Double {
        if (remainingPrincipal <= 0.0 || interestRatePercent <= 0.0) return 0.0
        val monthlyRate = if (rateBasis.equals(BASIS_ANNUAL, ignoreCase = true)) {
            interestRatePercent / 12.0
        } else {
            interestRatePercent
        }
        val monthsFactor = when (intervalType.uppercase(Locale.US)) {
            INTERVAL_QUARTERLY -> 3.0
            INTERVAL_CUSTOM_DAYS -> (customDays.coerceAtLeast(1) / 30.0)
            else -> 1.0
        }
        return ((remainingPrincipal * monthlyRate * monthsFactor) / 100.0).roundToInt().toDouble()
    }
}
