package com.example.data

import com.example.domain.BudgetingEngine
import com.example.ui.theme.PocketColorAmber
import com.example.ui.theme.PocketColorCobalt
import com.example.ui.theme.PocketColorCoral
import com.example.ui.theme.PocketColorEmerald
import com.example.ui.theme.PocketColorTeal
import com.example.ui.theme.PocketColorViolet
import com.example.util.toYearMonth
import kotlinx.coroutines.flow.Flow
import java.util.Calendar
import java.util.UUID

class FreelanceFlowRepository(private val dao: FreelanceFlowDao) {

    val pockets: Flow<List<PocketEntity>> = dao.observePockets()
    val transactions: Flow<List<TransactionEntity>> = dao.observeTransactions()

    suspend fun ensureSeeded(alreadyInitialized: Boolean) {
        if (dao.countPockets() == 0) {
            if (!alreadyInitialized) {
                val (seedPockets, seedTransactions) = createSeedDataset()
                dao.replaceAllData(seedPockets, seedTransactions)
            } else {
                resetAllDataToCleanState()
            }
        }
    }

    suspend fun recordIncome(
        projectTitle: String,
        amount: Long,
        dateMillis: Long,
        status: PaymentStatus,
        allocations: List<AllocationRecord>,
        note: String = ""
    ) {
        val tx = TransactionEntity(
            id = UUID.randomUUID().toString(),
            type = TransactionType.INCOME.name,
            title = projectTitle.trim(),
            amount = amount,
            dateMillis = dateMillis,
            yearMonth = toYearMonth(dateMillis),
            paymentStatus = status.name,
            allocationsJson = serializeAllocationsJson(allocations),
            note = note.trim()
        )
        dao.recordIncomeAndAllocate(tx, allocations)
    }

    suspend fun recordExpense(
        pocketId: String,
        title: String,
        amount: Long,
        dateMillis: Long,
        note: String = ""
    ) {
        val tx = TransactionEntity(
            id = UUID.randomUUID().toString(),
            type = TransactionType.EXPENSE.name,
            title = title.trim(),
            amount = amount,
            dateMillis = dateMillis,
            yearMonth = toYearMonth(dateMillis),
            pocketId = pocketId,
            note = note.trim()
        )
        dao.recordExpenseAndDeduct(tx, pocketId, amount)
    }

    suspend fun recordTransfer(
        fromPocketId: String,
        toPocketId: String,
        fromPocketName: String,
        toPocketName: String,
        amount: Long,
        dateMillis: Long,
        note: String = ""
    ) {
        val tx = TransactionEntity(
            id = UUID.randomUUID().toString(),
            type = TransactionType.TRANSFER.name,
            title = "Transfer $fromPocketName → $toPocketName",
            amount = amount,
            dateMillis = dateMillis,
            yearMonth = toYearMonth(dateMillis),
            pocketId = fromPocketId,
            targetPocketId = toPocketId,
            note = note.trim()
        )
        dao.recordTransferBetweenPockets(tx, fromPocketId, toPocketId, amount)
    }

    suspend fun updatePockets(updated: List<PocketEntity>) {
        dao.updatePockets(updated)
    }

    suspend fun updateSinglePocket(pocket: PocketEntity) {
        dao.updatePocket(pocket)
    }

    suspend fun addCustomPocket(
        name: String,
        type: PocketType,
        monthlyTarget: Long,
        percentage: Int,
        iconKey: String,
        colorHex: Long
    ) {
        val existing = dao.getPocketsSnapshot()
        val nextOrder = (existing.maxOfOrNull { it.sortOrder } ?: 0) + 1
        val pocket = PocketEntity(
            id = "custom_${UUID.randomUUID().toString().take(8)}",
            name = name.trim(),
            type = type.name,
            balance = 0L,
            monthlyTarget = monthlyTarget.coerceAtLeast(0L),
            percentage = if (type == PocketType.FIXED_BILL) 0 else percentage.coerceIn(0, 100),
            iconKey = iconKey,
            colorHex = colorHex,
            sortOrder = nextOrder,
            isDefault = false
        )
        dao.insertPocket(pocket)
    }

