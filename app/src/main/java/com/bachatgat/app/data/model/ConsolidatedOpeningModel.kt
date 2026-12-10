package com.bachatgat.app.data.model

import com.bachatgat.app.data.local.LoanAccountEntity
import com.bachatgat.app.data.local.MemberEntity
import com.bachatgat.app.data.local.SavingGroupEntity
import com.bachatgat.app.data.local.TransactionEntity
import java.util.Calendar
import java.util.Locale

/**
 * Deterministic ID prefix and note tag used for consolidated opening / migration entries
 * of an already-running Bachat Gat. Guarantees idempotent re-editing without duplicating
 * records or disturbing regular monthly transactions.
 */
object ConsolidatedOpeningIds {
    const val ID_PREFIX = "opening_"
    const val NOTE_PREFIX = "[संकलित आरंभी]"

    fun isOpeningId(id: String?): Boolean = id?.startsWith(ID_PREFIX) == true

    fun memberSaving(memberId: String) = "${ID_PREFIX}sav_$memberId"
    fun memberExtraSaving(memberId: String) = "${ID_PREFIX}xsav_$memberId"
    fun memberSavingRefund(memberId: String) = "${ID_PREFIX}sref_$memberId"
    fun memberLoanDisbursed(memberId: String) = "${ID_PREFIX}ldis_$memberId"
    fun memberLoanRepaid(memberId: String) = "${ID_PREFIX}lrep_$memberId"
    fun memberLoanInterest(memberId: String) = "${ID_PREFIX}lint_$memberId"
    fun memberFine(memberId: String) = "${ID_PREFIX}fine_$memberId"
    fun memberOtherInflow(memberId: String) = "${ID_PREFIX}oth_$memberId"
    fun memberLoanAccount(memberId: String) = "${ID_PREFIX}loan_$memberId"

    const val GROUP_BANK_DEPOSIT = "${ID_PREFIX}grp_bank_dep"
    const val GROUP_BANK_LOAN_TAKEN = "${ID_PREFIX}grp_bank_loan"
    const val GROUP_BANK_LOAN_REPAID = "${ID_PREFIX}grp_bank_lrep"
    const val GROUP_BANK_INT_RECEIVED = "${ID_PREFIX}grp_bank_irec"
    const val GROUP_BANK_INT_PAID = "${ID_PREFIX}grp_bank_ipaid"
    const val GROUP_EXPENSE = "${ID_PREFIX}grp_expense"
    const val GROUP_OTHER_INCOME = "${ID_PREFIX}grp_income"

    /** Default cut-off date: last day of the previous calendar month (noon local time). */
    fun defaultCutoffDateMillis(): Long {
        val cal = Calendar.getInstance().apply {
            set(Calendar.DAY_OF_MONTH, 1)
            add(Calendar.DAY_OF_MONTH, -1)
            set(Calendar.HOUR_OF_DAY, 12)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        return cal.timeInMillis
    }

    fun yearMonthFromMillis(millis: Long): String {
        val cal = Calendar.getInstance().apply { timeInMillis = millis }
        return String.format(Locale.US, "%04d-%02d", cal.get(Calendar.YEAR), cal.get(Calendar.MONTH) + 1)
    }
}

data class ConsolidatedMemberOpeningRow(
    val memberId: String,
    val memberName: String,
    val totalSaving: Double = 0.0,       // Col 14
    val extraSaving: Double = 0.0,       // Col 15
    val savingRefund: Double = 0.0,      // Col 16
    val totalLoanTaken: Double = 0.0,    // Col 17
    val totalLoanRepaid: Double = 0.0,   // Col 18
    val loanInterestRate: Double = 1.0,  // Active loan rate (1% / 2%)
    val totalInterestPaid: Double = 0.0, // Col 20
    val totalFinePaid: Double = 0.0,     // Col 21
    val totalOtherInflow: Double = 0.0   // Col 22
) {
    val remainingLoanBalance: Double
        get() = (totalLoanTaken - totalLoanRepaid).coerceAtLeast(0.0)
}

data class ConsolidatedGroupOpeningInput(
    val establishmentDateMillis: Long,
    val cutoffDateMillis: Long,
    val bankBalance: Double = 0.0,
    val bankLoanTaken: Double = 0.0,
    val bankLoanRepaid: Double = 0.0,
    val bankInterestReceived: Double = 0.0,
    val bankInterestPaid: Double = 0.0,
    val totalGroupExpense: Double = 0.0,
    val totalGroupOtherIncome: Double = 0.0,
    val memberRows: List<ConsolidatedMemberOpeningRow> = emptyList(),
    val hasExistingOpeningData: Boolean = false
)

data class ConsolidatedReconciliationSummary(
    val netSavings: Double,
    val totalMemberInflows: Double,
    val totalGroupInflows: Double,
    val totalInflows: Double,
    val totalMemberOutflows: Double,
    val totalGroupOutflows: Double,
    val totalOutflows: Double,
    val totalOutstandingLoans: Double,
    val bankBalance: Double,
    val calculatedCashInHand: Double,
    val totalCorpus: Double,
    val perMemberShare: Double
) {
    val isBalanced: Boolean
        get() = calculatedCashInHand >= -0.01
}

object ConsolidatedOpeningMapper {

