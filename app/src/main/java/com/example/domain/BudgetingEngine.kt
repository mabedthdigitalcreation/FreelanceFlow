package com.example.domain

import com.example.data.AllocationRecord
import com.example.data.PocketEntity
import com.example.data.PocketType
import com.example.data.TransactionEntity
import com.example.data.TransactionType
import com.example.util.formatDateShort
import org.json.JSONArray
import org.json.JSONObject
import kotlin.math.min

data class FixedBillStatus(
    val pocket: PocketEntity,
    val paidThisMonth: Long,
    val target: Long,
    val shortfall: Long,
    val isPaidOff: Boolean
)

data class AllocationPreviewItem(
    val pocket: PocketEntity,
    val stage: Int, // 1 = Fixed Bill, 2 = Percentage/Auto Remainder
    val autoAmount: Long,
    val finalAmount: Long,
    val isOverridden: Boolean,
    val effectivePercentage: Int,
    val fixedBillAlreadyPaid: Long = 0L,
    val fixedBillShortfall: Long = 0L
)

data class AllocationPreviewResult(
    val totalIncome: Long,
    val stage1Items: List<AllocationPreviewItem>,
    val stage2Items: List<AllocationPreviewItem>,
    val totalStage1Auto: Long,
    val remainingAfterStage1: Long,
    val totalAllocatedFinal: Long,
    val deltaFromIncome: Long, // positive = unallocated remainder, negative = over-allocated
    val hasManualOverrides: Boolean
) {
    val allItems: List<AllocationPreviewItem> get() = stage1Items + stage2Items
    val isBalanced: Boolean get() = totalIncome > 0L && deltaFromIncome == 0L
}

enum class RunwayHealth(val label: String) {
    CRITICAL("Waspada"),
    HEALTHY("Aman"),
    STRONG("Sangat Kuat")
}

data class RunwayInfo(
    val months: Double,
    val emergencyBalance: Long,
    val monthlyDailyNeedBasis: Long,
    val isUsingHistoricalAverage: Boolean,
    val health: RunwayHealth
)

object BudgetingEngine {

    const val POCKET_BPJS = "bpjs"
    const val POCKET_INTERNET = "internet"
    const val POCKET_DAILY = "daily"
    const val POCKET_EMERGENCY = "emergency"
    const val POCKET_SAVINGS = "savings"
    const val POCKET_REWARD = "reward"

    /**
     * Calculates how much has been allocated to each fixed-bill pocket during [yearMonth]
     * from INCOME transactions (plus incoming transfers to fixed-bill pockets).
     */
    fun calculateFixedBillsPaidInMonth(
        pockets: List<PocketEntity>,
        transactions: List<TransactionEntity>,
        yearMonth: String
    ): Map<String, Long> {
        val fixedIds = pockets
            .filter { it.pocketType() == PocketType.FIXED_BILL }
            .map { it.id }
            .toSet()

        val totals = mutableMapOf<String, Long>()
        fixedIds.forEach { totals[it] = 0L }

        transactions.asSequence()
            .filter { it.yearMonth == yearMonth }
            .forEach { tx ->
                when (tx.transactionType()) {
                    TransactionType.INCOME -> {
                        tx.parsedAllocations().forEach { rec ->
                            if (rec.pocketId in fixedIds && rec.amount > 0L) {
                                totals[rec.pocketId] = (totals[rec.pocketId] ?: 0L) + rec.amount
                            }
                        }
                    }
                    TransactionType.TRANSFER -> {
                        val targetId = tx.targetPocketId
                        if (targetId != null && targetId in fixedIds && tx.amount > 0L) {
                            totals[targetId] = (totals[targetId] ?: 0L) + tx.amount
                        }
                    }
                    TransactionType.EXPENSE -> Unit
                }
            }
        return totals
    }

