package com.bachatgat.app.data.export

import com.bachatgat.app.data.local.ExternalBorrowingEntity
import com.bachatgat.app.data.local.ExternalInvestmentEntity
import com.bachatgat.app.data.local.GroupNoticeEntity
import com.bachatgat.app.data.local.LoanAccountEntity
import com.bachatgat.app.data.local.LoanRequestEntity
import com.bachatgat.app.data.local.MemberEntity
import com.bachatgat.app.data.local.SavingGroupEntity
import com.bachatgat.app.data.local.TransactionEntity
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

@Serializable
data class BackupPayload(
    val schemaVersion: Int = 3,
    val exportedAtMillis: Long = System.currentTimeMillis(),
    val groups: List<SavingGroupEntity> = emptyList(),
    val members: List<MemberEntity> = emptyList(),
    val transactions: List<TransactionEntity> = emptyList(),
    val loanAccounts: List<LoanAccountEntity> = emptyList(),
    val loanRequests: List<LoanRequestEntity> = emptyList(),
    val groupNotices: List<GroupNoticeEntity> = emptyList(),
    val externalBorrowings: List<ExternalBorrowingEntity> = emptyList(),
    val externalInvestments: List<ExternalInvestmentEntity> = emptyList()
)

object BackupSerializer {
    private val json = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    fun encode(payload: BackupPayload): String = json.encodeToString(payload)

    fun decode(rawJson: String): BackupPayload = json.decodeFromString(rawJson)
}
