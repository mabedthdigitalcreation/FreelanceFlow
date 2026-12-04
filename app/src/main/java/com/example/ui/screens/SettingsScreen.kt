package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.BrightnessAuto
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.ui.text.style.TextOverflow
import com.example.R
import com.example.data.PocketBankRuleEntity
import com.example.data.PocketEntity
import com.example.data.PocketType
import com.example.ui.FreelanceFlowUiState
import com.example.ui.components.AvailablePocketIcons
import com.example.ui.components.BankAllocationSettingsSheet
import com.example.ui.components.BarSegment
import com.example.ui.components.ConfirmDeleteFixedBillDialog
import com.example.ui.components.FintechCard
import com.example.ui.components.FixedBillEditorDialog
import com.example.ui.components.PocketIconBadge
import com.example.ui.components.RupiahAmountField
import com.example.ui.components.StackedAllocationBar
import com.example.ui.components.StatusPill
import com.example.ui.components.Tactile3DButton
import com.example.ui.components.pocketIconVector
import com.example.ui.theme.AvailablePocketColors
import com.example.ui.theme.Coral600
import com.example.ui.theme.Emerald500
import com.example.ui.theme.ThemeMode
import com.example.util.formatRupiah
import com.example.util.parseRupiahDigits
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    state: FreelanceFlowUiState,
    openAddPocketInitially: Boolean,
    onBack: () -> Unit,
    onSetThemeMode: (ThemeMode) -> Unit,
    onSaveBudgetSettings: (List<PocketEntity>, Boolean) -> Unit,
    onAddCustomPocket: (String, PocketType, Long, Int, String, Long) -> Unit,
    onDeleteCustomPocket: (PocketEntity) -> Unit,
    onAddFixedBill: (String, Long, String, Long) -> Unit,
    onUpdateFixedBill: (PocketEntity, String, Long, String, Long) -> Unit,
    onDeleteFixedBill: (PocketEntity) -> Unit,
    onSavePocketBankRules: (List<PocketBankRuleEntity>) -> Unit,
    onResetPocketBankRules: () -> Unit,
    onExportJson: () -> Unit,
    onExportCsv: () -> Unit,
    onResetAllData: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)

    val fixedPockets = remember(state.pockets) {
        state.pockets.filter { it.pocketType() == PocketType.FIXED_BILL }
    }
    val stage2Pockets = remember(state.pockets) {
        state.pockets.filter { it.pocketType() != PocketType.FIXED_BILL }
    }
    val remainderPocket = remember(stage2Pockets) {
        stage2Pockets.firstOrNull { it.pocketType() == PocketType.AUTO_REMAINDER }
    }

    var autoRemainder by remember(state.autoRemainderForReward) {
        mutableStateOf(state.autoRemainderForReward)
    }

    val targetDigitsMap = remember { mutableStateMapOf<String, String>() }
    val percentMap = remember { mutableStateMapOf<String, Int>() }

    LaunchedEffect(state.pockets) {
        targetDigitsMap.clear()
        percentMap.clear()
        state.pockets.forEach { p ->
            targetDigitsMap[p.id] = if (p.monthlyTarget > 0L) p.monthlyTarget.toString() else ""
            percentMap[p.id] = p.percentage
        }
    }

    var showAddPocketDialog by remember { mutableStateOf(openAddPocketInitially) }
    var showAddFixedBillDialog by remember { mutableStateOf(false) }
    var editingFixedBill by remember { mutableStateOf<PocketEntity?>(null) }
    var deletingFixedBill by remember { mutableStateOf<PocketEntity?>(null) }
    var showBankAllocationSheet by remember { mutableStateOf(false) }
    var showResetDialog by remember { mutableStateOf(false) }

    val otherStage2Sum = stage2Pockets
        .filter { !autoRemainder || it.id != remainderPocket?.id }
        .sumOf { percentMap[it.id] ?: it.percentage }
    val computedRemainderPct = (100 - otherStage2Sum).coerceAtLeast(0)
    val totalPercentage = if (autoRemainder && remainderPocket != null) {
        if (otherStage2Sum <= 100) 100 else otherStage2Sum
    } else {
        stage2Pockets.sumOf { percentMap[it.id] ?: it.percentage }
    }
    val isPercentageValid = totalPercentage == 100 && (!autoRemainder || otherStage2Sum <= 100)

    Column(modifier = modifier.fillMaxSize()) {
        TopAppBar(
            title = {
                Text(
                    text = stringResource(R.string.settings_title),
                    fontWeight = FontWeight.Bold
                )
            },
            navigationIcon = {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("settings_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = stringResource(R.string.cd_back)
                    )
                }
            },
            colors = TopAppBarDefaults.topAppBarColors(
                containerColor = MaterialTheme.colorScheme.background
            )
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 40.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            // Visual Theme Picker
            item {
                FintechCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = "Tema Tampilan",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            ThemeModeCard(
                                label = "Sistem",
                                icon = Icons.Outlined.BrightnessAuto,
                                selected = state.themeMode == ThemeMode.SYSTEM,
                                onClick = { onSetThemeMode(ThemeMode.SYSTEM) },
                                testTagName = "theme_chip_system",
                                modifier = Modifier.weight(1f)
                            )
                            ThemeModeCard(
                                label = "Terang",
                                icon = Icons.Outlined.LightMode,
                                selected = state.themeMode == ThemeMode.LIGHT,
                                onClick = { onSetThemeMode(ThemeMode.LIGHT) },
                                testTagName = "theme_chip_light",
                                modifier = Modifier.weight(1f)
                            )
                            ThemeModeCard(
                                label = "Gelap",
                                icon = Icons.Outlined.DarkMode,
                                selected = state.themeMode == ThemeMode.DARK,
                                onClick = { onSetThemeMode(ThemeMode.DARK) },
                                testTagName = "theme_chip_dark",
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            // Live SQL Database Status Card
            item {
                FintechCard(
                    modifier = Modifier.fillMaxWidth(),
                    accentGlow = Emerald500
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                modifier = Modifier.weight(1f),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(Emerald500.copy(alpha = 0.14f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Storage,
                                        contentDescription = null,
                                        tint = Emerald500,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Database SQL Relasional",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "SQLite (Room) • 4 Tabel Aktif",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            StatusPill(
                                text = "Tersimpan",
                                containerColor = MaterialTheme.colorScheme.primaryContainer,
                                contentColor = Emerald500
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            SqlMetricTile("Kantong", state.sqlStats.pocketCount.toString(), Modifier.weight(1f))
                            SqlMetricTile("Transaksi", state.sqlStats.transactionCount.toString(), Modifier.weight(1f))
                            SqlMetricTile("Alokasi", state.sqlStats.allocationCount.toString(), Modifier.weight(1f))
                            SqlMetricTile("Prefs", state.sqlStats.settingsCount.toString(), Modifier.weight(1f))
                        }
                    }
                }
            }

            // Stage 1: Fixed Bill Targets — Full CRUD (Tambah, Ubah, Hapus, & Pengaturan Biaya)
            item {
                val totalMonthlyBills = fixedPockets.sumOf { p ->
                    parseRupiahDigits(targetDigitsMap[p.id] ?: "").takeIf { it > 0L } ?: p.monthlyTarget
                }
                FintechCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Tagihan Wajib (Tahap 1)",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "Total wajib/bln: ${formatRupiah(totalMonthlyBills)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Spacer(modifier = Modifier.width(6.dp))
                            FilledTonalButton(
                                onClick = { showAddFixedBillDialog = true },
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                modifier = Modifier.testTag("settings_add_fixed_bill_btn")
                            ) {
                                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Tagihan", maxLines = 1)
                            }
                        }

                        if (fixedPockets.isEmpty()) {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "Belum ada Tagihan Wajib aktif. Ketuk + Tagihan untuk menambahkan BPJS, Internet, Listrik, atau biaya tetap bulanan lainnya.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(14.dp)
                                )
                            }
                        }

                        fixedPockets.forEach { pocket ->
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    PocketIconBadge(
                                        iconKey = pocket.iconKey,
                                        colorHex = pocket.colorHex,
                                        size = 34.dp,
                                        iconSize = 17.dp
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Text(
                                        text = pocket.name,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    IconButton(
                                        onClick = { editingFixedBill = pocket },
                                        modifier = Modifier
                                            .size(36.dp)
                                            .testTag("settings_edit_bill_${pocket.id}")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Edit,
                                            contentDescription = "Ubah ${pocket.name}",
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                    IconButton(
                                        onClick = { deletingFixedBill = pocket },
                                        modifier = Modifier
                                            .size(36.dp)
                                            .testTag("settings_delete_bill_${pocket.id}")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.DeleteOutline,
                                            contentDescription = "Hapus ${pocket.name}",
                                            tint = Coral600,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                                RupiahAmountField(
                                    rawDigits = targetDigitsMap[pocket.id] ?: "",
                                    onDigitsChange = { targetDigitsMap[pocket.id] = it },
                                    label = "Biaya Bulanan ${pocket.name}",
                                    testTagName = "fixed_target_${pocket.id}"
                                )
                            }
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        TextButton(
                            onClick = { showAddPocketDialog = true },
                            modifier = Modifier
                                .align(Alignment.End)
                                .testTag("settings_add_pocket_btn")
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Tambah Kantong Persentase Kustom", maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }

            // Stage 2: Percentage Sliders + Live Stacked Preview Bar
            item {
                FintechCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Persentase Alokasi (Tahap 2)",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "Total seluruh kantong harus tepat 100%",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            StatusPill(
                                text = "Total $totalPercentage%",
                                containerColor = if (isPercentageValid) {
                                    MaterialTheme.colorScheme.primaryContainer
                                } else {
                                    MaterialTheme.colorScheme.errorContainer
                                },
                                contentColor = if (isPercentageValid) Emerald500 else Coral600
                            )
                        }

                        // Live visual stacked proportion bar
                        val previewSegments = stage2Pockets.map { p ->
                            val pct = if (autoRemainder && p.id == remainderPocket?.id) {
                                computedRemainderPct
                            } else {
                                percentMap[p.id] ?: p.percentage
                            }
                            BarSegment(colorHex = p.colorHex, weight = pct.toFloat())
                        }
                        StackedAllocationBar(segments = previewSegments, height = 10.dp)

                        if (remainderPocket != null) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Self-Reward ambil sisa otomatis",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        text = "100% dikurangi persentase kantong lain",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Switch(
                                    checked = autoRemainder,
                                    onCheckedChange = { enabled ->
                                        autoRemainder = enabled
                                        if (enabled) {
                                            percentMap[remainderPocket.id] = computedRemainderPct
                                        }
                                    },
                                    modifier = Modifier.testTag("auto_remainder_switch")
                                )
                            }
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        }

                        stage2Pockets.forEach { pocket ->
                            val isAutoControlled = autoRemainder && pocket.id == remainderPocket?.id
                            val displayPct = if (isAutoControlled) {
                                computedRemainderPct
                            } else {
                                percentMap[pocket.id] ?: pocket.percentage
                            }

                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    PocketIconBadge(
                                        iconKey = pocket.iconKey,
                                        colorHex = pocket.colorHex,
                                        size = 32.dp,
                                        iconSize = 16.dp
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = pocket.name,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        if (isAutoControlled) {
                                            Text(
                                                text = "Sisa otomatis",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                        }
                                    }
                                    Text(
                                        text = "$displayPct%",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(pocket.colorHex)
                                    )
                                    if (!pocket.isDefault) {
                                        IconButton(onClick = { onDeleteCustomPocket(pocket) }) {
                                            Icon(
                                                imageVector = Icons.Rounded.DeleteOutline,
                                                contentDescription = "Hapus ${pocket.name}",
                                                tint = Coral600
                                            )
                                        }
                                    }
                                }

                                Slider(
                                    value = displayPct.toFloat(),
                                    onValueChange = { newVal ->
                                        if (!isAutoControlled) {
                                            percentMap[pocket.id] = newVal.roundToInt().coerceIn(0, 100)
                                        }
                                    },
                                    enabled = !isAutoControlled,
                                    valueRange = 0f..100f,
                                    steps = 19,
                                    modifier = Modifier.testTag("slider_${pocket.id}")
                                )
                            }
                        }

                        if (!isPercentageValid) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(Icons.Rounded.WarningAmber, contentDescription = null, tint = Coral600, modifier = Modifier.size(18.dp))
                                Text(
                                    text = if (totalPercentage > 100) {
                                        "Total melebihi 100% (kurangi ${totalPercentage - 100}%)."
                                    } else {
                                        "Total kurang dari 100% (tambah ${100 - totalPercentage}%)."
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Coral600
                                )
                            }
                        } else {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = Emerald500, modifier = Modifier.size(18.dp))
                                Text(
                                    text = "Komposisi alokasi valid (100%).",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Emerald500
                                )
                            }
                        }

                        Tactile3DButton(
                            onClick = {
                                val updated = state.pockets.map { p ->
                                    val newTarget = parseRupiahDigits(targetDigitsMap[p.id] ?: "")
                                        .takeIf { it > 0L } ?: p.monthlyTarget
                                    val newPct = when {
                                        p.pocketType() == PocketType.FIXED_BILL -> 0
                                        autoRemainder && p.id == remainderPocket?.id -> computedRemainderPct
                                        else -> percentMap[p.id] ?: p.percentage
                                    }
                                    p.copy(
                                        monthlyTarget = newTarget,
                                        percentage = newPct
                                    )
                                }
                                onSaveBudgetSettings(updated, autoRemainder)
                            },
                            containerColor = Emerald500,
                            contentColor = Color(0xFF022C22),
                            enabled = isPercentageValid,
                            depth = 5.dp,
                            cornerRadius = 18.dp,
                            testTagName = "save_settings_button",
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(vertical = 15.dp, horizontal = 16.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    Icons.Rounded.Save,
                                    contentDescription = null,
                                    tint = if (isPercentageValid) Color(0xFF022C22) else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    "Simpan Pengaturan ke SQL",
                                    fontWeight = FontWeight.Bold,
                                    color = if (isPercentageValid) Color(0xFF022C22) else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            // Multi-Bank Wallet Allocation Settings Card
            if (state.bankAccounts.isNotEmpty() && state.pockets.isNotEmpty()) {
                item {
                    FintechCard(
                        modifier = Modifier.fillMaxWidth(),
                        accentGlow = Emerald500
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.AccountBalance,
                                        contentDescription = null,
                                        tint = Emerald500,
                                        modifier = Modifier.size(22.dp)
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "Alokasi Dompet 5 Bank",
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = if (state.bankWalletPlan.hasCustomRules) {
                                                "Aturan kustom aktif di SQL"
                                            } else {
                                                "Otomatis ke bunga tertinggi (Superbank)"
                                            },
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.width(6.dp))
                                StatusPill(
                                    text = if (state.bankWalletPlan.hasCustomRules) "Kustom" else "Otomatis",
                                    containerColor = Emerald500.copy(alpha = 0.14f),
                                    contentColor = Emerald500
                                )
                            }

                            FilledTonalButton(
                                onClick = { showBankAllocationSheet = true },
                                shape = RoundedCornerShape(14.dp),
                                contentPadding = PaddingValues(vertical = 12.dp, horizontal = 14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("settings_open_bank_allocation_btn")
                            ) {
                                Icon(Icons.Rounded.Tune, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Atur Alokasi Dana ke Bank", fontWeight = FontWeight.Bold, maxLines = 1)
                            }
                        }
                    }
                }
            }

            // Backup & Reset Data
            item {
                FintechCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = "Backup & Manajemen Data",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Seluruh data tersimpan otomatis di database SQL perangkat. Ekspor kapan saja atau reset untuk memulai dari nol.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            FilledTonalButton(
                                onClick = onExportJson,
                                shape = RoundedCornerShape(14.dp),
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(5.dp))
                                Text("Export JSON", maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            OutlinedButton(
                                onClick = onExportCsv,
                                shape = RoundedCornerShape(14.dp),
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(5.dp))
                                Text("Export CSV", maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                        OutlinedButton(
                            onClick = { showResetDialog = true },
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = Coral600),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("reset_data_button")
                        ) {
                            Icon(Icons.Rounded.RestartAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Reset Data Aplikasi", fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        }
    }

    if (showAddPocketDialog) {
        AddCustomPocketDialog(
            onDismiss = { showAddPocketDialog = false },
            onConfirm = { name, type, target, pct, iconKey, colorHex ->
                onAddCustomPocket(name, type, target, pct, iconKey, colorHex)
                showAddPocketDialog = false
            }
        )
    }

    if (showAddFixedBillDialog) {
        FixedBillEditorDialog(
            existingPocket = null,
            onDismiss = { showAddFixedBillDialog = false },
            onConfirm = { name, target, iconKey, colorHex ->
                onAddFixedBill(name, target, iconKey, colorHex)
                showAddFixedBillDialog = false
            }
        )
    }

    editingFixedBill?.let { bill ->
        FixedBillEditorDialog(
            existingPocket = bill,
            onDismiss = { editingFixedBill = null },
            onConfirm = { name, target, iconKey, colorHex ->
                onUpdateFixedBill(bill, name, target, iconKey, colorHex)
                editingFixedBill = null
            }
        )
    }

    deletingFixedBill?.let { bill ->
        ConfirmDeleteFixedBillDialog(
            pocket = bill,
            onDismiss = { deletingFixedBill = null },
            onConfirmDelete = {
                onDeleteFixedBill(bill)
                deletingFixedBill = null
            }
        )
    }

    if (showBankAllocationSheet && state.pockets.isNotEmpty() && state.bankAccounts.isNotEmpty()) {
        BankAllocationSettingsSheet(
            pockets = state.pockets,
            banks = state.bankAccounts,
            currentPlan = state.bankWalletPlan,
            hideBalance = state.hideBalance,
            onDismiss = { showBankAllocationSheet = false },
            onSaveRules = { rules ->
                onSavePocketBankRules(rules)
                showBankAllocationSheet = false
            },
            onResetToSmartDefaults = {
                onResetPocketBankRules()
                showBankAllocationSheet = false
            }
        )
    }

    if (showResetDialog) {
        AlertDialog(
            onDismissRequest = { showResetDialog = false },
            title = { Text("Reset Semua Data?") },
            text = {
                Text("Semua data dummy, riwayat transaksi, kantong kustom, dan seluruh saldo kantong akan dihapus permanen dari database SQL menjadi Rp0 dengan pengaturan default.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        onResetAllData()
                        showResetDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Coral600,
                        contentColor = Color.White
                    ),
                    modifier = Modifier.testTag("confirm_reset_data_button")
                ) {
                    Text("Ya, Hapus Semua")
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetDialog = false }) {
                    Text("Batal")
                }
            }
        )
    }
}

@Composable
private fun ThemeModeCard(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    testTagName: String,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
        border = BorderStroke(
            width = if (selected) 1.5.dp else 1.dp,
            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
        ),
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .testTag(testTagName)
    ) {
        Column(
            modifier = Modifier.padding(vertical = 12.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
private fun SqlMetricTile(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(vertical = 10.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun AddCustomPocketDialog(
    onDismiss: () -> Unit,
    onConfirm: (String, PocketType, Long, Int, String, Long) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var selectedType by remember { mutableStateOf(PocketType.FIXED_BILL) }
    var targetDigits by remember { mutableStateOf("") }
    var percentage by remember { mutableIntStateOf(5) }
    var selectedIcon by remember { mutableStateOf("laptop") }
    var selectedColor by remember { mutableLongStateOf(AvailablePocketColors.first()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Tambah Kantong Kustom") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Nama Kantong") },
                    placeholder = { Text("Misal: Pajak, Upgrade Laptop, Listrik") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = selectedType == PocketType.FIXED_BILL,
                        onClick = { selectedType = PocketType.FIXED_BILL },
                        label = { Text("Tagihan Tetap") }
                    )
                    FilterChip(
                        selected = selectedType == PocketType.PERCENTAGE,
                        onClick = { selectedType = PocketType.PERCENTAGE },
                        label = { Text("Persentase") }
                    )
                }

                RupiahAmountField(
                    rawDigits = targetDigits,
                    onDigitsChange = { targetDigits = it },
                    label = if (selectedType == PocketType.FIXED_BILL) "Target Tagihan / Bulan" else "Target Saldo (Opsional)",
                    testTagName = "custom_pocket_target_input"
                )

                if (selectedType == PocketType.PERCENTAGE) {
                    Text(
                        text = "Persentase awal: $percentage% (sesuaikan total ke 100% di Pengaturan)",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Slider(
                        value = percentage.toFloat(),
                        onValueChange = { percentage = it.roundToInt() },
                        valueRange = 0f..50f,
                        steps = 9
                    )
                }

                Text(text = "Ikon & Warna", style = MaterialTheme.typography.labelMedium)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(AvailablePocketIcons) { (key, _) ->
                        val isSel = selectedIcon == key
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(
                                    if (isSel) Color(selectedColor).copy(alpha = 0.2f)
                                    else MaterialTheme.colorScheme.surfaceVariant
                                )
                                .border(
                                    width = if (isSel) 2.dp else 0.dp,
                                    color = if (isSel) Color(selectedColor) else Color.Transparent,
                                    shape = RoundedCornerShape(10.dp)
                                )
                                .clickable { selectedIcon = key },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = pocketIconVector(key),
                                contentDescription = null,
                                tint = if (isSel) Color(selectedColor) else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }

                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(AvailablePocketColors) { hex ->
                        val isSel = selectedColor == hex
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(CircleShape)
                                .background(Color(hex))
                                .border(
                                    width = if (isSel) 3.dp else 0.dp,
                                    color = if (isSel) MaterialTheme.colorScheme.onBackground else Color.Transparent,
                                    shape = CircleShape
                                )
                                .clickable { selectedColor = hex }
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onConfirm(
                        name,
                        selectedType,
                        parseRupiahDigits(targetDigits),
                        if (selectedType == PocketType.PERCENTAGE) percentage else 0,
                        selectedIcon,
                        selectedColor
                    )
                },
                enabled = name.isNotBlank() && (selectedType == PocketType.PERCENTAGE || parseRupiahDigits(targetDigits) > 0L)
            ) {
                Text("Tambah")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Batal") }
        }
    )
}
