package com.example.ui.screens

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
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Surface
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.BankAccountEntity
import com.example.data.PocketBankRuleEntity
import com.example.data.PocketEntity
import com.example.data.PocketType
import com.example.domain.FixedBillStatus
import com.example.ui.FreelanceFlowUiState
import com.example.ui.components.BankWalletContent
import com.example.ui.components.BarSegment
import com.example.ui.components.CircularRingBadge
import com.example.ui.components.FintechCard
import com.example.ui.components.PocketIconBadge
import com.example.ui.components.RupiahAmountField
import com.example.ui.components.SectionHeader
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.CreditCard
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.IconButton
import androidx.compose.material3.TextButton
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import com.example.R
import com.example.ui.components.ConfirmDeleteFixedBillDialog
import com.example.ui.components.FixedBillEditorDialog
import com.example.ui.components.StackedAllocationBar
import com.example.ui.components.StatusPill
import com.example.ui.components.Tactile3DButton
import com.example.ui.theme.Cobalt500
import com.example.ui.theme.Coral600
import com.example.ui.theme.Emerald500
import com.example.ui.theme.MoneyDisplayStyle
import com.example.ui.theme.MoneyMediumStyle
import com.example.util.formatRupiah
import com.example.util.parseRupiahDigits

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PocketsScreen(
    state: FreelanceFlowUiState,
    openExpenseSignal: Int,
    preselectedExpensePocketId: String?,
    openTransferSignal: Int,
    openBankWalletSignal: Int,
    onRecordExpense: (String, String, Long, Long, String) -> Unit,
    onRecordTransfer: (PocketEntity, PocketEntity, Long, String) -> Unit,
    onOpenSettingsForAddPocket: () -> Unit,
    onAddFixedBill: (String, Long, String, Long) -> Unit,
    onUpdateFixedBill: (PocketEntity, String, Long, String, Long) -> Unit,
    onDeleteFixedBill: (PocketEntity) -> Unit,
    onUpdateBankAccount: (BankAccountEntity, Double, Double, String, Boolean) -> Unit,
    onResetBankRates: () -> Unit,
    onSavePocketBankRules: (List<PocketBankRuleEntity>) -> Unit,
    onResetPocketBankRules: () -> Unit,
    modifier: Modifier = Modifier
) {
    val hideBalance = state.hideBalance
    val fixedBillMap = state.fixedBillStatuses.associateBy { it.pocket.id }
    val fixedPockets = state.pockets.filter { it.pocketType() == PocketType.FIXED_BILL }
    val percentagePockets = state.pockets.filter { it.pocketType() != PocketType.FIXED_BILL }

    var showBankWallet by rememberSaveable { mutableStateOf(false) }
    var openBankAllocationSettingsSignal by remember { mutableIntStateOf(0) }

    var expenseSheetPocketId by remember { mutableStateOf<String?>(null) }
    var showExpenseSheet by remember { mutableStateOf(false) }

    var transferFromPocketId by remember { mutableStateOf<String?>(null) }
    var showTransferSheet by remember { mutableStateOf(false) }

    var showAddFixedBillDialog by remember { mutableStateOf(false) }
    var editingFixedBill by remember { mutableStateOf<PocketEntity?>(null) }
    var deletingFixedBill by remember { mutableStateOf<PocketEntity?>(null) }

    LaunchedEffect(openExpenseSignal) {
        if (openExpenseSignal > 0 && state.pockets.isNotEmpty()) {
            showBankWallet = false
            expenseSheetPocketId = preselectedExpensePocketId
                ?: state.pockets.firstOrNull { it.id == "daily" }?.id
                ?: state.pockets.first().id
            showExpenseSheet = true
        }
    }

    LaunchedEffect(openTransferSignal) {
        if (openTransferSignal > 0 && state.pockets.size >= 2) {
            showBankWallet = false
            transferFromPocketId = state.pockets.firstOrNull { it.balance > 0L }?.id ?: state.pockets.first().id
            showTransferSheet = true
        }
    }

    LaunchedEffect(openBankWalletSignal) {
        if (openBankWalletSignal > 0) {
            showBankWallet = true
        }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 108.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        // Header + 3D Mode Switcher (Kantong Dana vs Dompet 5 Bank)
        item {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (showBankWallet) "Dompet Bank" else "Kantong Dana",
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onBackground,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = if (showBankWallet) {
                                "${state.bankAccounts.size} kartu bank • Alokasi otomatis bunga tertinggi"
                            } else {
                                "${state.pockets.size} kantong aktif tersimpan di SQL"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    if (!showBankWallet) {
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
                            Text("Baru", maxLines = 1)
                        }
                    } else {
                        FilledTonalButton(
                            onClick = { openBankAllocationSettingsSignal += 1 },
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                            modifier = Modifier.testTag("header_bank_allocation_settings_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Tune,
                                contentDescription = null,
                                modifier = Modifier.size(17.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Alokasi", maxLines = 1)
                        }
                    }
                }

                // 3D Segmented Mode Switcher: Kantong Dana | Dompet Bank (5)
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        val pocketsSelected = !showBankWallet
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = if (pocketsSelected) MaterialTheme.colorScheme.primary else Color.Transparent,
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 44.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .clickable { showBankWallet = false }
                                .testTag("pockets_mode_tab")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AccountBalanceWallet,
                                    contentDescription = null,
                                    tint = if (pocketsSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(17.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Kantong (${state.pockets.size})",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = if (pocketsSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        val walletSelected = showBankWallet
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = if (walletSelected) MaterialTheme.colorScheme.primary else Color.Transparent,
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 44.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .clickable { showBankWallet = true }
                                .testTag("bank_wallet_mode_tab")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.CreditCard,
                                    contentDescription = null,
                                    tint = if (walletSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(17.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Dompet Bank (${state.bankAccounts.size})",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = if (walletSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }

                if (!showBankWallet) {

                // 3D Portfolio Balance Overview Card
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
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "TOTAL DANA DI SEMUA KANTONG",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = if (hideBalance) "Rp ••••••••" else formatRupiah(state.totalBalance),
                                    style = MoneyDisplayStyle.copy(color = MaterialTheme.colorScheme.onSurface),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Image(
                                painter = painterResource(id = R.drawable.img_3d_wallet_badge_1796309621032),
                                contentDescription = "Ilustrasi 3D Kantong Dana",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(54.dp)
                                    .shadow(8.dp, RoundedCornerShape(16.dp), ambientColor = Emerald500.copy(alpha = 0.45f))
                                    .clip(RoundedCornerShape(16.dp))
                            )
                        }
                        StackedAllocationBar(
                            segments = state.pockets.map {
                                BarSegment(colorHex = it.colorHex, weight = it.balance.coerceAtLeast(0L).toFloat())
                            },
                            height = 12.dp
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Tactile3DButton(
                                onClick = {
                                    expenseSheetPocketId = state.pockets.firstOrNull { it.id == "daily" }?.id ?: state.pockets.firstOrNull()?.id
                                    showExpenseSheet = true
                                },
                                containerColor = Coral600,
                                contentColor = Color.White,
                                depth = 5.dp,
                                cornerRadius = 16.dp,
                                testTagName = "pockets_record_expense_btn",
                                modifier = Modifier.weight(1f)
                            ) {
                                Row(
                                    modifier = Modifier.padding(vertical = 11.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center
                                ) {
                                    Icon(Icons.Rounded.ArrowUpward, contentDescription = null, tint = Color.White, modifier = Modifier.size(17.dp))
                                    Spacer(modifier = Modifier.width(5.dp))
                                    Text("Catat Keluar", fontWeight = FontWeight.Bold, color = Color.White, style = MaterialTheme.typography.labelLarge)
                                }
                            }
                            Tactile3DButton(
                                onClick = {
                                    transferFromPocketId = state.pockets.firstOrNull { it.balance > 0L }?.id ?: state.pockets.firstOrNull()?.id
                                    showTransferSheet = true
                                },
                                containerColor = Cobalt500,
                                contentColor = Color.White,
                                depth = 5.dp,
                                cornerRadius = 16.dp,
                                testTagName = "pockets_transfer_btn",
                                modifier = Modifier.weight(1f)
                            ) {
                                Row(
                                    modifier = Modifier.padding(vertical = 11.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center
                                ) {
                                    Icon(Icons.Rounded.SwapHoriz, contentDescription = null, tint = Color.White, modifier = Modifier.size(17.dp))
                                    Spacer(modifier = Modifier.width(5.dp))
                                    Text("Transfer", fontWeight = FontWeight.Bold, color = Color.White, style = MaterialTheme.typography.labelLarge)
                                }
                            }
                        }
                    }
                }
                }
            }
        }

        if (showBankWallet) {
            item {
                BankWalletContent(
                    pockets = state.pockets,
                    banks = state.bankAccounts,
                    plan = state.bankWalletPlan,
                    hideBalance = hideBalance,
                    openAllocationSettingsSignal = openBankAllocationSettingsSignal,
                    onUpdateBankAccount = onUpdateBankAccount,
                    onResetBankRates = onResetBankRates,
                    onSavePocketBankRules = onSavePocketBankRules,
                    onResetPocketBankRules = onResetPocketBankRules
                )
            }
        } else {
        // Stage 1: Fixed Bills (Always visible with Add/Edit/Delete management)
        item {
            SectionHeader(
                title = "Tagihan Wajib (Tahap 1)",
                subtitle = "Prioritas utama saat pendapatan masuk",
                trailing = {
                    TextButton(
                        onClick = { showAddFixedBillDialog = true },
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                        modifier = Modifier.testTag("pockets_add_fixed_bill_btn")
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(3.dp))
                        Text("Tagihan", maxLines = 1, fontWeight = FontWeight.Bold)
                    }
                }
            )
        }
        if (fixedPockets.isEmpty()) {
            item {
                FintechCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Belum ada Tagihan Wajib. Tambahkan BPJS, Internet, Listrik, atau sewa.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        FilledTonalButton(onClick = { showAddFixedBillDialog = true }) {
                            Text("Tambah", maxLines = 1)
                        }
                    }
                }
            }
        } else {
            items(fixedPockets, key = { it.id }) { pocket ->
                FixedBillPocketCard(
                    pocket = pocket,
                    fixedStatus = fixedBillMap[pocket.id],
                    hideBalance = hideBalance,
                    onExpenseClick = {
                        expenseSheetPocketId = pocket.id
                        showExpenseSheet = true
                    },
                    onTransferClick = {
                        transferFromPocketId = pocket.id
                        showTransferSheet = true
                    },
                    onEditClick = { editingFixedBill = pocket },
                    onDeleteClick = { deletingFixedBill = pocket }
                )
            }
        }

        // Stage 2: Creative 2-Column Vault Bento Grid
        if (percentagePockets.isNotEmpty()) {
            item {
                SectionHeader(
                    title = "Kantong Alokasi (Tahap 2)",
                    subtitle = "Pembagian persentase otomatis dari sisa dana"
                )
            }
            val gridRows = percentagePockets.chunked(2)
            items(gridRows.size) { rowIdx ->
                val pair = gridRows[rowIdx]
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    pair.forEach { pocket ->
                        VaultGridCard(
                            pocket = pocket,
                            hideBalance = hideBalance,
                            autoRemainderEnabled = state.autoRemainderForReward,
                            onExpenseClick = {
                                expenseSheetPocketId = pocket.id
                                showExpenseSheet = true
                            },
                            onTransferClick = {
                                transferFromPocketId = pocket.id
                                showTransferSheet = true
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    if (pair.size == 1) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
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
}

@Composable
private fun FixedBillPocketCard(
    pocket: PocketEntity,
    fixedStatus: FixedBillStatus?,
    hideBalance: Boolean,
    onExpenseClick: () -> Unit,
    onTransferClick: () -> Unit,
    onEditClick: () -> Unit,
    onDeleteClick: () -> Unit
) {
    val accent = Color(pocket.colorHex)
    val progress = if (fixedStatus != null && fixedStatus.target > 0L) {
        (fixedStatus.paidThisMonth.toFloat() / fixedStatus.target.toFloat()).coerceIn(0f, 1f)
    } else 0f
    val isPaid = fixedStatus?.isPaidOff == true

    FintechCard(
        modifier = Modifier.fillMaxWidth(),
        accentGlow = accent
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                CircularRingBadge(
                    iconKey = pocket.iconKey,
                    colorHex = pocket.colorHex,
                    progress = progress,
                    size = 46.dp
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = pocket.name,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = if (hideBalance) "Rp ••••••" else formatRupiah(pocket.balance),
                        style = MoneyMediumStyle.copy(color = MaterialTheme.colorScheme.onSurface),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(modifier = Modifier.width(6.dp))
                StatusPill(
                    text = if (isPaid) "Lunas ✓" else "Wajib",
                    containerColor = if (isPaid) MaterialTheme.colorScheme.primaryContainer else accent.copy(alpha = 0.14f),
                    contentColor = if (isPaid) Emerald500 else accent
                )
                IconButton(
                    onClick = onEditClick,
                    modifier = Modifier
                        .size(36.dp)
                        .testTag("edit_fixed_bill_${pocket.id}")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Edit,
                        contentDescription = "Ubah ${pocket.name}",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }
                IconButton(
                    onClick = onDeleteClick,
                    modifier = Modifier
                        .size(36.dp)
                        .testTag("delete_fixed_bill_${pocket.id}")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = "Hapus ${pocket.name}",
                        tint = Coral600,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            if (fixedStatus != null && fixedStatus.target > 0L) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = if (hideBalance) "Terpenuhi bulan ini" else "Masuk bln ini: ${formatRupiah(fixedStatus.paidThisMonth)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (hideBalance) "Target Rp••••" else "Target ${formatRupiah(fixedStatus.target)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                PocketActionChip(
                    label = "Bayar / Keluar",
                    icon = Icons.Rounded.ArrowUpward,
                    onClick = onExpenseClick,
                    modifier = Modifier.weight(1f)
                )
                PocketActionChip(
                    label = "Transfer",
                    icon = Icons.Rounded.SwapHoriz,
                    onClick = onTransferClick,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun VaultGridCard(
    pocket: PocketEntity,
    hideBalance: Boolean,
    autoRemainderEnabled: Boolean,
    onExpenseClick: () -> Unit,
    onTransferClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val accent = Color(pocket.colorHex)
    val progress = if (pocket.monthlyTarget > 0L) {
        (pocket.balance.toFloat() / pocket.monthlyTarget.toFloat()).coerceIn(0f, 1f)
    } else 0f
    val pctTag = if (pocket.pocketType() == PocketType.AUTO_REMAINDER && autoRemainderEnabled) {
        "Sisa ${pocket.percentage}%"
    } else {
        "${pocket.percentage}%"
    }

    FintechCard(
        modifier = modifier,
        accentGlow = accent
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    PocketIconBadge(
                        iconKey = pocket.iconKey,
                        colorHex = pocket.colorHex,
                        size = 38.dp,
                        iconSize = 18.dp
                    )
                    StatusPill(
                        text = pctTag,
                        containerColor = accent.copy(alpha = 0.16f),
                        contentColor = accent
                    )
                }

                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = pocket.name,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = if (hideBalance) "Rp ••••••" else formatRupiah(pocket.balance),
                        style = MoneyMediumStyle.copy(color = MaterialTheme.colorScheme.onSurface),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                if (pocket.monthlyTarget > 0L) {
                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        LinearProgressIndicator(
                            progress = { progress },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(CircleShape),
                            color = accent,
                            trackColor = MaterialTheme.colorScheme.surfaceVariant,
                            strokeCap = StrokeCap.Round
                        )
                        Text(
                            text = "${(progress * 100).toInt()}% • Target ${if (hideBalance) "Rp••" else formatRupiah(pocket.monthlyTarget)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    PocketActionChip(
                        label = "Keluar",
                        icon = Icons.Rounded.ArrowUpward,
                        onClick = onExpenseClick,
                        modifier = Modifier.weight(1f)
                    )
                    PocketActionChip(
                        label = "Kirim",
                        icon = Icons.Rounded.SwapHoriz,
                        onClick = onTransferClick,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
    }
}

@Composable
private fun PocketActionChip(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
        modifier = modifier
            .heightIn(min = 38.dp)
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 4.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.size(14.dp)
            )
            Spacer(modifier = Modifier.width(3.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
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

    val quickChips = listOf(
        50_000L to "50 Rb",
        100_000L to "100 Rb",
        250_000L to "250 Rb",
        500_000L to "500 Rb"
    )

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .imePadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Catat Pengeluaran",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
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
                text = "Saldo di ${selectedPocket.name}: ${formatRupiah(selectedPocket.balance)}",
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.SemiBold,
                color = if (insufficient) Coral600 else MaterialTheme.colorScheme.primary
            )

            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text("Keperluan / Deskripsi") },
                placeholder = { Text("Misal: Bayar tagihan WiFi / Belanja harian") },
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

            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(quickChips) { (value, label) ->
                    SuggestionChip(
                        onClick = { amountDigits = value.toString() },
                        label = { Text(label) }
                    )
                }
                if (selectedPocket.balance > 0L) {
                    item {
                        SuggestionChip(
                            onClick = { amountDigits = selectedPocket.balance.toString() },
                            label = { Text("Semua Saldo") }
                        )
                    }
                }
            }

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
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Coral600, contentColor = Color.White),
                contentPadding = PaddingValues(vertical = 15.dp),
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
                .verticalScroll(rememberScrollState())
                .imePadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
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

            if (fromPocket.balance > 0L) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(100_000L to "100 Rb", 250_000L to "250 Rb", 500_000L to "500 Rb").forEach { (v, lbl) ->
                        if (v <= fromPocket.balance) {
                            item {
                                SuggestionChip(onClick = { amountDigits = v.toString() }, label = { Text(lbl) })
                            }
                        }
                    }
                    item {
                        SuggestionChip(
                            onClick = { amountDigits = fromPocket.balance.toString() },
                            label = { Text("Maks (${formatRupiah(fromPocket.balance)})") }
                        )
                    }
                }
            }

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
                shape = RoundedCornerShape(16.dp),
                contentPadding = PaddingValues(vertical = 15.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("confirm_transfer_button")
            ) {
                Text("Transfer Sekarang", fontWeight = FontWeight.Bold)
            }
        }
    }
}
