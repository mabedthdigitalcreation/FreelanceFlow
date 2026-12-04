package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LaptopMac
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.Amber400
import com.example.ui.theme.Coral400
import com.example.ui.theme.Emerald500
import com.example.ui.theme.MintGlow
import com.example.ui.theme.MoneyDisplayStyle
import com.example.ui.theme.MoneyMediumStyle
import com.example.util.formatDecimalId
import com.example.util.formatDigitsWithDots
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

val AvailablePocketIcons: List<Pair<String, String>> = listOf(
    "wallet" to "Dompet",
    "shield" to "Darurat",
    "trending" to "Investasi",
    "gift" to "Reward",
    "health" to "Kesehatan",
    "wifi" to "Internet",
    "laptop" to "Gear",
    "home" to "Rumah",
    "car" to "Transport",
    "savings" to "Tabungan",
    "star" to "Target"
)

fun pocketIconVector(iconKey: String): ImageVector = when (iconKey) {
    "health" -> Icons.Rounded.Favorite
    "wifi" -> Icons.Rounded.Wifi
    "wallet" -> Icons.Rounded.AccountBalanceWallet
    "shield" -> Icons.Rounded.Shield
    "trending" -> Icons.Rounded.TrendingUp
    "gift" -> Icons.Rounded.CardGiftcard
    "laptop" -> Icons.Rounded.LaptopMac
    "home" -> Icons.Rounded.Home
    "car" -> Icons.Rounded.DirectionsCar
    "savings" -> Icons.Rounded.Savings
    else -> Icons.Rounded.Star
}

/**
 * Helper to darken or lighten any color cleanly for 3D extrusion lips & specular highlights.
 */
fun Color.darken(factor: Float = 0.28f): Color = lerp(this, Color.Black, factor.coerceIn(0f, 1f))
fun Color.lighten(factor: Float = 0.25f): Color = lerp(this, Color.White, factor.coerceIn(0f, 1f))

/**
 * Sculpted 3D Clay/Glass Card with physical bottom extrusion lip, ambient drop shadow,
 * and top-left specular bevel rim lighting.
 */
@Composable
fun FintechCard(
    modifier: Modifier = Modifier,
    containerColor: Color = MaterialTheme.colorScheme.surface,
    accentGlow: Color? = null,
    depth: Dp = 5.dp,
    cornerRadius: Dp = 24.dp,
    content: @Composable () -> Unit
) {
    val isDarkSurface = containerColor.luminance() < 0.2f
    val lipColor = if (isDarkSurface) {
        Color(0xFF020706)
    } else {
        MaterialTheme.colorScheme.outline.copy(alpha = 0.85f)
    }
    val topFaceStart = if (isDarkSurface) containerColor.lighten(0.06f) else Color.White
    val topFaceEnd = if (isDarkSurface) containerColor.darken(0.08f) else containerColor.darken(0.025f)
    val rimBrush = Brush.linearGradient(
        listOf(
            if (isDarkSurface) Color.White.copy(alpha = 0.22f) else Color.White.copy(alpha = 0.95f),
            if (isDarkSurface) Color.White.copy(alpha = 0.04f) else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
        )
    )
    val shape = RoundedCornerShape(cornerRadius)

    Box(modifier = modifier) {
        // 3D Extruded Bottom Lip + Soft Ambient Shadow
        Box(
            modifier = Modifier
                .matchParentSize()
                .padding(top = depth)
                .shadow(
                    elevation = if (isDarkSurface) 10.dp else 8.dp,
                    shape = shape,
                    ambientColor = (accentGlow ?: Color.Black).copy(alpha = if (isDarkSurface) 0.45f else 0.16f),
                    spotColor = (accentGlow ?: Color.Black).copy(alpha = if (isDarkSurface) 0.55f else 0.2f)
                )
                .clip(shape)
                .background(lipColor)
        )

        // Elevated Sculpted Top Face
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = depth)
                .clip(shape)
                .background(Brush.verticalGradient(listOf(topFaceStart, topFaceEnd)))
                .then(
                    if (accentGlow != null) {
                        Modifier.background(
                            Brush.radialGradient(
                                colors = listOf(accentGlow.copy(alpha = if (isDarkSurface) 0.16f else 0.10f), Color.Transparent),
                                center = Offset(80f, 60f),
                                radius = 420f
                            )
                        )
                    } else Modifier
                )
                .border(1.2.dp, rimBrush, shape)
        ) {
            content()
        }
    }
}

/**
 * Tactile physical 3D Push Button: visibly depresses into its extruded 3D base with spring bounce on press.
 */
