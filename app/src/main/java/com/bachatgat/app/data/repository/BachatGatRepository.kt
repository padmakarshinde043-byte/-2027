package com.bachatgat.app.data.repository

import com.bachatgat.app.data.export.BackupPayload
import com.bachatgat.app.data.export.BackupSerializer
import com.bachatgat.app.data.local.BachatGatDao
import com.bachatgat.app.data.local.DeletedMemberLogEntity
import com.bachatgat.app.data.local.ExternalBorrowingEntity
import com.bachatgat.app.data.local.ExternalInvestmentEntity
import com.bachatgat.app.data.local.GroupNoticeEntity
import com.bachatgat.app.data.local.LoanAccountEntity
import com.bachatgat.app.data.local.LoanRequestEntity
import com.bachatgat.app.data.local.MemberEntity
import com.bachatgat.app.data.local.SavingGroupEntity
import com.bachatgat.app.data.local.TransactionEntity
import kotlinx.coroutines.flow.Flow

class BachatGatRepository(private val dao: BachatGatDao) {

    val allGroups: Flow<List<SavingGroupEntity>> = dao.observeAllGroups()

    fun observeMembers(groupId: String): Flow<List<MemberEntity>> =
        dao.observeMembersForGroup(groupId)

    fun observeTransactions(groupId: String): Flow<List<TransactionEntity>> =
        dao.observeTransactionsForGroup(groupId)

    fun observeLoanAccounts(groupId: String): Flow<List<LoanAccountEntity>> =
        dao.observeLoanAccountsForGroup(groupId)

    fun observeLoanRequests(groupId: String): Flow<List<LoanRequestEntity>> =
        dao.observeLoanRequestsForGroup(groupId)

    fun observeGroupNotices(groupId: String): Flow<List<GroupNoticeEntity>> =
        dao.observeGroupNotices(groupId)

    fun observeExternalBorrowings(groupId: String): Flow<List<ExternalBorrowingEntity>> =
        dao.observeExternalBorrowings(groupId)

    fun observeExternalInvestments(groupId: String): Flow<List<ExternalInvestmentEntity>> =
        dao.observeExternalInvestments(groupId)

    suspend fun saveGroup(group: SavingGroupEntity) {
        dao.upsertGroup(group)
    }

    suspend fun deleteGroup(groupId: String) {
        dao.deleteGroupById(groupId)
    }

    suspend fun saveMember(member: MemberEntity) {
        dao.upsertMember(member)
    }

    suspend fun deleteMember(memberId: String) {
        dao.deleteMemberById(memberId)
    }

    fun observeDeletedMemberLogs(groupId: String): Flow<List<DeletedMemberLogEntity>> =
        dao.observeDeletedMemberLogs(groupId)

    suspend fun saveDeletedMemberLog(log: DeletedMemberLogEntity) {
        dao.upsertDeletedMemberLog(log)
    }

    suspend fun saveTransaction(transaction: TransactionEntity) {
        dao.upsertTransaction(transaction)
    }

    suspend fun deleteTransaction(transactionId: String) {
        dao.deleteTransactionById(transactionId)
    }

    suspend fun getLoanAccountById(loanId: String): LoanAccountEntity? =
        dao.getLoanAccountById(loanId)

    suspend fun saveLoanAccount(loan: LoanAccountEntity) {
        dao.upsertLoanAccount(loan)
    }

    suspend fun deleteLoanAccount(loanId: String) {
        dao.deleteLoanAccountById(loanId)
    }

    suspend fun saveLoanRequest(request: LoanRequestEntity) {
        dao.upsertLoanRequest(request)
    }

    suspend fun deleteLoanRequest(requestId: String) {
        dao.deleteLoanRequestById(requestId)
    }

    suspend fun saveGroupNotice(notice: GroupNoticeEntity) {
        dao.upsertGroupNotice(notice)
    }

    suspend fun deleteGroupNotice(noticeId: String) {
        dao.deleteGroupNoticeById(noticeId)
    }

    suspend fun getExternalBorrowingById(id: String): ExternalBorrowingEntity? =
        dao.getExternalBorrowingById(id)

    suspend fun saveExternalBorrowing(borrowing: ExternalBorrowingEntity) {
        dao.upsertExternalBorrowing(borrowing)
    }

    suspend fun deleteExternalBorrowing(id: String) {
        dao.deleteExternalBorrowingById(id)
    }