    fun buildFixedBillStatuses(
        pockets: List<PocketEntity>,
        transactions: List<TransactionEntity>,
        yearMonth: String
    ): List<FixedBillStatus> {
        val paidMap = calculateFixedBillsPaidInMonth(pockets, transactions, yearMonth)
        return pockets
            .filter { it.pocketType() == PocketType.FIXED_BILL }
            .sortedBy { it.sortOrder }
            .map { pocket ->
                val paid = paidMap[pocket.id] ?: 0L
                val target = pocket.monthlyTarget.coerceAtLeast(0L)
                val shortfall = (target - paid).coerceAtLeast(0L)
                FixedBillStatus(
                    pocket = pocket,
                    paidThisMonth = paid,
                    target = target,
                    shortfall = shortfall,
                    isPaidOff = shortfall == 0L
                )
            }
    }

    /**
     * Runs Smart Hybrid Budgeting:
     * Stage 1: Fill unpaid shortfalls for FIXED_BILL pockets in the target month.
     *          If already paid off for the month, auto-allocation is Rp0.
     * Stage 2: Split remaining funds by percentage across PERCENTAGE & AUTO_REMAINDER pockets,
     *          assigning rounding remainder cleanly to the AUTO_REMAINDER pocket (or last pocket).
     * Applies any [manualOverrides] on top while reporting exact delta vs [incomeAmount].
     */
    fun calculateSmartAllocation(
        incomeAmount: Long,
        pockets: List<PocketEntity>,
        paidFixedBillsThisMonth: Map<String, Long>,
        manualOverrides: Map<String, Long> = emptyMap(),
        autoRemainderForReward: Boolean = true
    ): AllocationPreviewResult {
        val safeIncome = incomeAmount.coerceAtLeast(0L)
        val sorted = pockets.sortedBy { it.sortOrder }
        val fixedPockets = sorted.filter { it.pocketType() == PocketType.FIXED_BILL }
        val stage2Pockets = sorted.filter { it.pocketType() != PocketType.FIXED_BILL }

        // Stage 1: Fixed Bills Priority
        var remaining = safeIncome
        val stage1Items = fixedPockets.map { pocket ->
            val alreadyPaid = paidFixedBillsThisMonth[pocket.id] ?: 0L
            val shortfall = (pocket.monthlyTarget - alreadyPaid).coerceAtLeast(0L)
            val autoAmt = if (shortfall > 0L && remaining > 0L) {
                min(remaining, shortfall)
            } else {
                0L
            }
            remaining = (remaining - autoAmt).coerceAtLeast(0L)
            val overridden = manualOverrides.containsKey(pocket.id)
            val finalAmt = (manualOverrides[pocket.id] ?: autoAmt).coerceAtLeast(0L)
            AllocationPreviewItem(
                pocket = pocket,
                stage = 1,
                autoAmount = autoAmt,
                finalAmount = finalAmt,
                isOverridden = overridden,
                effectivePercentage = 0,
                fixedBillAlreadyPaid = alreadyPaid,
                fixedBillShortfall = shortfall
            )
        }

        val totalStage1Auto = stage1Items.sumOf { it.autoAmount }
        val remainingAfterStage1 = (safeIncome - totalStage1Auto).coerceAtLeast(0L)

        // Stage 2: Percentage + Auto-Remainder split
        val remainderPocket = stage2Pockets.firstOrNull { it.pocketType() == PocketType.AUTO_REMAINDER }
        val nonRemainderPockets = stage2Pockets.filter { it.id != remainderPocket?.id }
        val otherPctSum = nonRemainderPockets.sumOf { it.percentage.coerceAtLeast(0) }

        val effectivePctMap = mutableMapOf<String, Int>()
        nonRemainderPockets.forEach { p ->
            effectivePctMap[p.id] = p.percentage.coerceAtLeast(0)
        }
        if (remainderPocket != null) {
            effectivePctMap[remainderPocket.id] = if (autoRemainderForReward) {
                (100 - otherPctSum).coerceAtLeast(0)
            } else {
                remainderPocket.percentage.coerceAtLeast(0)
            }
        }

        val totalEffectivePct = effectivePctMap.values.sum()
        val autoStage2Amounts = mutableMapOf<String, Long>()

        if (remainingAfterStage1 > 0L && stage2Pockets.isNotEmpty() && totalEffectivePct > 0) {
            val absorberId = remainderPocket?.id ?: stage2Pockets.last().id
            var allocatedNonAbsorber = 0L
            stage2Pockets.forEach { p ->
                if (p.id != absorberId) {
                    val pct = effectivePctMap[p.id] ?: 0
                    val amt = (remainingAfterStage1 * pct) / totalEffectivePct
                    autoStage2Amounts[p.id] = amt
                    allocatedNonAbsorber += amt
                }
            }
            autoStage2Amounts[absorberId] = (remainingAfterStage1 - allocatedNonAbsorber).coerceAtLeast(0L)
        } else {
            stage2Pockets.forEach { autoStage2Amounts[it.id] = 0L }
        }

        val stage2Items = stage2Pockets.map { pocket ->
            val autoAmt = autoStage2Amounts[pocket.id] ?: 0L
            val overridden = manualOverrides.containsKey(pocket.id)
            val finalAmt = (manualOverrides[pocket.id] ?: autoAmt).coerceAtLeast(0L)
            AllocationPreviewItem(
                pocket = pocket,
                stage = 2,
                autoAmount = autoAmt,
                finalAmount = finalAmt,
                isOverridden = overridden,
                effectivePercentage = effectivePctMap[pocket.id] ?: 0
            )
        }

        val totalFinal = stage1Items.sumOf { it.finalAmount } + stage2Items.sumOf { it.finalAmount }
        val delta = safeIncome - totalFinal

        return AllocationPreviewResult(
            totalIncome = safeIncome,
            stage1Items = stage1Items,
            stage2Items = stage2Items,
            totalStage1Auto = totalStage1Auto,
            remainingAfterStage1 = remainingAfterStage1,
            totalAllocatedFinal = totalFinal,
            deltaFromIncome = delta,
            hasManualOverrides = manualOverrides.isNotEmpty()
        )
    }

