package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.AddCircleOutline
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.AddCircle
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.History
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.AppDatabase
import com.example.data.FreelanceFlowRepository
import com.example.data.UserPreferencesRepository
import com.example.ui.FreelanceFlowViewModel
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.HistoryAnalyticsScreen
import com.example.ui.screens.InputIncomeScreen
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
    HISTORY(R.string.nav_history, Icons.Rounded.History, Icons.Outlined.History, "nav_history")
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val db = AppDatabase.getInstance(applicationContext)
        val repository = FreelanceFlowRepository(db.freelanceFlowDao())
        val prefsRepository = UserPreferencesRepository(applicationContext)
        val factory = FreelanceFlowViewModel.Factory(repository, prefsRepository)

        setContent {
            val viewModel: FreelanceFlowViewModel = viewModel(factory = factory)
            FreelanceFlowApp(viewModel = viewModel)
        }
    }
}

@Composable
fun FreelanceFlowApp(viewModel: FreelanceFlowViewModel) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    val systemDark = isSystemInDarkTheme()
    val isDark = when (state.userPrefs.themeMode) {
        ThemeMode.SYSTEM -> systemDark
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }

    var currentTab by rememberSaveable { mutableStateOf(MainTab.DASHBOARD) }
    var showSettings by rememberSaveable { mutableStateOf(false) }
    var openAddPocketOnSettings by remember { mutableStateOf(false) }
    var openExpenseSignal by remember { mutableIntStateOf(0) }

    // SAF zero-permission document exporters for JSON & CSV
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

    FreelanceFlowTheme(themeMode = state.userPrefs.themeMode) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useNavRail = maxWidth >= 600.dp

            Scaffold(
                modifier = Modifier.fillMaxSize(),
                containerColor = MaterialTheme.colorScheme.background,
                contentWindowInsets = WindowInsets.safeDrawing,
                snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                bottomBar = {
                    if (!showSettings && !useNavRail) {
                        NavigationBar(
                            containerColor = MaterialTheme.colorScheme.surface,
                            tonalElevation = 0.dp
                        ) {
                            MainTab.entries.forEach { tab ->
                                val selected = currentTab == tab
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { currentTab = tab },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                            contentDescription = stringResource(tab.labelRes)
                                        )
                                    },
                                    label = {
                                        Text(
                                            text = stringResource(tab.labelRes),
                                            maxLines = 1
                                        )
                                    },
                                    modifier = Modifier.testTag(tab.testTag)
                                )
                            }
                        }
                    }
                }
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    if (!showSettings && useNavRail) {
                        NavigationRail(
                            containerColor = MaterialTheme.colorScheme.surface,
                            modifier = Modifier.fillMaxHeight()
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
                                onExportJson = { jsonExportLauncher.launch("FreelanceFlow_backup.json") },
                                onExportCsv = { csvExportLauncher.launch("FreelanceFlow_transaksi.csv") },
                                onResetAllData = viewModel::resetAllData,
                                modifier = constrainedModifier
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
                                        onNavigateToHistory = { currentTab = MainTab.HISTORY },
                                        onQuickExpense = {
                                            currentTab = MainTab.POCKETS
                                            openExpenseSignal += 1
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
                                        onRecordExpense = viewModel::recordExpense,
                                        onRecordTransfer = viewModel::recordTransfer,
                                        onOpenSettingsForAddPocket = {
                                            openAddPocketOnSettings = true
                                            showSettings = true
                                        },
                                        modifier = constrainedModifier
                                    )

                                    MainTab.HISTORY -> HistoryAnalyticsScreen(
                                        state = state,
                                        onExportJson = { jsonExportLauncher.launch("FreelanceFlow_backup.json") },
                                        onExportCsv = { csvExportLauncher.launch("FreelanceFlow_transaksi.csv") },
                                        modifier = constrainedModifier
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
