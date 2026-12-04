package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Contactless
import androidx.compose.material.icons.rounded.CreditCard
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.ViewAgenda
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.example.data.BankAccountEntity
import com.example.data.PocketBankRuleEntity
import com.example.data.PocketEntity
import com.example.domain.BankAllocationCardPlan
import com.example.domain.BankWalletPlan
import com.example.domain.SmartBankAllocationEngine
import com.example.ui.theme.Amber600
import com.example.ui.theme.Cobalt500
import com.example.ui.theme.Emerald500
import com.example.ui.theme.MintGlow
import com.example.ui.theme.MoneyDisplayStyle
import com.example.ui.theme.MoneyMediumStyle
import com.example.ui.theme.MoneySmallStyle
import com.example.util.formatRupiah
import java.util.Locale

/**
 * Full-featured 3D Multi-Bank Wallet View showing:
 * 1. Smart Yield Winner & Extra Passive Income summary
 * 2. Interactive Apple-Wallet-style 3D Bank Card Deck (Tumpuk / Semua mode)
 * 3. Active Bank Card detailed pocket breakdown & tips
 * 4. Side-by-side Interest Rate Comparison chart (Superbank vs SeaBank vs Jago vs blu vs BRI)
 */
@Composable
fun BankWalletContent(
    pockets: List<PocketEntity>,
    banks: List<BankAccountEntity>,
    plan: BankWalletPlan,
    hideBalance: Boolean,
    openAllocationSettingsSignal: Int = 0,
    onUpdateBankAccount: (BankAccountEntity, Double, Double, String, Boolean) -> Unit,
    onResetBankRates: () -> Unit,
    onSavePocketBankRules: (List<PocketBankRuleEntity>) -> Unit,
    onResetPocketBankRules: () -> Unit,
    modifier: Modifier = Modifier
) {
    var isStackedWalletMode by remember { mutableStateOf(true) }
    var selectedBankId by remember(plan.cards.size) {
        mutableStateOf(plan.highestYieldBank?.id ?: plan.cards.firstOrNull()?.bank?.id)
    }
    var editingBank by remember { mutableStateOf<BankAccountEntity?>(null) }
    var showAllocationSettingsSheet by remember { mutableStateOf(false) }

    LaunchedEffect(openAllocationSettingsSignal) {
        if (openAllocationSettingsSignal > 0) {
            showAllocationSettingsSheet = true
        }
    }

    val selectedPlan = plan.cards.firstOrNull { it.bank.id == selectedBankId } ?: plan.cards.firstOrNull()

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        // 1. Smart Yield Optimizer Banner + Direct "Atur Alokasi" CTA
        SmartYieldSummaryCard(
            plan = plan,
            hideBalance = hideBalance,
            onOpenAllocationSettings = { showAllocationSettingsSheet = true }
        )

        // 2. Wallet Deck Header with Tumpuk / Semua Toggle
        SectionHeader(
            title = "Dompet Kartu Bank (${plan.cards.size})",
            subtitle = if (isStackedWalletMode) "Ketuk kartu bank untuk melihat rincian alokasi" else "Semua kartu bank & nominal alokasi dana",
            trailing = {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.75f),
                    modifier = Modifier
                        .clip(CircleShape)
                        .clickable { isStackedWalletMode = !isStackedWalletMode }
                        .testTag("toggle_wallet_stack_mode")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = if (isStackedWalletMode) Icons.Rounded.ViewAgenda else Icons.Rounded.Layers,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = if (isStackedWalletMode) "Daftar" else "Tumpuk",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }
        )

        // 3. Interactive 3D Bank Card Wallet (Stacked Deck or Full List)
        if (plan.cards.isNotEmpty()) {
            if (isStackedWalletMode) {
                StackedBankWalletDeck(
                    cards = plan.cards,
                    selectedBankId = selectedPlan?.bank?.id,
                    hideBalance = hideBalance,
                    onSelectCard = { selectedBankId = it }
                )

                // Expanded detail sheet for the selected card right below the wallet deck
                selectedPlan?.let { activeCard ->
                    SelectedBankDetailPanel(
                        cardPlan = activeCard,
                        hideBalance = hideBalance,
                        onEditBank = { editingBank = activeCard.bank },
                        onOpenAllocationSettings = { showAllocationSettingsSheet = true }
                    )
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    plan.cards.forEach { cardPlan ->
                        val isSelected = cardPlan.bank.id == selectedPlan?.bank?.id
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            BankDebitCard3D(
                                cardPlan = cardPlan,
                                hideBalance = hideBalance,
                                isHighlighted = isSelected,
                                onClick = { selectedBankId = cardPlan.bank.id },
                                modifier = Modifier.fillMaxWidth()
                            )
                            AnimatedVisibility(visible = isSelected) {
                                SelectedBankDetailPanel(
                                    cardPlan = cardPlan,
                                    hideBalance = hideBalance,
                                    onEditBank = { editingBank = cardPlan.bank },
                                    onOpenAllocationSettings = { showAllocationSettingsSheet = true }
                                )
                            }
                        }
                    }
                }
            }
        }

        // 4. Verified Interest Rate Comparison Table (Superbank vs SeaBank vs Bank Jago vs blu vs BRI)
        BankInterestComparisonCard(
            plan = plan,
            onEditBank = { editingBank = it },
            onResetDefaults = onResetBankRates
        )
    }

    if (showAllocationSettingsSheet && pockets.isNotEmpty() && banks.isNotEmpty()) {
        BankAllocationSettingsSheet(
            pockets = pockets,
            banks = banks,
            currentPlan = plan,
            hideBalance = hideBalance,
            onDismiss = { showAllocationSettingsSheet = false },
            onSaveRules = { rules ->
                onSavePocketBankRules(rules)
                showAllocationSettingsSheet = false
            },
            onResetToSmartDefaults = {
                onResetPocketBankRules()
                showAllocationSettingsSheet = false
            }
        )
    }

    editingBank?.let { bank ->
        EditBankAccountSheet(
            bank = bank,
            onDismiss = { editingBank = null },
            onSave = { savRate, depRate, hint, active ->
                onUpdateBankAccount(bank, savRate, depRate, hint, active)
                editingBank = null
            }
        )
    }
}

