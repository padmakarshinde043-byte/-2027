package com.bachatgat.app.data.model

import com.bachatgat.app.data.local.LoanAccountEntity
import com.bachatgat.app.data.local.MemberEntity
import com.bachatgat.app.data.local.SavingGroupEntity
import com.bachatgat.app.data.local.TransactionEntity
import java.util.Calendar
import java.util.Locale
import kotlin.math.roundToLong

data class MasterRegisterMemberRow(
    val srNo: Int,
    val memberId: String,
    val memberName: String,
    // जमा (Cols 3..9) — Selected month up to as-of date
    val monthSaving: Double,
    val monthExtraSaving: Double,
    val monthLoanRepaid: Double,
    val monthInterest: Double,
    val monthFine: Double,
    val monthOtherInflow: Double,
    // नावे (Cols 10..12) — Selected month up to as-of date
    val monthLoanDisbursed: Double,
    val monthSavingRefund: Double,
    // शेरा (Col 13)
    val remarks: String,
    // आज अखेर बचत (Cols 14..16) — Cumulative up to as-of date
    val cumTotalSaving: Double,
    val cumExtraSaving: Double,
    val cumSavingRefund: Double,
    // आज अखेर अर्थ सहाय्य (Cols 17..22) — Cumulative up to as-of date
    val cumLoanTaken: Double,
    val cumLoanRepaid: Double,
    val cumInterest: Double,
    val cumFine: Double,
    val cumOtherInflow: Double
) {
    val monthInflowTotal: Double
        get() = monthSaving + monthExtraSaving + monthLoanRepaid + monthInterest + monthFine + monthOtherInflow

    val monthOutflowTotal: Double
        get() = monthLoanDisbursed + monthSavingRefund

    /** Col 19: आज अखेर कर्ज बाकी (17 - 18) */
    val cumLoanBalance: Double
        get() = (cumLoanTaken - cumLoanRepaid).coerceAtLeast(0.0)
}

data class MasterRegisterTotals(
    val monthSaving: Double = 0.0,
    val monthExtraSaving: Double = 0.0,
    val monthLoanRepaid: Double = 0.0,
    val monthInterest: Double = 0.0,
    val monthFine: Double = 0.0,
    val monthOtherInflow: Double = 0.0,
    val monthInflowTotal: Double = 0.0,
    val monthLoanDisbursed: Double = 0.0,
    val monthSavingRefund: Double = 0.0,
    val monthOutflowTotal: Double = 0.0,
    val cumTotalSaving: Double = 0.0,
    val cumExtraSaving: Double = 0.0,
    val cumSavingRefund: Double = 0.0,
    val cumLoanTaken: Double = 0.0,
    val cumLoanRepaid: Double = 0.0,
    val cumLoanBalance: Double = 0.0,
    val cumInterest: Double = 0.0,
    val cumFine: Double = 0.0,
    val cumOtherInflow: Double = 0.0
)

data class MasterRegisterAttendanceArrears(
    val presentMembers: Int = 0,
    val absentMembers: Int = 0,
    val groupAvailableBalance: Double = 0.0,
    val arrearsInterest: Double = 0.0,
    val arrearsSaving: Double = 0.0,
    val arrearsFine: Double = 0.0,
    val arrearsRepayment: Double = 0.0
) {
    val arrearsTotal: Double
        get() = arrearsInterest + arrearsSaving + arrearsFine
}

data class MasterRegisterMonthlyCashbook(
    val openingCashBalance: Double = 0.0,
    val openingBankBalance: Double = 0.0,
    val monthBankWithdrawal: Double = 0.0,
    val monthBankLoanReceived: Double = 0.0,
    val monthGroupOtherIncome: Double = 0.0,
    val monthBankInterestReceived: Double = 0.0,
    val monthExternalInvestmentReturned: Double = 0.0,
    val monthExternalInvestmentInterest: Double = 0.0,
    val monthMemberInflowCol9: Double = 0.0,
    val monthBankDeposit: Double = 0.0,
    val monthBankLoanRepaid: Double = 0.0,
    val monthBankInterestPaid: Double = 0.0,
    val monthExternalInvestmentDisbursed: Double = 0.0,
    val monthGroupExpense: Double = 0.0,
    val monthMemberOutflowCol12: Double = 0.0,
    val closingCashBalance: Double = 0.0,
    val closingBankBalance: Double = 0.0
) {
    val inflowGrandTotal: Double
        get() = openingCashBalance + monthBankWithdrawal + monthBankLoanReceived +
            monthGroupOtherIncome + monthBankInterestReceived +
            monthExternalInvestmentReturned + monthExternalInvestmentInterest +
            monthMemberInflowCol9

    val outflowGrandTotal: Double
        get() = monthBankDeposit + monthBankLoanRepaid + monthBankInterestPaid +
            monthExternalInvestmentDisbursed +
            monthGroupExpense + monthMemberOutflowCol12 + closingCashBalance
}

