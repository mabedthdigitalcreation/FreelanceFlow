package com.example.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.AllocationRecord
import com.example.data.AppSettingsEntity
import com.example.data.BankAccountEntity
import com.example.data.FreelanceFlowRepository
import com.example.data.PaymentStatus
import com.example.data.PocketBankRuleEntity
import com.example.data.PocketEntity
import com.example.data.PocketType
import com.example.data.SqlDatabaseStats
import com.example.data.TransactionType
import com.example.data.TransactionWithAllocations
import com.example.domain.AllocationPreviewResult
import com.example.domain.BankWalletPlan
import com.example.domain.BudgetingEngine
import com.example.domain.FixedBillStatus
import com.example.domain.RunwayHealth
import com.example.domain.RunwayInfo
import com.example.domain.SmartBankAllocationEngine
import com.example.ui.theme.ThemeMode
import com.example.util.currentYearMonth
import com.example.util.formatMonthFull
import com.example.util.formatMonthLabel
import com.example.util.lastNYearMonths
import com.example.util.toYearMonth
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class MonthlyBarPoint(
    val yearMonth: String,
    val label: String,
    val amount: Long
)

data class FreelanceFlowUiState(
    val isLoading: Boolean = true,
    val pockets: List<PocketEntity> = emptyList(),
    val bankAccounts: List<BankAccountEntity> = emptyList(),
    val pocketBankRules: List<PocketBankRuleEntity> = emptyList(),
    val bankWalletPlan: BankWalletPlan = BankWalletPlan(),
    val transactions: List<TransactionWithAllocations> = emptyList(),
    val settings: AppSettingsEntity = AppSettingsEntity(),
    val sqlStats: SqlDatabaseStats = SqlDatabaseStats(),
    val currentMonthKey: String = currentYearMonth(),
    val currentMonthDisplay: String = formatMonthFull(currentYearMonth()),
    val totalBalance: Long = 0L,
    val incomeThisMonth: Long = 0L,
    val expenseThisMonth: Long = 0L,
    val averageMonthlyIncome: Long = 0L,
    val savingsRatePercent: Int = 0,
    val fixedBillStatuses: List<FixedBillStatus> = emptyList(),
    val runwayInfo: RunwayInfo = RunwayInfo(
        months = 0.0,
        emergencyBalance = 0L,
        monthlyDailyNeedBasis = 3_000_000L,
        isUsingHistoricalAverage = false,
        health = RunwayHealth.CRITICAL
    ),
    val monthlyIncomeTrend: List<MonthlyBarPoint> = emptyList()
) {
    val themeMode: ThemeMode get() = settings.themeModeEnum()
    val hideBalance: Boolean get() = settings.hideBalance
    val autoRemainderForReward: Boolean get() = settings.autoRemainderForReward
}