    fun loadExisting(
        group: SavingGroupEntity,
        members: List<MemberEntity>,
        allTransactions: List<TransactionEntity>,
        loanAccounts: List<LoanAccountEntity>,
        establishmentDateMillis: Long?
    ): ConsolidatedGroupOpeningInput {
        val openingTxById = allTransactions
            .filter { ConsolidatedOpeningIds.isOpeningId(it.id) }
            .associateBy { it.id }
        val openingLoansById = loanAccounts
            .filter { ConsolidatedOpeningIds.isOpeningId(it.id) }
            .associateBy { it.id }

        val hasExisting = openingTxById.isNotEmpty() || openingLoansById.isNotEmpty()
        val cutoffMillis = openingTxById.values.firstOrNull()?.dateMillis
            ?: openingLoansById.values.firstOrNull()?.disbursedAtMillis
            ?: ConsolidatedOpeningIds.defaultCutoffDateMillis()

        val rows = members.map { m ->
            val loan = openingLoansById[ConsolidatedOpeningIds.memberLoanAccount(m.id)]
            ConsolidatedMemberOpeningRow(
                memberId = m.id,
                memberName = m.name,
                totalSaving = openingTxById[ConsolidatedOpeningIds.memberSaving(m.id)]?.amount ?: 0.0,
                extraSaving = openingTxById[ConsolidatedOpeningIds.memberExtraSaving(m.id)]?.amount ?: 0.0,
                savingRefund = openingTxById[ConsolidatedOpeningIds.memberSavingRefund(m.id)]?.amount ?: 0.0,
                totalLoanTaken = openingTxById[ConsolidatedOpeningIds.memberLoanDisbursed(m.id)]?.amount ?: 0.0,
                totalLoanRepaid = openingTxById[ConsolidatedOpeningIds.memberLoanRepaid(m.id)]?.amount ?: 0.0,
                loanInterestRate = loan?.interestRatePercent ?: group.interestRatePercent,
                totalInterestPaid = openingTxById[ConsolidatedOpeningIds.memberLoanInterest(m.id)]?.amount ?: 0.0,
                totalFinePaid = openingTxById[ConsolidatedOpeningIds.memberFine(m.id)]?.amount ?: 0.0,
                totalOtherInflow = openingTxById[ConsolidatedOpeningIds.memberOtherInflow(m.id)]?.amount ?: 0.0
            )
        }

        return ConsolidatedGroupOpeningInput(
            establishmentDateMillis = establishmentDateMillis ?: group.createdAt,
            cutoffDateMillis = cutoffMillis,
            bankBalance = openingTxById[ConsolidatedOpeningIds.GROUP_BANK_DEPOSIT]?.amount ?: 0.0,
            bankLoanTaken = openingTxById[ConsolidatedOpeningIds.GROUP_BANK_LOAN_TAKEN]?.amount ?: 0.0,
            bankLoanRepaid = openingTxById[ConsolidatedOpeningIds.GROUP_BANK_LOAN_REPAID]?.amount ?: 0.0,
            bankInterestReceived = openingTxById[ConsolidatedOpeningIds.GROUP_BANK_INT_RECEIVED]?.amount ?: 0.0,
            bankInterestPaid = openingTxById[ConsolidatedOpeningIds.GROUP_BANK_INT_PAID]?.amount ?: 0.0,
            totalGroupExpense = openingTxById[ConsolidatedOpeningIds.GROUP_EXPENSE]?.amount ?: 0.0,
            totalGroupOtherIncome = openingTxById[ConsolidatedOpeningIds.GROUP_OTHER_INCOME]?.amount ?: 0.0,
            memberRows = rows,
            hasExistingOpeningData = hasExisting
        )
    }