@Composable
fun Tactile3DButton(
    onClick: () -> Unit,
    containerColor: Color,
    contentColor: Color,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    depth: Dp = 5.dp,
    cornerRadius: Dp = 18.dp,
    testTagName: String = "",
    content: @Composable BoxScope.() -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val pressOffset by animateDpAsState(
        targetValue = if (isPressed && enabled) depth - 1.dp else 0.dp,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow, dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "tactile_3d_press"
    )

    val activeFace = if (enabled) containerColor else MaterialTheme.colorScheme.surfaceVariant
    val activeBase = if (enabled) containerColor.darken(0.36f) else MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)
    val shape = RoundedCornerShape(cornerRadius)

    Box(
        modifier = modifier
            .then(if (testTagName.isNotEmpty()) Modifier.testTag(testTagName) else Modifier)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                enabled = enabled,
                onClick = onClick
            )
    ) {
        // 3D Extruded Base Lip
        Box(
            modifier = Modifier
                .matchParentSize()
                .padding(top = depth)
                .shadow(
                    elevation = if (enabled && !isPressed) 8.dp else 2.dp,
                    shape = shape,
                    ambientColor = activeFace.copy(alpha = 0.4f),
                    spotColor = activeFace.copy(alpha = 0.5f)
                )
                .clip(shape)
                .background(activeBase)
        )

        // Pushable Top Face
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = depth)
                .offset(y = pressOffset)
                .clip(shape)
                .background(
                    Brush.verticalGradient(
                        listOf(activeFace.lighten(0.14f), activeFace, activeFace.darken(0.08f))
                    )
                )
                .border(
                    width = 1.dp,
                    brush = Brush.verticalGradient(
                        listOf(Color.White.copy(alpha = if (enabled) 0.48f else 0.15f), Color.Transparent)
                    ),
                    shape = shape
                ),
            contentAlignment = Alignment.Center,
            content = content
        )
    }
}

/**
 * 3D Glossy Gem Orb icon badge with spherical radial highlight and extruded bottom rim.
 */
@Composable
fun PocketIconBadge(
    iconKey: String,
    colorHex: Long,
    modifier: Modifier = Modifier,
    size: Dp = 44.dp,
    iconSize: Dp = 20.dp
) {
    val accent = Color(colorHex)
    val shape = RoundedCornerShape(size * 0.34f)
    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center
    ) {
        // Extruded dark gem lip
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = 3.dp)
                .shadow(
                    elevation = 6.dp,
                    shape = shape,
                    ambientColor = accent.copy(alpha = 0.5f),
                    spotColor = accent.copy(alpha = 0.6f)
                )
                .clip(shape)
                .background(accent.darken(0.42f))
        )
        // Glossy 3D spherical face
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = 3.dp)
                .clip(shape)
                .background(
                    Brush.radialGradient(
                        colors = listOf(accent.lighten(0.38f), accent, accent.darken(0.2f)),
                        center = Offset(size.value * 0.6f, size.value * 0.45f),
                        radius = size.value * 2.4f
                    )
                )
                .border(
                    width = 1.dp,
                    brush = Brush.verticalGradient(
                        listOf(Color.White.copy(alpha = 0.65f), Color.Transparent)
                    ),
                    shape = shape
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = pocketIconVector(iconKey),
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(iconSize)
            )
        }
    }
}

/**
 * 3D Beveled Circular Progress Tube Ring wrapping a glowing pocket icon.
 */
@Composable
fun CircularRingBadge(
    iconKey: String,
    colorHex: Long,
    progress: Float,
    modifier: Modifier = Modifier,
    size: Dp = 50.dp
) {
    val accent = Color(colorHex)
    val activeColor = if (progress >= 1f) Emerald500 else accent
    val trackColor = MaterialTheme.colorScheme.surfaceVariant
    val trackShadow = trackColor.darken(0.22f)
    val animated = remember { Animatable(0f) }

    LaunchedEffect(progress) {
        animated.animateTo(
            targetValue = progress.coerceIn(0f, 1f),
            animationSpec = tween(durationMillis = 700, easing = FastOutSlowInEasing)
        )
    }

    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val strokePx = 5.5.dp.toPx()
            val inset = strokePx / 2f + 1.dp.toPx()
            val arcSize = Size(this.size.width - inset * 2f, this.size.height - inset * 2f)
            val topLeft = Offset(inset, inset)

            // Recessed 3D groove shadow
            drawArc(
                color = trackShadow,
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = topLeft + Offset(0f, 1.5.dp.toPx()),
                size = arcSize,
                style = Stroke(width = strokePx)
            )
            drawArc(
                color = trackColor,
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokePx)
            )

            val sweep = 360f * animated.value
            if (sweep > 0f) {
                // 3D Extruded colored tube base
                drawArc(
                    color = activeColor.darken(0.35f),
                    startAngle = -90f,
                    sweepAngle = sweep,
                    useCenter = false,
                    topLeft = topLeft + Offset(0f, 1.5.dp.toPx()),
                    size = arcSize,
                    style = Stroke(width = strokePx, cap = StrokeCap.Round)
                )
                // Main 3D glowing tube
                drawArc(
                    color = activeColor,
                    startAngle = -90f,
                    sweepAngle = sweep,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = strokePx, cap = StrokeCap.Round)
                )
                // Top specular white gloss line
                drawArc(
                    color = Color.White.copy(alpha = 0.45f),
                    startAngle = -90f,
                    sweepAngle = sweep,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = strokePx * 0.28f, cap = StrokeCap.Round)
                )
            }
        }
        Icon(
            imageVector = pocketIconVector(iconKey),
            contentDescription = null,
            tint = activeColor,
            modifier = Modifier.size(19.dp)
        )
    }
}