data class MasterRegisterBalanceSheet(
    val openingBalance: Double = 0.0,
    val cumMemberSaving14: Double = 0.0,
    val cumMemberExtraSaving15: Double = 0.0,
    val cumMemberLoanRepaid18: Double = 0.0,
    val cumMemberInterest20: Double = 0.0,
    val cumMemberFine21: Double = 0.0,
    val cumMemberOtherInflow22: Double = 0.0,
    val cumBankLoanTaken: Double = 0.0,
    val cumBankInterestReceived: Double = 0.0,
    val cumExternalInvestmentReturned: Double = 0.0,
    val cumExternalInvestmentInterest: Double = 0.0,
    val cumGroupOtherIncome: Double = 0.0,
    // Right side (खर्च तपशील व शिल्लक)
    val cumReceivableYene: Double = 0.0,
    val cumMemberSavingRefund16: Double = 0.0,
    val cumGroupExpense: Double = 0.0,
    val cumMemberLoanDisbursed17: Double = 0.0,
    val cumBankAccountBalance: Double = 0.0,
    val cumBankInterestPaid: Double = 0.0,
    val cumBankLoanRepaid: Double = 0.0,
    val cumExternalInvestmentDisbursed: Double = 0.0,
    val cumCashInHand: Double = 0.0
) {
    val inflowGrandTotal: Double
        get() = openingBalance + cumMemberSaving14 + cumMemberExtraSaving15 +
            cumMemberLoanRepaid18 + cumMemberInterest20 + cumMemberFine21 +
            cumMemberOtherInflow22 + cumBankLoanTaken + cumBankInterestReceived +
            cumExternalInvestmentReturned + cumExternalInvestmentInterest +
            cumGroupOtherIncome

    val outflowGrandTotal: Double
        get() = cumMemberSavingRefund16 + cumGroupExpense + cumMemberLoanDisbursed17 +
            cumBankAccountBalance + cumBankInterestPaid + cumBankLoanRepaid +
            cumExternalInvestmentDisbursed + cumCashInHand
}

data class MasterRegisterSnapshot(
    val groupName: String,
    val bankName: String,
    val year: Int,
    val monthIndex: Int,
    val yearMonthKey: String,
    val marathiMonthLabel: String,
    val asOfDateMillis: Long,
    val meetingDateMillis: Long,
    val establishmentDateMillis: Long,
    val rows: List<MasterRegisterMemberRow>,
    val totals: MasterRegisterTotals,
    val attendanceArrears: MasterRegisterAttendanceArrears,
    val monthlyCashbook: MasterRegisterMonthlyCashbook,
    val balanceSheet: MasterRegisterBalanceSheet
)

object MasterRegisterCalculator {

    private val MARATHI_MONTHS = listOf(
        "जानेवारी", "फेब्रुवारी", "मार्च", "एप्रिल", "मे", "जून",
        "जुलै", "ऑगस्ट", "सप्टेंबर", "ऑक्टोबर", "नोव्हेंबर", "डिसेंबर"
    )

    fun splitRupeesAndPaise(amount: Double): Pair<String, String> {
        val totalPaise = (amount * 100.0).roundToLong()
        val isNegative = totalPaise < 0
        val absPaise = kotlin.math.abs(totalPaise)
        val rupees = absPaise / 100L
        val paise = absPaise % 100L
        val formattedRupees = formatIndianInteger(rupees)
        val prefix = if (isNegative) "-" else ""
        val paiseStr = String.format(Locale.US, "%02d", paise)
        return "$prefix$formattedRupees" to paiseStr
    }