    fun computeReconciliation(input: ConsolidatedGroupOpeningInput): ConsolidatedReconciliationSummary {
        val mSaving = input.memberRows.sumOf { it.totalSaving.coerceAtLeast(0.0) }
        val mExtra = input.memberRows.sumOf { it.extraSaving.coerceAtLeast(0.0) }
        val mRefund = input.memberRows.sumOf { it.savingRefund.coerceAtLeast(0.0) }
        val mLoanTaken = input.memberRows.sumOf { it.totalLoanTaken.coerceAtLeast(0.0) }
        val mLoanRepaid = input.memberRows.sumOf { it.totalLoanRepaid.coerceAtLeast(0.0) }
        val mInterest = input.memberRows.sumOf { it.totalInterestPaid.coerceAtLeast(0.0) }
        val mFine = input.memberRows.sumOf { it.totalFinePaid.coerceAtLeast(0.0) }
        val mOther = input.memberRows.sumOf { it.totalOtherInflow.coerceAtLeast(0.0) }
        val outstandingLoans = input.memberRows.sumOf { it.remainingLoanBalance }

        val memberInflows = mSaving + mExtra + mLoanRepaid + mInterest + mFine + mOther
        val groupInflows = input.bankLoanTaken.coerceAtLeast(0.0) +
            input.bankInterestReceived.coerceAtLeast(0.0) +
            input.totalGroupOtherIncome.coerceAtLeast(0.0)
        val totalInflows = memberInflows + groupInflows

        val memberOutflows = mLoanTaken + mRefund
        val groupOutflows = input.bankLoanRepaid.coerceAtLeast(0.0) +
            input.bankInterestPaid.coerceAtLeast(0.0) +
            input.totalGroupExpense.coerceAtLeast(0.0)
        val totalOutflows = memberOutflows + groupOutflows

        val bankBal = input.bankBalance.coerceAtLeast(0.0)
        val cashInHand = totalInflows - totalOutflows - bankBal
        val totalCorpus = bankBal + cashInHand + outstandingLoans
        val perMember = if (input.memberRows.isNotEmpty()) totalCorpus / input.memberRows.size else 0.0

        return ConsolidatedReconciliationSummary(
            netSavings = (mSaving + mExtra - mRefund).coerceAtLeast(0.0),
            totalMemberInflows = memberInflows,
            totalGroupInflows = groupInflows,
            totalInflows = totalInflows,
            totalMemberOutflows = memberOutflows,
            totalGroupOutflows = groupOutflows,
            totalOutflows = totalOutflows,
            totalOutstandingLoans = outstandingLoans,
            bankBalance = bankBal,
            calculatedCashInHand = cashInHand,
            totalCorpus = totalCorpus,
            perMemberShare = perMember
        )
    }
}
