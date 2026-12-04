package com.example.data

import androidx.room.ColumnInfo
import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.Relation
import com.example.ui.theme.ThemeMode

enum class PocketType {
    FIXED_BILL,
    PERCENTAGE,
    AUTO_REMAINDER
}

enum class TransactionType {
    INCOME,
    EXPENSE,
    TRANSFER
}

enum class PaymentStatus(val label: String) {
    DP("DP"),
    PELUNASAN("Pelunasan")
}

@Entity(tableName = "pockets")
data class PocketEntity(
    @PrimaryKey val id: String,
    val name: String,
    val type: String, // PocketType.name
    val balance: Long,
    @ColumnInfo(name = "monthly_target") val monthlyTarget: Long,
    val percentage: Int, // 0..100 for Stage 2 pockets
    @ColumnInfo(name = "icon_key") val iconKey: String,
    @ColumnInfo(name = "color_hex") val colorHex: Long,
    @ColumnInfo(name = "sort_order") val sortOrder: Int,
    @ColumnInfo(name = "is_default") val isDefault: Boolean = false
) {
    fun pocketType(): PocketType =
        runCatching { PocketType.valueOf(type) }.getOrDefault(PocketType.PERCENTAGE)
}

@Entity(
    tableName = "transactions",
    indices = [
        Index(value = ["year_month"]),
        Index(value = ["type"]),
        Index(value = ["date_millis"]),
        Index(value = ["pocket_id"])
    ]
)
data class TransactionEntity(
    @PrimaryKey val id: String,
    val type: String, // TransactionType.name
    val title: String,
    val amount: Long,
    @ColumnInfo(name = "date_millis") val dateMillis: Long,
    @ColumnInfo(name = "year_month") val yearMonth: String, // "YYYY-MM"
    @ColumnInfo(name = "payment_status") val paymentStatus: String? = null, // PaymentStatus.name
    @ColumnInfo(name = "pocket_id") val pocketId: String? = null,
    @ColumnInfo(name = "target_pocket_id") val targetPocketId: String? = null,
    val note: String = ""
) {
    fun transactionType(): TransactionType =
        runCatching { TransactionType.valueOf(type) }.getOrDefault(TransactionType.EXPENSE)

    fun statusEnum(): PaymentStatus? =
        paymentStatus?.let { runCatching { PaymentStatus.valueOf(it) }.getOrNull() }
}

/**
 * Normalized child SQL table storing every Smart Hybrid Budgeting allocation line per income transaction.
 */
@Entity(
    tableName = "transaction_allocations",
    foreignKeys = [
        ForeignKey(
            entity = TransactionEntity::class,
            parentColumns = ["id"],
            childColumns = ["transaction_id"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["transaction_id"]),
        Index(value = ["pocket_id"])
    ]
)
data class TransactionAllocationEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    @ColumnInfo(name = "transaction_id") val transactionId: String,
    @ColumnInfo(name = "pocket_id") val pocketId: String,
    @ColumnInfo(name = "pocket_name") val pocketName: String,
    val amount: Long,
    val stage: Int, // 1 = Fixed Bill, 2 = Percentage/Remainder
    @ColumnInfo(name = "percentage_applied") val percentageApplied: Int = 0
)

/**
 * Room @Relation projection joining a TransactionEntity with its normalized SQL allocations.
 */
data class TransactionWithAllocations(
    @Embedded val transaction: TransactionEntity,
    @Relation(
        parentColumn = "id",
        entityColumn = "transaction_id"
    )
    val allocations: List<TransactionAllocationEntity>
)

/**
 * Single-row SQL settings table so even app preferences & seed state persist inside the SQL database.
 */
@Entity(tableName = "app_settings")
data class AppSettingsEntity(
    @PrimaryKey val id: Int = 1,
    @ColumnInfo(name = "theme_mode") val themeMode: String = ThemeMode.SYSTEM.name,
    @ColumnInfo(name = "hide_balance") val hideBalance: Boolean = false,
    @ColumnInfo(name = "auto_remainder_for_reward") val autoRemainderForReward: Boolean = true,
    @ColumnInfo(name = "seed_initialized") val seedInitialized: Boolean = false,
    @ColumnInfo(name = "updated_at") val updatedAt: Long = System.currentTimeMillis()
) {
    fun themeModeEnum(): ThemeMode =
        runCatching { ThemeMode.valueOf(themeMode) }.getOrDefault(ThemeMode.SYSTEM)
}

/**
 * SQL entity persisting the user's multi-bank wallet cards & verified interest rates (p.a.).
 */
@Entity(tableName = "bank_accounts")
data class BankAccountEntity(
    @PrimaryKey val id: String,
    @ColumnInfo(name = "bank_name") val bankName: String,
    @ColumnInfo(name = "short_code") val shortCode: String,
    @ColumnInfo(name = "savings_rate_pct") val savingsRatePct: Double,
    @ColumnInfo(name = "deposit_rate_pct") val depositRatePct: Double,
    @ColumnInfo(name = "special_rate_note") val specialRateNote: String,
    @ColumnInfo(name = "role_label") val roleLabel: String,
    @ColumnInfo(name = "account_hint") val accountHint: String,
    @ColumnInfo(name = "primary_color_hex") val primaryColorHex: Long,
    @ColumnInfo(name = "secondary_color_hex") val secondaryColorHex: Long,
    @ColumnInfo(name = "accent_color_hex") val accentColorHex: Long,
    @ColumnInfo(name = "is_active") val isActive: Boolean = true,
    @ColumnInfo(name = "sort_order") val sortOrder: Int = 0
)

/**
 * SQL entity persisting user-customized routing of each pocket into 1 or 2 banks in the Wallet.
 * When absent for a pocketId, SmartBankAllocationEngine uses its automatic highest-yield rule.
 */
@Entity(tableName = "pocket_bank_rules")
data class PocketBankRuleEntity(
    @PrimaryKey @ColumnInfo(name = "pocket_id") val pocketId: String,
    @ColumnInfo(name = "primary_bank_id") val primaryBankId: String,
    @ColumnInfo(name = "primary_share_pct") val primarySharePct: Int = 100,
    @ColumnInfo(name = "secondary_bank_id") val secondaryBankId: String? = null
)

/**
 * Live SQL table row counts displayed in Settings to confirm SQL persistence.
 */
data class SqlDatabaseStats(
    val pocketCount: Int = 0,
    val transactionCount: Int = 0,
    val allocationCount: Int = 0,
    val bankCount: Int = 0,
    val settingsCount: Int = 1
) {
    val totalRows: Int get() = pocketCount + transactionCount + allocationCount + bankCount + settingsCount
}

data class AllocationRecord(
    val pocketId: String,
    val pocketName: String,
    val amount: Long,
    val stage: Int,
    val percentageApplied: Int = 0
)
