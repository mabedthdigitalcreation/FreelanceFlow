package com.example.ui.screens

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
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
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.ViewInAr
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.PocketEntity
import com.example.data.PocketType
import com.example.data.TransactionType
import com.example.data.TransactionWithAllocations
import com.example.domain.FixedBillStatus
import com.example.domain.RunwayHealth
import com.example.domain.RunwayInfo
import com.example.ui.FreelanceFlowUiState
import com.example.ui.components.BankWalletDashboardCard
import com.example.ui.components.CircularRingBadge
import com.example.ui.components.FintechCard
import com.example.ui.components.PocketIconBadge
import com.example.ui.components.QuickActionOrb
import com.example.ui.components.RunwayArcGauge
import com.example.ui.components.SectionHeader
import com.example.ui.components.SqlSyncBadge
import com.example.ui.components.StatusPill
import com.example.ui.components.darken
import com.example.ui.theme.Amber600
import com.example.ui.theme.Cobalt500
import com.example.ui.theme.Coral600
import com.example.ui.theme.Emerald500
import com.example.ui.theme.MintGlow
import com.example.ui.theme.MoneyDisplayStyle
import com.example.ui.theme.MoneyMediumStyle
import com.example.ui.theme.MoneySmallStyle
import com.example.util.formatDateShort
import com.example.util.formatRunwayProjection
import com.example.util.formatRupiah
import com.example.util.timeAwareGreeting

