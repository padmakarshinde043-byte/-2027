package com.bachatgat.app.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface BachatGatDao {

    // Groups
    @Query("SELECT * FROM saving_groups ORDER BY createdAt ASC")
    fun observeAllGroups(): Flow<List<SavingGroupEntity>>

    @Query("SELECT * FROM saving_groups ORDER BY createdAt ASC")
    suspend fun getAllGroupsSnapshot(): List<SavingGroupEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertGroup(group: SavingGroupEntity)

    @Update
    suspend fun updateGroup(group: SavingGroupEntity)

    @Query("DELETE FROM saving_groups WHERE id = :groupId")
    suspend fun deleteGroupById(groupId: String)

    // Members
    @Query(
        """
        SELECT * FROM members WHERE groupId = :groupId
        ORDER BY CASE role
            WHEN 'PRESIDENT' THEN 0
            WHEN 'SECRETARY' THEN 1
            ELSE 2
        END ASC,
        joinedAt ASC,
        id ASC
        """
    )
    fun observeMembersForGroup(groupId: String): Flow<List<MemberEntity>>

    @Query(
        """
        SELECT * FROM members
        ORDER BY CASE role
            WHEN 'PRESIDENT' THEN 0
            WHEN 'SECRETARY' THEN 1
            ELSE 2
        END ASC,
        joinedAt ASC,
        id ASC
        """
    )
    suspend fun getAllMembersSnapshot(): List<MemberEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertMember(member: MemberEntity)

    @Query("DELETE FROM members WHERE id = :memberId")
    suspend fun deleteMemberById(memberId: String)

    // Transactions
    @Query("SELECT * FROM transactions WHERE groupId = :groupId ORDER BY dateMillis DESC, createdAt DESC")
    fun observeTransactionsForGroup(groupId: String): Flow<List<TransactionEntity>>

    @Query("SELECT * FROM transactions ORDER BY dateMillis DESC, createdAt DESC")
    suspend fun getAllTransactionsSnapshot(): List<TransactionEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTransaction(transaction: TransactionEntity)

    @Query("DELETE FROM transactions WHERE id = :transactionId")
    suspend fun deleteTransactionById(transactionId: String)

    // Loan Accounts (Multi-rate loans per member)
    @Query("SELECT * FROM loan_accounts WHERE groupId = :groupId ORDER BY disbursedAtMillis DESC")
    fun observeLoanAccountsForGroup(groupId: String): Flow<List<LoanAccountEntity>>

    @Query("SELECT * FROM loan_accounts ORDER BY disbursedAtMillis DESC")
    suspend fun getAllLoanAccountsSnapshot(): List<LoanAccountEntity>

    @Query("SELECT * FROM loan_accounts WHERE id = :loanId LIMIT 1")
    suspend fun getLoanAccountById(loanId: String): LoanAccountEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertLoanAccount(loan: LoanAccountEntity)

    @Query("DELETE FROM loan_accounts WHERE id = :loanId")
    suspend fun deleteLoanAccountById(loanId: String)

    // Loan Requests
    @Query("SELECT * FROM loan_requests WHERE groupId = :groupId ORDER BY requestedAtMillis DESC")
    fun observeLoanRequestsForGroup(groupId: String): Flow<List<LoanRequestEntity>>

    @Query("SELECT * FROM loan_requests ORDER BY requestedAtMillis DESC")
    suspend fun getAllLoanRequestsSnapshot(): List<LoanRequestEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertLoanRequest(request: LoanRequestEntity)

    @Query("DELETE FROM loan_requests WHERE id = :requestId")
    suspend fun deleteLoanRequestById(requestId: String)

    // Group Notices
    @Query("SELECT * FROM group_notices WHERE groupId = :groupId ORDER BY createdAtMillis DESC")
    fun observeGroupNotices(groupId: String): Flow<List<GroupNoticeEntity>>

    @Query("SELECT * FROM group_notices ORDER BY createdAtMillis DESC")
    suspend fun getAllGroupNoticesSnapshot(): List<GroupNoticeEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertGroupNotice(notice: GroupNoticeEntity)

    @Query("DELETE FROM group_notices WHERE id = :noticeId")
    suspend fun deleteGroupNoticeById(noticeId: String)

    // External Borrowings (Loans taken from bank / other SHGs)
    @Query("SELECT * FROM external_borrowings WHERE groupId = :groupId ORDER BY startDateMillis DESC")
    fun observeExternalBorrowings(groupId: String): Flow<List<ExternalBorrowingEntity>>

    @Query("SELECT * FROM external_borrowings ORDER BY startDateMillis DESC")
    suspend fun getAllExternalBorrowingsSnapshot(): List<ExternalBorrowingEntity>

    @Query("SELECT * FROM external_borrowings WHERE id = :id LIMIT 1")
    suspend fun getExternalBorrowingById(id: String): ExternalBorrowingEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertExternalBorrowing(borrowing: ExternalBorrowingEntity)

    @Query("DELETE FROM external_borrowings WHERE id = :id")
    suspend fun deleteExternalBorrowingById(id: String)

    // External Investments (Bank FDs / Loans given to other SHGs)
    @Query("SELECT * FROM external_investments WHERE groupId = :groupId ORDER BY startDateMillis DESC")
    fun observeExternalInvestments(groupId: String): Flow<List<ExternalInvestmentEntity>>

    @Query("SELECT * FROM external_investments ORDER BY startDateMillis DESC")
    suspend fun getAllExternalInvestmentsSnapshot(): List<ExternalInvestmentEntity>

    @Query("SELECT * FROM external_investments WHERE id = :id LIMIT 1")
    suspend fun getExternalInvestmentById(id: String): ExternalInvestmentEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertExternalInvestment(investment: ExternalInvestmentEntity)

    @Query("DELETE FROM external_investments WHERE id = :id")
    suspend fun deleteExternalInvestmentById(id: String)

    // Deleted Member Audit Logs
    @Query("SELECT * FROM deleted_member_logs WHERE groupId = :groupId ORDER BY deletedAtMillis DESC")
    fun observeDeletedMemberLogs(groupId: String): Flow<List<DeletedMemberLogEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertDeletedMemberLog(log: DeletedMemberLogEntity)

    // Atomic Backup Restore
    @Query("DELETE FROM external_investments")
    suspend fun clearAllExternalInvestments()

    @Query("DELETE FROM external_borrowings")
    suspend fun clearAllExternalBorrowings()

    @Query("DELETE FROM group_notices")
    suspend fun clearAllGroupNotices()

    @Query("DELETE FROM loan_requests")
    suspend fun clearAllLoanRequests()

    @Query("DELETE FROM loan_accounts")
    suspend fun clearAllLoanAccounts()

    @Query("DELETE FROM transactions")
    suspend fun clearAllTransactions()

    @Query("DELETE FROM members")
    suspend fun clearAllMembers()

    @Query("DELETE FROM saving_groups")
    suspend fun clearAllGroups()

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertGroups(groups: List<SavingGroupEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMembers(members: List<MemberEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTransactions(transactions: List<TransactionEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLoanAccounts(loans: List<LoanAccountEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLoanRequests(requests: List<LoanRequestEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertGroupNotices(notices: List<GroupNoticeEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertExternalBorrowings(borrowings: List<ExternalBorrowingEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertExternalInvestments(investments: List<ExternalInvestmentEntity>)

    @Transaction
    suspend fun restoreFullBackup(
        groups: List<SavingGroupEntity>,
        members: List<MemberEntity>,
        transactions: List<TransactionEntity>,
        loanAccounts: List<LoanAccountEntity>,
        loanRequests: List<LoanRequestEntity>,
        groupNotices: List<GroupNoticeEntity>,
        externalBorrowings: List<ExternalBorrowingEntity> = emptyList(),
        externalInvestments: List<ExternalInvestmentEntity> = emptyList()
    ) {
        clearAllExternalInvestments()
        clearAllExternalBorrowings()
        clearAllGroupNotices()
        clearAllLoanRequests()
        clearAllLoanAccounts()
        clearAllTransactions()
        clearAllMembers()
        clearAllGroups()
        insertGroups(groups)
        insertMembers(members)
        insertTransactions(transactions)
        insertLoanAccounts(loanAccounts)
        insertLoanRequests(loanRequests)
        insertGroupNotices(groupNotices)
        insertExternalBorrowings(externalBorrowings)
        insertExternalInvestments(externalInvestments)
    }
}