/**
 * 3D Sculpted Semi-Circular Tube Runway Gauge with recessed track, glossy specular ridge,
 * and floating 3D sphere bead indicator.
 */
@Composable
fun RunwayArcGauge(
    months: Double,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    val targetFraction = (months / 6.0).toFloat().coerceIn(0f, 1f)
    val animated = remember { Animatable(0f) }

    LaunchedEffect(targetFraction) {
        animated.animateTo(
            targetValue = targetFraction,
            animationSpec = tween(durationMillis = 900, easing = FastOutSlowInEasing)
        )
    }

    val trackColor = MaterialTheme.colorScheme.surfaceVariant
    val trackDepthColor = trackColor.darken(0.28f)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(142.dp),
        contentAlignment = Alignment.BottomCenter
    ) {
        Canvas(
            modifier = Modifier
                .width(232.dp)
                .height(124.dp)
        ) {
            val strokePx = 19.dp.toPx()
            val inset = strokePx / 2f + 2.dp.toPx()
            val diameter = size.width - inset * 2f
            val arcSize = Size(diameter, diameter)
            val topLeft = Offset(inset, inset)

            // Recessed 3D track outer rim & inner cavity
            drawArc(
                color = trackDepthColor,
                startAngle = 180f,
                sweepAngle = 180f,
                useCenter = false,
                topLeft = topLeft + Offset(0f, 3.dp.toPx()),
                size = arcSize,
                style = Stroke(width = strokePx, cap = StrokeCap.Round)
            )
            drawArc(
                color = trackColor,
                startAngle = 180f,
                sweepAngle = 180f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokePx, cap = StrokeCap.Round)
            )

            val sweep = (180f * animated.value).coerceAtLeast(if (months > 0.0) 5f else 0f)
            if (sweep > 0f) {
                // 3D Extruded shadow underside of active tube
                drawArc(
                    brush = Brush.horizontalGradient(
                        listOf(
                            Coral400.darken(0.4f),
                            Amber400.darken(0.4f),
                            Emerald500.darken(0.4f),
                            MintGlow.darken(0.4f)
                        )
                    ),
                    startAngle = 180f,
                    sweepAngle = sweep,
                    useCenter = false,
                    topLeft = topLeft + Offset(0f, 3.5.dp.toPx()),
                    size = arcSize,
                    style = Stroke(width = strokePx, cap = StrokeCap.Round)
                )

                // Active 3D tube body
                drawArc(
                    brush = Brush.horizontalGradient(
                        listOf(Coral400, Amber400, Emerald500, MintGlow)
                    ),
                    startAngle = 180f,
                    sweepAngle = sweep,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = strokePx, cap = StrokeCap.Round)
                )

                // Glossy top specular highlight strip along the 3D tube
                drawArc(
                    color = Color.White.copy(alpha = 0.42f),
                    startAngle = 180f,
                    sweepAngle = sweep,
                    useCenter = false,
                    topLeft = topLeft - Offset(0f, 2.dp.toPx()),
                    size = arcSize,
                    style = Stroke(width = strokePx * 0.25f, cap = StrokeCap.Round)
                )

                // 3D Glossy Sphere Indicator Bead
                val angleRad = (180.0 + sweep) * PI / 180.0
                val radius = diameter / 2f
                val cx = size.width / 2f
                val cy = inset + radius
                val tipX = cx + (radius * cos(angleRad)).toFloat()
                val tipY = cy + (radius * sin(angleRad)).toFloat()
                val beadRadius = 11.dp.toPx()

                // Cast shadow under 3D bead
                drawCircle(
                    color = Color.Black.copy(alpha = 0.28f),
                    radius = beadRadius,
                    center = Offset(tipX, tipY + 3.dp.toPx())
                )
                // Glossy 3D sphere bead
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color.White, accentColor.lighten(0.2f), accentColor.darken(0.25f)),
                        center = Offset(tipX - beadRadius * 0.3f, tipY - beadRadius * 0.3f),
                        radius = beadRadius * 1.4f
                    ),
                    radius = beadRadius,
                    center = Offset(tipX, tipY)
                )
            }
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(bottom = 8.dp)
        ) {
            Text(
                text = formatDecimalId(months),
                style = MoneyDisplayStyle.copy(color = accentColor),
                modifier = Modifier.testTag("runway_months_value")
            )
            Text(
                text = "Bulan Bertahan",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

data class BarSegment(
    val colorHex: Long,
    val weight: Float
)

/**
 * 3D Glossy Glass Capsule Stacked Bar inside a recessed dark trough.
 */
@Composable
fun StackedAllocationBar(
    segments: List<BarSegment>,
    modifier: Modifier = Modifier,
    height: Dp = 12.dp
) {
    val active = segments.filter { it.weight > 0f }
    val total = active.sumOf { it.weight.toDouble() }.toFloat()

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.surfaceVariant.darken(0.14f))
            .padding(1.5.dp)
    ) {
        if (active.isNotEmpty() && total > 0f) {
            Row(
                modifier = Modifier.fillMaxSize(),
                horizontalArrangement = Arrangement.spacedBy(2.5.dp)
            ) {
                active.forEach { seg ->
                    val base = Color(seg.colorHex)
                    Box(
                        modifier = Modifier
                            .weight((seg.weight / total).coerceAtLeast(0.025f))
                            .fillMaxHeight()
                            .clip(CircleShape)
                            .background(
                                Brush.verticalGradient(
                                    listOf(base.lighten(0.32f), base, base.darken(0.22f))
                                )
                            )
                    )
                }
            }
        }
    }
}