    fun formatCompactAmount(amount: Double): String {
        if (kotlin.math.abs(amount) < 0.005) return "0"
        return if (amount % 1.0 == 0.0) {
            formatIndianInteger(amount.roundToLong())
        } else {
            String.format(Locale.US, "%.2f", amount)
        }
    }

    fun formatIndianInteger(value: Long): String {
        val negative = value < 0
        val digits = kotlin.math.abs(value).toString()
        val formatted = if (digits.length <= 3) {
            digits
        } else {
            val lastThree = digits.takeLast(3)
            val rest = digits.dropLast(3)
            val grouped = rest.reversed().chunked(2).joinToString(",").reversed()
            "$grouped,$lastThree"
        }
        return if (negative) "-$formatted" else formatted
    }

    fun endOfDayMillis(dateMillis: Long): Long {
        val cal = Calendar.getInstance().apply {
            timeInMillis = dateMillis
            set(Calendar.HOUR_OF_DAY, 23)
            set(Calendar.MINUTE, 59)
            set(Calendar.SECOND, 59)
            set(Calendar.MILLISECOND, 999)
        }
        return cal.timeInMillis
    }

    fun defaultAsOfDateForMonth(year: Int, monthIndex: Int): Long {
        val now = Calendar.getInstance()
        val nowYear = now.get(Calendar.YEAR)
        val nowMonth = now.get(Calendar.MONTH)
        val cal = Calendar.getInstance().apply {
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, monthIndex.coerceIn(0, 11))
            if (year == nowYear && monthIndex == nowMonth) {
                set(Calendar.DAY_OF_MONTH, now.get(Calendar.DAY_OF_MONTH))
            } else {
                set(Calendar.DAY_OF_MONTH, 1)
                set(Calendar.DAY_OF_MONTH, getActualMaximum(Calendar.DAY_OF_MONTH))
            }
            set(Calendar.HOUR_OF_DAY, 12)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        return cal.timeInMillis
    }

