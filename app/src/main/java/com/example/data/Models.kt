package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey
import org.json.JSONArray
import org.json.JSONObject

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
    val monthlyTarget: Long,
    val percentage: Int, // 0..100 for Stage 2 pockets
    val iconKey: String,
    val colorHex: Long,
    val sortOrder: Int,
    val isDefault: Boolean = false
) {
    fun pocketType(): PocketType =
        runCatching { PocketType.valueOf(type) }.getOrDefault(PocketType.PERCENTAGE)
}

@Entity(tableName = "transactions")
data class TransactionEntity(
    @PrimaryKey val id: String,
    val type: String, // TransactionType.name
    val title: String,
    val amount: Long,
    val dateMillis: Long,
    val yearMonth: String, // "YYYY-MM"
    val paymentStatus: String? = null, // PaymentStatus.name
    val pocketId: String? = null,
    val targetPocketId: String? = null,
    val allocationsJson: String = "[]",
    val note: String = ""
) {
    fun transactionType(): TransactionType =
        runCatching { TransactionType.valueOf(type) }.getOrDefault(TransactionType.EXPENSE)

    fun statusEnum(): PaymentStatus? =
        paymentStatus?.let { runCatching { PaymentStatus.valueOf(it) }.getOrNull() }

    fun parsedAllocations(): List<AllocationRecord> = parseAllocationsJson(allocationsJson)
}

data class AllocationRecord(
    val pocketId: String,
    val pocketName: String,
    val amount: Long,
    val stage: Int, // 1 = Fixed Bill, 2 = Percentage/Remainder
    val percentageApplied: Int = 0
)

fun serializeAllocationsJson(records: List<AllocationRecord>): String {
    val array = JSONArray()
    records.forEach { rec ->
        val obj = JSONObject().apply {
            put("pocketId", rec.pocketId)
            put("pocketName", rec.pocketName)
            put("amount", rec.amount)
            put("stage", rec.stage)
            put("percentageApplied", rec.percentageApplied)
        }
        array.put(obj)
    }
    return array.toString()
}

fun parseAllocationsJson(json: String): List<AllocationRecord> {
    if (json.isBlank()) return emptyList()
    return runCatching {
        val array = JSONArray(json)
        buildList {
            for (i in 0 until array.length()) {
                val obj = array.getJSONObject(i)
                add(
                    AllocationRecord(
                        pocketId = obj.optString("pocketId"),
                        pocketName = obj.optString("pocketName"),
                        amount = obj.optLong("amount", 0L),
                        stage = obj.optInt("stage", 2),
                        percentageApplied = obj.optInt("percentageApplied", 0)
                    )
                )
            }
        }
    }.getOrDefault(emptyList())
}
