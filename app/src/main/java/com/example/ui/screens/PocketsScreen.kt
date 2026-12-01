package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.PocketEntity
import com.example.data.PocketType
import com.example.domain.FixedBillStatus
import com.example.ui.FreelanceFlowUiState
import com.example.ui.components.FintechCard
import com.example.ui.components.PocketIconBadge
import com.example.ui.components.RupiahAmountField
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.theme.Coral600
import com.example.ui.theme.Emerald500
import com.example.ui.theme.MoneyMediumStyle
import com.example.util.formatRupiah
import com.example.util.parseRupiahDigits

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PocketsScreen(
    state: FreelanceFlowUiState,
    openExpenseSignal: Int,
    onRecordExpense: (String, String, Long, Long, String) -> Unit,
    onRecordTransfer: (PocketEntity, PocketEntity, Long, String) -> Unit,
    onOpenSettingsForAddPocket: () -> Unit,
    modifier: Modifier = Modifier
) {
    val hideBalance = state.userPrefs.hideBalance
    val fixedBillMap = state.fixedBillStatuses.associateBy { it.pocket.id }
    val fixedPockets = state.pockets.filter { it.pocketType() == PocketType.FIXED_BILL }
    val percentagePockets = state.pockets.filter { it.pocketType() != PocketType.FIXED_BILL }

    var expenseSheetPocketId by remember { mutableStateOf<String?>(null) }
    var showExpenseSheet by remember { mutableStateOf(false) }

    var transferFromPocketId by remember { mutableStateOf<String?>(null) }
    var showTransferSheet by remember { mutableStateOf(false) }

    LaunchedEffect(openExpenseSignal) {
        if (openExpenseSignal > 0 && state.pockets.isNotEmpty()) {
            expenseSheetPocketId = state.pockets.firstOrNull { it.id == "daily" }?.id ?: state.pockets.first().id
            showExpenseSheet = true
        }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "Manajemen Kantong",
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = if (hideBalance) "Total: Rp ••••••••" else "Total ${formatRupiah(state.totalBalance)}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    FilledTonalButton(
                        onClick = onOpenSettingsForAddPocket,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        modifier = Modifier.testTag("add_custom_pocket_shortcut")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Kantong")
                    }
                }

                // Primary pocket action buttons
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = {
                            expenseSheetPocketId = state.pockets.firstOrNull { it.id == "daily" }?.id ?: state.pockets.firstOrNull()?.id
                            showExpenseSheet = true
                        },
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Coral600,
                            contentColor = Color.White
                        ),
                        contentPadding = PaddingValues(vertical = 12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("pockets_record_expense_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ArrowUpward,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Catat Keluar", fontWeight = FontWeight.SemiBold)
                    }

                    FilledTonalButton(
                        onClick = {
                            transferFromPocketId = state.pockets.firstOrNull { it.balance > 0L }?.id ?: state.pockets.firstOrNull()?.id
                            showTransferSheet = true
                        },
                        shape = RoundedCornerShape(14.dp),
                        contentPadding = PaddingValues(vertical = 12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("pockets_transfer_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.SwapHoriz,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Transfer", fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }

        // Stage 1: Fixed Bills Pockets
        if (fixedPockets.isNotEmpty()) {
            item {
                SectionHeader(
                    title = "Tagihan Tetap Bulanan (Tahap 1)",
                    subtitle = "Diprioritaskan lunas dulu setiap ada pendapatan masuk"
                )
            }
            items(fixedPockets, key = { it.id }) { pocket ->
                PocketDetailCard(
                    pocket = pocket,
                    fixedStatus = fixedBillMap[pocket.id],
                    hideBalance = hideBalance,
                    autoRemainderEnabled = state.userPrefs.autoRemainderForReward,
                    onExpenseClick = {
                        expenseSheetPocketId = pocket.id
                        showExpenseSheet = true
                    },
                    onTransferClick = {
                        transferFromPocketId = pocket.id
                        showTransferSheet = true
                    }
                )
            }
        }

        // Stage 2: Percentage / Auto-Remainder Pockets
        if (percentagePockets.isNotEmpty()) {
            item {
                SectionHeader(
                    title = "Kantong Alokasi Otomatis (Tahap 2)",
                    subtitle = "Menerima pembagian persentase dari sisa dana"
                )
            }
            items(percentagePockets, key = { it.id }) { pocket ->
                PocketDetailCard(
                    pocket = pocket,
                    fixedStatus = null,
                    hideBalance = hideBalance,
                    autoRemainderEnabled = state.userPrefs.autoRemainderForReward,
                    onExpenseClick = {
                        expenseSheetPocketId = pocket.id
                        showExpenseSheet = true
                    },
                    onTransferClick = {
                        transferFromPocketId = pocket.id
                        showTransferSheet = true
                    }
                )
            }
        }
    }

    if (showExpenseSheet && state.pockets.isNotEmpty()) {
        RecordExpenseBottomSheet(
            pockets = state.pockets,
            initialPocketId = expenseSheetPocketId ?: state.pockets.first().id,
            onDismiss = { showExpenseSheet = false },
            onConfirm = { pocketId, title, amount, note ->
                onRecordExpense(pocketId, title, amount, System.currentTimeMillis(), note)
                showExpenseSheet = false
            }
        )
    }

    if (showTransferSheet && state.pockets.size >= 2) {
        TransferPocketBottomSheet(
            pockets = state.pockets,
            initialFromId = transferFromPocketId ?: state.pockets.first().id,
            onDismiss = { showTransferSheet = false },
            onConfirm = { from, to, amount, note ->
                onRecordTransfer(from, to, amount, note)
                showTransferSheet = false
            }
        )
    }
}

