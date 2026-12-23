package com.bachatgat.app.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        SavingGroupEntity::class,
        MemberEntity::class,
        TransactionEntity::class,
        LoanAccountEntity::class,
        LoanRequestEntity::class,
        GroupNoticeEntity::class,
        ExternalBorrowingEntity::class,
        ExternalInvestmentEntity::class,
        DeletedMemberLogEntity::class
    ],
    version = 6,
    exportSchema = false
)
abstract class BachatGatDatabase : RoomDatabase() {
    abstract fun bachatGatDao(): BachatGatDao

    companion object {
        @Volatile
        private var INSTANCE: BachatGatDatabase? = null

        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "ALTER TABLE saving_groups ADD COLUMN secondaryInterestRatePercent REAL NOT NULL DEFAULT 2.0"
                )
                db.execSQL(
                    "ALTER TABLE saving_groups ADD COLUMN dueDayOfMonth INTEGER NOT NULL DEFAULT 3"
                )
                db.execSQL(
                    "ALTER TABLE saving_groups ADD COLUMN dailyFineAmount REAL NOT NULL DEFAULT 5.0"
                )
                db.execSQL("ALTER TABLE transactions ADD COLUMN loanId TEXT")
                db.execSQL("ALTER TABLE transactions ADD COLUMN interestRatePercent REAL")
                db.execSQL("ALTER TABLE transactions ADD COLUMN billingYearMonth TEXT")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS loan_accounts (
                        id TEXT NOT NULL PRIMARY KEY,
                        groupId TEXT NOT NULL,
                        memberId TEXT NOT NULL,
                        principalAmount REAL NOT NULL,
                        remainingPrincipal REAL NOT NULL,
                        interestRatePercent REAL NOT NULL,
                        disbursedAtMillis INTEGER NOT NULL,
                        status TEXT NOT NULL,
                        note TEXT NOT NULL,
                        FOREIGN KEY(groupId) REFERENCES saving_groups(id) ON DELETE CASCADE
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS index_loan_accounts_groupId ON loan_accounts(groupId)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_loan_accounts_memberId ON loan_accounts(memberId)")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS loan_requests (
                        id TEXT NOT NULL PRIMARY KEY,
                        groupId TEXT NOT NULL,
                        memberId TEXT NOT NULL,
                        requestedAmount REAL NOT NULL,
                        interestRatePercent REAL NOT NULL,
                        requestedAtMillis INTEGER NOT NULL,
                        status TEXT NOT NULL,
                        note TEXT NOT NULL,
                        FOREIGN KEY(groupId) REFERENCES saving_groups(id) ON DELETE CASCADE
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS index_loan_requests_groupId ON loan_requests(groupId)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_loan_requests_memberId ON loan_requests(memberId)")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS group_notices (
                        id TEXT NOT NULL PRIMARY KEY,
                        groupId TEXT NOT NULL,
                        title TEXT NOT NULL,
                        content TEXT NOT NULL,
                        createdAtMillis INTEGER NOT NULL,
                        createdByRole TEXT NOT NULL,
                        FOREIGN KEY(groupId) REFERENCES saving_groups(id) ON DELETE CASCADE
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS index_group_notices_groupId ON group_notices(groupId)")
            }
        }

        private val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE members ADD COLUMN email TEXT NOT NULL DEFAULT ''")
            }
        }

        private val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE saving_groups ADD COLUMN presidentName TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE saving_groups ADD COLUMN presidentPhone TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE saving_groups ADD COLUMN secretaryName TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE saving_groups ADD COLUMN secretaryPhone TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE saving_groups ADD COLUMN startMonth INTEGER NOT NULL DEFAULT 1")
                db.execSQL("ALTER TABLE saving_groups ADD COLUMN startYear INTEGER NOT NULL DEFAULT 2026")
                db.execSQL("ALTER TABLE members ADD COLUMN passwordHash TEXT NOT NULL DEFAULT ''")
            }
        }

        private val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS external_borrowings (
                        id TEXT NOT NULL PRIMARY KEY,
                        groupId TEXT NOT NULL,
                        sourceType TEXT NOT NULL,
                        lenderName TEXT NOT NULL,
                        principalAmount REAL NOT NULL,
                        remainingPrincipal REAL NOT NULL,
                        interestRatePercent REAL NOT NULL,
                        interestRateBasis TEXT NOT NULL,
                        interestInterval TEXT NOT NULL,
                        customIntervalDays INTEGER NOT NULL,
                        startDateMillis INTEGER NOT NULL,
                        status TEXT NOT NULL,
                        note TEXT NOT NULL,
                        FOREIGN KEY(groupId) REFERENCES saving_groups(id) ON DELETE CASCADE
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS index_external_borrowings_groupId ON external_borrowings(groupId)")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS external_investments (
                        id TEXT NOT NULL PRIMARY KEY,
                        groupId TEXT NOT NULL,
                        investmentType TEXT NOT NULL,
                        institutionName TEXT NOT NULL,
                        principalAmount REAL NOT NULL,
                        remainingPrincipal REAL NOT NULL,
                        interestRatePercent REAL NOT NULL,
                        interestRateBasis TEXT NOT NULL,
                        startDateMillis INTEGER NOT NULL,
                        maturityDateMillis INTEGER NOT NULL,
                        status TEXT NOT NULL,
                        note TEXT NOT NULL,
                        FOREIGN KEY(groupId) REFERENCES saving_groups(id) ON DELETE CASCADE
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS index_external_investments_groupId ON external_investments(groupId)")
            }
        }

        private val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE saving_groups ADD COLUMN maxLoanLimit REAL NOT NULL DEFAULT 0.0")
                db.execSQL("ALTER TABLE saving_groups ADD COLUMN openingFinalized INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE saving_groups ADD COLUMN openingFinalizedAtMillis INTEGER NOT NULL DEFAULT 0")
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS deleted_member_logs (
                        id TEXT NOT NULL PRIMARY KEY,
                        groupId TEXT NOT NULL,
                        memberId TEXT NOT NULL,
                        memberName TEXT NOT NULL,
                        reason TEXT NOT NULL,
                        deletedByRole TEXT NOT NULL,
                        deletedAtMillis INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS index_deleted_member_logs_groupId ON deleted_member_logs(groupId)")
                // Safely convert any legacy TREASURER role rows to MEMBER without losing data
                db.execSQL("UPDATE members SET role = 'MEMBER' WHERE role = 'TREASURER'")
            }
        }

        fun getInstance(context: Context): BachatGatDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    BachatGatDatabase::class.java,
                    "bachat_gat_db"
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5, MIGRATION_5_6)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