    /**
     * Calculates Runway (months of survival):
     * Dana Darurat balance / Average monthly expense of Kebutuhan Harian
     * (falls back to Kebutuhan Harian monthly target if historical expense data is too low/empty).
     */
    fun calculateRunway(
        pockets: List<PocketEntity>,
        transactions: List<TransactionEntity>
    ): RunwayInfo {
        val emergencyPocket = pockets.firstOrNull { it.id == POCKET_EMERGENCY }
            ?: pockets.firstOrNull { it.name.contains("darurat", ignoreCase = true) }
        val dailyPocket = pockets.firstOrNull { it.id == POCKET_DAILY }
            ?: pockets.firstOrNull { it.name.contains("harian", ignoreCase = true) }

        val emergencyBalance = emergencyPocket?.balance?.coerceAtLeast(0L) ?: 0L

        val dailyExpensesByMonth = if (dailyPocket != null) {
            transactions
                .filter { it.transactionType() == TransactionType.EXPENSE && it.pocketId == dailyPocket.id }
                .groupBy { it.yearMonth }
                .mapValues { (_, list) -> list.sumOf { it.amount } }
                .filterValues { it > 0L }
        } else {
            emptyMap()
        }

        val fallbackTarget = (dailyPocket?.monthlyTarget ?: 3_000_000L).coerceAtLeast(500_000L)
        val hasReliableHistory = dailyExpensesByMonth.size >= 2
        val monthlyBasis = if (hasReliableHistory) {
            val avg = dailyExpensesByMonth.values.sum() / dailyExpensesByMonth.size
            avg.coerceAtLeast(500_000L)
        } else {
            fallbackTarget
        }

        val months = if (monthlyBasis > 0L) {
            emergencyBalance.toDouble() / monthlyBasis.toDouble()
        } else {
            0.0
        }

        val health = when {
            months >= 6.0 -> RunwayHealth.STRONG
            months >= 3.0 -> RunwayHealth.HEALTHY
            else -> RunwayHealth.CRITICAL
        }

        return RunwayInfo(
            months = months,
            emergencyBalance = emergencyBalance,
            monthlyDailyNeedBasis = monthlyBasis,
            isUsingHistoricalAverage = hasReliableHistory,
            health = health
        )
    }

