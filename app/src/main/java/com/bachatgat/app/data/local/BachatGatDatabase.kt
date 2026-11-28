package com.bachatgat.app.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        SavingGroupEntity::class,
        MemberEntity::class,
        TransactionEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class BachatGatDatabase : RoomDatabase() {
    abstract fun bachatGatDao(): BachatGatDao

    companion object {
        @Volatile
        private var INSTANCE: BachatGatDatabase? = null

        fun getInstance(context: Context): BachatGatDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    BachatGatDatabase::class.java,
                    "bachat_gat_db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