@Composable
private fun PocketDetailCard(
    pocket: PocketEntity,
    fixedStatus: FixedBillStatus?,
    hideBalance: Boolean,
    autoRemainderEnabled: Boolean,
    onExpenseClick: () -> Unit,
    onTransferClick: () -> Unit
) {
    val accent = Color(pocket.colorHex)
    val type = pocket.pocketType()
    val ruleTag = when (type) {
        PocketType.FIXED_BILL -> if (fixedStatus?.isPaidOff == true) "Lunas Bulan Ini" else "Tagihan Tetap"
        PocketType.AUTO_REMAINDER -> if (autoRemainderEnabled) "Sisa Otomatis (${pocket.percentage}%)" else "${pocket.percentage}%"
        PocketType.PERCENTAGE -> "${pocket.percentage}% Otomatis"
    }

    val progress = when {
        fixedStatus != null && fixedStatus.target > 0L ->
            (fixedStatus.paidThisMonth.toFloat() / fixedStatus.target.toFloat()).coerceIn(0f, 1f)
        pocket.monthlyTarget > 0L ->
            (pocket.balance.toFloat() / pocket.monthlyTarget.toFloat()).coerceIn(0f, 1f)
        else -> 0f
    }

    FintechCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                PocketIconBadge(
                    iconKey = pocket.iconKey,
                    colorHex = pocket.colorHex
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = pocket.name,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = if (hideBalance) "Rp ••••••••" else formatRupiah(pocket.balance),
                        style = MoneyMediumStyle.copy(color = MaterialTheme.colorScheme.onSurface)
                    )
                }
                StatusPill(
                    text = ruleTag,
                    containerColor = accent.copy(alpha = 0.14f),
                    contentColor = accent
                )
            }

            if (pocket.monthlyTarget > 0L) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    LinearProgressIndicator(
                        progress = { progress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(7.dp)
                            .clip(CircleShape),
                        color = if (fixedStatus?.isPaidOff == true) Emerald500 else accent,
                        trackColor = MaterialTheme.colorScheme.surfaceVariant,
                        strokeCap = StrokeCap.Round
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        val leftLabel = if (fixedStatus != null) {
                            if (hideBalance) "Terpenuhi bulan ini" else "Masuk bln ini: ${formatRupiah(fixedStatus.paidThisMonth)}"
                        } else {
                            "${(progress * 100).toInt()}% dari target"
                        }
                        val rightLabel = if (hideBalance) "Target Rp••••" else "Target ${formatRupiah(pocket.monthlyTarget)}"
                        Text(
                            text = leftLabel,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = rightLabel,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onExpenseClick,
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(vertical = 8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ArrowUpward,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Pengeluaran", style = MaterialTheme.typography.labelLarge)
                }
                OutlinedButton(
                    onClick = onTransferClick,
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(vertical = 8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.SwapHoriz,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Transfer", style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun RecordExpenseBottomSheet(
    pockets: List<PocketEntity>,
    initialPocketId: String,
    onDismiss: () -> Unit,
    onConfirm: (String, String, Long, String) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var selectedPocketId by remember { mutableStateOf(initialPocketId) }
    var title by remember { mutableStateOf("") }
    var amountDigits by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }

    val selectedPocket = pockets.firstOrNull { it.id == selectedPocketId } ?: pockets.first()
    val amount = parseRupiahDigits(amountDigits)
    val insufficient = amount > selectedPocket.balance

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = "Catat Pengeluaran",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )

            Text(
                text = "Pilih Kantong Sumber",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(pockets, key = { it.id }) { p ->
                    FilterChip(
                        selected = p.id == selectedPocket.id,
                        onClick = { selectedPocketId = p.id },
                        label = { Text(p.name) }
                    )
                }
            }

            Text(
                text = "Saldo tersedia di ${selectedPocket.name}: ${formatRupiah(selectedPocket.balance)}",
                style = MaterialTheme.typography.bodySmall,
                color = if (insufficient) Coral600 else MaterialTheme.colorScheme.primary
            )

            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text("Keperluan / Deskripsi") },
                placeholder = { Text("Misal: Belanja bulanan / Bayar WiFi") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("expense_title_input")
            )

            RupiahAmountField(
                rawDigits = amountDigits,
                onDigitsChange = { amountDigits = it },
                label = "Nominal Pengeluaran",
                testTagName = "expense_amount_input",
                isError = insufficient,
                supportingText = if (insufficient) "Saldo kantong tidak mencukupi" else null
            )

            OutlinedTextField(
                value = note,
                onValueChange = { note = it },
                label = { Text("Catatan (Opsional)") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )

            Button(
                onClick = { onConfirm(selectedPocket.id, title, amount, note) },
                enabled = title.isNotBlank() && amount > 0L && !insufficient,
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Coral600, contentColor = Color.White),
                contentPadding = PaddingValues(vertical = 14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("confirm_expense_button")
            ) {
                Text("Simpan Pengeluaran", fontWeight = FontWeight.Bold)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TransferPocketBottomSheet(
    pockets: List<PocketEntity>,
    initialFromId: String,
    onDismiss: () -> Unit,
    onConfirm: (PocketEntity, PocketEntity, Long, String) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var fromId by remember { mutableStateOf(initialFromId) }
    var toId by remember {
        mutableStateOf(pockets.firstOrNull { it.id != initialFromId }?.id ?: pockets.first().id)
    }
    var amountDigits by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }

    val fromPocket = pockets.firstOrNull { it.id == fromId } ?: pockets.first()
    val toPocket = pockets.firstOrNull { it.id == toId && it.id != fromPocket.id }
        ?: pockets.first { it.id != fromPocket.id }
    val amount = parseRupiahDigits(amountDigits)
    val insufficient = amount > fromPocket.balance

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = "Transfer Antar Kantong",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )

            Text(
                text = "Dari Kantong (${formatRupiah(fromPocket.balance)})",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(pockets, key = { "from_${it.id}" }) { p ->
                    FilterChip(
                        selected = p.id == fromPocket.id,
                        onClick = {
                            fromId = p.id
                            if (toId == p.id) {
                                toId = pockets.first { it.id != p.id }.id
                            }
                        },
                        label = { Text(p.name) }
                    )
                }
            }

            Text(
                text = "Ke Kantong Tujuan",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(pockets.filter { it.id != fromPocket.id }, key = { "to_${it.id}" }) { p ->
                    FilterChip(
                        selected = p.id == toPocket.id,
                        onClick = { toId = p.id },
                        label = { Text(p.name) }
                    )
                }
            }

            RupiahAmountField(
                rawDigits = amountDigits,
                onDigitsChange = { amountDigits = it },
                label = "Nominal Transfer",
                testTagName = "transfer_amount_input",
                isError = insufficient,
                supportingText = if (insufficient) "Melebihi saldo ${fromPocket.name}" else null
            )

            OutlinedTextField(
                value = note,
                onValueChange = { note = it },
                label = { Text("Catatan (Opsional)") },
                placeholder = { Text("Misal: Tambah dana darurat") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )

            Button(
                onClick = { onConfirm(fromPocket, toPocket, amount, note) },
                enabled = amount > 0L && !insufficient && fromPocket.id != toPocket.id,
                shape = RoundedCornerShape(14.dp),
                contentPadding = PaddingValues(vertical = 14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("confirm_transfer_button")
            ) {
                Text("Transfer Sekarang", fontWeight = FontWeight.Bold)
            }
        }
    }
}
