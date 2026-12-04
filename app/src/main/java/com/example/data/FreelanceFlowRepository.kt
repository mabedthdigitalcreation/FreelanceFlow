package com.example.data

import com.example.domain.BudgetingEngine
import com.example.ui.theme.PocketColorAmber
import com.example.ui.theme.PocketColorCobalt
import com.example.ui.theme.PocketColorCoral
import com.example.ui.theme.PocketColorEmerald
import com.example.ui.theme.PocketColorTeal
import com.example.ui.theme.PocketColorViolet
import com.example.ui.theme.ThemeMode
import com.example.util.toYearMonth
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.util.Calendar
import java.util.UUID

class FreelanceFlowRepository(private val dao: FreelanceFlowDao) {

    val pockets: Flow<List<PocketEntity>> = dao.observePockets()
    val transactions: Flow<List<TransactionWithAllocations>> = dao.observeTransactionsWithAllocations()
    val allocationCount: Flow<Int> = dao.observeAllocationCount()
    val settings: Flow<AppSettingsEntity> = dao.observeSettings().map { it ?: AppSettingsEntity() }
    val bankAccounts: Flow<List<BankAccountEntity>> = dao.observeBankAccounts()
    val pocketBankRules: Flow<List<PocketBankRuleEntity>> = dao.observePocketBankRules()