/**
 * Tactile 3D Pushable Quick Action Tile with extruded base and glossy icon badge.
 */
@Composable
fun QuickActionOrb(
    label: String,
    icon: ImageVector,
    containerColor: Color,
    contentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    testTagName: String = ""
) {
    Tactile3DButton(
        onClick = onClick,
        containerColor = containerColor,
        contentColor = contentColor,
        depth = 5.dp,
        cornerRadius = 20.dp,
        testTagName = testTagName,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 12.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = contentColor,
                modifier = Modifier.size(22.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = contentColor,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun SqlSyncBadge(
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.shadow(4.dp, CircleShape, ambientColor = Emerald500.copy(alpha = 0.3f)),
        shape = CircleShape,
        color = MaterialTheme.colorScheme.primaryContainer,
        border = BorderStroke(1.dp, Emerald500.copy(alpha = 0.4f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(
                        Brush.radialGradient(listOf(Color.White, Emerald500, Emerald500.darken(0.3f)))
                    )
            )
            Icon(
                imageVector = Icons.Rounded.Storage,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(12.dp)
            )
            Text(
                text = "SQL",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
        }
    }
}

@Composable
fun StatusPill(
    text: String,
    containerColor: Color,
    contentColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = CircleShape,
        color = containerColor,
        border = BorderStroke(0.8.dp, contentColor.copy(alpha = 0.25f))
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = contentColor,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}

@Composable
fun SectionHeader(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    trailing: (@Composable () -> Unit)? = null
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        if (trailing != null) {
            Spacer(modifier = Modifier.width(8.dp))
            trailing.invoke()
        }
    }
}

@Composable
fun RupiahAmountField(
    rawDigits: String,
    onDigitsChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    testTagName: String = "rupiah_input",
    supportingText: String? = null,
    isError: Boolean = false
) {
    val formatted = formatDigitsWithDots(rawDigits)
    OutlinedTextField(
        value = TextFieldValue(
            text = formatted,
            selection = TextRange(formatted.length)
        ),
        onValueChange = { tfv ->
            val digitsOnly = tfv.text.filter { it.isDigit() }.take(12)
            onDigitsChange(digitsOnly)
        },
        label = { Text(label) },
        prefix = {
            Text(
                text = "Rp ",
                style = MoneyMediumStyle,
                color = MaterialTheme.colorScheme.primary
            )
        },
        textStyle = MoneyMediumStyle.copy(color = MaterialTheme.colorScheme.onSurface),
        singleLine = true,
        isError = isError,
        supportingText = supportingText?.let { msg -> { Text(msg) } },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        shape = RoundedCornerShape(16.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = MaterialTheme.colorScheme.primary,
            unfocusedBorderColor = MaterialTheme.colorScheme.outline
        ),
        modifier = modifier
            .fillMaxWidth()
            .testTag(testTagName)
    )
}
