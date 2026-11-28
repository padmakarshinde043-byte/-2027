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
    @Query("SELECT * FROM members WHERE groupId = :groupId ORDER BY name ASC")
    fun observeMembersForGroup(groupId: String): Flow<List<MemberEntity>>

    @Query("SELECT * FROM members ORDER BY joinedAt ASC")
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

    // Atomic Backup Restore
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

    @Transaction
    suspend fun restoreFullBackup(
        groups: List<SavingGroupEntity>,
        members: List<MemberEntity>,
        transactions: List<TransactionEntity>
    ) {
        clearAllTransactions()
        clearAllMembers()
        clearAllGroups()
        insertGroups(groups)
        insertMembers(members)
        insertTransactions(transactions)
    }
}
