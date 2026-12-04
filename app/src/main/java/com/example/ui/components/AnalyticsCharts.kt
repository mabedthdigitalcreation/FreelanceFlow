package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.PocketEntity
import com.example.ui.MonthlyBarPoint
import com.example.ui.theme.Emerald500
import com.example.ui.theme.MintGlow
import com.example.ui.theme.MoneySmallStyle
import com.example.util.formatCompactRupiah
import com.example.util.formatMonthFull
import com.example.util.formatRupiah

/**
 * Interactive 3D Extruded Cylindrical Donut Chart with multi-layer depth extrusion,
 * soft floor shadow, and specular top bevel gloss.
 */
@Composable
fun PocketDistributionDonutChart(
    pockets: List<PocketEntity>,
    hideBalance: Boolean,
    modifier: Modifier = Modifier
) {
    val total = pockets.sumOf { it.balance.coerceAtLeast(0L) }
    val activePockets = remember(pockets) {
        pockets.filter { it.balance > 0L }.sortedByDescending { it.balance }
    }
    var selectedPocketId by remember(activePockets) { mutableStateOf<String?>(null) }
    val selectedPocket = activePockets.firstOrNull { it.id == selectedPocketId }

    val progress = remember { Animatable(0f) }
    LaunchedEffect(total, activePockets.size) {
        progress.snapTo(0f)
        progress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 850, easing = FastOutSlowInEasing)
        )
    }

    val emptyRingColor = MaterialTheme.colorScheme.surfaceVariant

    Column(modifier = modifier.fillMaxWidth()) {
        if (total <= 0L) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(160.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Belum ada saldo di kantong untuk ditampilkan.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(220.dp),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.size(196.dp)) {
                    val baseStroke = 25.dp.toPx()
                    val highlightStroke = 31.dp.toPx()
                    val extrusionDepth = 9.dp.toPx()
                    val inset = highlightStroke / 2f + 2.dp.toPx()
                    val diameter = size.width - inset * 2f
                    val arcSize = Size(diameter, diameter * 0.90f) // subtle 3D isometric foreshortening
                    val topLeft = Offset(inset, inset * 0.85f)

                    // Soft floor cast shadow
                    drawOval(
                        brush = Brush.radialGradient(
                            colors = listOf(Color.Black.copy(alpha = 0.22f), Color.Transparent)
                        ),
                        topLeft = Offset(inset + 8.dp.toPx(), topLeft.y + arcSize.height * 0.72f),
                        size = Size(diameter - 16.dp.toPx(), 28.dp.toPx())
                    )

                    val gapDegrees = if (activePockets.size > 1) 3.5f else 0f

                    // Pass 1: 3D Extruded Side Walls (stacked darker slices going downward)
                    val steps = 6
                    for (step in steps downTo 1) {
                        val yShift = extrusionDepth * (step.toFloat() / steps)
                        var startAngle = -90f
                        activePockets.forEach { pocket ->
                            val fraction = pocket.balance.toFloat() / total.toFloat()
                            val fullSweep = fraction * 360f
                            val sweep = ((fullSweep - gapDegrees).coerceAtLeast(1.8f)) * progress.value
                            val isHighlighted = selectedPocket == null || selectedPocket.id == pocket.id
                            val strokeW = if (selectedPocket?.id == pocket.id) highlightStroke else baseStroke
                            val popOffset = if (selectedPocket?.id == pocket.id) -4.dp.toPx() else 0f

                            drawArc(
                                color = Color(pocket.colorHex)
                                    .darken(0.45f)
                                    .copy(alpha = if (isHighlighted) 0.95f else 0.22f),
                                startAngle = startAngle,
                                sweepAngle = sweep,
                                useCenter = false,
                                topLeft = topLeft + Offset(0f, yShift + popOffset),
                                size = arcSize,
                                style = Stroke(width = strokeW, cap = StrokeCap.Butt)
                            )
                            startAngle += fullSweep
                        }
                    }

                    // Pass 2: Main Illuminated Top 3D Ring Face + Specular Gloss
                    var startAngle = -90f
                    activePockets.forEach { pocket ->
                        val fraction = pocket.balance.toFloat() / total.toFloat()
                        val fullSweep = fraction * 360f
                        val sweep = ((fullSweep - gapDegrees).coerceAtLeast(1.8f)) * progress.value
                        val isHighlighted = selectedPocket == null || selectedPocket.id == pocket.id
                        val strokeW = if (selectedPocket?.id == pocket.id) highlightStroke else baseStroke
                        val popOffset = if (selectedPocket?.id == pocket.id) -4.dp.toPx() else 0f
                        val sliceColor = Color(pocket.colorHex)

                        drawArc(
                            color = sliceColor.copy(alpha = if (isHighlighted) 1f else 0.28f),
                            startAngle = startAngle,
                            sweepAngle = sweep,
                            useCenter = false,
                            topLeft = topLeft + Offset(0f, popOffset),
                            size = arcSize,
                            style = Stroke(width = strokeW, cap = StrokeCap.Butt)
                        )

                        // Specular glossy highlight ridge on top face
                        if (isHighlighted) {
                            drawArc(
                                color = Color.White.copy(alpha = 0.28f),
                                startAngle = startAngle,
                                sweepAngle = sweep,
                                useCenter = false,
                                topLeft = topLeft + Offset(0f, popOffset - 1.5.dp.toPx()),
                                size = arcSize,
                                style = Stroke(width = strokeW * 0.22f, cap = StrokeCap.Butt)
                            )
                        }
                        startAngle += fullSweep
                    }
                }

                AnimatedContent(
                    targetState = selectedPocket,
                    label = "donut_3d_center"
                ) { focused ->
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.padding(horizontal = 24.dp, vertical = 4.dp)
                    ) {
                        if (focused != null) {
                            val pct = ((focused.balance * 100.0) / total).toInt()
                            Text(
                                text = focused.name,
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(focused.colorHex),
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = if (hideBalance) "Rp••••" else formatCompactRupiah(focused.balance),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "$pct% total",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1
                            )
                        } else {
                            Text(
                                text = "Total Saldo",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1
                            )
                            Text(
                                text = if (hideBalance) "Rp••••••" else formatCompactRupiah(total),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "Ketuk kantong",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                activePockets.forEach { pocket ->
                    val pct = ((pocket.balance * 100.0) / total).toInt()
                    val isSelected = selectedPocketId == pocket.id
                    val pColor = Color(pocket.colorHex)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(
                                if (isSelected) pColor.copy(alpha = 0.14f)
                                else Color.Transparent
                            )
                            .clickable {
                                selectedPocketId = if (isSelected) null else pocket.id
                            }
                            .padding(horizontal = 10.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // 3D glossy dot
                        Box(
                            modifier = Modifier
                                .size(13.dp)
                                .clip(CircleShape)
                                .background(
                                    Brush.radialGradient(
                                        listOf(pColor.lighten(0.45f), pColor, pColor.darken(0.35f))
                                    )
                                )
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = pocket.name,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = "$pct%",
                            style = MaterialTheme.typography.labelMedium,
                            color = if (isSelected) pColor else MaterialTheme.colorScheme.onSurfaceVariant,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(end = 10.dp)
                        )
                        Text(
                            text = if (hideBalance) "Rp••••" else formatRupiah(pocket.balance),
                            style = MoneySmallStyle,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }
    }
}

/**
 * Interactive 3D Cylindrical Pillar Bar Chart with cylindrical specular shading,
 * 3D elliptical top caps, and soft floor shadows.
 */
@Composable
fun MonthlyIncomeBarChart(
    points: List<MonthlyBarPoint>,
    hideBalance: Boolean,
    modifier: Modifier = Modifier
) {
    val maxAmount = (points.maxOfOrNull { it.amount } ?: 0L).coerceAtLeast(1L)
    var selectedIdx by remember(points) {
        val lastActive = points.indexOfLast { it.amount > 0L }.takeIf { it >= 0 } ?: points.lastIndex
        mutableStateOf(lastActive)
    }

    val progress = remember { Animatable(0f) }
    LaunchedEffect(points) {
        progress.snapTo(0f)
        progress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 800, easing = FastOutSlowInEasing)
        )
    }

    val gridColor = MaterialTheme.colorScheme.outlineVariant
    val primaryColor = MaterialTheme.colorScheme.primary
    val inactiveBarColor = MaterialTheme.colorScheme.surfaceVariant

    Column(modifier = modifier.fillMaxWidth()) {
        if (points.all { it.amount == 0L }) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(148.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Belum ada riwayat pendapatan 6 bulan terakhir.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            val focusedPoint = points.getOrNull(selectedIdx)
            if (focusedPoint != null) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 9.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = formatMonthFull(focusedPoint.yearMonth),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (hideBalance) "Rp ••••••" else formatRupiah(focusedPoint.amount),
                            style = MoneySmallStyle,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(144.dp)
            ) {
                val dashEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 8f), 0f)
                val baselineY = size.height - 8.dp.toPx()
                val usableHeight = baselineY - 12.dp.toPx()

                for (i in 0..3) {
                    val y = 12.dp.toPx() + usableHeight * (i.toFloat() / 3f)
                    drawLine(
                        color = gridColor,
                        start = Offset(0f, y),
                        end = Offset(size.width, y),
                        strokeWidth = 1.dp.toPx(),
                        pathEffect = if (i < 3) dashEffect else null
                    )
                }

                val slotWidth = size.width / points.size.coerceAtLeast(1)
                val barWidth = (slotWidth * 0.50f).coerceAtMost(36.dp.toPx())
                val capHeight = (barWidth * 0.30f).coerceAtMost(11.dp.toPx())

                points.forEachIndexed { index, pt ->
                    val centerX = slotWidth * index + slotWidth / 2f
                    val left = centerX - barWidth / 2f
                    val ratio = (pt.amount.toFloat() / maxAmount.toFloat()).coerceIn(0f, 1f)
                    val barHeight = (usableHeight * 0.92f * ratio * progress.value)
                        .coerceAtLeast(if (pt.amount > 0L) 14.dp.toPx() else 6.dp.toPx())
                    val top = baselineY - barHeight

                    // Soft floor cast shadow
                    drawOval(
                        color = Color.Black.copy(alpha = 0.16f),
                        topLeft = Offset(left - 2.dp.toPx(), baselineY - capHeight * 0.35f),
                        size = Size(barWidth + 4.dp.toPx(), capHeight * 1.05f)
                    )

                    if (pt.amount > 0L) {
                        val isSelected = index == selectedIdx
                        val bodyBase = if (isSelected) Emerald500 else primaryColor.copy(alpha = 0.72f)
                        val bodyHighlight = if (isSelected) MintGlow.lighten(0.35f) else primaryColor.lighten(0.35f).copy(alpha = 0.85f)
                        val bodyShadow = if (isSelected) Emerald500.darken(0.38f) else primaryColor.darken(0.35f).copy(alpha = 0.75f)

                        // 3D Cylindrical Body (left-specular -> mid -> right-shadow)
                        drawRoundRect(
                            brush = Brush.horizontalGradient(
                                colors = listOf(bodyHighlight, bodyBase, bodyShadow),
                                startX = left,
                                endX = left + barWidth
                            ),
                            topLeft = Offset(left, top + capHeight / 2f),
                            size = Size(barWidth, (barHeight - capHeight / 2f).coerceAtLeast(2f)),
                            cornerRadius = CornerRadius(barWidth * 0.28f, capHeight * 0.55f)
                        )

                        // Glowing 3D Elliptical Top Cap
                        drawOval(
                            brush = Brush.linearGradient(
                                colors = listOf(
                                    if (isSelected) MintGlow.lighten(0.55f) else primaryColor.lighten(0.45f),
                                    bodyBase
                                ),
                                start = Offset(left, top),
                                end = Offset(left + barWidth, top + capHeight)
                            ),
                            topLeft = Offset(left, top),
                            size = Size(barWidth, capHeight)
                        )
                    } else {
                        // Subtle 3D inactive flat disc
                        drawOval(
                            color = inactiveBarColor.darken(0.18f),
                            topLeft = Offset(left, baselineY - capHeight * 0.7f),
                            size = Size(barWidth, capHeight * 0.75f)
                        )
                        drawOval(
                            color = inactiveBarColor,
                            topLeft = Offset(left, baselineY - capHeight * 0.9f),
                            size = Size(barWidth, capHeight * 0.75f)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                points.forEachIndexed { idx, pt ->
                    val isSelected = idx == selectedIdx
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .background(
                                if (isSelected) MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)
                                else Color.Transparent
                            )
                            .clickable { selectedIdx = idx }
                            .padding(vertical = 6.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = pt.label,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                            color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}