    fun compute(
        group: SavingGroupEntity,
        members: List<MemberEntity>,
        allTransactions: List<TransactionEntity>,
        loanAccounts: List<LoanAccountEntity>,
        year: Int,
        monthIndex: Int,
        asOfDateMillis: Long,
        meetingDateMillis: Long = asOfDateMillis,
        establishmentDateMillis: Long = group.createdAt
    ): MasterRegisterSnapshot {
        val safeMonth = monthIndex.coerceIn(0, 11)
        val yearMonthKey = String.format(Locale.US, "%04d-%02d", year, safeMonth + 1)
        val monthLabel = "${MARATHI_MONTHS[safeMonth]} $year"
        val asOfEnd = endOfDayMillis(asOfDateMillis)

        val monthStartMillis = Calendar.getInstance().apply {
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, safeMonth)
            set(Calendar.DAY_OF_MONTH, 1)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis

        fun txYearMonth(tx: TransactionEntity): String {
            val existing = tx.billingYearMonth
            if (!existing.isNullOrBlank()) return existing
            val c = Calendar.getInstance().apply { timeInMillis = tx.dateMillis }
            return String.format(Locale.US, "%04d-%02d", c.get(Calendar.YEAR), c.get(Calendar.MONTH) + 1)
        }

        fun parseType(raw: String): TransactionType =
            runCatching { TransactionType.valueOf(raw) }.getOrDefault(TransactionType.MONTHLY_SAVING)

        // Filter all transactions up to selected as-of date (and not billed to a future month)
        val cumulativeTx = allTransactions.filter { tx ->
            val ym = txYearMonth(tx)
            tx.dateMillis <= asOfEnd && ym <= yearMonthKey
        }

        val currentMonthTx = cumulativeTx.filter { tx ->
            val ym = txYearMonth(tx)
            ym == yearMonthKey || (tx.billingYearMonth == null && tx.dateMillis >= monthStartMillis)
        }
        val currentMonthIds = currentMonthTx.mapTo(HashSet()) { it.id }
        val priorTx = cumulativeTx.filter { it.id !in currentMonthIds }

        val memberIdSet = members.mapTo(HashSet()) { it.id }
        val monthTxByMember = currentMonthTx.groupBy { it.memberId }
        val cumTxByMember = cumulativeTx.groupBy { it.memberId }

        // Build per-member rows (Cols 1..23)
        val rows = members.mapIndexed { index, member ->
            val mMonthTx = monthTxByMember[member.id].orEmpty()
            val mCumTx = cumTxByMember[member.id].orEmpty()

            var mSaving = 0.0
            var mExtraSaving = 0.0
            var mLoanRepaid = 0.0
            var mInterest = 0.0
            var mFine = 0.0
            var mOtherInflow = 0.0
            var mLoanDisbursed = 0.0
            var mSavingRefund = 0.0
            val notes = LinkedHashSet<String>()

            mMonthTx.forEach { tx ->
                when (parseType(tx.type)) {
                    TransactionType.MONTHLY_SAVING -> mSaving += tx.amount
                    TransactionType.EXTRA_SAVING -> mExtraSaving += tx.amount
                    TransactionType.LOAN_REPAYMENT -> mLoanRepaid += tx.amount
                    TransactionType.LOAN_INTEREST -> mInterest += tx.amount
                    TransactionType.LATE_FEE -> mFine += tx.amount
                    TransactionType.OTHER_INCOME -> mOtherInflow += tx.amount
                    TransactionType.LOAN_DISBURSED -> mLoanDisbursed += tx.amount
                    TransactionType.SAVING_REFUND -> mSavingRefund += tx.amount
                    else -> Unit
                }
                if (tx.note.isNotBlank() && notes.size < 2) {
                    notes.add(tx.note.trim())
                }
            }

            var cSaving = 0.0
            var cExtraSaving = 0.0
            var cSavingRefund = 0.0
            var cLoanTaken = 0.0
            var cLoanRepaid = 0.0
            var cInterest = 0.0
            var cFine = 0.0
            var cOtherInflow = 0.0

            mCumTx.forEach { tx ->
                when (parseType(tx.type)) {
                    TransactionType.MONTHLY_SAVING -> cSaving += tx.amount
                    TransactionType.EXTRA_SAVING -> cExtraSaving += tx.amount
                    TransactionType.SAVING_REFUND -> cSavingRefund += tx.amount
                    TransactionType.LOAN_DISBURSED -> cLoanTaken += tx.amount
                    TransactionType.LOAN_REPAYMENT -> cLoanRepaid += tx.amount
                    TransactionType.LOAN_INTEREST -> cInterest += tx.amount
                    TransactionType.LATE_FEE -> cFine += tx.amount
                    TransactionType.OTHER_INCOME -> cOtherInflow += tx.amount
                    else -> Unit
                }
            }

            MasterRegisterMemberRow(
                srNo = index + 1,
                memberId = member.id,
                memberName = member.name,
                monthSaving = mSaving,
                monthExtraSaving = mExtraSaving,
                monthLoanRepaid = mLoanRepaid,
                monthInterest = mInterest,
                monthFine = mFine,
                monthOtherInflow = mOtherInflow,
                monthLoanDisbursed = mLoanDisbursed,
                monthSavingRefund = mSavingRefund,
                remarks = notes.joinToString(", ").take(36),
                cumTotalSaving = cSaving,
                cumExtraSaving = cExtraSaving,
                cumSavingRefund = cSavingRefund,
                cumLoanTaken = cLoanTaken,
                cumLoanRepaid = cLoanRepaid,
                cumInterest = cInterest,
                cumFine = cFine,
                cumOtherInflow = cOtherInflow
            )
        }

        val totals = MasterRegisterTotals(
            monthSaving = rows.sumOf { it.monthSaving },
            monthExtraSaving = rows.sumOf { it.monthExtraSaving },
            monthLoanRepaid = rows.sumOf { it.monthLoanRepaid },
            monthInterest = rows.sumOf { it.monthInterest },
            monthFine = rows.sumOf { it.monthFine },
            monthOtherInflow = rows.sumOf { it.monthOtherInflow },
            monthInflowTotal = rows.sumOf { it.monthInflowTotal },
            monthLoanDisbursed = rows.sumOf { it.monthLoanDisbursed },
            monthSavingRefund = rows.sumOf { it.monthSavingRefund },
            monthOutflowTotal = rows.sumOf { it.monthOutflowTotal },
            cumTotalSaving = rows.sumOf { it.cumTotalSaving },
            cumExtraSaving = rows.sumOf { it.cumExtraSaving },
            cumSavingRefund = rows.sumOf { it.cumSavingRefund },
            cumLoanTaken = rows.sumOf { it.cumLoanTaken },
            cumLoanRepaid = rows.sumOf { it.cumLoanRepaid },
            cumLoanBalance = rows.sumOf { it.cumLoanBalance },
            cumInterest = rows.sumOf { it.cumInterest },
            cumFine = rows.sumOf { it.cumFine },
            cumOtherInflow = rows.sumOf { it.cumOtherInflow }
        )

        // Helper to compute exact cash & bank balances for any slice of transactions
        fun cashAndBank(txList: List<TransactionEntity>): Pair<Double, Double> {
            var inflow = 0.0
            var outflow = 0.0
            var bankDep = 0.0
            var bankWith = 0.0
            txList.forEach { tx ->
                when (parseType(tx.type)) {
                    TransactionType.MONTHLY_SAVING,
                    TransactionType.EXTRA_SAVING,
                    TransactionType.LOAN_REPAYMENT,
                    TransactionType.LOAN_INTEREST,
                    TransactionType.LATE_FEE,
                    TransactionType.OTHER_INCOME,
                    TransactionType.EXTERNAL_BORROWING,
                    TransactionType.BANK_INTEREST_RECEIVED,
                    TransactionType.EXTERNAL_INVESTMENT_PRINCIPAL_RETURN,
                    TransactionType.EXTERNAL_INVESTMENT_INTEREST -> inflow += tx.amount

                    TransactionType.BANK_WITHDRAWAL -> {
                        inflow += tx.amount
                        bankWith += tx.amount
                    }
                    TransactionType.BANK_DEPOSIT -> {
                        outflow += tx.amount
                        bankDep += tx.amount
                    }
                    TransactionType.LOAN_DISBURSED,
                    TransactionType.SAVING_REFUND,
                    TransactionType.OTHER_EXPENSE,
                    TransactionType.BANK_LOAN_REPAYMENT,
                    TransactionType.BANK_INTEREST_PAID,
                    TransactionType.EXTERNAL_INVESTMENT_DISBURSED -> outflow += tx.amount
                }
            }
            return (inflow - outflow) to (bankDep - bankWith)
        }

        val (openingCash, openingBank) = cashAndBank(priorTx)
        val (closingCash, closingBank) = cashAndBank(cumulativeTx)

        // Monthly cashbook components (ensure non-member or orphaned-member tx are also accounted so totals balance 100%)
        var mBankWithdrawal = 0.0
        var mBankDeposit = 0.0
        var mBankLoanReceived = 0.0
        var mBankLoanRepaid = 0.0
        var mBankIntReceived = 0.0
        var mBankIntPaid = 0.0
        var mExtInvDisbursed = 0.0
        var mExtInvReturned = 0.0
        var mExtInvInterest = 0.0
        var mGroupExpense = 0.0
        var mGroupOtherIncome = 0.0
        var mExtraUnassignedInflow = 0.0
        var mExtraUnassignedOutflow = 0.0

        currentMonthTx.forEach { tx ->
            val type = parseType(tx.type)
            val belongsToListedMember = tx.memberId != null && tx.memberId in memberIdSet
            when (type) {
                TransactionType.BANK_WITHDRAWAL -> mBankWithdrawal += tx.amount
                TransactionType.BANK_DEPOSIT -> mBankDeposit += tx.amount
                TransactionType.EXTERNAL_BORROWING -> mBankLoanReceived += tx.amount
                TransactionType.BANK_LOAN_REPAYMENT -> mBankLoanRepaid += tx.amount
                TransactionType.BANK_INTEREST_RECEIVED -> mBankIntReceived += tx.amount
                TransactionType.BANK_INTEREST_PAID -> mBankIntPaid += tx.amount
                TransactionType.EXTERNAL_INVESTMENT_DISBURSED -> mExtInvDisbursed += tx.amount
                TransactionType.EXTERNAL_INVESTMENT_PRINCIPAL_RETURN -> mExtInvReturned += tx.amount
                TransactionType.EXTERNAL_INVESTMENT_INTEREST -> mExtInvInterest += tx.amount
                TransactionType.OTHER_EXPENSE -> mGroupExpense += tx.amount
                TransactionType.OTHER_INCOME -> if (!belongsToListedMember) mGroupOtherIncome += tx.amount
                TransactionType.MONTHLY_SAVING,
                TransactionType.EXTRA_SAVING,
                TransactionType.LOAN_REPAYMENT,
                TransactionType.LOAN_INTEREST,
                TransactionType.LATE_FEE -> if (!belongsToListedMember) mExtraUnassignedInflow += tx.amount
                TransactionType.LOAN_DISBURSED,
                TransactionType.SAVING_REFUND -> if (!belongsToListedMember) mExtraUnassignedOutflow += tx.amount
            }
        }

        val monthlyCashbook = MasterRegisterMonthlyCashbook(
            openingCashBalance = openingCash,
            openingBankBalance = openingBank,
            monthBankWithdrawal = mBankWithdrawal,
            monthBankLoanReceived = mBankLoanReceived,
            monthGroupOtherIncome = mGroupOtherIncome + mExtraUnassignedInflow,
            monthBankInterestReceived = mBankIntReceived,
            monthExternalInvestmentReturned = mExtInvReturned,
            monthExternalInvestmentInterest = mExtInvInterest,
            monthMemberInflowCol9 = totals.monthInflowTotal,
            monthBankDeposit = mBankDeposit,
            monthBankLoanRepaid = mBankLoanRepaid,
            monthBankInterestPaid = mBankIntPaid,
            monthExternalInvestmentDisbursed = mExtInvDisbursed,
            monthGroupExpense = mGroupExpense + mExtraUnassignedOutflow,
            monthMemberOutflowCol12 = totals.monthOutflowTotal,
            closingCashBalance = closingCash,
            closingBankBalance = closingBank
        )

        // Cumulative balance sheet components (exact double-entry match)
        var cBankLoanTaken = 0.0
        var cBankLoanRepaid = 0.0
        var cBankIntReceived = 0.0
        var cBankIntPaid = 0.0
        var cExtInvDisbursed = 0.0
        var cExtInvReturned = 0.0
        var cExtInvInterest = 0.0
        var cGroupExpense = 0.0
        var cGroupOtherIncome = 0.0
        var cUnassignedInflow = 0.0
        var cUnassignedOutflow = 0.0

        cumulativeTx.forEach { tx ->
            val type = parseType(tx.type)
            val belongsToListedMember = tx.memberId != null && tx.memberId in memberIdSet
            when (type) {
                TransactionType.EXTERNAL_BORROWING -> cBankLoanTaken += tx.amount
                TransactionType.BANK_LOAN_REPAYMENT -> cBankLoanRepaid += tx.amount
                TransactionType.BANK_INTEREST_RECEIVED -> cBankIntReceived += tx.amount
                TransactionType.BANK_INTEREST_PAID -> cBankIntPaid += tx.amount
                TransactionType.EXTERNAL_INVESTMENT_DISBURSED -> cExtInvDisbursed += tx.amount
                TransactionType.EXTERNAL_INVESTMENT_PRINCIPAL_RETURN -> cExtInvReturned += tx.amount
                TransactionType.EXTERNAL_INVESTMENT_INTEREST -> cExtInvInterest += tx.amount
                TransactionType.OTHER_EXPENSE -> cGroupExpense += tx.amount
                TransactionType.OTHER_INCOME -> if (!belongsToListedMember) cGroupOtherIncome += tx.amount
                TransactionType.MONTHLY_SAVING,
                TransactionType.EXTRA_SAVING,
                TransactionType.LOAN_REPAYMENT,
                TransactionType.LOAN_INTEREST,
                TransactionType.LATE_FEE -> if (!belongsToListedMember) cUnassignedInflow += tx.amount
                TransactionType.LOAN_DISBURSED,
                TransactionType.SAVING_REFUND -> if (!belongsToListedMember) cUnassignedOutflow += tx.amount
                else -> Unit
            }
        }

        val balanceSheet = MasterRegisterBalanceSheet(
            openingBalance = 0.0,
            cumMemberSaving14 = totals.cumTotalSaving,
            cumMemberExtraSaving15 = totals.cumExtraSaving,
            cumMemberLoanRepaid18 = totals.cumLoanRepaid,
            cumMemberInterest20 = totals.cumInterest,
            cumMemberFine21 = totals.cumFine,
            cumMemberOtherInflow22 = totals.cumOtherInflow,
            cumBankLoanTaken = cBankLoanTaken,
            cumBankInterestReceived = cBankIntReceived,
            cumExternalInvestmentReturned = cExtInvReturned,
            cumExternalInvestmentInterest = cExtInvInterest,
            cumGroupOtherIncome = cGroupOtherIncome + cUnassignedInflow,
            cumReceivableYene = totals.cumLoanBalance,
            cumMemberSavingRefund16 = totals.cumSavingRefund,
            cumGroupExpense = cGroupExpense + cUnassignedOutflow,
            cumMemberLoanDisbursed17 = totals.cumLoanTaken,
            cumBankAccountBalance = closingBank,
            cumBankInterestPaid = cBankIntPaid,
            cumBankLoanRepaid = cBankLoanRepaid,
            cumExternalInvestmentDisbursed = cExtInvDisbursed,
            cumCashInHand = closingCash
        )

        // Attendance & Arrears as of selected date
        val presentCount = rows.count { it.monthInflowTotal > 0.0 || it.monthOutflowTotal > 0.0 }
        val absentCount = (rows.size - presentCount).coerceAtLeast(0)

        val dueDateMillis = Calendar.getInstance().apply {
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, safeMonth)
            val maxDay = getActualMaximum(Calendar.DAY_OF_MONTH)
            set(Calendar.DAY_OF_MONTH, group.dueDayOfMonth.coerceIn(1, maxDay))
            set(Calendar.HOUR_OF_DAY, 23)
            set(Calendar.MINUTE, 59)
            set(Calendar.SECOND, 59)
            set(Calendar.MILLISECOND, 999)
        }.timeInMillis

