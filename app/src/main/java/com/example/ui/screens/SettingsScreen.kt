package com.example.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Save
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.PocketEntity
import com.example.data.PocketType
import com.example.ui.FreelanceFlowUiState
import com.example.ui.components.AvailablePocketIcons
import com.example.ui.components.FintechCard
import com.example.ui.components.PocketIconBadge
import com.example.ui.components.RupiahAmountField
import com.example.ui.components.StatusPill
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

    var autoRemainder by remember(state.userPrefs.autoRemainderForReward) {
        mutableStateOf(state.userPrefs.autoRemainderForReward)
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
    var showResetDialog by remember { mutableStateOf(false) }

    // Effective percentage calculation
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
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 36.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            // Theme Mode
            item {
                FintechCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "Tema Tampilan",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(
                                ThemeMode.SYSTEM to "Sistem",
                                ThemeMode.LIGHT to "Terang",
                                ThemeMode.DARK to "Gelap"
                            ).forEach { (mode, label) ->
                                FilterChip(
                                    selected = state.userPrefs.themeMode == mode,
                                    onClick = { onSetThemeMode(mode) },
                                    label = { Text(label) },
                                    modifier = Modifier.testTag("theme_chip_${mode.name.lowercase()}")
                                )
                            }
                        }
                    }
                }
            }

            // Stage 1: Fixed Bill Targets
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
                                    text = "Tagihan Tetap Bulanan (Tahap 1)",
                                    style = MaterialTheme.typography.titleMedium
                                )
                                Text(
                                    text = "Diprioritaskan terisi dulu setiap bulan",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            TextButton(
                                onClick = { showAddPocketDialog = true },
                                modifier = Modifier.testTag("settings_add_pocket_btn")
                            ) {
                                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Tambah")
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
                                        modifier = Modifier.weight(1f)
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
                                RupiahAmountField(
                                    rawDigits = targetDigitsMap[pocket.id] ?: "",
                                    onDigitsChange = { targetDigitsMap[pocket.id] = it },
                                    label = "Target Bulanan ${pocket.name}",
                                    testTagName = "fixed_target_${pocket.id}"
                                )
                            }
                        }
                    }
                }
            }

            // Stage 2: Percentage Sliders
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
                                    style = MaterialTheme.typography.titleMedium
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

                        if (remainderPocket != null) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Self-Reward ambil sisa otomatis",
                                        style = MaterialTheme.typography.titleSmall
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
                                            style = MaterialTheme.typography.titleSmall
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
                                Icon(
                                    imageVector = Icons.Rounded.WarningAmber,
                                    contentDescription = null,
                                    tint = Coral600,
                                    modifier = Modifier.size(18.dp)
                                )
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
                                Icon(
                                    imageVector = Icons.Rounded.CheckCircle,
                                    contentDescription = null,
                                    tint = Emerald500,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = "Komposisi alokasi valid (100%).",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Emerald500
                                )
                            }
                        }

                        Button(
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
                            enabled = isPercentageValid,
                            shape = RoundedCornerShape(14.dp),
                            contentPadding = PaddingValues(vertical = 14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("save_settings_button")
                        ) {
                            Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Simpan Pengaturan Anggaran", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            // Backup & Export + Reset Data
            item {
                FintechCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = "Backup & Manajemen Data",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            text = "Semua data tersimpan lokal otomatis di perangkat. Ekspor kapan saja untuk arsip.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            FilledTonalButton(
                                onClick = onExportJson,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Export JSON")
                            }
                            OutlinedButton(
                                onClick = onExportCsv,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Export CSV")
                            }
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                        OutlinedButton(
                            onClick = { showResetDialog = true },
                            shape = RoundedCornerShape(12.dp),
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

    if (showResetDialog) {
        AlertDialog(
            onDismissRequest = { showResetDialog = false },
            title = { Text("Reset Semua Data?") },
            text = {
                Text("Semua data dummy, riwayat transaksi, kantong kustom, dan seluruh saldo kantong akan dihapus dan dikembalikan ke Rp0 dengan pengaturan default.")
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
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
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