@Composable
private fun SmartYieldSummaryCard(
    plan: BankWalletPlan,
    hideBalance: Boolean,
    onOpenAllocationSettings: () -> Unit
) {
    val topBank = plan.highestYieldBank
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
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(Emerald500.copy(alpha = 0.16f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = Emerald500,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Rekomendasi Alokasi Multi-Bank",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "Sinkron otomatis dengan persentase budgeting SQL",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Spacer(modifier = Modifier.width(6.dp))
                if (topBank != null) {
                    StatusPill(
                        text = "🏆 ${topBank.shortCode} ${SmartBankAllocationEngine.formatRateShort(topBank.savingsRatePct)}%",
                        containerColor = Emerald500.copy(alpha = 0.16f),
                        contentColor = Emerald500
                    )
                }
            }

            if (plan.headlineRecommendation.isNotBlank()) {
                Text(
                    text = plan.headlineRecommendation,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            // 2x1 Yield Metric Pills
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                    modifier = Modifier.weight(1f)
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = "Est. Bunga / Tahun",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = if (hideBalance) "Rp ••••••" else "+${formatRupiah(plan.totalAnnualInterestIdr)}",
                            style = MoneySmallStyle,
                            fontWeight = FontWeight.Bold,
                            color = Emerald500,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "Rata-rata ${String.format(Locale("id", "ID"), "%.2f", plan.weightedAverageRatePct)}% p.a.",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = Emerald500.copy(alpha = 0.10f),
                    border = BorderStroke(1.dp, Emerald500.copy(alpha = 0.28f)),
                    modifier = Modifier.weight(1f)
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = "Extra vs Cuma di BRI",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = if (hideBalance) "Rp ••••••" else "+${formatRupiah(plan.extraAnnualGainVsBriIdr)}",
                            style = MoneySmallStyle,
                            fontWeight = FontWeight.Bold,
                            color = Emerald500,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "Per bulan ~${if (hideBalance) "Rp••" else formatRupiah(plan.totalMonthlyInterestIdr)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            // Prominent 3D CTA to customize how each pocket routes into the 5 Bank Wallet cards
            Tactile3DButton(
                onClick = onOpenAllocationSettings,
                containerColor = Emerald500,
                contentColor = Color(0xFF022C22),
                depth = 4.dp,
                cornerRadius = 16.dp,
                testTagName = "open_bank_allocation_settings_btn",
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 11.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Tune,
                        contentDescription = null,
                        tint = Color(0xFF022C22),
                        modifier = Modifier.size(17.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (plan.hasCustomRules) "Ubah Alokasi Bank (Mode Kustom)" else "Atur Alokasi Dana ke Bank",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF022C22),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

/**
 * Apple-Wallet / Google-Wallet style stacked 3D Bank Card Deck.
 * Inactive cards sit cleanly stacked at the top with their Bank Name, Interest Pill, and Allocated IDR
 * fully visible on each 72dp header strip; the selected card slides to the bottom front-stage showing
 * the entire 3D metallic debit card face!
 */
@Composable
private fun StackedBankWalletDeck(
    cards: List<BankAllocationCardPlan>,
    selectedBankId: String?,
    hideBalance: Boolean,
    onSelectCard: (String) -> Unit
) {
    val orderedCards = remember(cards, selectedBankId) {
        val selected = cards.firstOrNull { it.bank.id == selectedBankId } ?: cards.firstOrNull()
        val others = cards.filter { it.bank.id != selected?.bank?.id }
        if (selected != null) others + selected else cards
    }

    val headerPeek = 68.dp
    val frontCardHeight = 196.dp
    val totalDeckHeight = headerPeek * (orderedCards.size - 1).coerceAtLeast(0) + frontCardHeight

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(totalDeckHeight)
            .testTag("bank_wallet_deck")
    ) {
        orderedCards.forEachIndexed { index, cardPlan ->
            val isFront = index == orderedCards.lastIndex
            val targetOffsetY = headerPeek * index
            val animatedOffsetY by animateDpAsState(
                targetValue = targetOffsetY,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessMediumLow
                ),
                label = "wallet_card_offset_${cardPlan.bank.id}"
            )
            val horizontalInset by animateDpAsState(
                targetValue = if (isFront) 0.dp else ((orderedCards.lastIndex - index) * 3).coerceAtMost(12).dp,
                animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                label = "wallet_card_inset_${cardPlan.bank.id}"
            )

            BankDebitCard3D(
                cardPlan = cardPlan,
                hideBalance = hideBalance,
                isHighlighted = isFront,
                onClick = { onSelectCard(cardPlan.bank.id) },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = horizontalInset)
                    .offset(y = animatedOffsetY)
                    .zIndex(index.toFloat())
            )
        }
    }
}

/**
 * Tactile 3D Metallic Bank Card featuring brand gradient, EMV chip, contactless badge,
 * interest rate tag, and exact allocated Rupiah amount.
 */
@Composable
fun BankDebitCard3D(
    cardPlan: BankAllocationCardPlan,
    hideBalance: Boolean,
    isHighlighted: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val bank = cardPlan.bank
    val primaryColor = Color(bank.primaryColorHex)
    val secondaryColor = Color(bank.secondaryColorHex)
    val accentColor = Color(bank.accentColorHex)
    val shape = RoundedCornerShape(24.dp)

    val cardAlpha = if (bank.isActive) 1f else 0.55f

    Box(
        modifier = modifier
            .height(190.dp)
            .alpha(cardAlpha)
            .shadow(
                elevation = if (isHighlighted) 18.dp else 8.dp,
                shape = shape,
                ambientColor = primaryColor.copy(alpha = 0.5f),
                spotColor = Color.Black.copy(alpha = 0.45f)
            )
            .clip(shape)
            .background(
                Brush.linearGradient(
                    colors = listOf(primaryColor, secondaryColor, primaryColor.darken(0.18f)),
                    start = Offset(0f, 0f),
                    end = Offset(900f, 540f)
                )
            )
            .border(
                width = if (isHighlighted) 1.5.dp else 1.dp,
                brush = Brush.linearGradient(
                    listOf(
                        accentColor.copy(alpha = if (isHighlighted) 0.85f else 0.45f),
                        Color.White.copy(alpha = 0.35f),
                        Color.White.copy(alpha = 0.12f)
                    )
                ),
                shape = shape
            )
            .clickable(onClick = onClick)
            .testTag("bank_card_${bank.id}")
    ) {
        // Subtle 3D geometric orb & specular sheen overlay
        Canvas(modifier = Modifier.matchParentSize()) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(accentColor.copy(alpha = 0.22f), Color.Transparent),
                    center = Offset(size.width * 0.86f, size.height * 0.18f),
                    radius = size.width * 0.52f
                ),
                center = Offset(size.width * 0.86f, size.height * 0.18f),
                radius = size.width * 0.52f
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color.White.copy(alpha = 0.11f), Color.Transparent),
                    center = Offset(size.width * 0.12f, size.height * 0.92f),
                    radius = size.width * 0.42f
                ),
                center = Offset(size.width * 0.12f, size.height * 0.92f),
                radius = size.width * 0.42f
            )
            // Metallic EMV Chip at middle-right
            val chipW = 36.dp.toPx()
            val chipH = 26.dp.toPx()
            val chipX = size.width - chipW - 20.dp.toPx()
            val chipY = size.height * 0.46f
            drawRoundRect(
                brush = Brush.linearGradient(
                    listOf(Color(0xFFFDE68A), Color(0xFFD97706), Color(0xFFFEF08A)),
                    start = Offset(chipX, chipY),
                    end = Offset(chipX + chipW, chipY + chipH)
                ),
                topLeft = Offset(chipX, chipY),
                size = Size(chipW, chipH),
                cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
            )
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top Strip (Always visible even when tucked inside the Wallet stack!)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = Color.White.copy(alpha = 0.18f),
                        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.45f))
                    ) {
                        Text(
                            text = bank.shortCode,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = accentColor,
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = bank.bankName,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = if (cardPlan.isTopSavingsBank) "🏆 Bunga Tertinggi #1" else bank.roleLabel,
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                            color = if (cardPlan.isTopSavingsBank) accentColor else Color.White.copy(alpha = 0.78f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Spacer(modifier = Modifier.width(8.dp))

                Column(horizontalAlignment = Alignment.End) {
                    Surface(
                        shape = CircleShape,
                        color = if (cardPlan.isTopSavingsBank) accentColor else Color.White.copy(alpha = 0.18f)
                    ) {
                        Text(
                            text = "${SmartBankAllocationEngine.formatRateShort(bank.savingsRatePct)}% p.a.",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = if (cardPlan.isTopSavingsBank) Color(0xFF06291D) else Color.White,
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = if (hideBalance) "Rp ••••••" else formatRupiah(cardPlan.allocatedAmount),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Middle: Big Allocation Amount
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "ALOKASI DANA CERDAS",
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, letterSpacing = 0.8.sp),
                    color = Color.White.copy(alpha = 0.72f),
                    maxLines = 1
                )
                Text(
                    text = if (hideBalance) "Rp ••••••••" else formatRupiah(cardPlan.allocatedAmount),
                    style = MoneyDisplayStyle.copy(fontSize = 24.sp, color = Color.White),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Bottom Strip: Account Hint, Portfolio Share, Contactless
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${bank.accountHint}  •  ${String.format(Locale("id", "ID"), "%.1f", cardPlan.portfolioSharePct)}% total",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White.copy(alpha = 0.82f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "Dep ${SmartBankAllocationEngine.formatRateShort(bank.depositRatePct)}%",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = accentColor,
                        maxLines = 1,
                        softWrap = false
                    )
                    Icon(
                        imageVector = Icons.Rounded.Contactless,
                        contentDescription = null,
                        tint = Color.White.copy(alpha = 0.8f),
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun SelectedBankDetailPanel(
    cardPlan: BankAllocationCardPlan,
    hideBalance: Boolean,
    onEditBank: () -> Unit,
    onOpenAllocationSettings: () -> Unit
) {
    val bank = cardPlan.bank
    val accent = Color(bank.secondaryColorHex)

    FintechCard(
        modifier = Modifier
            .fillMaxWidth()
            .animateContentSize(),
        accentGlow = accent
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Rincian Alokasi • ${bank.bankName}",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = bank.specialRateNote,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(modifier = Modifier.width(6.dp))
                TextButton(
                    onClick = onEditBank,
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                    modifier = Modifier.testTag("edit_bank_${bank.id}")
                ) {
                    Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(15.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Bunga", fontWeight = FontWeight.Bold, maxLines = 1)
                }
            }

            // Why this bank?
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = accent.copy(alpha = 0.10f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = cardPlan.strategySummary,
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Tip: ${cardPlan.productTip}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Assigned pockets breakdown
            if (cardPlan.pocketSlices.isEmpty()) {
                Text(
                    text = "Belum ada kantong yang dialokasikan ke rekening ini.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "KANTONG YANG DIALOKASIKAN KE ${bank.shortCode}",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    cardPlan.pocketSlices.forEach { slice ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(10.dp)
                                        .clip(CircleShape)
                                        .background(Color(slice.pocketColorHex))
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = slice.pocketName,
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    val subLabel = buildString {
                                        append("${slice.shareOfPocketPct}% porsi kantong")
                                        if (slice.isFixedBill) {
                                            append(" • Tagihan Wajib")
                                        } else if (slice.budgetPercentage > 0) {
                                            append(" • Budget ${slice.budgetPercentage}%")
                                        }
                                    }
                                    Text(
                                        text = subLabel,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (hideBalance) "Rp••••" else formatRupiah(slice.amount),
                                style = MoneySmallStyle,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            // Projected interest footer for this bank
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f))
                    .padding(horizontal = 12.dp, vertical = 9.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Est. Bunga ${bank.shortCode} (${SmartBankAllocationEngine.formatRateShort(bank.savingsRatePct)}% p.a.)",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (hideBalance) "Rp••••/thn" else "+${formatRupiah(cardPlan.estimatedAnnualInterest)}/thn",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = Emerald500,
                    maxLines = 1,
                    softWrap = false
                )
            }

            FilledTonalButton(
                onClick = onOpenAllocationSettings,
                shape = RoundedCornerShape(12.dp),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 44.dp)
                    .testTag("panel_edit_bank_allocation_${bank.id}")
            ) {
                Icon(Icons.Rounded.Tune, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Ubah Pembagian Kantong ke Bank Ini", fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

@Composable
private fun BankInterestComparisonCard(
    plan: BankWalletPlan,
    onEditBank: (BankAccountEntity) -> Unit,
    onResetDefaults: () -> Unit
) {
    val maxDepositRate = plan.cards.maxOfOrNull { it.bank.depositRatePct }?.coerceAtLeast(8.0) ?: 8.0
    val sortedBySavings = plan.cards.sortedByDescending { it.bank.savingsRatePct }

    FintechCard(
        modifier = Modifier.fillMaxWidth(),
        accentGlow = Cobalt500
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
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.EmojiEvents,
                        contentDescription = null,
                        tint = Amber600,
                        modifier = Modifier.size(20.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Perbandingan Bunga 5 Bank",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "Tabungan Reguler vs Deposito (p.a.)",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Spacer(modifier = Modifier.width(6.dp))
                TextButton(
                    onClick = onResetDefaults,
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                    modifier = Modifier.testTag("reset_bank_rates_btn")
                ) {
                    Icon(Icons.Rounded.RestartAlt, contentDescription = null, modifier = Modifier.size(15.dp))
                    Spacer(modifier = Modifier.width(3.dp))
                    Text("Reset", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                }
            }

            sortedBySavings.forEachIndexed { idx, cardPlan ->
                val bank = cardPlan.bank
                val barColor = Color(bank.secondaryColorHex)
                val savingsRatio = (bank.savingsRatePct / maxDepositRate).toFloat().coerceIn(0.04f, 1f)
                val depositRatio = (bank.depositRatePct / maxDepositRate).toFloat().coerceIn(0.04f, 1f)

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f))
                        .clickable { onEditBank(bank) }
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(
                                text = "#${idx + 1}",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = if (idx == 0) Emerald500 else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = bank.bankName,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Spacer(modifier = Modifier.width(6.dp))
                        StatusPill(
                            text = if (idx == 0) "Tab ${SmartBankAllocationEngine.formatRateShort(bank.savingsRatePct)}% 🏆"
                            else "Tab ${SmartBankAllocationEngine.formatRateShort(bank.savingsRatePct)}%",
                            containerColor = if (idx == 0) Emerald500.copy(alpha = 0.16f) else barColor.copy(alpha = 0.14f),
                            contentColor = if (idx == 0) Emerald500 else barColor
                        )
                    }

                    // Dual mini bar: Tabungan + Deposito
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Tabungan",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.width(62.dp)
                        )
                        LinearProgressIndicator(
                            progress = { savingsRatio },
                            modifier = Modifier
                                .weight(1f)
                                .height(6.dp)
                                .clip(CircleShape),
                            color = barColor,
                            trackColor = MaterialTheme.colorScheme.surfaceVariant,
                            strokeCap = StrokeCap.Round
                        )
                        Text(
                            text = "${SmartBankAllocationEngine.formatRateShort(bank.savingsRatePct)}%",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.width(40.dp)
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Deposito",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.width(62.dp)
                        )
                        LinearProgressIndicator(
                            progress = { depositRatio },
                            modifier = Modifier
                                .weight(1f)
                                .height(6.dp)
                                .clip(CircleShape),
                            color = barColor.copy(alpha = 0.6f),
                            trackColor = MaterialTheme.colorScheme.surfaceVariant,
                            strokeCap = StrokeCap.Round
                        )
                        Text(
                            text = "${SmartBankAllocationEngine.formatRateShort(bank.depositRatePct)}%",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.width(40.dp)
                        )
                    }
                }
            }

            Text(
                text = "Catatan: Bunga di atas Tingkat Bunga Penjaminan LPS (~4,25%) berstatus non-LPS & dikenakan PPh final 20% untuk saldo > Rp7,5 jt. Ketuk bank mana saja untuk menyesuaikan suku bunga terbaru.",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

/**
 * Compact 3D Bank Wallet Preview Card for DashboardScreen, giving instant 1-tap access
 * to the user's 5-Bank Wallet & showing top yield winner + projected annual interest.
 */
@Composable
fun BankWalletDashboardCard(
    plan: BankWalletPlan,
    hideBalance: Boolean,
    onOpenBankWallet: () -> Unit,
    modifier: Modifier = Modifier
) {
    val topBank = plan.highestYieldBank
    FintechCard(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .clickable(onClick = onOpenBankWallet)
            .testTag("dashboard_bank_wallet_card"),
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
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(Emerald500.copy(alpha = 0.16f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CreditCard,
                            contentDescription = null,
                            tint = Emerald500,
                            modifier = Modifier.size(21.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Dompet 5 Bank Cerdas",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = if (topBank != null) {
                                "Tabungan -> ${topBank.bankName} (${SmartBankAllocationEngine.formatRateShort(topBank.savingsRatePct)}% p.a.)"
                            } else {
                                "Alokasi optimal lintas bank"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Spacer(modifier = Modifier.width(6.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Text(
                        text = "Dompet",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }

            // Mini fanned 5-bank color chips showing allocation amounts
            if (plan.cards.isNotEmpty()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    plan.cards.take(5).forEach { card ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = Color(card.bank.primaryColorHex),
                            border = BorderStroke(
                                width = if (card.isTopSavingsBank) 1.2.dp else 0.8.dp,
                                color = Color(card.bank.accentColorHex).copy(alpha = if (card.isTopSavingsBank) 0.9f else 0.4f)
                            ),
                            modifier = Modifier.weight(1f)
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 8.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = card.bank.shortCode,
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                    fontWeight = FontWeight.ExtraBold,
                                    color = Color(card.bank.accentColorHex),
                                    maxLines = 1,
                                    softWrap = false
                                )
                                Text(
                                    text = "${SmartBankAllocationEngine.formatRateShort(card.bank.savingsRatePct)}%",
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                    fontWeight = FontWeight.SemiBold,
                                    color = Color.White,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f))
                    .padding(horizontal = 12.dp, vertical = 9.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Est. Bunga Multi-Bank",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (hideBalance) "+Rp ••••/thn" else "+${formatRupiah(plan.totalAnnualInterestIdr)}/thn",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = Emerald500,
                    maxLines = 1,
                    softWrap = false
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun EditBankAccountSheet(
    bank: BankAccountEntity,
    onDismiss: () -> Unit,
    onSave: (Double, Double, String, Boolean) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var savingsInput by remember { mutableStateOf(bank.savingsRatePct.toString()) }
    var depositInput by remember { mutableStateOf(bank.depositRatePct.toString()) }
    var hintInput by remember { mutableStateOf(bank.accountHint) }
    var isActive by remember { mutableStateOf(bank.isActive) }

    val parsedSavings = savingsInput.replace(',', '.').toDoubleOrNull()
    val parsedDeposit = depositInput.replace(',', '.').toDoubleOrNull()
    val valid = parsedSavings != null && parsedSavings in 0.0..25.0 &&
        parsedDeposit != null && parsedDeposit in 0.0..25.0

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
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color(bank.primaryColorHex)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AccountBalance,
                        contentDescription = null,
                        tint = Color(bank.accentColorHex),
                        modifier = Modifier.size(20.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Atur ${bank.bankName}",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "Perubahan suku bunga otomatis meranking ulang bank tabungan terbaik",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            OutlinedTextField(
                value = savingsInput,
                onValueChange = { savingsInput = it },
                label = { Text("Bunga Tabungan (% p.a.)") },
                suffix = { Text("%") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("edit_bank_savings_rate")
            )

            OutlinedTextField(
                value = depositInput,
                onValueChange = { depositInput = it },
                label = { Text("Bunga Deposito (% p.a.)") },
                suffix = { Text("%") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("edit_bank_deposit_rate")
            )

            OutlinedTextField(
                value = hintInput,
                onValueChange = { hintInput = it },
                label = { Text("Label / 4 Digit Terakhir Rekening") },
                placeholder = { Text("Misal: •••• 5010") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )

            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Gunakan dalam Rekomendasi",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = if (isActive) "Aktif menerima alokasi cerdas" else "Nonaktif — dana dialihkan ke bank lain",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = isActive,
                        onCheckedChange = { isActive = it }
                    )
                }
            }

            Button(
                onClick = {
                    if (parsedSavings != null && parsedDeposit != null) {
                        onSave(parsedSavings, parsedDeposit, hintInput, isActive)
                    }
                },
                enabled = valid,
                shape = RoundedCornerShape(16.dp),
                contentPadding = PaddingValues(vertical = 14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("save_bank_account_btn")
            ) {
                Text("Simpan ke Database SQL", fontWeight = FontWeight.Bold)
            }
        }
    }
}
