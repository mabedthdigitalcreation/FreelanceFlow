package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.PaymentStatus
import com.example.domain.AllocationPreviewItem
import com.example.domain.AllocationPreviewResult
import com.example.domain.BudgetingEngine
import com.example.ui.FreelanceFlowUiState
import com.example.ui.components.FintechCard
import com.example.ui.components.PocketIconBadge
import com.example.ui.components.RupiahAmountField
import com.example.ui.components.StatusPill
import com.example.ui.theme.Amber600
import com.example.ui.theme.Coral600
import com.example.ui.theme.Emerald500
import com.example.ui.theme.MoneyMediumStyle
import com.example.ui.theme.MoneySmallStyle
import com.example.util.formatDateShort
import com.example.util.formatMonthFull
import com.example.util.formatRupiah
import com.example.util.parseRupiahDigits
import com.example.util.toYearMonth

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InputIncomeScreen(
    state: FreelanceFlowUiState,
    computePreview: (Long, Long, Map<String, Long>) -> AllocationPreviewResult,
    onSaveIncome: (String, Long, Long, PaymentStatus, AllocationPreviewResult, String) -> Unit,
    modifier: Modifier = Modifier
) {
    var projectTitle by remember { mutableStateOf("") }
    var amountDigits by remember { mutableStateOf("") }
    var dateMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var paymentStatus by remember { mutableStateOf(PaymentStatus.PELUNASAN) }
    var note by remember { mutableStateOf("") }
    var manualOverrides by remember { mutableStateOf<Map<String, Long>>(emptyMap()) }
    var showDatePicker by remember { mutableStateOf(false) }
    var editingItem by remember { mutableStateOf<AllocationPreviewItem?>(null) }

    val nominal = parseRupiahDigits(amountDigits)
    val preview = remember(nominal, dateMillis, manualOverrides, state.pockets, state.transactions, state.userPrefs.autoRemainderForReward) {
        computePreview(nominal, dateMillis, manualOverrides)
    }

    val quickAmounts = listOf(
        1_000_000L to "+1 Jt",
        2_500_000L to "+2,5 Jt",
        5_000_000L to "+5 Jt",
        10_000_000L to "+10 Jt"
    )

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "Input Pendapatan Project",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = "Dana otomatis dibagi dengan Smart Hybrid Budgeting secara real-time.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Form Card
        item {
            FintechCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    OutlinedTextField(
                        value = projectTitle,
                        onValueChange = { projectTitle = it },
                        label = { Text("Nama Project / Klien") },
                        placeholder = { Text("Misal: Redesign App — PT Karya Digital") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("income_project_name_input")
                    )

                    RupiahAmountField(
                        rawDigits = amountDigits,
                        onDigitsChange = { newDigits ->
                            amountDigits = newDigits
                            if (manualOverrides.isNotEmpty()) {
                                manualOverrides = emptyMap()
                            }
                        },
                        label = "Nominal Pendapatan",
                        testTagName = "income_amount_input"
                    )

                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(quickAmounts) { (addVal, label) ->
                            SuggestionChip(
                                onClick = {
                                    val updated = (nominal + addVal).coerceAtMost(999_000_000_000L)
                                    amountDigits = updated.toString()
                                    manualOverrides = emptyMap()
                                },
                                label = { Text(label) }
                            )
                        }
                    }

                    // Date selector
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { showDatePicker = true }
                            .testTag("income_date_picker_btn")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Rounded.CalendarToday,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Column {
                                    Text(
                                        text = "Tanggal Pembayaran",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = formatDateShort(dateMillis),
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                            Text(
                                text = "Ubah",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }

                    // Status DP / Pelunasan
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "Status Pembayaran",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            PaymentStatus.entries.forEach { st ->
                                FilterChip(
                                    selected = paymentStatus == st,
                                    onClick = { paymentStatus = st },
                                    label = { Text(st.label) },
                                    modifier = Modifier.testTag("status_chip_${st.name.lowercase()}")
                                )
                            }
                        }
                    }

                    OutlinedTextField(
                        value = note,
                        onValueChange = { note = it },
                        label = { Text("Catatan (Opsional)") },
                        placeholder = { Text("Invoice #012 / termin 2") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }

        // Smart Hybrid Budgeting Real-Time Preview
        item {
            SmartAllocationPreviewCard(
                preview = preview,
                targetMonthDisplay = formatMonthFull(toYearMonth(dateMillis)),
                onEditItem = { editingItem = it },
                onResetOverrides = { manualOverrides = emptyMap() },
                onAbsorbDeltaToReward = {
                    val rewardItem = preview.stage2Items.firstOrNull { it.pocket.id == BudgetingEngine.POCKET_REWARD }
                        ?: preview.stage2Items.lastOrNull()
                    if (rewardItem != null) {
                        val adjusted = (rewardItem.finalAmount + preview.deltaFromIncome).coerceAtLeast(0L)
                        manualOverrides = manualOverrides + (rewardItem.pocket.id to adjusted)
                    }
                }
            )
        }

        // Submit Button
        item {
            val canSave = projectTitle.isNotBlank() && nominal > 0L && preview.isBalanced
            Button(
                onClick = {
                    onSaveIncome(projectTitle, nominal, dateMillis, paymentStatus, preview, note)
                    projectTitle = ""
                    amountDigits = ""
                    note = ""
                    manualOverrides = emptyMap()
                },
                enabled = canSave,
                shape = RoundedCornerShape(16.dp),
                contentPadding = PaddingValues(vertical = 16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("save_income_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.AutoAwesome,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (nominal > 0L) "Simpan & Alokasikan ${formatRupiah(nominal)}" else "Masukkan Nominal Project",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }

    if (showDatePicker) {
        val datePickerState = rememberDatePickerState(initialSelectedDateMillis = dateMillis)
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        datePickerState.selectedDateMillis?.let { dateMillis = it }
                        showDatePicker = false
                    }
                ) { Text("Pilih") }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text("Batal") }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }

    editingItem?.let { item ->
        ManualOverrideDialog(
            item = item,
            onDismiss = { editingItem = null },
            onConfirm = { customAmount ->
                manualOverrides = manualOverrides + (item.pocket.id to customAmount)
                editingItem = null
            },
            onResetSingle = {
                manualOverrides = manualOverrides - item.pocket.id
                editingItem = null
            }
        )
    }
}

@Composable
private fun SmartAllocationPreviewCard(
    preview: AllocationPreviewResult,
    targetMonthDisplay: String,
    onEditItem: (AllocationPreviewItem) -> Unit,
    onResetOverrides: () -> Unit,
    onAbsorbDeltaToReward: () -> Unit
) {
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
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Text(
                            text = "Preview Alokasi Cerdas",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Ketuk ikon edit untuk override manual",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                if (preview.hasManualOverrides) {
                    TextButton(
                        onClick = onResetOverrides,
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Otomatis")
                    }
                }
            }

            if (preview.totalIncome <= 0L) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Ketik nominal pendapatan di atas untuk melihat simulasi pembagian Tahap 1 (Tagihan Tetap) dan Tahap 2 (Persentase Otomatis).",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(14.dp)
                    )
                }
            } else {
                // Stage 1 section
                if (preview.stage1Items.isNotEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        StatusPill(
                            text = "TAHAP 1 • PRIORITAS TAGIHAN ($targetMonthDisplay)",
                            containerColor = MaterialTheme.colorScheme.secondaryContainer,
                            contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                        preview.stage1Items.forEach { item ->
                            AllocationPreviewRow(item = item, onEdit = { onEditItem(item) })
                        }
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                // Stage 2 section
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        StatusPill(
                            text = "TAHAP 2 • PEMBAGIAN PERSENTASE",
                            containerColor = MaterialTheme.colorScheme.primaryContainer,
                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Text(
                            text = "Sisa ${formatRupiah(preview.remainingAfterStage1)}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    preview.stage2Items.forEach { item ->
                        AllocationPreviewRow(item = item, onEdit = { onEditItem(item) })
                    }
                }

                // Balance check footer
                AnimatedVisibility(visible = true) {
                    val isBalanced = preview.isBalanced
                    val bgColor = if (isBalanced) {
                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                    } else {
                        MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.7f)
                    }
                    val contentColor = if (isBalanced) Emerald500 else Coral600

                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = bgColor,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = if (isBalanced) Icons.Rounded.CheckCircle else Icons.Rounded.WarningAmber,
                                        contentDescription = null,
                                        tint = contentColor,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = when {
                                            isBalanced -> "Alokasi pas 100%"
                                            preview.deltaFromIncome > 0L -> "Belum terbagi: ${formatRupiah(preview.deltaFromIncome)}"
                                            else -> "Melebihi nominal: ${formatRupiah(-preview.deltaFromIncome)}"
                                        },
                                        style = MaterialTheme.typography.labelLarge,
                                        color = contentColor
                                    )
                                }
                                Text(
                                    text = formatRupiah(preview.totalAllocatedFinal),
                                    style = MoneySmallStyle,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }

                            if (!isBalanced && preview.deltaFromIncome > 0L) {
                                TextButton(
                                    onClick = onAbsorbDeltaToReward,
                                    contentPadding = PaddingValues(0.dp)
                                ) {
                                    Text("Masukkan sisa ke Self-Reward otomatis")
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AllocationPreviewRow(
    item: AllocationPreviewItem,
    onEdit: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(
                if (item.isOverridden) {
                    MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.3f)
                } else {
                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
                }
            )
            .clickable(onClick = onEdit)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        PocketIconBadge(
            iconKey = item.pocket.iconKey,
            colorHex = item.pocket.colorHex,
            size = 34.dp,
            iconSize = 17.dp
        )
        Spacer(modifier = Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = item.pocket.name,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                if (item.isOverridden) {
                    Text(
                        text = "Manual",
                        style = MaterialTheme.typography.labelSmall,
                        color = Amber600,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
            val desc = if (item.stage == 1) {
                if (item.fixedBillShortfall == 0L) {
                    "Sudah lunas bulan ini (Rp0)"
                } else {
                    "Kurang ${formatRupiah(item.fixedBillShortfall)} dari target"
                }
            } else {
                "${item.effectivePercentage}% dari sisa dana"
            }
            Text(
                text = desc,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Text(
            text = formatRupiah(item.finalAmount),
            style = MoneyMediumStyle.copy(
                color = if (item.finalAmount > 0L) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
            )
        )
        IconButton(
            onClick = onEdit,
            modifier = Modifier.size(36.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Edit,
                contentDescription = "Ubah nominal ${item.pocket.name}",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(16.dp)
            )
        }
    }
}

@Composable
private fun ManualOverrideDialog(
    item: AllocationPreviewItem,
    onDismiss: () -> Unit,
    onConfirm: (Long) -> Unit,
    onResetSingle: () -> Unit
) {
    var digits by remember(item.pocket.id) {
        mutableStateOf(if (item.finalAmount > 0L) item.finalAmount.toString() else "")
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Override Manual — ${item.pocket.name}") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Rekomendasi otomatis: ${formatRupiah(item.autoAmount)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                RupiahAmountField(
                    rawDigits = digits,
                    onDigitsChange = { digits = it },
                    label = "Nominal Alokasi Baru",
                    testTagName = "override_amount_input"
                )
            }
        },
        confirmButton = {
            Button(onClick = { onConfirm(parseRupiahDigits(digits)) }) {
                Text("Terapkan")
            }
        },
        dismissButton = {
            Row {
                if (item.isOverridden) {
                    TextButton(onClick = onResetSingle) {
                        Text("Reset")
                    }
                }
                TextButton(onClick = onDismiss) {
                    Text("Batal")
                }
            }
        }
    )
}
