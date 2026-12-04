package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.AddCircleOutline
import androidx.compose.material.icons.outlined.CandlestickChart
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.Insights
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.AddCircle
import androidx.compose.material.icons.rounded.CandlestickChart
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.Insights
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ai.InvestmentAiAgent
import com.example.ai.configureAppCheck
import com.example.data.AppDatabase
import com.example.data.FreelanceFlowRepository
import com.example.data.InvestmentMarketRepository
import com.example.ui.FreelanceFlowViewModel
import com.example.ui.InvestmentViewModel
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.HistoryAnalyticsScreen
import com.example.ui.screens.InputIncomeScreen
import com.example.ui.screens.InvestScreen
import com.example.ui.screens.PocketsScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.FreelanceFlowTheme
import com.example.ui.theme.ThemeMode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class MainTab(
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
) {
    DASHBOARD(R.string.nav_dashboard, Icons.Rounded.Dashboard, Icons.Outlined.Dashboard, "nav_dashboard"),
    INPUT_INCOME(R.string.nav_income, Icons.Rounded.AddCircle, Icons.Outlined.AddCircleOutline, "nav_input_income"),
    POCKETS(R.string.nav_pockets, Icons.Rounded.AccountBalanceWallet, Icons.Outlined.AccountBalanceWallet, "nav_pockets"),
    INVEST(R.string.nav_invest, Icons.Rounded.CandlestickChart, Icons.Outlined.CandlestickChart, "nav_invest"),
    HISTORY(R.string.nav_history, Icons.Rounded.Insights, Icons.Outlined.Insights, "nav_history")
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // STEP 1: Configure Firebase App Check with launch intent before any UI, ViewModels, or Firebase ops
        configureAppCheck(this, intent)

        enableEdgeToEdge()

        val db = AppDatabase.getInstance(applicationContext)
        val repository = FreelanceFlowRepository(db.freelanceFlowDao())
        val budgetFactory = FreelanceFlowViewModel.Factory(repository)
        val investFactory = InvestmentViewModel.Factory(
            marketRepository = InvestmentMarketRepository(),
            aiAgent = InvestmentAiAgent()
        )

        setContent {
            val viewModel: FreelanceFlowViewModel = viewModel(factory = budgetFactory)
            val investViewModel: InvestmentViewModel = viewModel(factory = investFactory)
            FreelanceFlowApp(
                viewModel = viewModel,
                investViewModel = investViewModel
            )
        }
    }
}