class FreelanceFlowViewModel(
    private val repository: FreelanceFlowRepository
) : ViewModel() {

    private val _events = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val events: SharedFlow<String> = _events.asSharedFlow()

    val uiState: StateFlow<FreelanceFlowUiState> = combine(
        combine(
            repository.pockets,
            repository.transactions,
            repository.settings
        ) { pockets, transactions, settings -> Triple(pockets, transactions, settings) },
        combine(
            repository.allocationCount,
            repository.bankAccounts,
            repository.pocketBankRules
        ) { allocCount, banks, bankRules -> Triple(allocCount, banks, bankRules) }
    ) { (pockets, transactions, settings), (allocCount, banks, bankRules) ->
        val ym = currentYearMonth()
        val totalBalance = pockets.sumOf { it.balance }
        val incomeThisMonth = transactions
            .filter { it.transaction.yearMonth == ym && it.transaction.transactionType() == TransactionType.INCOME }
            .sumOf { it.transaction.amount }
        val expenseThisMonth = transactions
            .filter { it.transaction.yearMonth == ym && it.transaction.transactionType() == TransactionType.EXPENSE }
            .sumOf { it.transaction.amount }

        val fixedStatuses = BudgetingEngine.buildFixedBillStatuses(pockets, transactions, ym)
        val runway = BudgetingEngine.calculateRunway(pockets, transactions)
        val walletPlan = SmartBankAllocationEngine.computeWalletPlan(pockets, banks, bankRules)

        val months6 = lastNYearMonths(6)
        val incomeByMonth = transactions
            .filter { it.transaction.transactionType() == TransactionType.INCOME }
            .groupBy { it.transaction.yearMonth }
            .mapValues { (_, list) -> list.sumOf { it.transaction.amount } }
        val trend = months6.map { m ->
            MonthlyBarPoint(
                yearMonth = m,
                label = formatMonthLabel(m),
                amount = incomeByMonth[m] ?: 0L
            )
        }

        val activeIncomeMonths = incomeByMonth.values.filter { it > 0L }
        val avgIncome = if (activeIncomeMonths.isNotEmpty()) {
            activeIncomeMonths.sum() / activeIncomeMonths.size
        } else 0L

        val emergencyAndSavingsBalance = pockets
            .filter { it.id == BudgetingEngine.POCKET_EMERGENCY || it.id == BudgetingEngine.POCKET_SAVINGS }
            .sumOf { it.balance.coerceAtLeast(0L) }
        val savingsRate = if (totalBalance > 0L) {
            ((emergencyAndSavingsBalance * 100L) / totalBalance).toInt().coerceIn(0, 100)
        } else 0

        FreelanceFlowUiState(
            isLoading = false,
            pockets = pockets,
            bankAccounts = banks,
            pocketBankRules = bankRules,
            bankWalletPlan = walletPlan,
            transactions = transactions,
            settings = settings,
            sqlStats = SqlDatabaseStats(
                pocketCount = pockets.size,
                transactionCount = transactions.size,
                allocationCount = allocCount,
                bankCount = banks.size,
                settingsCount = 1
            ),
            currentMonthKey = ym,
            currentMonthDisplay = formatMonthFull(ym),
            totalBalance = totalBalance,
            incomeThisMonth = incomeThisMonth,
            expenseThisMonth = expenseThisMonth,
            averageMonthlyIncome = avgIncome,
            savingsRatePercent = savingsRate,
            fixedBillStatuses = fixedStatuses,
            runwayInfo = runway,
            monthlyIncomeTrend = trend
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = FreelanceFlowUiState()
    )

    init {
        viewModelScope.launch {
            repository.ensureInitialized()
        }
    }

    fun computeAllocationPreview(
        incomeAmount: Long,
        dateMillis: Long,
        manualOverrides: Map<String, Long>
    ): AllocationPreviewResult {
        val state = uiState.value
        val targetYm = toYearMonth(dateMillis)
        val paidFixed = BudgetingEngine.calculateFixedBillsPaidInMonth(
            pockets = state.pockets,
            transactions = state.transactions,
            yearMonth = targetYm
        )
        return BudgetingEngine.calculateSmartAllocation(
            incomeAmount = incomeAmount,
            pockets = state.pockets,
            paidFixedBillsThisMonth = paidFixed,
            manualOverrides = manualOverrides,
            autoRemainderForReward = state.autoRemainderForReward
        )
    }

    fun recordIncome(
        projectTitle: String,
        amount: Long,
        dateMillis: Long,
        status: PaymentStatus,
        preview: AllocationPreviewResult,
        note: String = ""
    ) {
        if (projectTitle.isBlank() || amount <= 0L || !preview.isBalanced) return
        viewModelScope.launch {
            val records: List<AllocationRecord> = BudgetingEngine.toAllocationRecords(preview)
            repository.recordIncome(
                projectTitle = projectTitle,
                amount = amount,
                dateMillis = dateMillis,
                status = status,
                allocations = records,
                note = note
            )
            _events.tryEmit("Pendapatan \"$projectTitle\" tersimpan di SQL & terbagi otomatis!")
        }
    }

    fun recordExpense(
        pocketId: String,
        title: String,
        amount: Long,
        dateMillis: Long,
        note: String = ""
    ) {
        if (title.isBlank() || amount <= 0L) return
        viewModelScope.launch {
            repository.recordExpense(
                pocketId = pocketId,
                title = title,
                amount = amount,
                dateMillis = dateMillis,
                note = note
            )
            _events.tryEmit("Pengeluaran \"$title\" dicatat ke database SQL.")
        }
    }

    fun recordTransfer(
        fromPocket: PocketEntity,
        toPocket: PocketEntity,
        amount: Long,
        note: String = ""
    ) {
        if (fromPocket.id == toPocket.id || amount <= 0L || amount > fromPocket.balance) return
        viewModelScope.launch {
            repository.recordTransfer(
                fromPocketId = fromPocket.id,
                toPocketId = toPocket.id,
                fromPocketName = fromPocket.name,
                toPocketName = toPocket.name,
                amount = amount,
                dateMillis = System.currentTimeMillis(),
                note = note
            )
            _events.tryEmit("Transfer ke ${toPocket.name} berhasil.")
        }
    }

    fun deleteTransaction(entry: TransactionWithAllocations) {
        viewModelScope.launch {
            repository.deleteTransaction(entry.transaction.id)
            _events.tryEmit("Transaksi \"${entry.transaction.title}\" dihapus & saldo disesuaikan.")
        }
    }

    fun saveBudgetSettings(
        updatedPockets: List<PocketEntity>,
        autoRemainderForReward: Boolean
    ) {
        viewModelScope.launch {
            repository.updatePockets(updatedPockets)
            repository.setAutoRemainderForReward(autoRemainderForReward)
            _events.tryEmit("Pengaturan anggaran & target tersimpan di SQL.")
        }
    }

    fun addCustomPocket(
        name: String,
        type: PocketType,
        monthlyTarget: Long,
        percentage: Int,
        iconKey: String,
        colorHex: Long
    ) {
        if (name.isBlank()) return
        viewModelScope.launch {
            repository.addCustomPocket(
                name = name,
                type = type,
                monthlyTarget = monthlyTarget,
                percentage = percentage,
                iconKey = iconKey,
                colorHex = colorHex
            )
            _events.tryEmit("Kantong \"$name\" ditambahkan.")
        }
    }

    fun deleteCustomPocket(pocket: PocketEntity) {
        if (pocket.isDefault) return
        viewModelScope.launch {
            repository.deleteCustomPocket(pocket.id)
            _events.tryEmit("Kantong \"${pocket.name}\" dihapus.")
        }
    }

    fun addFixedBill(
        name: String,
        monthlyTarget: Long,
        iconKey: String,
        colorHex: Long
    ) {
        if (name.isBlank() || monthlyTarget <= 0L) return
        viewModelScope.launch {
            repository.addCustomPocket(
                name = name,
                type = PocketType.FIXED_BILL,
                monthlyTarget = monthlyTarget,
                percentage = 0,
                iconKey = iconKey,
                colorHex = colorHex
            )
            _events.tryEmit("Tagihan wajib \"$name\" berhasil ditambahkan ke SQL.")
        }
    }

    fun updateFixedBill(
        pocket: PocketEntity,
        name: String,
        monthlyTarget: Long,
        iconKey: String,
        colorHex: Long
    ) {
        if (name.isBlank() || monthlyTarget <= 0L) return
        viewModelScope.launch {
            repository.updateFixedBill(
                pocket = pocket,
                name = name,
                monthlyTarget = monthlyTarget,
                iconKey = iconKey,
                colorHex = colorHex
            )
            _events.tryEmit("Tagihan wajib \"$name\" diperbarui di SQL.")
        }
    }

    fun deleteFixedBill(pocket: PocketEntity) {
        if (pocket.pocketType() != PocketType.FIXED_BILL) return
        viewModelScope.launch {
            repository.deleteFixedBill(pocket.id)
            _events.tryEmit("Tagihan wajib \"${pocket.name}\" dihapus dari SQL.")
        }
    }

    fun updateBankAccount(
        bank: BankAccountEntity,
        savingsRatePct: Double,
        depositRatePct: Double,
        accountHint: String,
        isActive: Boolean
    ) {
        viewModelScope.launch {
            repository.updateBankAccount(
                bank = bank,
                savingsRatePct = savingsRatePct,
                depositRatePct = depositRatePct,
                accountHint = accountHint,
                isActive = isActive
            )
            _events.tryEmit("Suku bunga & pengaturan ${bank.bankName} diperbarui di SQL.")
        }
    }

    fun resetBankRatesToDefaults() {
        viewModelScope.launch {
            repository.resetBankRatesToDefaults()
            _events.tryEmit("Suku bunga 5 bank dikembalikan ke data riset terbaru.")
        }
    }

    fun savePocketBankRules(rules: List<PocketBankRuleEntity>) {
        viewModelScope.launch {
            repository.savePocketBankRules(rules)
            _events.tryEmit("Pengaturan alokasi Dompet Bank tersimpan di SQL!")
        }
    }

    fun resetPocketBankRulesToSmartDefaults() {
        viewModelScope.launch {
            repository.resetPocketBankRulesToSmartDefaults()
            _events.tryEmit("Alokasi Dompet Bank dikembalikan ke rekomendasi cerdas otomatis.")
        }
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch {
            repository.setThemeMode(mode)
        }
    }

    fun toggleQuickTheme(currentlyDark: Boolean) {
        setThemeMode(if (currentlyDark) ThemeMode.LIGHT else ThemeMode.DARK)
    }

    fun toggleHideBalance() {
        viewModelScope.launch {
            repository.toggleHideBalance()
        }
    }

    fun resetAllData() {
        viewModelScope.launch {
            repository.resetAllDataToCleanState()
            _events.tryEmit("Semua data & data dummy berhasil dihapus. Saldo kembali ke Rp0.")
        }
    }

    suspend fun generateJsonBackup(): String = repository.getExportJson()

    suspend fun generateCsvExport(): String = repository.getExportCsv()

    fun notifyMessage(msg: String) {
        _events.tryEmit(msg)
    }

    class Factory(
        private val repository: FreelanceFlowRepository
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return FreelanceFlowViewModel(repository) as T
        }
    }
}
