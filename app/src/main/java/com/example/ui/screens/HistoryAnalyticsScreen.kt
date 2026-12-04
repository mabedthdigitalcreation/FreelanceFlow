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
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.ShowChart
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import com.example.R
import com.example.data.PocketEntity
import com.example.data.TransactionType
import com.example.data.TransactionWithAllocations
import com.example.ui.FreelanceFlowUiState
import com.example.ui.components.FintechCard
import com.example.ui.components.MonthlyIncomeBarChart
import com.example.ui.components.PocketDistributionDonutChart
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.components.Tactile3DButton
import com.example.ui.theme.Coral600
import com.example.ui.theme.Emerald500
import com.example.ui.theme.MoneyMediumStyle
import com.example.ui.theme.MoneySmallStyle
import com.example.util.formatCompactRupiah
import com.example.util.formatDateShort
import com.example.util.formatRupiah

private enum class HistoryFilterType(val label: String) {
    ALL("Semua"),
    INCOME("Pemasukan"),
    EXPENSE("Pengeluaran"),
    TRANSFER("Transfer")
}

@Composable
fun HistoryAnalyticsScreen(
    state: FreelanceFlowUiState,
    onExportJson: () -> Unit,
    onExportCsv: () -> Unit,
    onDeleteTransaction: (TransactionWithAllocations) -> Unit,
    modifier: Modifier = Modifier
) {
    val hideBalance = state.hideBalance
    val pocketMap = remember(state.pockets) { state.pockets.associateBy { it.id } }

    var selectedType by remember { mutableStateOf(HistoryFilterType.ALL) }
    var selectedPocketId by remember { mutableStateOf<String?>(null) }
    var searchQuery by remember { mutableStateOf("") }
    var pendingDeleteTx by remember { mutableStateOf<TransactionWithAllocations?>(null) }

    val filteredTransactions = remember(state.transactions, selectedType, selectedPocketId, searchQuery) {
        state.transactions.filter { entry ->
            val tx = entry.transaction
            val typeMatch = when (selectedType) {
                HistoryFilterType.ALL -> true
                HistoryFilterType.INCOME -> tx.transactionType() == TransactionType.INCOME
                HistoryFilterType.EXPENSE -> tx.transactionType() == TransactionType.EXPENSE
                HistoryFilterType.TRANSFER -> tx.transactionType() == TransactionType.TRANSFER
            }
            val pocketMatch = if (selectedPocketId == null) {
                true
            } else {
                tx.pocketId == selectedPocketId ||
                    tx.targetPocketId == selectedPocketId ||
                    entry.allocations.any { it.pocketId == selectedPocketId && it.amount > 0L }
            }
            val queryMatch = searchQuery.isBlank() ||
                tx.title.contains(searchQuery, ignoreCase = true) ||
                tx.note.contains(searchQuery, ignoreCase = true)

            typeMatch && pocketMatch && queryMatch
        }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 108.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Header + Export actions
        item {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "Analitik & Riwayat",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground
                )

                // Executive Insight Bento Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    FintechCard(
                        modifier = Modifier.weight(1f),
                        accentGlow = Emerald500
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.ShowChart,
                                    contentDescription = null,
                                    tint = Emerald500,
                                    modifier = Modifier.size(17.dp)
                                )
                                Text(
                                    text = "Rata-rata/Bln",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text(
                                text = if (hideBalance) "Rp ••••" else formatCompactRupiah(state.averageMonthlyIncome),
                                style = MoneyMediumStyle.copy(color = MaterialTheme.colorScheme.onSurface),
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Income project",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    FintechCard(
                        modifier = Modifier.weight(1f),
                        accentGlow = MaterialTheme.colorScheme.secondary
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Savings,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.secondary,
                                    modifier = Modifier.size(17.dp)
                                )
                                Text(
                                    text = "Rasio Aset Aman",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text(
                                text = "${state.savingsRatePercent}%",
                                style = MoneyMediumStyle.copy(color = MaterialTheme.colorScheme.primary),
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Darurat + Tabungan",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                // 3D Pushable Export Actions
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Tactile3DButton(
                        onClick = onExportJson,
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                        cornerRadius = 16.dp,
                        depth = 4.dp,
                        testTagName = "export_json_button",
                        modifier = Modifier.weight(1f)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                Icons.Rounded.Download,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.size(17.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Backup JSON",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    Tactile3DButton(
                        onClick = onExportCsv,
                        containerColor = MaterialTheme.colorScheme.surfaceVariant,
                        contentColor = MaterialTheme.colorScheme.onSurface,
                        cornerRadius = 16.dp,
                        depth = 4.dp,
                        testTagName = "export_csv_button",
                        modifier = Modifier.weight(1f)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                Icons.Rounded.Download,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(17.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Export CSV",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }

        // Interactive 3D Extruded Donut Chart Card
        item {
            FintechCard(
                modifier = Modifier.fillMaxWidth(),
                accentGlow = MaterialTheme.colorScheme.primary
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    SectionHeader(
                        title = "Distribusi Saldo 3D",
                        subtitle = "Ketuk segmen cincin 3D atau daftar untuk menyorot"
                    )
                    PocketDistributionDonutChart(
                        pockets = state.pockets,
                        hideBalance = hideBalance
                    )
                }
            }
        }

        // Interactive 3D Cylindrical 6-Month Bar Chart Card
        item {
            FintechCard(
                modifier = Modifier.fillMaxWidth(),
                accentGlow = Emerald500
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    SectionHeader(
                        title = "Tren Pendapatan Bulanan",
                        subtitle = "Ketuk pilar bulan 3D untuk detail nominal"
                    )
                    MonthlyIncomeBarChart(
                        points = state.monthlyIncomeTrend,
                        hideBalance = hideBalance
                    )
                }
            }
        }

        // Filter & Search
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SectionHeader(
                    title = "Riwayat Transaksi SQL",
                    subtitle = "${filteredTransactions.size} transaksi tercatat"
                )

                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Cari project, klien, atau catatan...") },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("history_search_input")
                )

                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(HistoryFilterType.entries) { filter ->
                        FilterChip(
                            selected = selectedType == filter,
                            onClick = { selectedType = filter },
                            label = { Text(filter.label) },
                            modifier = Modifier.testTag("filter_type_${filter.name.lowercase()}")
                        )
                    }
                }

                if (state.pockets.isNotEmpty()) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        item {
                            FilterChip(
                                selected = selectedPocketId == null,
                                onClick = { selectedPocketId = null },
                                label = { Text("Semua Kantong") }
                            )
                        }
                        items(state.pockets, key = { "filter_${it.id}" }) { pocket ->
                            FilterChip(
                                selected = selectedPocketId == pocket.id,
                                onClick = {
                                    selectedPocketId = if (selectedPocketId == pocket.id) null else pocket.id
                                },
                                label = { Text(pocket.name) }
                            )
                        }
                    }
                }
            }
        }

        // Transaction Feed
        if (filteredTransactions.isEmpty()) {
            item {
                FintechCard(
                    modifier = Modifier.fillMaxWidth(),
                    accentGlow = Emerald500
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.img_3d_wallet_badge_1796309621032),
                            contentDescription = "Ilustrasi dompet 3D kosong",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(72.dp)
                                .clip(RoundedCornerShape(20.dp))
                                .border(1.dp, Color.White.copy(alpha = 0.35f), RoundedCornerShape(20.dp))
                        )
                        Text(
                            text = if (state.transactions.isEmpty()) "Belum ada riwayat transaksi" else "Tidak ada transaksi yang cocok",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = if (state.transactions.isEmpty()) {
                                "Database transaksi SQL masih kosong. Catat pendapatan project pertamamu di tab Income."
                            } else {
                                "Coba ubah filter kategori atau kata kunci pencarian."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        } else {
            items(filteredTransactions, key = { it.transaction.id }) { entry ->
                TransactionHistoryCard(
                    entry = entry,
                    pocketMap = pocketMap,
                    hideBalance = hideBalance,
                    onRequestDelete = { pendingDeleteTx = entry }
                )
            }
        }
    }

    pendingDeleteTx?.let { entry ->
        AlertDialog(
            onDismissRequest = { pendingDeleteTx = null },
            title = { Text("Hapus Transaksi?") },
            text = {
                Text("Transaksi \"${entry.transaction.title}\" akan dihapus dari database SQL dan saldo kantong terkait akan otomatis dikembalikan ke kondisi sebelumnya.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteTransaction(entry)
                        pendingDeleteTx = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Coral600, contentColor = Color.White)
                ) {
                    Text("Hapus")
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteTx = null }) {
                    Text("Batal")
                }
            }
        )
    }
}

