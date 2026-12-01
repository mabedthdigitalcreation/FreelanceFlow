package com.example.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.AllocationRecord
import com.example.data.FreelanceFlowRepository
import com.example.data.PaymentStatus
import com.example.data.PocketEntity
import com.example.data.PocketType
import com.example.data.TransactionEntity
import com.example.data.TransactionType
import com.example.data.UserPreferencesRepository
import com.example.data.UserPrefs
import com.example.domain.AllocationPreviewResult
import com.example.domain.BudgetingEngine
import com.example.domain.FixedBillStatus
import com.example.domain.RunwayHealth
import com.example.domain.RunwayInfo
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
    val transactions: List<TransactionEntity> = emptyList(),
    val userPrefs: UserPrefs = UserPrefs(),
    val currentMonthKey: String = currentYearMonth(),
    val currentMonthDisplay: String = formatMonthFull(currentYearMonth()),
    val totalBalance: Long = 0L,
    val incomeThisMonth: Long = 0L,
    val expenseThisMonth: Long = 0L,
    val fixedBillStatuses: List<FixedBillStatus> = emptyList(),
    val runwayInfo: RunwayInfo = RunwayInfo(
        months = 0.0,
        emergencyBalance = 0L,
        monthlyDailyNeedBasis = 3_000_000L,
        isUsingHistoricalAverage = false,
        health = RunwayHealth.CRITICAL
    ),
    val monthlyIncomeTrend: List<MonthlyBarPoint> = emptyList()
)

class FreelanceFlowViewModel(
    private val repository: FreelanceFlowRepository,
    private val prefsRepository: UserPreferencesRepository
) : ViewModel() {

    private val _events = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val events: SharedFlow<String> = _events.asSharedFlow()

    val uiState: StateFlow<FreelanceFlowUiState> = combine(
        repository.pockets,
        repository.transactions,
        prefsRepository.userPrefs
    ) { pockets, transactions, prefs ->
        val ym = currentYearMonth()
        val totalBalance = pockets.sumOf { it.balance }
        val incomeThisMonth = transactions
            .filter { it.yearMonth == ym && it.transactionType() == TransactionType.INCOME }
            .sumOf { it.amount }
        val expenseThisMonth = transactions
            .filter { it.yearMonth == ym && it.transactionType() == TransactionType.EXPENSE }
            .sumOf { it.amount }
        val fixedStatuses = BudgetingEngine.buildFixedBillStatuses(pockets, transactions, ym)
        val runway = BudgetingEngine.calculateRunway(pockets, transactions)

        val months6 = lastNYearMonths(6)
        val incomeByMonth = transactions
            .filter { it.transactionType() == TransactionType.INCOME }
            .groupBy { it.yearMonth }
            .mapValues { (_, list) -> list.sumOf { it.amount } }
        val trend = months6.map { m ->
            MonthlyBarPoint(
                yearMonth = m,
                label = formatMonthLabel(m),
                amount = incomeByMonth[m] ?: 0L
            )
        }

        FreelanceFlowUiState(
            isLoading = false,
            pockets = pockets,
            transactions = transactions,
            userPrefs = prefs,
            currentMonthKey = ym,
            currentMonthDisplay = formatMonthFull(ym),
            totalBalance = totalBalance,
            incomeThisMonth = incomeThisMonth,
            expenseThisMonth = expenseThisMonth,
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
            val initialized = prefsRepository.isSeedInitialized()
            repository.ensureSeeded(alreadyInitialized = initialized)
            if (!initialized) {
                prefsRepository.markSeedInitialized()
            }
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
            autoRemainderForReward = state.userPrefs.autoRemainderForReward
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
            _events.tryEmit("Pendapatan \"$projectTitle\" berhasil dialokasikan ke kantong!")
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
            _events.tryEmit("Pengeluaran \"$title\" berhasil dicatat.")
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

    fun saveBudgetSettings(
        updatedPockets: List<PocketEntity>,
        autoRemainderForReward: Boolean
    ) {
        viewModelScope.launch {
            repository.updatePockets(updatedPockets)
            prefsRepository.setAutoRemainderForReward(autoRemainderForReward)
            _events.tryEmit("Pengaturan anggaran & target berhasil disimpan.")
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

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch {
            prefsRepository.setThemeMode(mode)
        }
    }

    fun toggleQuickTheme(currentlyDark: Boolean) {
        setThemeMode(if (currentlyDark) ThemeMode.LIGHT else ThemeMode.DARK)
    }

    fun toggleHideBalance() {
        viewModelScope.launch {
            prefsRepository.toggleHideBalance()
        }
    }

    fun resetAllData() {
        viewModelScope.launch {
            repository.resetAllDataToCleanState()
            prefsRepository.resetBudgetPrefs()
            _events.tryEmit("Semua data & data dummy berhasil dihapus. Saldo kembali ke Rp0.")
        }
    }

    suspend fun generateJsonBackup(): String = repository.getExportJson()

    suspend fun generateCsvExport(): String = repository.getExportCsv()

    fun notifyMessage(msg: String) {
        _events.tryEmit(msg)
    }

    class Factory(
        private val repository: FreelanceFlowRepository,
        private val prefsRepository: UserPreferencesRepository
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return FreelanceFlowViewModel(repository, prefsRepository) as T
        }
    }
}
