package com.example.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        PocketEntity::class,
        TransactionEntity::class,
        TransactionAllocationEntity::class,
        AppSettingsEntity::class,
        BankAccountEntity::class,
        PocketBankRuleEntity::class
    ],
    version = 4,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun freelanceFlowDao(): FreelanceFlowDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        private val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `bank_accounts` (
                        `id` TEXT NOT NULL,
                        `bank_name` TEXT NOT NULL,
                        `short_code` TEXT NOT NULL,
                        `savings_rate_pct` REAL NOT NULL,
                        `deposit_rate_pct` REAL NOT NULL,
                        `special_rate_note` TEXT NOT NULL,
                        `role_label` TEXT NOT NULL,
                        `account_hint` TEXT NOT NULL,
                        `primary_color_hex` INTEGER NOT NULL,
                        `secondary_color_hex` INTEGER NOT NULL,
                        `accent_color_hex` INTEGER NOT NULL,
                        `is_active` INTEGER NOT NULL DEFAULT 1,
                        `sort_order` INTEGER NOT NULL DEFAULT 0,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
            }
        }

        private val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `pocket_bank_rules` (
                        `pocket_id` TEXT NOT NULL,
                        `primary_bank_id` TEXT NOT NULL,
                        `primary_share_pct` INTEGER NOT NULL DEFAULT 100,
                        `secondary_bank_id` TEXT,
                        PRIMARY KEY(`pocket_id`)
                    )
                    """.trimIndent()
                )
            }
        }

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "freelanceflow_sql.db"
                )
                    .addMigrations(MIGRATION_2_3, MIGRATION_3_4)
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