@Composable
private fun TransactionHistoryCard(
    entry: TransactionWithAllocations,
    pocketMap: Map<String, PocketEntity>,
    hideBalance: Boolean,
    onRequestDelete: () -> Unit
) {
    val tx = entry.transaction
    val txType = tx.transactionType()
    val allocations = remember(entry.allocations) { entry.allocations.filter { it.amount > 0L } }
    var expanded by remember(tx.id) { mutableStateOf(false) }

    val (icon, tint, sign) = when (txType) {
        TransactionType.INCOME -> Triple(Icons.Rounded.ArrowDownward, Emerald500, "+")
        TransactionType.EXPENSE -> Triple(Icons.Rounded.ArrowUpward, Coral600, "-")
        TransactionType.TRANSFER -> Triple(Icons.Rounded.SwapHoriz, MaterialTheme.colorScheme.secondary, "")
    }

    FintechCard(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.large)
            .clickable { expanded = !expanded }
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(15.dp))
                        .background(
                            Brush.linearGradient(
                                colors = listOf(
                                    tint.copy(alpha = 0.28f),
                                    tint.copy(alpha = 0.12f)
                                )
                            )
                        )
                        .border(1.dp, Color.White.copy(alpha = 0.3f), RoundedCornerShape(15.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = tint,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = tx.title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(3.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = formatDateShort(tx.dateMillis),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (txType == TransactionType.INCOME && tx.statusEnum() != null) {
                            StatusPill(
                                text = tx.statusEnum()!!.label,
                                containerColor = MaterialTheme.colorScheme.primaryContainer,
                                contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        } else if (txType == TransactionType.EXPENSE && tx.pocketId != null) {
                            val pName = pocketMap[tx.pocketId]?.name ?: tx.pocketId
                            StatusPill(
                                text = pName,
                                containerColor = MaterialTheme.colorScheme.surfaceVariant,
                                contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.width(8.dp))
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = if (hideBalance) "Rp••••" else "$sign${formatRupiah(tx.amount)}",
                        style = MoneySmallStyle,
                        fontWeight = FontWeight.Bold,
                        color = tint,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = if (expanded) "Tutup" else "Detail",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Icon(
                            imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }

            if (tx.note.isNotBlank()) {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = tx.note,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            AnimatedVisibility(visible = expanded) {
                Column(
                    modifier = Modifier.padding(top = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    if (allocations.isNotEmpty()) {
                        Text(
                            text = "Rincian Alokasi Smart Hybrid (Relasi SQL):",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(top = 4.dp)
                        )
                        allocations.forEach { rec ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                val stageLabel = if (rec.stage == 1) "Tahap 1" else "${rec.percentageApplied}%"
                                Text(
                                    text = "${rec.pocketName} ($stageLabel)",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = if (hideBalance) "Rp••••" else formatRupiah(rec.amount),
                                    style = MoneySmallStyle,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp),
                        horizontalArrangement = Arrangement.End
                    ) {
                        TextButton(
                            onClick = onRequestDelete,
                            colors = ButtonDefaults.textButtonColors(contentColor = Coral600),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteOutline,
                                contentDescription = "Hapus transaksi",
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Hapus & Rollback Saldo", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            }
        }
    }
}