@Composable
fun DashboardScreen(
    state: FreelanceFlowUiState,
    isDarkTheme: Boolean,
    onToggleTheme: () -> Unit,
    onToggleHideBalance: () -> Unit,
    onOpenSettings: () -> Unit,
    onNavigateToInputIncome: () -> Unit,
    onNavigateToPockets: () -> Unit,
    onOpenBankWallet: () -> Unit,
    onNavigateToHistory: () -> Unit,
    onQuickExpense: (String?) -> Unit,
    onQuickTransfer: () -> Unit,
    modifier: Modifier = Modifier
) {
    val hideBalance = state.hideBalance
    val pocketMap = state.pockets.associateBy { it.id }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        // Greeting Header + 3D Action Icons
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "${timeAwareGreeting()} 👋",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        SqlSyncBadge()
                    }
                    Text(
                        text = "FreelanceFlow",
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Spacer(modifier = Modifier.width(8.dp))

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.shadow(6.dp, CircleShape, ambientColor = Color.Black.copy(alpha = 0.14f))
                    ) {
                        IconButton(
                            onClick = onToggleTheme,
                            modifier = Modifier.testTag("toggle_theme_button")
                        ) {
                            Icon(
                                imageVector = if (isDarkTheme) Icons.Outlined.LightMode else Icons.Outlined.DarkMode,
                                contentDescription = stringResource(R.string.cd_toggle_theme),
                                tint = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.shadow(6.dp, CircleShape, ambientColor = Color.Black.copy(alpha = 0.14f))
                    ) {
                        IconButton(
                            onClick = onOpenSettings,
                            modifier = Modifier.testTag("open_settings_button")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Settings,
                                contentDescription = stringResource(R.string.cd_settings),
                                tint = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }
        }

        // Interactive 3D Tilt Hero Vault Card + 3 Tactile Pushable 3D Quick Action Orbs
        item {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Hero3DVaultCard(
                    totalBalance = state.totalBalance,
                    incomeThisMonth = state.incomeThisMonth,
                    expenseThisMonth = state.expenseThisMonth,
                    monthDisplay = state.currentMonthDisplay,
                    hideBalance = hideBalance,
                    onToggleHideBalance = onToggleHideBalance
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    QuickActionOrb(
                        label = "+ Income",
                        icon = Icons.Rounded.Add,
                        containerColor = Emerald500,
                        contentColor = Color(0xFF022C22),
                        onClick = onNavigateToInputIncome,
                        testTagName = "dashboard_add_income_btn",
                        modifier = Modifier.weight(1.05f)
                    )
                    QuickActionOrb(
                        label = "Keluar",
                        icon = Icons.Rounded.ArrowUpward,
                        containerColor = Coral600,
                        contentColor = Color.White,
                        onClick = { onQuickExpense(null) },
                        testTagName = "dashboard_quick_expense_btn",
                        modifier = Modifier.weight(1f)
                    )
                    QuickActionOrb(
                        label = "Transfer",
                        icon = Icons.Rounded.SwapHoriz,
                        containerColor = Cobalt500,
                        contentColor = Color.White,
                        onClick = onQuickTransfer,
                        testTagName = "dashboard_quick_transfer_btn",
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // 3D Sculpted Semi-Circular Runway Gauge Card
        item {
            RunwayGaugeCard(
                runway = state.runwayInfo,
                hideBalance = hideBalance
            )
        }

        // 3D Multi-Bank Smart Wallet Preview Card (Superbank, SeaBank, Jago, blu, BRI)
        if (state.bankWalletPlan.cards.isNotEmpty()) {
            item {
                BankWalletDashboardCard(
                    plan = state.bankWalletPlan,
                    hideBalance = hideBalance,
                    onOpenBankWallet = onOpenBankWallet
                )
            }
        }

        // 3D Fixed Bills Bento Cards (BPJS & Internet)
        if (state.fixedBillStatuses.isNotEmpty()) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    val allPaid = state.fixedBillStatuses.all { it.isPaidOff }
                    SectionHeader(
                        title = "Tagihan Wajib",
                        subtitle = "Prioritas Tahap 1 • ${state.currentMonthDisplay}",
                        trailing = {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                StatusPill(
                                    text = if (allPaid) "Lunas ✓" else "${state.fixedBillStatuses.count { it.isPaidOff }}/${state.fixedBillStatuses.size}",
                                    containerColor = if (allPaid) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.tertiaryContainer,
                                    contentColor = if (allPaid) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onTertiaryContainer
                                )
                                TextButton(
                                    onClick = onOpenSettings,
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                    modifier = Modifier.testTag("dashboard_manage_bills_btn")
                                ) {
                                    Text("Atur", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    )

                    val rows = state.fixedBillStatuses.chunked(2)
                    rows.forEach { pair ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            pair.forEach { bill ->
                                FixedBillBentoCard(
                                    bill = bill,
                                    hideBalance = hideBalance,
                                    onClick = { onQuickExpense(bill.pocket.id) },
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

        // 3D Visual Pocket Vault Carousel
        if (state.pockets.isNotEmpty()) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    SectionHeader(
                        title = "Kantong Dana 3D",
                        subtitle = "${state.pockets.size} kantong aktif tersimpan di SQL",
                        trailing = {
                            TextButton(
                                onClick = onNavigateToPockets,
                                modifier = Modifier.testTag("see_all_pockets_btn")
                            ) {
                                Text("Semua")
                                Spacer(modifier = Modifier.width(4.dp))
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        items(state.pockets, key = { it.id }) { pocket ->
                            PocketVaultMiniCard(
                                pocket = pocket,
                                hideBalance = hideBalance,
                                onClick = onNavigateToPockets
                            )
                        }
                    }
                }
            }
        }

        // Recent Activity Feed with 3D Wallet Empty State
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SectionHeader(
                    title = "Aktivitas Terakhir",
                    trailing = {
                        TextButton(
                            onClick = onNavigateToHistory,
                            modifier = Modifier.testTag("see_all_history_btn")
                        ) {
                            Text("Analitik")
                            Spacer(modifier = Modifier.width(4.dp))
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                )

                val recent = state.transactions.take(4)
                if (recent.isEmpty()) {
                    FintechCard(
                        modifier = Modifier.fillMaxWidth(),
                        accentGlow = Emerald500
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.img_3d_wallet_badge_1796309621032),
                                contentDescription = "Ilustrasi dompet 3D FreelanceFlow",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(76.dp)
                                    .shadow(10.dp, RoundedCornerShape(22.dp), ambientColor = Emerald500.copy(alpha = 0.4f))
                                    .clip(RoundedCornerShape(22.dp))
                            )
                            Text(
                                text = "Belum ada aktivitas transaksi",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Tekan tombol + Income di atas untuk mencoba Smart Hybrid Budgeting 3D.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                } else {
                    FintechCard(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(vertical = 6.dp)) {
                            recent.forEachIndexed { idx, entry ->
                                RecentTransactionRow(
                                    entry = entry,
                                    pocketName = entry.transaction.pocketId?.let { pocketMap[it]?.name },
                                    hideBalance = hideBalance,
                                    onClick = onNavigateToHistory
                                )
                                if (idx < recent.lastIndex) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 16.dp)
                                            .height(1.dp)
                                            .background(MaterialTheme.colorScheme.outlineVariant)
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

/**
 * Interactive 3D Perspective Tilt Vault Card:
 * Drag horizontally/vertically to tilt the card in 3D space with reactive specular sheen & extruded slab base.
 */
@Composable
private fun Hero3DVaultCard(
    totalBalance: Long,
    incomeThisMonth: Long,
    expenseThisMonth: Long,
    monthDisplay: String,
    hideBalance: Boolean,
    onToggleHideBalance: () -> Unit
) {
    var targetRotX by remember { mutableFloatStateOf(0f) }
    var targetRotY by remember { mutableFloatStateOf(0f) }

    val rotX by animateFloatAsState(
        targetValue = targetRotX,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow),
        label = "hero_3d_rot_x"
    )
    val rotY by animateFloatAsState(
        targetValue = targetRotY,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow),
        label = "hero_3d_rot_y"
    )

    val cardShape = RoundedCornerShape(28.dp)
    val rimBrush = Brush.linearGradient(
        listOf(
            MintGlow.copy(alpha = 0.75f),
            Color.White.copy(alpha = 0.25f),
            Emerald500.copy(alpha = 0.2f),
            MintGlow.copy(alpha = 0.5f)
        )
    )

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer {
                rotationX = rotX
                rotationY = rotY
                cameraDistance = 12f * density
            }
            .pointerInput(Unit) {
                detectDragGestures(
                    onDragEnd = {
                        targetRotX = 0f
                        targetRotY = 0f
                    },
                    onDragCancel = {
                        targetRotX = 0f
                        targetRotY = 0f
                    },
                    onDrag = { change, dragAmount ->
                        change.consume()
                        targetRotY = (targetRotY + dragAmount.x * 0.08f).coerceIn(-10f, 10f)
                        targetRotX = (targetRotX - dragAmount.y * 0.08f).coerceIn(-8f, 8f)
                    }
                )
            }
    ) {
        // 3D Extruded Deep Obsidian-Emerald Base Lip
        Box(
            modifier = Modifier
                .matchParentSize()
                .padding(top = 7.dp)
                .shadow(
                    elevation = 20.dp,
                    shape = cardShape,
                    ambientColor = Emerald500.copy(alpha = 0.4f),
                    spotColor = Color(0xFF022C22).copy(alpha = 0.7f)
                )
                .clip(cardShape)
                .background(Color(0xFF02110E))
        )

        // Elevated 3D Vault Card Face
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 7.dp)
                .clip(cardShape)
                .border(1.4.dp, rimBrush, cardShape)
        ) {
            Image(
                painter = painterResource(id = R.drawable.img_3d_vault_hero_1796309622012),
                contentDescription = stringResource(R.string.cd_hero_bg),
                contentScale = ContentScale.Crop,
                modifier = Modifier.matchParentSize()
            )

            // Scrim for guaranteed crisp white typography + reactive 3D sheen
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(
                        Brush.horizontalGradient(
                            listOf(
                                Color(0xD9031512),
                                Color(0xA6041A16),
                                Color(0x3D041A16)
                            )
                        )
                    )
            )

            // Dynamic specular glare shifting with 3D tilt
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(
                        Brush.radialGradient(
                            colors = listOf(Color.White.copy(alpha = 0.14f), Color.Transparent),
                            center = Offset(340f + rotY * 22f, 110f - rotX * 18f),
                            radius = 540f
                        )
                    )
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(22.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "TOTAL SALDO 3D",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFFA7F3D0),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Surface(
                                shape = CircleShape,
                                color = Color.White.copy(alpha = 0.14f)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.ViewInAr,
                                        contentDescription = null,
                                        tint = MintGlow,
                                        modifier = Modifier.size(11.dp)
                                    )
                                    Text(
                                        text = "Geser",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                        Text(
                            text = monthDisplay,
                            style = MaterialTheme.typography.labelMedium,
                            color = Color(0xFFD9F3EB),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))

                    Surface(
                        shape = CircleShape,
                        color = Color.White.copy(alpha = 0.15f),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.25f))
                    ) {
                        IconButton(
                            onClick = onToggleHideBalance,
                            modifier = Modifier
                                .size(38.dp)
                                .testTag("toggle_balance_visibility_button")
                        ) {
                            Icon(
                                imageVector = if (hideBalance) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                                contentDescription = stringResource(R.string.cd_toggle_visibility),
                                tint = Color.White,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                    }
                }

                Text(
                    text = if (hideBalance) "Rp ••••••••" else formatRupiah(totalBalance),
                    style = MoneyDisplayStyle.copy(color = Color.White),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.testTag("total_balance_text")
                )

                // Glassmorphic 3D Cashflow Pills
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = Color(0x99041B17),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.18f)),
                        modifier = Modifier.weight(1f)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(CircleShape)
                                    .background(
                                        Brush.radialGradient(listOf(MintGlow, Emerald500, Emerald500.darken(0.35f)))
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.ArrowDownward,
                                    contentDescription = null,
                                    tint = Color(0xFF022C22),
                                    modifier = Modifier.size(15.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Masuk",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color(0xFF9AC5B9),
                                    maxLines = 1
                                )
                                Text(
                                    text = if (hideBalance) "Rp••••" else formatRupiah(incomeThisMonth),
                                    style = MoneySmallStyle,
                                    color = Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = Color(0x99041B17),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.18f)),
                        modifier = Modifier.weight(1f)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(CircleShape)
                                    .background(
                                        Brush.radialGradient(listOf(Color(0xFFFDA4AF), Coral600, Coral600.darken(0.35f)))
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.ArrowUpward,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(15.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Keluar",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color(0xFF9AC5B9),
                                    maxLines = 1
                                )
                                Text(
                                    text = if (hideBalance) "Rp••••" else formatRupiah(expenseThisMonth),
                                    style = MoneySmallStyle,
                                    color = Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RunwayGaugeCard(
    runway: RunwayInfo,
    hideBalance: Boolean
) {
    val (accentColor, badgeBg, badgeText) = when (runway.health) {
        RunwayHealth.STRONG -> Triple(
            Emerald500,
            MaterialTheme.colorScheme.primaryContainer,
            MaterialTheme.colorScheme.onPrimaryContainer
        )
        RunwayHealth.HEALTHY -> Triple(
            MaterialTheme.colorScheme.primary,
            MaterialTheme.colorScheme.primaryContainer,
            MaterialTheme.colorScheme.onPrimaryContainer
        )
        RunwayHealth.CRITICAL -> Triple(
            Amber600,
            MaterialTheme.colorScheme.tertiaryContainer,
            MaterialTheme.colorScheme.onTertiaryContainer
        )
    }

    FintechCard(
        modifier = Modifier.fillMaxWidth(),
        accentGlow = accentColor
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Indikator Runway",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = formatRunwayProjection(runway.months),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                StatusPill(
                    text = runway.health.label,
                    containerColor = badgeBg,
                    contentColor = badgeText
                )
            }

            RunwayArcGauge(
                months = runway.months,
                accentColor = accentColor
            )

            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Dana Darurat",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = if (hideBalance) "Rp••••" else formatRupiah(runway.emergencyBalance),
                            style = MoneySmallStyle,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column(
                        modifier = Modifier.weight(1f),
                        horizontalAlignment = Alignment.End
                    ) {
                        Text(
                            text = if (runway.isUsingHistoricalAverage) "Rata-rata Harian/bln" else "Target Harian/bln",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = if (hideBalance) "Rp••••" else formatRupiah(runway.monthlyDailyNeedBasis),
                            style = MoneySmallStyle,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun FixedBillBentoCard(
    bill: FixedBillStatus,
    hideBalance: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val progress = if (bill.target > 0L) {
        (bill.paidThisMonth.toFloat() / bill.target.toFloat()).coerceIn(0f, 1f)
    } else 1f

    FintechCard(
        modifier = modifier
            .clip(RoundedCornerShape(24.dp))
            .clickable(onClick = onClick),
        accentGlow = Color(bill.pocket.colorHex)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                CircularRingBadge(
                    iconKey = bill.pocket.iconKey,
                    colorHex = bill.pocket.colorHex,
                    progress = progress,
                    size = 48.dp
                )
                Icon(
                    imageVector = if (bill.isPaidOff) Icons.Rounded.CheckCircle else Icons.Rounded.Schedule,
                    contentDescription = null,
                    tint = if (bill.isPaidOff) Emerald500 else Amber600,
                    modifier = Modifier.size(19.dp)
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = bill.pocket.name,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = when {
                        bill.isPaidOff -> "Lunas bulan ini"
                        hideBalance -> "Belum lunas"
                        else -> "Kurang ${formatRupiah(bill.shortfall)}"
                    },
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = if (bill.isPaidOff) Emerald500 else Amber600,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = if (hideBalance) "Target Rp••••" else "${formatRupiah(bill.paidThisMonth)} / ${formatRupiah(bill.target)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun PocketVaultMiniCard(
    pocket: PocketEntity,
    hideBalance: Boolean,
    onClick: () -> Unit
) {
    val accent = Color(pocket.colorHex)
    val progress = if (pocket.monthlyTarget > 0L) {
        (pocket.balance.toFloat() / pocket.monthlyTarget.toFloat()).coerceIn(0f, 1f)
    } else 0f

    FintechCard(
        modifier = Modifier
            .width(172.dp)
            .clip(RoundedCornerShape(24.dp))
            .clickable(onClick = onClick),
        accentGlow = accent
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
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
                    size = 40.dp,
                    iconSize = 18.dp
                )
                if (pocket.pocketType() != PocketType.FIXED_BILL) {
                    StatusPill(
                        text = "${pocket.percentage}%",
                        containerColor = accent.copy(alpha = 0.16f),
                        contentColor = accent
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = pocket.name,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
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
        }
    }
}

@Composable
private fun RecentTransactionRow(
    entry: TransactionWithAllocations,
    pocketName: String?,
    hideBalance: Boolean,
    onClick: () -> Unit
) {
    val tx = entry.transaction
    val txType = tx.transactionType()
    val (icon, tint, amountPrefix) = when (txType) {
        TransactionType.INCOME -> Triple(Icons.Rounded.ArrowDownward, Emerald500, "+")
        TransactionType.EXPENSE -> Triple(Icons.Rounded.ArrowUpward, Coral600, "-")
        TransactionType.TRANSFER -> Triple(Icons.Rounded.SwapHoriz, Cobalt500, "")
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(42.dp)
                .shadow(4.dp, RoundedCornerShape(14.dp), ambientColor = tint.copy(alpha = 0.35f))
                .clip(RoundedCornerShape(14.dp))
                .background(
                    Brush.radialGradient(listOf(tint.copy(alpha = 0.28f), tint.copy(alpha = 0.12f)))
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(19.dp)
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = tx.title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            val sub = buildString {
                append(formatDateShort(tx.dateMillis))
                if (txType == TransactionType.INCOME && tx.statusEnum() != null) {
                    append(" • ${tx.statusEnum()!!.label}")
                } else if (pocketName != null) {
                    append(" • $pocketName")
                }
            }
            Text(
                text = sub,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = if (hideBalance) "Rp••••" else "$amountPrefix${formatRupiah(tx.amount)}",
            style = MoneySmallStyle,
            fontWeight = FontWeight.Bold,
            color = tint
        )
    }
}
