package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CandlestickChart
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Functions
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.TrendingDown
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Surface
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ai.AiInvestmentAnalysis
import com.example.ai.InvestmentAction
import com.example.domain.AssetCategory
import com.example.domain.BudgetingEngine
import com.example.domain.EconomicRiskMetrics
import com.example.domain.MarketAsset
import com.example.domain.RiskTier
import com.example.ui.AiAnalysisUiState
import com.example.ui.AiQaUiState
import com.example.ui.FreelanceFlowUiState
import com.example.ui.InvestmentUiState
import com.example.ui.components.FintechCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.components.Tactile3DButton
import com.example.ui.components.darken
import com.example.ui.components.lighten
import com.example.ui.theme.Amber600
import com.example.ui.theme.Cobalt500
import com.example.ui.theme.Coral600
import com.example.ui.theme.Emerald500
import com.example.ui.theme.MintGlow
import com.example.ui.theme.MoneyDisplayStyle
import com.example.ui.theme.MoneyMediumStyle
import com.example.ui.theme.MoneySmallStyle
import com.example.util.formatDecimalId
import com.example.util.formatRupiah
import java.util.Locale

private enum class MarketFilter(val label: String) {
    ALL("Semua"),
    GOLD("Emas"),
    STOCK("Saham IDX")
}

@Composable
fun InvestScreen(
    budgetState: FreelanceFlowUiState,
    investState: InvestmentUiState,
    onRefreshMarket: () -> Unit,
    onSelectAsset: (String) -> Unit,
    onRunAiAnalysis: (Long, Double) -> Unit,
    onAskSpecialist: (String, Long, Double) -> Unit,
    modifier: Modifier = Modifier
) {
    val hideBalance = budgetState.hideBalance
    val savingsBalance = remember(budgetState.pockets) {
        budgetState.pockets.firstOrNull { it.id == BudgetingEngine.POCKET_SAVINGS }?.balance ?: 0L
    }
    val runwayMonths = budgetState.runwayInfo.months

    var filter by remember { mutableStateOf(MarketFilter.ALL) }
    var showFormulaGuide by remember { mutableStateOf(false) }
    var questionText by remember { mutableStateOf("") }

    val filteredAssets = remember(investState.assets, filter) {
        when (filter) {
            MarketFilter.ALL -> investState.assets
            MarketFilter.GOLD -> investState.assets.filter { it.category == AssetCategory.GOLD }
            MarketFilter.STOCK -> investState.assets.filter { it.category == AssetCategory.STOCK }
        }
    }
    val selectedAsset = investState.selectedAsset
    val selectedMetrics = investState.selectedMetrics

    LazyColumn(
        modifier = modifier,
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 114.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // 1. Header + Refresh Button
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Investasi & AI Agent",
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onBackground,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        StatusPill(
                            text = if (investState.isAnyLive) "LIVE" else "OFFLINE",
                            containerColor = if (investState.isAnyLive) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                            contentColor = if (investState.isAnyLive) Emerald500 else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Text(
                        text = "Emas, Saham IDX & Analisis Risiko Ekonomi",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.shadow(6.dp, CircleShape)
                ) {
                    IconButton(
                        onClick = onRefreshMarket,
                        enabled = !investState.isLoadingMarket,
                        modifier = Modifier.testTag("refresh_market_button")
                    ) {
                        if (investState.isLoadingMarket) {
                            CircularProgressIndicator(
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(18.dp)
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Rounded.Refresh,
                                contentDescription = stringResource(R.string.cd_refresh_market),
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }
        }

        // 2. 3D Freelancer Capital Readiness Banner (linked to SQL Tabungan/Investasi + Runway)
        item {
            FintechCard(
                modifier = Modifier.fillMaxWidth(),
                accentGlow = Emerald500
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "MODAL KANTONG INVESTASI (SQL)",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = if (hideBalance) "Rp ••••••••" else formatRupiah(savingsBalance),
                            style = MoneyMediumStyle.copy(color = MaterialTheme.colorScheme.onSurface),
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "USD/IDR: ${formatRupiah(investState.usdIdrRate.toLong())} • Runway ${formatDecimalId(runwayMonths)} bln",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    StatusPill(
                        text = if (runwayMonths >= 3.0) "Siap Invest" else "Jaga Darurat",
                        containerColor = if (runwayMonths >= 3.0) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.tertiaryContainer,
                        contentColor = if (runwayMonths >= 3.0) Emerald500 else Amber600
                    )
                }
            }
        }

        // 3. Asset Category Filter + 3D Horizontal Market Ticker Cards
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(MarketFilter.entries) { itemFilter ->
                        FilterChip(
                            selected = filter == itemFilter,
                            onClick = { filter = itemFilter },
                            label = { Text(itemFilter.label, maxLines = 1) },
                            modifier = Modifier.testTag("invest_filter_${itemFilter.name.lowercase()}")
                        )
                    }
                }

                if (filteredAssets.isEmpty()) {
                    FintechCard(modifier = Modifier.fillMaxWidth()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(26.dp))
                        }
                    }
                } else {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        items(filteredAssets, key = { it.symbol }) { asset ->
                            val isSelected = selectedAsset?.symbol == asset.symbol
                            val metrics = investState.metricsBySymbol[asset.symbol]
                            MarketAsset3DCard(
                                asset = asset,
                                metrics = metrics,
                                isSelected = isSelected,
                                onClick = { onSelectAsset(asset.symbol) }
                            )
                        }
                    }
                }
            }
        }

        // 4. Selected Asset 3D Price Chart & Momentum Overview
        if (selectedAsset != null && selectedMetrics != null) {
            item {
                SelectedAssetPriceChartCard(
                    asset = selectedAsset,
                    metrics = selectedMetrics
                )
            }

            // 5. Quantitative Economic Risk Analysis Card (Formulas)
            item {
                EconomicRiskFormulaCard(
                    asset = selectedAsset,
                    metrics = selectedMetrics,
                    showFormulaGuide = showFormulaGuide,
                    onToggleFormulaGuide = { showFormulaGuide = !showFormulaGuide }
                )
            }

            // 6. AI Agent Spesialis Investasi (Gemini via Firebase AI Logic)
            item {
                AiInvestmentSpecialistCard(
                    asset = selectedAsset,
                    analysisState = investState.aiAnalysisState,
                    qaState = investState.aiQaState,
                    lastQuestion = investState.lastQuestion,
                    questionText = questionText,
                    onQuestionChange = { questionText = it },
                    onRunAnalysis = { onRunAiAnalysis(savingsBalance, runwayMonths) },
                    onAskQuestion = { q ->
                        onAskSpecialist(q, savingsBalance, runwayMonths)
                        questionText = ""
                    }
                )
            }
        }
    }
}

