package com.bachatgat.app.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.bachatgat.app.data.model.MemberRole
import com.bachatgat.app.data.model.TransactionType
import kotlinx.serialization.Serializable
import java.util.UUID

@Serializable
@Entity(tableName = "saving_groups")
data class SavingGroupEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val name: String,
    val monthlySavingAmount: Double = 500.0,
    val interestRatePercent: Double = 2.0,
    val lateFeeAmount: Double = 50.0,
    val bankName: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

@Serializable
@Entity(
    tableName = "members",
    foreignKeys = [
        ForeignKey(
            entity = SavingGroupEntity::class,
            parentColumns = ["id"],
            childColumns = ["groupId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["groupId"])]
)
data class MemberEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val groupId: String,
    val name: String,
    val phone: String = "",
    val role: String = MemberRole.MEMBER.name,
    val joinedAt: Long = System.currentTimeMillis()
)

@Serializable
@Entity(
    tableName = "transactions",
    foreignKeys = [
        ForeignKey(
            entity = SavingGroupEntity::class,
            parentColumns = ["id"],
            childColumns = ["groupId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["groupId"]),
        Index(value = ["memberId"]),
        Index(value = ["dateMillis"])
    ]
)
data class TransactionEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val groupId: String,
    val memberId: String? = null,
    val type: String = TransactionType.MONTHLY_SAVING.name,
    val amount: Double,
    val dateMillis: Long = System.currentTimeMillis(),
    val note: String = "",
    val createdAt: Long = System.currentTimeMillis()
)