    suspend fun ensureInitialized() {
        val existingSettings = dao.getSettingsSnapshot()
        val alreadyInitialized = existingSettings?.seedInitialized ?: false

        if (dao.countPockets() == 0) {
            if (!alreadyInitialized) {
                val (seedPockets, seedTransactions, seedAllocations) = createSeedDataset()
                dao.replaceAllData(seedPockets, seedTransactions, seedAllocations)
            } else {
                val cleanPockets = createDefaultPockets(withInitialBalances = false)
                dao.replaceAllData(cleanPockets, emptyList(), emptyList())
            }
        }

        if (dao.countBankAccounts() == 0) {
            dao.insertBankAccounts(createDefaultBankAccounts())
        }

        if (existingSettings == null || !existingSettings.seedInitialized) {
            dao.upsertSettings(
                (existingSettings ?: AppSettingsEntity()).copy(
                    seedInitialized = true,
                    updatedAt = System.currentTimeMillis()
                )
            )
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
        val txId = UUID.randomUUID().toString()
        val tx = TransactionEntity(
            id = txId,
            type = TransactionType.INCOME.name,
            title = projectTitle.trim(),
            amount = amount,
            dateMillis = dateMillis,
            yearMonth = toYearMonth(dateMillis),
            paymentStatus = status.name,
            note = note.trim()
        )
        val allocationEntities = allocations.map { rec ->
            TransactionAllocationEntity(
                transactionId = txId,
                pocketId = rec.pocketId,
                pocketName = rec.pocketName,
                amount = rec.amount,
                stage = rec.stage,
                percentageApplied = rec.percentageApplied
            )
        }
        dao.recordIncomeAndAllocate(tx, allocationEntities)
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

    suspend fun deleteTransaction(transactionId: String) {
        dao.deleteTransactionAndRollbackBalances(transactionId)
    }

    suspend fun updatePockets(updated: List<PocketEntity>) {
        dao.updatePockets(updated)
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

    suspend fun updateFixedBill(
        pocket: PocketEntity,
        name: String,
        monthlyTarget: Long,
        iconKey: String,
        colorHex: Long
    ) {
        dao.updatePocket(
            pocket.copy(
                name = name.trim(),
                monthlyTarget = monthlyTarget.coerceAtLeast(0L),
                iconKey = iconKey,
                colorHex = colorHex
            )
        )
    }

    suspend fun deleteFixedBill(pocketId: String) {
        dao.deleteFixedBillPocket(pocketId)
    }

    // --- BANK WALLET SQL MUTATIONS ---
    suspend fun updateBankAccount(
        bank: BankAccountEntity,
        savingsRatePct: Double,
        depositRatePct: Double,
        accountHint: String,
        isActive: Boolean
    ) {
        dao.updateBankAccount(
            bank.copy(
                savingsRatePct = savingsRatePct.coerceIn(0.0, 25.0),
                depositRatePct = depositRatePct.coerceIn(0.0, 25.0),
                accountHint = accountHint.trim().ifEmpty { bank.accountHint },
                isActive = isActive
            )
        )
    }

    suspend fun resetBankRatesToDefaults() {
        dao.deleteAllBankAccounts()
        dao.insertBankAccounts(createDefaultBankAccounts())
    }

    suspend fun savePocketBankRules(rules: List<PocketBankRuleEntity>) {
        dao.replaceAllPocketBankRules(rules)
    }

    suspend fun resetPocketBankRulesToSmartDefaults() {
        dao.deleteAllPocketBankRules()
    }

    // --- SQL SETTINGS MUTATIONS ---
    suspend fun setThemeMode(mode: ThemeMode) {
        val current = dao.getSettingsSnapshot() ?: AppSettingsEntity(seedInitialized = true)
        dao.upsertSettings(
            current.copy(
                themeMode = mode.name,
                updatedAt = System.currentTimeMillis()
            )
        )
    }

    suspend fun toggleHideBalance() {
        val current = dao.getSettingsSnapshot() ?: AppSettingsEntity(seedInitialized = true)
        dao.upsertSettings(
            current.copy(
                hideBalance = !current.hideBalance,
                updatedAt = System.currentTimeMillis()
            )
        )
    }

    suspend fun setAutoRemainderForReward(enabled: Boolean) {
        val current = dao.getSettingsSnapshot() ?: AppSettingsEntity(seedInitialized = true)
        dao.upsertSettings(
            current.copy(
                autoRemainderForReward = enabled,
                updatedAt = System.currentTimeMillis()
            )
        )
    }

    /**
     * Completely deletes all dummy/user transactions, allocations, custom pockets,
     * zeroes all default pocket balances, and resets budget prefs inside SQL.
     */
    suspend fun resetAllDataToCleanState() {
        val defaultEmptyPockets = createDefaultPockets(withInitialBalances = false)
        dao.replaceAllData(defaultEmptyPockets, emptyList(), emptyList())
        dao.deleteAllPocketBankRules()
        val current = dao.getSettingsSnapshot() ?: AppSettingsEntity()
        dao.upsertSettings(
            current.copy(
                hideBalance = false,
                autoRemainderForReward = true,
                seedInitialized = true,
                updatedAt = System.currentTimeMillis()
            )
        )
    }

    suspend fun getExportJson(): String {
        val p = dao.getPocketsSnapshot()
        val t = dao.getTransactionsWithAllocationsSnapshot()
        return BudgetingEngine.buildBackupJson(p, t)
    }

    suspend fun getExportCsv(): String {
        val p = dao.getPocketsSnapshot()
        val t = dao.getTransactionsWithAllocationsSnapshot()
        return BudgetingEngine.buildTransactionsCsv(p, t)
    }

    /**
     * User's 5 Bank Accounts pre-populated with verified late-2026 Indonesian interest rates (p.a.):
     * - Superbank: Tabungan/Saku 5,00%, Deposito 7,50%, Celengan 10,00% (JUARA BUNGA TERTINGGI)
     * - SeaBank: Tabungan cair harian 3,50%, Deposito s.d. 6,00%
     * - Bank Jago: Kantong Nabung 3,25%, Kantong Terkunci 4,00%, Deposito s.d. 6,50%
     * - blu by BCA Digital: bluSaving 3,25%, bluDeposit s.d. 5,50% (tanpa penalti)
     * - BRI BritAma: Tabungan 0,70% (tier Rp1jt–50jt)
     */
    private fun createDefaultBankAccounts(): List<BankAccountEntity> {
        return listOf(
            BankAccountEntity(
                id = "superbank",
                bankName = "Superbank",
                shortCode = "SUPER",
                savingsRatePct = 5.00,
                depositRatePct = 7.50,
                specialRateNote = "Saku 5,0% • Deposito 7,5% • Celengan 10% p.a.",
                roleLabel = "Tabungan & Dana Darurat Inti",
                accountHint = "•••• 5010",
                primaryColorHex = 0xFF0A3D2E,
                secondaryColorHex = 0xFF157A4B,
                accentColorHex = 0xFFC6FF2E,
                isActive = true,
                sortOrder = 1
            ),
            BankAccountEntity(
                id = "seabank",
                bankName = "SeaBank",
                shortCode = "SEA",
                savingsRatePct = 3.50,
                depositRatePct = 6.00,
                specialRateNote = "Bunga cair harian 3,5% • Gratis transfer 100x/bln",
                roleLabel = "Dana Darurat Likuid 24/7",
                accountHint = "•••• 3508",
                primaryColorHex = 0xFFC2410C,
                secondaryColorHex = 0xFFF97316,
                accentColorHex = 0xFFFDE047,
                isActive = true,
                sortOrder = 2
            ),
            BankAccountEntity(
                id = "jago",
                bankName = "Bank Jago",
                shortCode = "JAGO",
                savingsRatePct = 3.25,
                depositRatePct = 5.75,
                specialRateNote = "Kantong Nabung 3,25% • Kantong Terkunci 4% • Auto-debit",
                roleLabel = "Tagihan Wajib & Harian",
                accountHint = "•••• 4092",
                primaryColorHex = 0xFF2B1B0E,
                secondaryColorHex = 0xFFB45309,
                accentColorHex = 0xFFFBBF24,
                isActive = true,
                sortOrder = 3
            ),
            BankAccountEntity(
                id = "blu",
                bankName = "blu by BCA Digital",
                shortCode = "BLU",
                savingsRatePct = 3.25,
                depositRatePct = 5.50,
                specialRateNote = "bluSaving 3,25% • bluDeposit 5,5% cair tanpa penalti",
                roleLabel = "Self-Reward & Ekosistem BCA",
                accountHint = "•••• 7731",
                primaryColorHex = 0xFF064E63,
                secondaryColorHex = 0xFF0EA5E9,
                accentColorHex = 0xFF67E8F9,
                isActive = true,
                sortOrder = 4
            ),
            BankAccountEntity(
                id = "bri",
                bankName = "BRI (BritAma)",
                shortCode = "BRI",
                savingsRatePct = 0.70,
                depositRatePct = 2.50,
                specialRateNote = "BritAma 0,70% • ATM & BRILink terluas se-Indonesia",
                roleLabel = "Hub Terima Klien & Tarik Tunai",
                accountHint = "•••• 1945",
                primaryColorHex = 0xFF002B5C,
                secondaryColorHex = 0xFF005AA7,
                accentColorHex = 0xFFFB923C,
                isActive = true,
                sortOrder = 5
            )
        )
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

    private fun createSeedDataset(): Triple<List<PocketEntity>, List<TransactionEntity>, List<TransactionAllocationEntity>> {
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
        val lastMonthIncomeDate = dateOffset(1, 14)
        val twoMonthsAgoDate = dateOffset(2, 18)
        val threeMonthsAgoDate = dateOffset(3, 21)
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
                note = "Audit komponen UI & dokumentasi"
            )
        )

        val allocations = buildList {
            fun addSet(txId: String, bpjs: Long, internet: Long, daily: Long, emergency: Long, savings: Long, reward: Long) {
                add(TransactionAllocationEntity(transactionId = txId, pocketId = BudgetingEngine.POCKET_BPJS, pocketName = "BPJS Kesehatan", amount = bpjs, stage = 1, percentageApplied = 0))
                add(TransactionAllocationEntity(transactionId = txId, pocketId = BudgetingEngine.POCKET_INTERNET, pocketName = "Internet & WiFi", amount = internet, stage = 1, percentageApplied = 0))
                add(TransactionAllocationEntity(transactionId = txId, pocketId = BudgetingEngine.POCKET_DAILY, pocketName = "Kebutuhan Harian", amount = daily, stage = 2, percentageApplied = 45))
                add(TransactionAllocationEntity(transactionId = txId, pocketId = BudgetingEngine.POCKET_EMERGENCY, pocketName = "Dana Darurat", amount = emergency, stage = 2, percentageApplied = 20))
                add(TransactionAllocationEntity(transactionId = txId, pocketId = BudgetingEngine.POCKET_SAVINGS, pocketName = "Tabungan / Investasi", amount = savings, stage = 2, percentageApplied = 20))
                add(TransactionAllocationEntity(transactionId = txId, pocketId = BudgetingEngine.POCKET_REWARD, pocketName = "Self-Reward", amount = reward, stage = 2, percentageApplied = 15))
            }
            addSet("seed_tx_income_cur", 150_000L, 200_000L, 1_102_500L, 490_000L, 490_000L, 367_500L)
            addSet("seed_tx_income_m1", 150_000L, 350_000L, 3_150_000L, 1_400_000L, 1_400_000L, 1_050_000L)
            addSet("seed_tx_income_m2", 150_000L, 350_000L, 2_565_000L, 1_140_000L, 1_140_000L, 855_000L)
            addSet("seed_tx_income_m3", 150_000L, 350_000L, 1_935_000L, 860_000L, 860_000L, 645_000L)
        }

        return Triple(pockets, transactions, allocations)
    }
}