@Composable
private fun MarketAsset3DCard(
    asset: MarketAsset,
    metrics: EconomicRiskMetrics?,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    val accent = Color(asset.accentColorHex)
    val isUp = asset.change24hPercent >= 0.0
    val deltaColor = if (isUp) Emerald500 else Coral600

    FintechCard(
        modifier = Modifier
            .width(176.dp)
            .clip(RoundedCornerShape(24.dp))
            .then(
                if (isSelected) Modifier.border(2.dp, accent, RoundedCornerShape(24.dp))
                else Modifier
            )
            .clickable(onClick = onClick)
            .testTag("market_asset_${asset.shortCode.lowercase()}"),
        accentGlow = if (isSelected) accent else null,
        depth = if (isSelected) 6.dp else 4.dp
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
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = accent.copy(alpha = 0.16f)
                ) {
                    Text(
                        text = asset.shortCode,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = accent,
                        maxLines = 1,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = if (isUp) Icons.Rounded.TrendingUp else Icons.Rounded.TrendingDown,
                        contentDescription = null,
                        tint = deltaColor,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(2.dp))
                    Text(
                        text = String.format(Locale.US, "%+.2f%%", asset.change24hPercent),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = deltaColor,
                        maxLines = 1
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = asset.displayName,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${formatRupiah(asset.currentPriceIdr.toLong())}${asset.unitLabel}",
                    style = MoneySmallStyle.copy(color = MaterialTheme.colorScheme.onSurface),
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            // Mini 3D Sparkline
            MiniSparkline(
                prices = asset.historicalPricesIdr.takeLast(20),
                lineColor = deltaColor,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(30.dp)
            )

            if (metrics != null) {
                Text(
                    text = "${metrics.riskTier.label} • Skor ${metrics.riskScore}",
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
private fun MiniSparkline(
    prices: List<Double>,
    lineColor: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        if (prices.size < 2) return@Canvas
        val minVal = prices.minOrNull() ?: return@Canvas
        val maxVal = prices.maxOrNull() ?: return@Canvas
        val range = (maxVal - minVal).coerceAtLeast(1e-6)
        val stepX = size.width / (prices.size - 1)

        val path = Path()
        prices.forEachIndexed { idx, p ->
            val x = idx * stepX
            val y = size.height - (((p - minVal) / range).toFloat() * size.height * 0.85f) - size.height * 0.08f
            if (idx == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        drawPath(
            path = path,
            color = lineColor,
            style = Stroke(width = 2.2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
    }
}

@Composable
private fun SelectedAssetPriceChartCard(
    asset: MarketAsset,
    metrics: EconomicRiskMetrics
) {
    val accent = Color(asset.accentColorHex)
    val isUp = asset.change24hPercent >= 0.0
    val deltaColor = if (isUp) Emerald500 else Coral600
    val series = asset.historicalPricesIdr.takeLast(45)
    val highPrice = series.maxOrNull() ?: asset.currentPriceIdr
    val lowPrice = series.minOrNull() ?: asset.currentPriceIdr

    FintechCard(
        modifier = Modifier.fillMaxWidth(),
        accentGlow = accent
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CandlestickChart,
                            contentDescription = null,
                            tint = accent,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "${asset.displayName} (${asset.shortCode})",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                    }
                    Text(
                        text = "${asset.sector} • ${asset.sourceLabel}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                StatusPill(
                    text = String.format(Locale.US, "%+.2f%%", asset.change24hPercent),
                    containerColor = deltaColor.copy(alpha = 0.16f),
                    contentColor = deltaColor
                )
            }

            Text(
                text = "${formatRupiah(asset.currentPriceIdr.toLong())}${asset.unitLabel}",
                style = MoneyDisplayStyle.copy(color = MaterialTheme.colorScheme.onSurface),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            // 3D Beveled Area Price Chart + SMA-20 Reference
            val gridColor = MaterialTheme.colorScheme.outlineVariant
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(140.dp)
            ) {
                if (series.size < 2) return@Canvas
                val minP = series.minOrNull() ?: return@Canvas
                val maxP = series.maxOrNull() ?: return@Canvas
                val span = (maxP - minP).coerceAtLeast(1e-6)
                val padTop = 10.dp.toPx()
                val padBottom = 10.dp.toPx()
                val usableH = size.height - padTop - padBottom
                val stepX = size.width / (series.size - 1)

                // Horizontal reference grid
                for (i in 0..2) {
                    val y = padTop + usableH * (i / 2f)
                    drawLine(gridColor.copy(alpha = 0.5f), Offset(0f, y), Offset(size.width, y), 1.dp.toPx())
                }

                val linePath = Path()
                val shadowPath = Path()
                val fillPath = Path()
                var lastX = 0f
                var lastY = 0f

                series.forEachIndexed { idx, price ->
                    val x = idx * stepX
                    val y = padTop + usableH * (1f - ((price - minP) / span).toFloat())
                    if (idx == 0) {
                        linePath.moveTo(x, y)
                        shadowPath.moveTo(x, y + 3.dp.toPx())
                        fillPath.moveTo(x, size.height)
                        fillPath.lineTo(x, y)
                    } else {
                        linePath.lineTo(x, y)
                        shadowPath.lineTo(x, y + 3.dp.toPx())
                        fillPath.lineTo(x, y)
                    }
                    lastX = x
                    lastY = y
                }
                fillPath.lineTo(lastX, size.height)
                fillPath.close()

                // Gradient area fill
                drawPath(
                    path = fillPath,
                    brush = Brush.verticalGradient(
                        colors = listOf(accent.copy(alpha = 0.28f), Color.Transparent)
                    )
                )
                // 3D drop shadow under curve
                drawPath(
                    path = shadowPath,
                    color = accent.darken(0.4f).copy(alpha = 0.35f),
                    style = Stroke(width = 3.2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                )
                // Main glowing line
                drawPath(
                    path = linePath,
                    color = accent,
                    style = Stroke(width = 2.8.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                )

                // SMA-20 horizontal indicator line
                val smaY = (padTop + usableH * (1f - ((metrics.sma20Idr - minP) / span).toFloat()))
                    .coerceIn(padTop, size.height - padBottom)
                drawLine(
                    color = Cobalt500.copy(alpha = 0.7f),
                    start = Offset(0f, smaY),
                    end = Offset(size.width, smaY),
                    strokeWidth = 1.4.dp.toPx()
                )

                // Glossy 3D sphere dot on latest price
                drawCircle(
                    color = Color.Black.copy(alpha = 0.25f),
                    radius = 6.dp.toPx(),
                    center = Offset(lastX, lastY + 2.dp.toPx())
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        listOf(Color.White, accent.lighten(0.2f), accent.darken(0.2f)),
                        center = Offset(lastX - 1.5.dp.toPx(), lastY - 1.5.dp.toPx()),
                        radius = 8.dp.toPx()
                    ),
                    radius = 5.5.dp.toPx(),
                    center = Offset(lastX, lastY)
                )
            }

            // High / Low / SMA-20 Summary Strip
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                PriceStatChip("Tertinggi", formatRupiah(highPrice.toLong()), Emerald500, Modifier.weight(1f))
                PriceStatChip("SMA-20", formatRupiah(metrics.sma20Idr.toLong()), Cobalt500, Modifier.weight(1f))
                PriceStatChip("Terendah", formatRupiah(lowPrice.toLong()), Coral600, Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun PriceStatChip(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 7.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = accent,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1
            )
            Text(
                text = value,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun EconomicRiskFormulaCard(
    asset: MarketAsset,
    metrics: EconomicRiskMetrics,
    showFormulaGuide: Boolean,
    onToggleFormulaGuide: () -> Unit
) {
    val tierColor = when (metrics.riskTier) {
        RiskTier.LOW -> Emerald500
        RiskTier.MODERATE -> Cobalt500
        RiskTier.HIGH -> Amber600
        RiskTier.VERY_HIGH -> Coral600
    }

    FintechCard(
        modifier = Modifier.fillMaxWidth(),
        accentGlow = tierColor
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            SectionHeader(
                title = "Analisis Risiko Ekonomi",
                subtitle = "Model Kuantitatif ${asset.shortCode} vs IHSG (Rf 6,25%)",
                trailing = {
                    StatusPill(
                        text = "${metrics.riskTier.label} (${metrics.riskScore})",
                        containerColor = tierColor.copy(alpha = 0.16f),
                        contentColor = tierColor
                    )
                }
            )

            // Composite Risk Bar
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                LinearProgressIndicator(
                    progress = { (metrics.riskScore / 100f).coerceIn(0.05f, 1f) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(CircleShape),
                    color = tierColor,
                    trackColor = MaterialTheme.colorScheme.surfaceVariant,
                    strokeCap = StrokeCap.Round
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Konservatif (0)",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "Sinyal Kuantitatif: ${metrics.quantitativeSignal}",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = tierColor
                    )
                    Text(
                        text = "Agresif (100)",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // 2x3 Quantitative Bento Metric Grid
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                RiskMetricBentoTile(
                    title = "Volatilitas (σ/thn)",
                    value = String.format(Locale.US, "%.2f%%", metrics.annualizedVolatilityPct),
                    formula = "σ = s × √252",
                    accent = tierColor,
                    modifier = Modifier.weight(1f)
                )
                RiskMetricBentoTile(
                    title = "Sharpe Ratio",
                    value = String.format(Locale.US, "%.2f", metrics.sharpeRatio),
                    formula = "(μ − Rf) / σ",
                    accent = if (metrics.sharpeRatio >= 0.5) Emerald500 else Amber600,
                    modifier = Modifier.weight(1f)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                RiskMetricBentoTile(
                    title = "VaR 95% (1H / 1B)",
                    value = String.format(Locale.US, "-%.1f%% / -%.1f%%", metrics.var95DailyPct, metrics.var95MonthlyPct),
                    formula = "1.645 × σ_harian",
                    accent = Coral600,
                    modifier = Modifier.weight(1f)
                )
                RiskMetricBentoTile(
                    title = "CAPM Beta (β)",
                    value = String.format(Locale.US, "%.2f • E(R) %.1f%%", metrics.betaCapm, metrics.capmExpectedReturnPct),
                    formula = "Cov(Ra,Rm)/Var(Rm)",
                    accent = Cobalt500,
                    modifier = Modifier.weight(1f)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                RiskMetricBentoTile(
                    title = "Max Drawdown",
                    value = String.format(Locale.US, "-%.2f%%", metrics.maxDrawdownPct),
                    formula = "max((Peak−P)/Peak)",
                    accent = Coral600,
                    modifier = Modifier.weight(1f)
                )
                RiskMetricBentoTile(
                    title = "RSI-14 • Sortino",
                    value = String.format(Locale.US, "%.1f • %.2f", metrics.rsi14, metrics.sortinoRatio),
                    formula = "Momentum & Downside",
                    accent = if (metrics.rsi14 in 30.0..70.0) Emerald500 else Amber600,
                    modifier = Modifier.weight(1f)
                )
            }

            // Expandable Economic Formula Reference
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .clickable(onClick = onToggleFormulaGuide)
                    .padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Functions,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "Penjelasan Rumus Ekonomi yang Digunakan",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Icon(
                    imageVector = if (showFormulaGuide) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
            }

            AnimatedVisibility(visible = showFormulaGuide) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "• Return Logaritmik: r_t = ln(P_t / P_{t-1}); Return Tahunan μ = r̄ × 252.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "• Sharpe Ratio = (μ − Rf) / σ, memakai Rf = 6,25% (acuan SBN/BI-Rate). Nilai > 1 sangat efisien.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "• CAPM: E(Ri) = Rf + β × (E(Rm) − Rf), dengan β terhadap IHSG (^JKSE). β < 1 lebih defensif dari pasar.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "• Parametric VaR 95%: batas potensi penurunan maksimum pada tingkat kepercayaan 95% (Z = 1,645).",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun RiskMetricBentoTile(
    title: String,
    value: String,
    formula: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.52f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.2f)),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = formula,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                color = accent,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun AiInvestmentSpecialistCard(
    asset: MarketAsset,
    analysisState: AiAnalysisUiState,
    qaState: AiQaUiState,
    lastQuestion: String,
    questionText: String,
    onQuestionChange: (String) -> Unit,
    onRunAnalysis: () -> Unit,
    onAskQuestion: (String) -> Unit
) {
    val quickPrompts = remember(asset.shortCode) {
        listOf(
            "Cocok DCA bulanan untuk ${asset.shortCode}?",
            "Berapa porsi aman dari tabungan saya?",
            "Risiko terbesar ${asset.shortCode} saat ini?"
        )
    }

    FintechCard(
        modifier = Modifier.fillMaxWidth(),
        accentGlow = Emerald500
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(
                            Brush.radialGradient(listOf(MintGlow, Emerald500, Emerald500.darken(0.35f)))
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = Color(0xFF022C22),
                        modifier = Modifier.size(22.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "AI Agent Spesialis Investasi",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "Rekomendasi BUY / HOLD / SELL berbasis rumus ekonomi & profil freelancer",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // Primary 3D Trigger CTA
            Tactile3DButton(
                onClick = onRunAnalysis,
                containerColor = Emerald500,
                contentColor = Color(0xFF022C22),
                enabled = analysisState !is AiAnalysisUiState.Loading,
                depth = 5.dp,
                cornerRadius = 18.dp,
                testTagName = "run_ai_investment_analysis_btn",
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    if (analysisState is AiAnalysisUiState.Loading) {
                        CircularProgressIndicator(
                            color = Color(0xFF022C22),
                            strokeWidth = 2.5.dp,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Menganalisis ${asset.shortCode} dengan AI...",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF022C22),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = Color(0xFF022C22),
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Analisis AI ${asset.shortCode} (BUY / HOLD / SELL)",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF022C22),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            // Structured AI Verdict Display
            when (analysisState) {
                is AiAnalysisUiState.Idle -> {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Ketuk tombol di atas agar AI Agent menganalisis pergerakan harga ${asset.displayName}, Sharpe Ratio, VaR 95%, CAPM Beta, dan saldo investasi FreelanceFlow kamu.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(14.dp)
                        )
                    }
                }

                is AiAnalysisUiState.Loading -> {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Menghitung tesis mendalam berdasarkan tren harga 3 bulan terakhir dan metrik risiko kuantitatif...",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(14.dp)
                        )
                    }
                }

                is AiAnalysisUiState.Error -> {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.65f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.WarningAmber,
                                contentDescription = null,
                                tint = Coral600,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = analysisState.message,
                                style = MaterialTheme.typography.bodySmall,
                                color = Coral600,
                                modifier = Modifier.weight(1f)
                            )
                            TextButton(onClick = onRunAnalysis) {
                                Text("Coba Lagi", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }

                is AiAnalysisUiState.Success -> {
                    AiVerdictDetails(analysis = analysisState.analysis)
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            // Interactive Streaming Specialist Q&A
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Konsultasi Langsung ke AI Spesialis",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(quickPrompts) { prompt ->
                        SuggestionChip(
                            onClick = { onAskQuestion(prompt) },
                            label = { Text(prompt, maxLines = 1) }
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = questionText,
                        onValueChange = onQuestionChange,
                        placeholder = {
                            Text(
                                "Tanya strategi ${asset.shortCode}...",
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("ai_qa_input")
                    )
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = if (questionText.isNotBlank() && qaState !is AiQaUiState.Loading) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.surfaceVariant
                        },
                        modifier = Modifier.size(52.dp)
                    ) {
                        IconButton(
                            onClick = { onAskQuestion(questionText) },
                            enabled = questionText.isNotBlank() && qaState !is AiQaUiState.Loading,
                            modifier = Modifier.testTag("ai_qa_send_btn")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.Send,
                                contentDescription = "Kirim pertanyaan ke AI",
                                tint = if (questionText.isNotBlank()) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                when (qaState) {
                    is AiQaUiState.Idle -> Unit
                    is AiQaUiState.Loading -> {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            CircularProgressIndicator(strokeWidth = 2.dp, modifier = Modifier.size(16.dp))
                            Text(
                                text = "AI Spesialis sedang mengetik analisis...",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    is AiQaUiState.Streaming -> {
                        AiQaBubble(question = lastQuestion, answer = qaState.text, isStreaming = true)
                    }
                    is AiQaUiState.Success -> {
                        AiQaBubble(question = lastQuestion, answer = qaState.text, isStreaming = false)
                    }
                    is AiQaUiState.Error -> {
                        Text(
                            text = qaState.message,
                            style = MaterialTheme.typography.bodySmall,
                            color = Coral600
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AiVerdictDetails(analysis: AiInvestmentAnalysis) {
    val actionColor = when (analysis.action) {
        InvestmentAction.BUY -> Emerald500
        InvestmentAction.HOLD -> Amber600
        InvestmentAction.SELL -> Coral600
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // 3D Glowing Verdict Banner
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = actionColor.copy(alpha = 0.14f),
            border = BorderStroke(1.5.dp, actionColor.copy(alpha = 0.45f)),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("ai_verdict_banner")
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
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = actionColor,
                        modifier = Modifier.shadow(6.dp, RoundedCornerShape(12.dp), ambientColor = actionColor)
                    ) {
                        Text(
                            text = "REKOMENDASI: ${analysis.action.label}",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = if (analysis.action == InvestmentAction.BUY) Color(0xFF022C22) else Color.White,
                            maxLines = 1,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                    StatusPill(
                        text = "Keyakinan ${analysis.confidencePercent}%",
                        containerColor = MaterialTheme.colorScheme.surface,
                        contentColor = actionColor
                    )
                }
                Text(
                    text = analysis.headline,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }

        if (analysis.deepAnalysis.isNotBlank()) {
            Text(
                text = analysis.deepAnalysis,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
        }

        // Entry Zone & Risk Target Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                modifier = Modifier.weight(1f)
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(
                        text = "Zona Entry / Pantau",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                    Text(
                        text = analysis.targetEntryZone,
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                modifier = Modifier.weight(1f)
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(
                        text = "Target / Batas Risiko",
                        style = MaterialTheme.typography.labelSmall,
                        color = Coral600,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                    Text(
                        text = analysis.stopLossOrTakeProfit,
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }

        if (analysis.economicFormulaSummary.isNotBlank()) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "Dasar Rumus Ekonomi",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.secondary
                    )
                    Text(
                        text = analysis.economicFormulaSummary,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }

        if (analysis.freelancerBudgetAdvice.isNotBlank()) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Shield,
                        contentDescription = null,
                        tint = Emerald500,
                        modifier = Modifier.size(18.dp)
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "Saran Alokasi Freelancer",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = Emerald500
                        )
                        Text(
                            text = analysis.freelancerBudgetAdvice,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }

        if (analysis.keyCatalysts.isNotEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "Katalis & Risiko Utama:",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                analysis.keyCatalysts.forEach { catalyst ->
                    Text(
                        text = "• $catalyst",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }

        Text(
            text = "Disclaimer: Analisis ini bersifat edukatif & kuantitatif, bukan jaminan imbal hasil pasti. Keputusan investasi sepenuhnya di tangan investor.",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun AiQaBubble(
    question: String,
    answer: String,
    isStreaming: Boolean
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (question.isNotBlank()) {
                Text(
                    text = "Tanya: $question",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            Text(
                text = if (isStreaming) "$answer ▌" else answer,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}
