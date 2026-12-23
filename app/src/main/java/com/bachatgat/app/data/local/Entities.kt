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
    val monthlySavingAmount: Double = 1000.0,
    val interestRatePercent: Double = 1.0,
    val secondaryInterestRatePercent: Double = 2.0,
    val lateFeeAmount: Double = 50.0,
    val dueDayOfMonth: Int = 3,
    val dailyFineAmount: Double = 5.0,
    val bankName: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val presidentName: String = "",
    val presidentPhone: String = "",
    val secretaryName: String = "",
    val secretaryPhone: String = "",
    val startMonth: Int = 1,
    val startYear: Int = 2026,
    val maxLoanLimit: Double = 0.0,
    val openingFinalized: Boolean = false,
    val openingFinalizedAtMillis: Long = 0L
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
    val email: String = "",
    val role: String = MemberRole.MEMBER.name,
    val joinedAt: Long = System.currentTimeMillis(),
    val passwordHash: String = ""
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
    val createdAt: Long = System.currentTimeMillis(),
    val loanId: String? = null,
    val interestRatePercent: Double? = null,
    val billingYearMonth: String? = null
)

@Serializable
@Entity(
    tableName = "loan_accounts",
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
        Index(value = ["memberId"])
    ]
)
data class LoanAccountEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val groupId: String,
    val memberId: String,
    val principalAmount: Double,
    val remainingPrincipal: Double,
    val interestRatePercent: Double = 1.0,
    val disbursedAtMillis: Long = System.currentTimeMillis(),
    val status: String = STATUS_ACTIVE,
    val note: String = ""
) {
    companion object {
        const val STATUS_ACTIVE = "ACTIVE"
        const val STATUS_CLOSED = "CLOSED"
    }
}

@Serializable
@Entity(
    tableName = "loan_requests",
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
        Index(value = ["memberId"])
    ]
)
data class LoanRequestEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val groupId: String,
    val memberId: String,
    val requestedAmount: Double,
    val interestRatePercent: Double = 1.0,
    val requestedAtMillis: Long = System.currentTimeMillis(),
    val status: String = STATUS_PENDING,
    val note: String = ""
) {
    companion object {
        const val STATUS_PENDING = "PENDING"
        const val STATUS_APPROVED = "APPROVED"
        const val STATUS_REJECTED = "REJECTED"
    }
}

@Serializable
@Entity(
    tableName = "group_notices",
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
data class GroupNoticeEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val groupId: String,
    val title: String,
    val content: String,
    val createdAtMillis: Long = System.currentTimeMillis(),
    val createdByRole: String = ""
)

@Serializable
@Entity(
    tableName = "external_borrowings",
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
data class ExternalBorrowingEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val groupId: String,
    val sourceType: String = SOURCE_BANK,
    val lenderName: String,
    val principalAmount: Double,
    val remainingPrincipal: Double,
    val interestRatePercent: Double = 1.0,
    val interestRateBasis: String = "MONTHLY",
    val interestInterval: String = "MONTHLY",
    val customIntervalDays: Int = 30,
    val startDateMillis: Long = System.currentTimeMillis(),
    val status: String = STATUS_ACTIVE,
    val note: String = ""
) {
    companion object {
        const val SOURCE_BANK = "BANK"
        const val SOURCE_OTHER_GROUP = "OTHER_GROUP"
        const val SOURCE_OTHER = "OTHER"
        const val STATUS_ACTIVE = "ACTIVE"
        const val STATUS_CLOSED = "CLOSED"
    }
}

@Serializable
@Entity(
    tableName = "external_investments",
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
data class ExternalInvestmentEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val groupId: String,
    val investmentType: String = TYPE_BANK_FD,
    val institutionName: String,
    val principalAmount: Double,
    val remainingPrincipal: Double,
    val interestRatePercent: Double = 7.0,
    val interestRateBasis: String = "ANNUAL",
    val startDateMillis: Long = System.currentTimeMillis(),
    val maturityDateMillis: Long = 0L,
    val status: String = STATUS_ACTIVE,
    val note: String = ""
) {
    companion object {
        const val TYPE_BANK_FD = "BANK_FD"
        const val TYPE_OTHER_GROUP_LOAN = "OTHER_GROUP_LOAN"
        const val STATUS_ACTIVE = "ACTIVE"
        const val STATUS_CLOSED = "CLOSED"
    }
}

@Serializable
@Entity(
    tableName = "deleted_member_logs",
    indices = [Index(value = ["groupId"])]
)
data class DeletedMemberLogEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val groupId: String,
    val memberId: String,
    val memberName: String,
    val reason: String,
    val deletedByRole: String = "",
    val deletedAtMillis: Long = System.currentTimeMillis()
)