    suspend fun getExternalInvestmentById(id: String): ExternalInvestmentEntity? =
        dao.getExternalInvestmentById(id)

    suspend fun saveExternalInvestment(investment: ExternalInvestmentEntity) {
        dao.upsertExternalInvestment(investment)
    }

    suspend fun deleteExternalInvestment(id: String) {
        dao.deleteExternalInvestmentById(id)
    }

    suspend fun exportBackupJson(): String {
        val payload = BackupPayload(
            schemaVersion = 3,
            exportedAtMillis = System.currentTimeMillis(),
            groups = dao.getAllGroupsSnapshot(),
            members = dao.getAllMembersSnapshot(),
            transactions = dao.getAllTransactionsSnapshot(),
            loanAccounts = dao.getAllLoanAccountsSnapshot(),
            loanRequests = dao.getAllLoanRequestsSnapshot(),
            groupNotices = dao.getAllGroupNoticesSnapshot(),
            externalBorrowings = dao.getAllExternalBorrowingsSnapshot(),
            externalInvestments = dao.getAllExternalInvestmentsSnapshot()
        )
        return BackupSerializer.encode(payload)
    }

    suspend fun restoreBackupJson(rawJson: String): Result<BackupPayload> {
        return runCatching {
            val payload = BackupSerializer.decode(rawJson)
            val validGroupIds = payload.groups.map { it.id }.toSet()
            val validMembers = payload.members.filter { it.groupId in validGroupIds }
            val validTransactions = payload.transactions.filter { it.groupId in validGroupIds }
            val validLoans = payload.loanAccounts.filter { it.groupId in validGroupIds }
            val validRequests = payload.loanRequests.filter { it.groupId in validGroupIds }
            val validNotices = payload.groupNotices.filter { it.groupId in validGroupIds }
            val validBorrowings = payload.externalBorrowings.filter { it.groupId in validGroupIds }
            val validInvestments = payload.externalInvestments.filter { it.groupId in validGroupIds }
            dao.restoreFullBackup(
                groups = payload.groups,
                members = validMembers,
                transactions = validTransactions,
                loanAccounts = validLoans,
                loanRequests = validRequests,
                groupNotices = validNotices,
                externalBorrowings = validBorrowings,
                externalInvestments = validInvestments
            )
            payload
        }
    }

    suspend fun getFullLocalSnapshot(): BackupPayload {
        return BackupPayload(
            schemaVersion = 3,
            exportedAtMillis = System.currentTimeMillis(),
            groups = dao.getAllGroupsSnapshot(),
            members = dao.getAllMembersSnapshot(),
            transactions = dao.getAllTransactionsSnapshot(),
            loanAccounts = dao.getAllLoanAccountsSnapshot(),
            loanRequests = dao.getAllLoanRequestsSnapshot(),
            groupNotices = dao.getAllGroupNoticesSnapshot(),
            externalBorrowings = dao.getAllExternalBorrowingsSnapshot(),
            externalInvestments = dao.getAllExternalInvestmentsSnapshot()
        )
    }

    suspend fun replaceAllFromCloud(
        group: SavingGroupEntity,
        members: List<MemberEntity>,
        transactions: List<TransactionEntity>,
        loanAccounts: List<LoanAccountEntity>,
        loanRequests: List<LoanRequestEntity>,
        notices: List<GroupNoticeEntity>,
        externalBorrowings: List<ExternalBorrowingEntity> = emptyList(),
        externalInvestments: List<ExternalInvestmentEntity> = emptyList()
    ) {
        val validMembers = members.filter { it.groupId == group.id }
        val validTx = transactions.filter { it.groupId == group.id }
        val validLoans = loanAccounts.filter { it.groupId == group.id }
        val validReqs = loanRequests.filter { it.groupId == group.id }
        val validNotices = notices.filter { it.groupId == group.id }
        val validBorrowings = externalBorrowings.filter { it.groupId == group.id }
        val validInvestments = externalInvestments.filter { it.groupId == group.id }
        dao.restoreFullBackup(
            groups = listOf(group),
            members = validMembers,
            transactions = validTx,
            loanAccounts = validLoans,
            loanRequests = validReqs,
            groupNotices = validNotices,
            externalBorrowings = validBorrowings,
            externalInvestments = validInvestments
        )
    }
}
