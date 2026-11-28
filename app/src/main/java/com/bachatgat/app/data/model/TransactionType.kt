package com.bachatgat.app.data.model

import kotlinx.serialization.Serializable

@Serializable
enum class TransactionType(
    val isCashInflow: Boolean,
    val requiresMember: Boolean
) {
    MONTHLY_SAVING(isCashInflow = true, requiresMember = true),
    LOAN_DISBURSED(isCashInflow = false, requiresMember = true),
    LOAN_REPAYMENT(isCashInflow = true, requiresMember = true),
    LOAN_INTEREST(isCashInflow = true, requiresMember = true),
    LATE_FEE(isCashInflow = true, requiresMember = true),
    BANK_DEPOSIT(isCashInflow = false, requiresMember = false),
    BANK_WITHDRAWAL(isCashInflow = true, requiresMember = false),
    OTHER_EXPENSE(isCashInflow = false, requiresMember = false),
    OTHER_INCOME(isCashInflow = true, requiresMember = false)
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

data class PeriodSummary(
    val totalSavings: Double = 0.0,
    val totalLoansDisbursed: Double = 0.0,
    val totalLoanRepayments: Double = 0.0,
    val totalInterestEarned: Double = 0.0,
    val totalLateFees: Double = 0.0,
    val totalBankDeposits: Double = 0.0,
    val totalBankWithdrawals: Double = 0.0,
    val totalOtherExpenses: Double = 0.0,
    val totalOtherIncome: Double = 0.0,
    val transactionCount: Int = 0
) {
    val cashInHand: Double
        get() = (totalSavings + totalLoanRepayments + totalInterestEarned + totalLateFees +
            totalBankWithdrawals + totalOtherIncome) -
            (totalLoansDisbursed + totalBankDeposits + totalOtherExpenses)

    val netBankBalance: Double
        get() = totalBankDeposits - totalBankWithdrawals

    val totalLiquidFunds: Double
        get() = cashInHand + netBankBalance

    val outstandingLoans: Double
        get() = (totalLoansDisbursed - totalLoanRepayments).coerceAtLeast(0.0)

    val totalGroupCorpus: Double
        get() = totalLiquidFunds + outstandingLoans

    val totalInflow: Double
        get() = totalSavings + totalLoanRepayments + totalInterestEarned + totalLateFees + totalOtherIncome

    val totalOutflow: Double
        get() = totalLoansDisbursed + totalOtherExpenses
}

data class MemberFinancials(
    val memberId: String,
    val name: String,
    val phone: String,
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
