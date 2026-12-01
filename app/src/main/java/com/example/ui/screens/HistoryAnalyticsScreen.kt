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
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.PocketEntity
import com.example.data.TransactionEntity
import com.example.data.TransactionType
import com.example.ui.FreelanceFlowUiState
import com.example.ui.components.FintechCard
import com.example.ui.components.MonthlyIncomeBarChart
import com.example.ui.components.PocketDistributionDonutChart
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.theme.Coral600
import com.example.ui.theme.Emerald500
import com.example.ui.theme.MoneySmallStyle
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
    modifier: Modifier = Modifier
) {
    val hideBalance = state.userPrefs.hideBalance
    val pocketMap = remember(state.pockets) { state.pockets.associateBy { it.id } }

    var selectedType by remember { mutableStateOf(HistoryFilterType.ALL) }
    var selectedPocketId by remember { mutableStateOf<String?>(null) }
    var searchQuery by remember { mutableStateOf("") }

    val filteredTransactions = remember(state.transactions, selectedType, selectedPocketId, searchQuery) {
        state.transactions.filter { tx ->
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
                    tx.parsedAllocations().any { it.pocketId == selectedPocketId && it.amount > 0L }
            }
            val queryMatch = searchQuery.isBlank() ||
                tx.title.contains(searchQuery, ignoreCase = true) ||
                tx.note.contains(searchQuery, ignoreCase = true)

            typeMatch && pocketMatch && queryMatch
        }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Header + Export buttons
        item {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "Riwayat & Analitik",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    FilledTonalButton(
                        onClick = onExportJson,
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(vertical = 10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("export_json_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Download,
                            contentDescription = null,
                            modifier = Modifier.size(17.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Backup JSON")
                    }
                    OutlinedButton(
                        onClick = onExportCsv,
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(vertical = 10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("export_csv_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Download,
                            contentDescription = null,
                            modifier = Modifier.size(17.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Export CSV")
                    }
                }
            }
        }

        // Donut Chart Card
        item {
            FintechCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    SectionHeader(
                        title = "Distribusi Saldo Kantong",
                        subtitle = "Proporsi dana aktif di setiap kantong"
                    )
                    PocketDistributionDonutChart(
                        pockets = state.pockets,
                        hideBalance = hideBalance
                    )
                }
            }
        }

        // Monthly Bar Chart Card
        item {
            FintechCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    SectionHeader(
                        title = "Tren Pendapatan Bulanan",
                        subtitle = "Total pemasukan project 6 bulan terakhir"
                    )
                    MonthlyIncomeBarChart(
                        points = state.monthlyIncomeTrend,
                        hideBalance = hideBalance
                    )
                }
            }
        }

        // Filter & Search Section
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SectionHeader(
                    title = "Daftar Transaksi",
                    subtitle = "${filteredTransactions.size} transaksi ditampilkan"
                )

                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Cari project, klien, atau catatan...") },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.Search,
                            contentDescription = null
                        )
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("history_search_input")
                )

                // Transaction type chips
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

                // Pocket category chips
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

        // Transaction List
        if (filteredTransactions.isEmpty()) {
            item {
                FintechCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = if (state.transactions.isEmpty()) "Belum ada riwayat transaksi" else "Tidak ada transaksi yang cocok",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = if (state.transactions.isEmpty()) {
                                "Semua data kosong. Mulai catat pendapatan project pertamamu di tab Input Income."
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
            items(filteredTransactions, key = { it.id }) { tx ->
                TransactionHistoryCard(
                    tx = tx,
                    pocketMap = pocketMap,
                    hideBalance = hideBalance
                )
            }
        }
    }
}

@Composable
private fun TransactionHistoryCard(
    tx: TransactionEntity,
    pocketMap: Map<String, PocketEntity>,
    hideBalance: Boolean
) {
    val txType = tx.transactionType()
    val allocations = remember(tx.allocationsJson) { tx.parsedAllocations().filter { it.amount > 0L } }
    var expanded by remember(tx.id) { mutableStateOf(false) }

    val (icon, tint, sign) = when (txType) {
        TransactionType.INCOME -> Triple(Icons.Rounded.ArrowDownward, Emerald500, "+")
        TransactionType.EXPENSE -> Triple(Icons.Rounded.ArrowUpward, Coral600, "-")
        TransactionType.TRANSFER -> Triple(Icons.Rounded.SwapHoriz, MaterialTheme.colorScheme.secondary, "")
    }

    FintechCard(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.medium)
            .clickable(enabled = allocations.isNotEmpty()) { expanded = !expanded }
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(tint.copy(alpha = 0.14f)),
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
                    Spacer(modifier = Modifier.height(2.dp))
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
                        color = tint
                    )
                    if (allocations.isNotEmpty()) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = if (expanded) "Tutup" else "Rincian",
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
            }

            if (tx.note.isNotBlank()) {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = tx.note,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            AnimatedVisibility(visible = expanded && allocations.isNotEmpty()) {
                Column(
                    modifier = Modifier.padding(top = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Text(
                        text = "Rincian Alokasi Smart Hybrid:",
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
            }
        }
    }
}