@Composable
fun FreelanceFlowApp(
    viewModel: FreelanceFlowViewModel,
    investViewModel: InvestmentViewModel
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val investState by investViewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    val systemDark = isSystemInDarkTheme()
    val isDark = when (state.themeMode) {
        ThemeMode.SYSTEM -> systemDark
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }

    var currentTab by rememberSaveable { mutableStateOf(MainTab.DASHBOARD) }
    var showSettings by rememberSaveable { mutableStateOf(false) }
    var openAddPocketOnSettings by remember { mutableStateOf(false) }
    var openExpenseSignal by remember { mutableIntStateOf(0) }
    var preselectedExpensePocketId by remember { mutableStateOf<String?>(null) }
    var openTransferSignal by remember { mutableIntStateOf(0) }
    var openBankWalletSignal by remember { mutableIntStateOf(0) }

    val jsonExportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val ok = withContext(Dispatchers.IO) {
                    runCatching {
                        val content = viewModel.generateJsonBackup()
                        context.contentResolver.openOutputStream(uri)?.use { os ->
                            os.write(content.toByteArray(Charsets.UTF_8))
                        }
                    }.isSuccess
                }
                viewModel.notifyMessage(
                    if (ok) "Backup JSON berhasil disimpan!" else "Gagal menyimpan file JSON."
                )
            }
        }
    }

    val csvExportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val ok = withContext(Dispatchers.IO) {
                    runCatching {
                        val content = viewModel.generateCsvExport()
                        context.contentResolver.openOutputStream(uri)?.use { os ->
                            os.write(content.toByteArray(Charsets.UTF_8))
                        }
                    }.isSuccess
                }
                viewModel.notifyMessage(
                    if (ok) "Data CSV berhasil diekspor!" else "Gagal menyimpan file CSV."
                )
            }
        }
    }

    LaunchedEffect(Unit) {
        viewModel.events.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    FreelanceFlowTheme(themeMode = state.themeMode) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useNavRail = maxWidth >= 600.dp

            Scaffold(
                modifier = Modifier.fillMaxSize(),
                containerColor = MaterialTheme.colorScheme.background,
                contentWindowInsets = WindowInsets.statusBars,
                snackbarHost = {
                    SnackbarHost(
                        hostState = snackbarHostState,
                        modifier = Modifier
                            .windowInsetsPadding(WindowInsets.navigationBars)
                            .padding(bottom = if (!showSettings && !useNavRail) 84.dp else 12.dp)
                    )
                }
            ) { innerPadding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    Row(modifier = Modifier.fillMaxSize()) {
                        if (!showSettings && useNavRail) {
                            NavigationRail(
                                containerColor = MaterialTheme.colorScheme.surface,
                                modifier = Modifier
                                    .fillMaxHeight()
                                    .windowInsetsPadding(WindowInsets.navigationBars)
                            ) {
                                MainTab.entries.forEach { tab ->
                                    val selected = currentTab == tab
                                    NavigationRailItem(
                                        selected = selected,
                                        onClick = { currentTab = tab },
                                        icon = {
                                            Icon(
                                                imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                                contentDescription = stringResource(tab.labelRes)
                                            )
                                        },
                                        label = { Text(stringResource(tab.labelRes)) },
                                        modifier = Modifier.testTag(tab.testTag)
                                    )
                                }
                            }
                        }

                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.TopCenter
                        ) {
                            val constrainedModifier = Modifier
                                .fillMaxSize()
                                .widthIn(max = 840.dp)

                            if (showSettings) {
                                SettingsScreen(
                                    state = state,
                                    openAddPocketInitially = openAddPocketOnSettings,
                                    onBack = {
                                        showSettings = false
                                        openAddPocketOnSettings = false
                                    },
                                    onSetThemeMode = viewModel::setThemeMode,
                                    onSaveBudgetSettings = viewModel::saveBudgetSettings,
                                    onAddCustomPocket = viewModel::addCustomPocket,
                                    onDeleteCustomPocket = viewModel::deleteCustomPocket,
                                    onAddFixedBill = viewModel::addFixedBill,
                                    onUpdateFixedBill = viewModel::updateFixedBill,
                                    onDeleteFixedBill = viewModel::deleteFixedBill,
                                    onSavePocketBankRules = viewModel::savePocketBankRules,
                                    onResetPocketBankRules = viewModel::resetPocketBankRulesToSmartDefaults,
                                    onExportJson = { jsonExportLauncher.launch("FreelanceFlow_backup.json") },
                                    onExportCsv = { csvExportLauncher.launch("FreelanceFlow_transaksi.csv") },
                                    onResetAllData = viewModel::resetAllData,
                                    modifier = constrainedModifier.windowInsetsPadding(WindowInsets.navigationBars)
                                )
                            } else {
                                Crossfade(
                                    targetState = currentTab,
                                    label = "main_tab_transition"
                                ) { tab ->
                                    when (tab) {
                                        MainTab.DASHBOARD -> DashboardScreen(
                                            state = state,
                                            isDarkTheme = isDark,
                                            onToggleTheme = { viewModel.toggleQuickTheme(isDark) },
                                            onToggleHideBalance = viewModel::toggleHideBalance,
                                            onOpenSettings = {
                                                openAddPocketOnSettings = false
                                                showSettings = true
                                            },
                                            onNavigateToInputIncome = { currentTab = MainTab.INPUT_INCOME },
                                            onNavigateToPockets = { currentTab = MainTab.POCKETS },
                                            onOpenBankWallet = {
                                                currentTab = MainTab.POCKETS
                                                openBankWalletSignal += 1
                                            },
                                            onNavigateToHistory = { currentTab = MainTab.HISTORY },
                                            onQuickExpense = { pocketId ->
                                                preselectedExpensePocketId = pocketId
                                                currentTab = MainTab.POCKETS
                                                openExpenseSignal += 1
                                            },
                                            onQuickTransfer = {
                                                currentTab = MainTab.POCKETS
                                                openTransferSignal += 1
                                            },
                                            modifier = constrainedModifier
                                        )

                                        MainTab.INPUT_INCOME -> InputIncomeScreen(
                                            state = state,
                                            computePreview = viewModel::computeAllocationPreview,
                                            onSaveIncome = { title, amount, date, status, preview, note ->
                                                viewModel.recordIncome(title, amount, date, status, preview, note)
                                            },
                                            modifier = constrainedModifier
                                        )

                                        MainTab.POCKETS -> PocketsScreen(
                                            state = state,
                                            openExpenseSignal = openExpenseSignal,
                                            preselectedExpensePocketId = preselectedExpensePocketId,
                                            openTransferSignal = openTransferSignal,
                                            openBankWalletSignal = openBankWalletSignal,
                                            onRecordExpense = viewModel::recordExpense,
                                            onRecordTransfer = viewModel::recordTransfer,
                                            onOpenSettingsForAddPocket = {
                                                openAddPocketOnSettings = true
                                                showSettings = true
                                            },
                                            onAddFixedBill = viewModel::addFixedBill,
                                            onUpdateFixedBill = viewModel::updateFixedBill,
                                            onDeleteFixedBill = viewModel::deleteFixedBill,
                                            onUpdateBankAccount = viewModel::updateBankAccount,
                                            onResetBankRates = viewModel::resetBankRatesToDefaults,
                                            onSavePocketBankRules = viewModel::savePocketBankRules,
                                            onResetPocketBankRules = viewModel::resetPocketBankRulesToSmartDefaults,
                                            modifier = constrainedModifier
                                        )

                                        MainTab.INVEST -> InvestScreen(
                                            budgetState = state,
                                            investState = investState,
                                            onRefreshMarket = investViewModel::refreshMarketData,
                                            onSelectAsset = investViewModel::selectAsset,
                                            onRunAiAnalysis = investViewModel::analyzeSelectedAsset,
                                            onAskSpecialist = investViewModel::askSpecialistQuestion,
                                            modifier = constrainedModifier
                                        )

                                        MainTab.HISTORY -> HistoryAnalyticsScreen(
                                            state = state,
                                            onExportJson = { jsonExportLauncher.launch("FreelanceFlow_backup.json") },
                                            onExportCsv = { csvExportLauncher.launch("FreelanceFlow_transaksi.csv") },
                                            onDeleteTransaction = viewModel::deleteTransaction,
                                            modifier = constrainedModifier
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Floating Pill Navigation Dock (strictly respects system navigationBars insets)
                    if (!showSettings && !useNavRail) {
                        FloatingFintechNavDock(
                            currentTab = currentTab,
                            onSelectTab = { currentTab = it },
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .windowInsetsPadding(WindowInsets.navigationBars)
                                .padding(horizontal = 12.dp, vertical = 10.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun FloatingFintechNavDock(
    currentTab: MainTab,
    onSelectTab: (MainTab) -> Unit,
    modifier: Modifier = Modifier
) {
    val dockShape = RoundedCornerShape(30.dp)
    val surfaceColor = MaterialTheme.colorScheme.surface
    val isDarkSurface = MaterialTheme.colorScheme.background.red < 0.2f
    val lipColor = if (isDarkSurface) Color(0xFF020706) else MaterialTheme.colorScheme.outline.copy(alpha = 0.85f)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .widthIn(max = 460.dp)
    ) {
        // 3D Extruded Floating Dock Base Lip
        Surface(
            modifier = Modifier
                .matchParentSize()
                .padding(top = 5.dp)
                .shadow(
                    elevation = 20.dp,
                    shape = dockShape,
                    ambientColor = Color.Black.copy(alpha = 0.35f),
                    spotColor = Color.Black.copy(alpha = 0.4f)
                ),
            shape = dockShape,
            color = lipColor
        ) {}

        // Elevated 3D Dock Face
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 5.dp),
            shape = dockShape,
            color = surfaceColor.copy(alpha = 0.98f),
            border = BorderStroke(
                width = 1.2.dp,
                color = if (isDarkSurface) Color.White.copy(alpha = 0.16f) else Color.White.copy(alpha = 0.95f)
            )
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                MainTab.entries.forEach { tab ->
                    val selected = currentTab == tab
                    val bgColor by animateColorAsState(
                        targetValue = if (selected) MaterialTheme.colorScheme.primary else Color.Transparent,
                        animationSpec = spring(),
                        label = "dock_3d_bg"
                    )
                    val contentColor by animateColorAsState(
                        targetValue = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                        animationSpec = spring(),
                        label = "dock_3d_fg"
                    )

                    Surface(
                        shape = CircleShape,
                        color = bgColor,
                        border = if (selected) BorderStroke(1.dp, Color.White.copy(alpha = 0.35f)) else null,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 50.dp)
                            .then(
                                if (selected) Modifier.shadow(8.dp, CircleShape, ambientColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.55f))
                                else Modifier
                            )
                            .clip(CircleShape)
                            .clickable { onSelectTab(tab) }
                            .testTag(tab.testTag)
                    ) {
                        Column(
                            modifier = Modifier.padding(vertical = 6.dp, horizontal = 2.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                contentDescription = stringResource(tab.labelRes),
                                tint = contentColor,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = stringResource(tab.labelRes),
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                color = contentColor,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}