    fun toAllocationRecords(preview: AllocationPreviewResult): List<AllocationRecord> {
        return preview.allItems.map { item ->
            AllocationRecord(
                pocketId = item.pocket.id,
                pocketName = item.pocket.name,
                amount = item.finalAmount,
                stage = item.stage,
                percentageApplied = item.effectivePercentage
            )
        }
    }

    fun buildBackupJson(
        pockets: List<PocketEntity>,
        transactions: List<TransactionEntity>
    ): String {
        val root = JSONObject().apply {
            put("app", "FreelanceFlow")
            put("version", 1)
            put("exportedAtMillis", System.currentTimeMillis())
            put("totalBalance", pockets.sumOf { it.balance })

            val pocketsArr = JSONArray()
            pockets.forEach { p ->
                pocketsArr.put(JSONObject().apply {
                    put("id", p.id)
                    put("name", p.name)
                    put("type", p.type)
                    put("balance", p.balance)
                    put("monthlyTarget", p.monthlyTarget)
                    put("percentage", p.percentage)
                    put("iconKey", p.iconKey)
                    put("colorHex", p.colorHex)
                })
            }
            put("pockets", pocketsArr)

            val txArr = JSONArray()
            transactions.forEach { tx ->
                txArr.put(JSONObject().apply {
                    put("id", tx.id)
                    put("type", tx.type)
                    put("title", tx.title)
                    put("amount", tx.amount)
                    put("dateMillis", tx.dateMillis)
                    put("yearMonth", tx.yearMonth)
                    put("paymentStatus", tx.paymentStatus ?: JSONObject.NULL)
                    put("pocketId", tx.pocketId ?: JSONObject.NULL)
                    put("targetPocketId", tx.targetPocketId ?: JSONObject.NULL)
                    put("allocations", JSONArray(tx.allocationsJson.ifBlank { "[]" }))
                    put("note", tx.note)
                })
            }
            put("transactions", txArr)
        }
        return root.toString(2)
    }

    fun buildTransactionsCsv(
        pockets: List<PocketEntity>,
        transactions: List<TransactionEntity>
    ): String {
        val pocketNames = pockets.associate { it.id to it.name }
        val sb = StringBuilder()
        sb.appendLine("Tanggal,Tipe,Judul/Project,Nominal (IDR),Status,Kantong Sumber,Kantong Tujuan,Catatan")
        transactions.forEach { tx ->
            val dateStr = formatDateShort(tx.dateMillis)
            val typeStr = when (tx.transactionType()) {
                TransactionType.INCOME -> "Pemasukan"
                TransactionType.EXPENSE -> "Pengeluaran"
                TransactionType.TRANSFER -> "Transfer"
            }
            val sourceName = tx.pocketId?.let { pocketNames[it] ?: it } ?: "-"
            val targetName = tx.targetPocketId?.let { pocketNames[it] ?: it } ?: "-"
            val statusStr = tx.statusEnum()?.label ?: "-"
            val fields = listOf(
                dateStr,
                typeStr,
                tx.title,
                tx.amount.toString(),
                statusStr,
                sourceName,
                targetName,
                tx.note
            )
            sb.appendLine(fields.joinToString(",") { escapeCsv(it) })
        }
        return sb.toString()
    }

    private fun escapeCsv(raw: String): String {
        val escaped = raw.replace("\"", "\"\"")
        return "\"$escaped\""
    }
}