    suspend fun deleteCustomPocket(pocketId: String) {
        dao.deleteCustomPocket(pocketId)
    }

    suspend fun getExportJson(): String {
        val p = dao.getPocketsSnapshot()
        val t = dao.getTransactionsSnapshot()
        return BudgetingEngine.buildBackupJson(p, t)
    }

    suspend fun getExportCsv(): String {
        val p = dao.getPocketsSnapshot()
        val t = dao.getTransactionsSnapshot()
        return BudgetingEngine.buildTransactionsCsv(p, t)
    }

    suspend fun resetAllDataToCleanState() {
        val defaultEmptyPockets = createDefaultPockets(withInitialBalances = false)
        dao.replaceAllData(defaultEmptyPockets, emptyList())
    }

    private fun createDefaultPockets(withInitialBalances: Boolean): List<PocketEntity> {
        return listOf(
            PocketEntity(
                id = BudgetingEngine.POCKET_BPJS,
                name = "BPJS Kesehatan",
                type = PocketType.FIXED_BILL.name,
                balance = if (withInitialBalances) 150_000L else 0L,
                monthlyTarget = 150_000L,
                percentage = 0,
                iconKey = "health",
                colorHex = PocketColorCoral,
                sortOrder = 1,
                isDefault = true
            ),
            PocketEntity(
                id = BudgetingEngine.POCKET_INTERNET,
                name = "Internet & WiFi",
                type = PocketType.FIXED_BILL.name,
                balance = if (withInitialBalances) 200_000L else 0L,
                monthlyTarget = 350_000L,
                percentage = 0,
                iconKey = "wifi",
                colorHex = PocketColorCobalt,
                sortOrder = 2,
                isDefault = true
            ),
            PocketEntity(
                id = BudgetingEngine.POCKET_DAILY,
                name = "Kebutuhan Harian",
                type = PocketType.PERCENTAGE.name,
                balance = if (withInitialBalances) 3_850_000L else 0L,
                monthlyTarget = 3_000_000L,
                percentage = 45,
                iconKey = "wallet",
                colorHex = PocketColorEmerald,
                sortOrder = 3,
                isDefault = true
            ),
            PocketEntity(
                id = BudgetingEngine.POCKET_EMERGENCY,
                name = "Dana Darurat",
                type = PocketType.PERCENTAGE.name,
                balance = if (withInitialBalances) 12_600_000L else 0L,
                monthlyTarget = 18_000_000L,
                percentage = 20,
                iconKey = "shield",
                colorHex = PocketColorTeal,
                sortOrder = 4,
                isDefault = true
            ),
            PocketEntity(
                id = BudgetingEngine.POCKET_SAVINGS,
                name = "Tabungan / Investasi",
                type = PocketType.PERCENTAGE.name,
                balance = if (withInitialBalances) 9_400_000L else 0L,
                monthlyTarget = 25_000_000L,
                percentage = 20,
                iconKey = "trending",
                colorHex = PocketColorViolet,
                sortOrder = 5,
                isDefault = true
            ),
            PocketEntity(
                id = BudgetingEngine.POCKET_REWARD,
                name = "Self-Reward",
                type = PocketType.AUTO_REMAINDER.name,
                balance = if (withInitialBalances) 1_950_000L else 0L,
                monthlyTarget = 2_000_000L,
                percentage = 15,
                iconKey = "gift",
                colorHex = PocketColorAmber,
                sortOrder = 6,
                isDefault = true
            )
        )
    }