        val daysLate = if (asOfEnd > dueDateMillis) {
            ((asOfEnd - dueDateMillis) / 86_400_000L).toInt().coerceAtLeast(0)
        } else {
            0
        }

        var arrearsSaving = 0.0
        var arrearsFine = 0.0
        rows.forEach { row ->
            if (row.monthSaving <= 0.0 && group.monthlySavingAmount > 0.0) {
                arrearsSaving += group.monthlySavingAmount
                if (daysLate > 0 && group.dailyFineAmount > 0.0) {
                    arrearsFine += daysLate * group.dailyFineAmount
                }
            }
        }

        // Historical active loans as of asOfEnd for interest arrears
        var arrearsInterest = 0.0
        val repaidByLoanAsOf = cumulativeTx
            .filter { parseType(it.type) == TransactionType.LOAN_REPAYMENT && !it.loanId.isNullOrBlank() }
            .groupBy { it.loanId!! }
            .mapValues { (_, txs) -> txs.sumOf { it.amount } }
        val paidLoanInterestMembersThisMonth = currentMonthTx
            .filter { parseType(it.type) == TransactionType.LOAN_INTEREST }
            .mapNotNull { it.memberId }
            .toHashSet()

        loanAccounts.filter { it.disbursedAtMillis <= asOfEnd }.forEach { loan ->
            val repaidAsOf = repaidByLoanAsOf[loan.id] ?: 0.0
            val remAsOf = (loan.principalAmount - repaidAsOf).coerceAtLeast(0.0)
            if (remAsOf > 0.01 && loan.memberId !in paidLoanInterestMembersThisMonth) {
                arrearsInterest += LoanInterestCalculator.calculateExpectedInterestForMonth(
                    remainingPrincipal = remAsOf,
                    interestRatePercent = loan.interestRatePercent,
                    disbursedAtMillis = loan.disbursedAtMillis,
                    targetYearMonthKey = yearMonthKey
                )
            }
        }

        val attendanceArrears = MasterRegisterAttendanceArrears(
            presentMembers = presentCount,
            absentMembers = absentCount,
            groupAvailableBalance = closingCash + closingBank,
            arrearsInterest = arrearsInterest,
            arrearsSaving = arrearsSaving,
            arrearsFine = arrearsFine,
            arrearsRepayment = totals.monthLoanRepaid
        )

        return MasterRegisterSnapshot(
            groupName = group.name,
            bankName = group.bankName,
            year = year,
            monthIndex = safeMonth,
            yearMonthKey = yearMonthKey,
            marathiMonthLabel = monthLabel,
            asOfDateMillis = asOfDateMillis,
            meetingDateMillis = meetingDateMillis,
            establishmentDateMillis = establishmentDateMillis,
            rows = rows,
            totals = totals,
            attendanceArrears = attendanceArrears,
            monthlyCashbook = monthlyCashbook,
            balanceSheet = balanceSheet
        )
    }
}
