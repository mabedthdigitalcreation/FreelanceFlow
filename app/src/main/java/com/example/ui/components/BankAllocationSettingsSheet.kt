package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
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
import androidx.compose.ui.unit.sp
import com.example.data.BankAccountEntity
import com.example.data.PocketBankRuleEntity
import com.example.data.PocketEntity
import com.example.data.PocketType
import com.example.domain.BankWalletPlan
import com.example.domain.SmartBankAllocationEngine
import com.example.ui.theme.Emerald500
import com.example.util.formatRupiah
import java.util.Locale
import kotlin.math.roundToInt

private data class DraftPocketRule(
    val pocketId: String,
    val primaryBankId: String,
    val splitEnabled: Boolean,
    val primarySharePct: Int,
    val secondaryBankId: String?
)

/**
 * Interactive Modal Bottom Sheet allowing the user to customize exactly which Bank(s)
 * receive each Pocket's funds (100% to 1 bank, or split X% / (100-X)% across 2 banks),
 * with live projected annual interest preview and 1-tap Reset to Smart Optimal defaults.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BankAllocationSettingsSheet(
    pockets: List<PocketEntity>,
    banks: List<BankAccountEntity>,
    currentPlan: BankWalletPlan,
    hideBalance: Boolean,
    onDismiss: () -> Unit,
    onSaveRules: (List<PocketBankRuleEntity>) -> Unit,
    onResetToSmartDefaults: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val activeBanks = remember(banks) { banks.filter { it.isActive }.ifEmpty { banks } }
    val bankById = remember(banks) { banks.associateBy { it.id } }

    val drafts = remember(pockets, currentPlan.effectiveRules) {
        mutableStateMapOf<String, DraftPocketRule>().apply {
            pockets.forEach { pocket ->
                val eff = currentPlan.effectiveRules[pocket.id]
                val primaryId = eff?.primaryBankId
                    ?.takeIf { id -> activeBanks.any { it.id == id } }
                    ?: activeBanks.firstOrNull()?.id
                    ?: "superbank"
                val secId = eff?.secondaryBankId?.takeIf { id -> id != primaryId && activeBanks.any { it.id == id } }
                val split = secId != null && (eff.primarySharePct in 5..95)
                put(
                    pocket.id,
                    DraftPocketRule(
                        pocketId = pocket.id,
                        primaryBankId = primaryId,
                        splitEnabled = split,
                        primarySharePct = if (split) eff!!.primarySharePct else 100,
                        secondaryBankId = secId ?: activeBanks.firstOrNull { it.id != primaryId }?.id
                    )
                )
            }
        }
    }

    var expandedPocketId by remember { mutableStateOf(pockets.firstOrNull()?.id) }

    // Live simulation of total annual interest & bank totals from the user's current draft edits
    val draftEntities = drafts.values.map { d ->
        val validSec = if (d.splitEnabled && d.secondaryBankId != null && d.secondaryBankId != d.primaryBankId) {
            d.secondaryBankId
        } else null
        PocketBankRuleEntity(
            pocketId = d.pocketId,
            primaryBankId = d.primaryBankId,
            primarySharePct = if (validSec != null) d.primarySharePct.coerceIn(5, 95) else 100,
            secondaryBankId = validSec
        )
    }
    val simulatedPlan = remember(draftEntities, pockets, banks) {
        SmartBankAllocationEngine.computeWalletPlan(pockets, banks, draftEntities)
    }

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
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(Emerald500.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Tune,
                        contentDescription = null,
                        tint = Emerald500,
                        modifier = Modifier.size(21.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Atur Alokasi Dompet Bank",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "Tentukan bank tujuan & persentase split untuk tiap kantong",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Live Simulated Yield Summary Banner
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = Emerald500.copy(alpha = 0.10f),
                border = BorderStroke(1.dp, Emerald500.copy(alpha = 0.28f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Simulasi Est. Bunga / Tahun",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = if (hideBalance) "+Rp ••••••" else "+${formatRupiah(simulatedPlan.totalAnnualInterestIdr)}",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = Emerald500,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        StatusPill(
                            text = "Avg ${String.format(Locale("id", "ID"), "%.2f", simulatedPlan.weightedAverageRatePct)}% p.a.",
                            containerColor = Emerald500.copy(alpha = 0.16f),
                            contentColor = Emerald500
                        )
                    }

                    // Live Bank Totals Mini Preview Row
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(simulatedPlan.cards.filter { it.bank.isActive }, key = { "sim_${it.bank.id}" }) { card ->
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = Color(card.bank.primaryColorHex),
                                border = BorderStroke(1.dp, Color(card.bank.accentColorHex).copy(alpha = 0.5f))
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
                                    verticalArrangement = Arrangement.spacedBy(1.dp)
                                ) {
                                    Text(
                                        text = card.bank.shortCode,
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                        fontWeight = FontWeight.ExtraBold,
                                        color = Color(card.bank.accentColorHex),
                                        maxLines = 1
                                    )
                                    Text(
                                        text = if (hideBalance) "Rp•••" else formatRupiah(card.allocatedAmount),
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Per-Pocket Editable Bank Routing Cards
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                pockets.forEach { pocket ->
                    val draft = drafts[pocket.id] ?: return@forEach
                    val isExpanded = expandedPocketId == pocket.id
                    val primaryBank = bankById[draft.primaryBankId]
                    val secondaryBank = if (draft.splitEnabled) bankById[draft.secondaryBankId] else null

                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = if (isExpanded) 0.65f else 0.42f),
                        border = BorderStroke(
                            width = if (isExpanded) 1.2.dp else 0.8.dp,
                            color = if (isExpanded) Color(pocket.colorHex).copy(alpha = 0.6f)
                            else MaterialTheme.colorScheme.outlineVariant
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            // Accordion Header
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        expandedPocketId = if (isExpanded) null else pocket.id
                                    }
                                    .padding(horizontal = 14.dp, vertical = 12.dp)
                                    .testTag("alloc_rule_pocket_${pocket.id}"),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(12.dp)
                                            .clip(CircleShape)
                                            .background(Color(pocket.colorHex))
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = pocket.name,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        val routingLabel = buildString {
                                            if (primaryBank != null) {
                                                append(primaryBank.shortCode)
                                                if (secondaryBank != null && secondaryBank.id != primaryBank.id) {
                                                    append(" ${draft.primarySharePct}% + ${secondaryBank.shortCode} ${100 - draft.primarySharePct}%")
                                                } else {
                                                    append(" 100%")
                                                }
                                            }
                                            if (!hideBalance) {
                                                append(" • ${formatRupiah(pocket.balance)}")
                                            }
                                        }
                                        Text(
                                            text = routingLabel,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.width(6.dp))
                                Icon(
                                    imageVector = if (isExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            // Expandable Bank Picker + 2-Bank Split Slider
                            AnimatedVisibility(visible = isExpanded) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(start = 14.dp, end = 14.dp, bottom = 14.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    val badgeDesc = if (pocket.pocketType() == PocketType.FIXED_BILL) {
                                        "Tagihan Wajib • Target ${formatRupiah(pocket.monthlyTarget)}/bln"
                                    } else {
                                        "Budget ${pocket.percentage}% dari sisa pendapatan"
                                    }
                                    Text(
                                        text = badgeDesc,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )

                                    Text(
                                        text = "Bank Utama",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )

                                    BankChoiceChipRow(
                                        banks = activeBanks,
                                        selectedBankId = draft.primaryBankId,
                                        onSelect = { newPrimaryId ->
                                            val adjustedSecondary = if (draft.secondaryBankId == newPrimaryId) {
                                                activeBanks.firstOrNull { it.id != newPrimaryId }?.id
                                            } else {
                                                draft.secondaryBankId
                                            }
                                            drafts[pocket.id] = draft.copy(
                                                primaryBankId = newPrimaryId,
                                                secondaryBankId = adjustedSecondary
                                            )
                                        }
                                    )

                                    // Optional 2-Bank Split Toggle
                                    if (activeBanks.size >= 2) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = "Bagi ke 2 Bank (Split)",
                                                    style = MaterialTheme.typography.labelMedium,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = MaterialTheme.colorScheme.onSurface
                                                )
                                                Text(
                                                    text = "Pisahkan saldo kantong ini ke 2 rekening berbeda",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                            Switch(
                                                checked = draft.splitEnabled,
                                                onCheckedChange = { enabled ->
                                                    val secId = draft.secondaryBankId
                                                        ?.takeIf { it != draft.primaryBankId }
                                                        ?: activeBanks.firstOrNull { it.id != draft.primaryBankId }?.id
                                                    drafts[pocket.id] = draft.copy(
                                                        splitEnabled = enabled,
                                                        primarySharePct = if (enabled) {
                                                            if (draft.primarySharePct in 5..95) draft.primarySharePct else 60
                                                        } else 100,
                                                        secondaryBankId = secId
                                                    )
                                                },
                                                modifier = Modifier.testTag("split_toggle_${pocket.id}")
                                            )
                                        }

                                        AnimatedVisibility(visible = draft.splitEnabled) {
                                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                                Text(
                                                    text = "Bank Kedua (${100 - draft.primarySharePct}%)",
                                                    style = MaterialTheme.typography.labelMedium,
                                                    fontWeight = FontWeight.Bold,
                                                    color = MaterialTheme.colorScheme.onSurface
                                                )

                                                val secondaryCandidates = activeBanks.filter { it.id != draft.primaryBankId }
                                                BankChoiceChipRow(
                                                    banks = secondaryCandidates,
                                                    selectedBankId = draft.secondaryBankId,
                                                    onSelect = { newSecId ->
                                                        drafts[pocket.id] = draft.copy(secondaryBankId = newSecId)
                                                    }
                                                )

                                                // Split Ratio Slider (5% to 95%, step 5%)
                                                val pAmt = (pocket.balance * draft.primarySharePct.toLong()) / 100L
                                                val sAmt = pocket.balance - pAmt
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.SpaceBetween
                                                ) {
                                                    Text(
                                                        text = "${primaryBank?.shortCode ?: "Bank 1"}: ${draft.primarySharePct}% (${if (hideBalance) "Rp••" else formatRupiah(pAmt)})",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        fontWeight = FontWeight.Bold,
                                                        color = MaterialTheme.colorScheme.primary,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis,
                                                        modifier = Modifier.weight(1f)
                                                    )
                                                    Spacer(modifier = Modifier.width(6.dp))
                                                    Text(
                                                        text = "${secondaryBank?.shortCode ?: "Bank 2"}: ${100 - draft.primarySharePct}% (${if (hideBalance) "Rp••" else formatRupiah(sAmt)})",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        fontWeight = FontWeight.SemiBold,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }
                                                Slider(
                                                    value = draft.primarySharePct.toFloat(),
                                                    onValueChange = { raw ->
                                                        val snapped = ((raw / 5f).roundToInt() * 5).coerceIn(5, 95)
                                                        drafts[pocket.id] = draft.copy(primarySharePct = snapped)
                                                    },
                                                    valueRange = 5f..95f,
                                                    steps = 17,
                                                    colors = SliderDefaults.colors(
                                                        thumbColor = Emerald500,
                                                        activeTrackColor = Emerald500
                                                    )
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

            Spacer(modifier = Modifier.height(2.dp))

            // Action Buttons: Reset Smart Optimal + Save Custom Rules
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onResetToSmartDefaults,
                    shape = RoundedCornerShape(16.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("reset_bank_allocation_rules_btn")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.RestartAlt,
                        contentDescription = null,
                        modifier = Modifier.size(17.dp)
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(
                        text = "Otomatis",
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        softWrap = false
                    )
                }

                Button(
                    onClick = { onSaveRules(draftEntities) },
                    shape = RoundedCornerShape(16.dp),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 14.dp),
                    modifier = Modifier
                        .weight(1.45f)
                        .heightIn(min = 48.dp)
                        .testTag("save_bank_allocation_rules_btn")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        modifier = Modifier.size(17.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Simpan Alokasi",
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
        }
    }
}

@Composable
private fun BankChoiceChipRow(
    banks: List<BankAccountEntity>,
    selectedBankId: String?,
    onSelect: (String) -> Unit
) {
    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items(banks, key = { it.id }) { bank ->
            val selected = bank.id == selectedBankId
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = if (selected) Color(bank.primaryColorHex) else MaterialTheme.colorScheme.surface,
                border = BorderStroke(
                    width = if (selected) 1.5.dp else 1.dp,
                    color = if (selected) Color(bank.accentColorHex) else MaterialTheme.colorScheme.outlineVariant
                ),
                modifier = Modifier
                    .heightIn(min = 42.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .clickable { onSelect(bank.id) }
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    if (selected) {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = null,
                            tint = Color(bank.accentColorHex),
                            modifier = Modifier.size(14.dp)
                        )
                    }
                    Text(
                        text = bank.bankName.substringBefore(" ("),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (selected) Color.White else MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        softWrap = false
                    )
                    Text(
                        text = "${SmartBankAllocationEngine.formatRateShort(bank.savingsRatePct)}%",
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                        fontWeight = FontWeight.SemiBold,
                        color = if (selected) Color(bank.accentColorHex) else MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
        }
    }
}