    private fun createSeedDataset(): Pair<List<PocketEntity>, List<TransactionEntity>> {
        val pockets = createDefaultPockets(withInitialBalances = true)

        fun dateOffset(monthsAgo: Int, dayOfMonth: Int): Long {
            val cal = Calendar.getInstance()
            cal.add(Calendar.MONTH, -monthsAgo)
            val maxDay = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
            val today = Calendar.getInstance().get(Calendar.DAY_OF_MONTH)
            val clampedDay = if (monthsAgo == 0) minOf(dayOfMonth, today) else minOf(dayOfMonth, maxDay)
            cal.set(Calendar.DAY_OF_MONTH, clampedDay.coerceAtLeast(1))
            cal.set(Calendar.HOUR_OF_DAY, 10)
            cal.set(Calendar.MINUTE, 30)
            return cal.timeInMillis
        }

        val currentMonthIncomeDate = dateOffset(0, 1)
        val currentMonthAllocations = listOf(
            AllocationRecord(BudgetingEngine.POCKET_BPJS, "BPJS Kesehatan", 150_000L, 1, 0),
            AllocationRecord(BudgetingEngine.POCKET_INTERNET, "Internet & WiFi", 200_000L, 1, 0),
            AllocationRecord(BudgetingEngine.POCKET_DAILY, "Kebutuhan Harian", 1_102_500L, 2, 45),
            AllocationRecord(BudgetingEngine.POCKET_EMERGENCY, "Dana Darurat", 490_000L, 2, 20),
            AllocationRecord(BudgetingEngine.POCKET_SAVINGS, "Tabungan / Investasi", 490_000L, 2, 20),
            AllocationRecord(BudgetingEngine.POCKET_REWARD, "Self-Reward", 367_500L, 2, 15)
        )

        val lastMonthIncomeDate = dateOffset(1, 14)
        val lastMonthAllocations = listOf(
            AllocationRecord(BudgetingEngine.POCKET_BPJS, "BPJS Kesehatan", 150_000L, 1, 0),
            AllocationRecord(BudgetingEngine.POCKET_INTERNET, "Internet & WiFi", 350_000L, 1, 0),
            AllocationRecord(BudgetingEngine.POCKET_DAILY, "Kebutuhan Harian", 3_150_000L, 2, 45),
            AllocationRecord(BudgetingEngine.POCKET_EMERGENCY, "Dana Darurat", 1_400_000L, 2, 20),
            AllocationRecord(BudgetingEngine.POCKET_SAVINGS, "Tabungan / Investasi", 1_400_000L, 2, 20),
            AllocationRecord(BudgetingEngine.POCKET_REWARD, "Self-Reward", 1_050_000L, 2, 15)
        )

        val twoMonthsAgoDate = dateOffset(2, 18)
        val twoMonthsAllocations = listOf(
            AllocationRecord(BudgetingEngine.POCKET_BPJS, "BPJS Kesehatan", 150_000L, 1, 0),
            AllocationRecord(BudgetingEngine.POCKET_INTERNET, "Internet & WiFi", 350_000L, 1, 0),
            AllocationRecord(BudgetingEngine.POCKET_DAILY, "Kebutuhan Harian", 2_565_000L, 2, 45),
            AllocationRecord(BudgetingEngine.POCKET_EMERGENCY, "Dana Darurat", 1_140_000L, 2, 20),
            AllocationRecord(BudgetingEngine.POCKET_SAVINGS, "Tabungan / Investasi", 1_140_000L, 2, 20),
            AllocationRecord(BudgetingEngine.POCKET_REWARD, "Self-Reward", 855_000L, 2, 15)
        )

        val threeMonthsAgoDate = dateOffset(3, 21)
        val threeMonthsAllocations = listOf(
            AllocationRecord(BudgetingEngine.POCKET_BPJS, "BPJS Kesehatan", 150_000L, 1, 0),
            AllocationRecord(BudgetingEngine.POCKET_INTERNET, "Internet & WiFi", 350_000L, 1, 0),
            AllocationRecord(BudgetingEngine.POCKET_DAILY, "Kebutuhan Harian", 1_935_000L, 2, 45),
            AllocationRecord(BudgetingEngine.POCKET_EMERGENCY, "Dana Darurat", 860_000L, 2, 20),
            AllocationRecord(BudgetingEngine.POCKET_SAVINGS, "Tabungan / Investasi", 860_000L, 2, 20),
            AllocationRecord(BudgetingEngine.POCKET_REWARD, "Self-Reward", 645_000L, 2, 15)
        )

        val now = System.currentTimeMillis()
        val transactions = listOf(
            TransactionEntity(
                id = "seed_tx_income_cur",
                type = TransactionType.INCOME.name,
                title = "Landing Page & Brand Kit — Kafe Rintik",
                amount = 2_800_000L,
                dateMillis = currentMonthIncomeDate,
                yearMonth = toYearMonth(currentMonthIncomeDate),
                paymentStatus = PaymentStatus.DP.name,
                allocationsJson = serializeAllocationsJson(currentMonthAllocations),
                note = "Termin 1 (50% DP) — alokasi Internet parsial dulu"
            ),
            TransactionEntity(
                id = "seed_tx_exp_cur_1",
                type = TransactionType.EXPENSE.name,
                title = "Belanja Mingguan & Kopi Kerja",
                amount = 420_000L,
                dateMillis = now - 3_600_000L * 18,
                yearMonth = toYearMonth(now),
                pocketId = BudgetingEngine.POCKET_DAILY,
                note = "Kebutuhan dapur & coworking coffee"
            ),
            TransactionEntity(
                id = "seed_tx_exp_cur_2",
                type = TransactionType.EXPENSE.name,
                title = "Makan Malam & Nonton Bioskop",
                amount = 185_000L,
                dateMillis = now - 3_600_000L * 4,
                yearMonth = toYearMonth(now),
                pocketId = BudgetingEngine.POCKET_REWARD,
                note = "Apresiasi selesai sprint klien"
            ),
            TransactionEntity(
                id = "seed_tx_income_m1",
                type = TransactionType.INCOME.name,
                title = "UI/UX Redesign App — PT Digidaya",
                amount = 7_500_000L,
                dateMillis = lastMonthIncomeDate,
                yearMonth = toYearMonth(lastMonthIncomeDate),
                paymentStatus = PaymentStatus.PELUNASAN.name,
                allocationsJson = serializeAllocationsJson(lastMonthAllocations),
                note = "Pelunasan penuh desain 28 layar"
            ),
            TransactionEntity(
                id = "seed_tx_exp_m1",
                type = TransactionType.EXPENSE.name,
                title = "Operasional Harian & Transport",
                amount = 2_450_000L,
                dateMillis = dateOffset(1, 24),
                yearMonth = toYearMonth(lastMonthIncomeDate),
                pocketId = BudgetingEngine.POCKET_DAILY,
                note = "Rekap kebutuhan harian bulan lalu"
            ),
            TransactionEntity(
                id = "seed_tx_income_m2",
                type = TransactionType.INCOME.name,
                title = "Web Dashboard — Studio Aksara",
                amount = 6_200_000L,
                dateMillis = twoMonthsAgoDate,
                yearMonth = toYearMonth(twoMonthsAgoDate),
                paymentStatus = PaymentStatus.PELUNASAN.name,
                allocationsJson = serializeAllocationsJson(twoMonthsAllocations),
                note = "Project dashboard SaaS"
            ),
            TransactionEntity(
                id = "seed_tx_exp_m2",
                type = TransactionType.EXPENSE.name,
                title = "Kebutuhan Harian & Langganan Tools",
                amount = 2_750_000L,
                dateMillis = dateOffset(2, 26),
                yearMonth = toYearMonth(twoMonthsAgoDate),
                pocketId = BudgetingEngine.POCKET_DAILY,
                note = "Makan, listrik kost, Figma & Notion"
            ),
            TransactionEntity(
                id = "seed_tx_income_m3",
                type = TransactionType.INCOME.name,
                title = "Design System Audit — Fintech Nusa",
                amount = 4_800_000L,
                dateMillis = threeMonthsAgoDate,
                yearMonth = toYearMonth(threeMonthsAgoDate),
                paymentStatus = PaymentStatus.PELUNASAN.name,
                allocationsJson = serializeAllocationsJson(threeMonthsAllocations),
                note = "Audit komponen UI & dokumentasi"
            )
        )

        return pockets to transactions
    }
}
