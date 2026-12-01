package com.example.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat

enum class ThemeMode {
    SYSTEM, LIGHT, DARK
}

private val FreelanceFlowDarkColorScheme = darkColorScheme(
    primary = Emerald500,
    onPrimary = Color(0xFF022C22),
    primaryContainer = Emerald900,
    onPrimaryContainer = Emerald100,
    secondary = Cobalt400,
    onSecondary = Cobalt900,
    secondaryContainer = Color(0xFF0E354D),
    onSecondaryContainer = Cobalt100,
    tertiary = Amber400,
    onTertiary = Amber900,
    tertiaryContainer = Color(0xFF4A2B09),
    onTertiaryContainer = Amber100,
    error = Coral400,
    onError = Coral900,
    errorContainer = Color(0xFF4C1121),
    onErrorContainer = Coral100,
    background = DarkBackground,
    onBackground = DarkOnBackground,
    surface = DarkSurface,
    onSurface = DarkOnBackground,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkOnSurfaceVariant,
    surfaceContainerLowest = Color(0xFF050C0B),
    surfaceContainerLow = Color(0xFF0C1715),
    surfaceContainer = DarkSurface,
    surfaceContainerHigh = Color(0xFF152623),
    surfaceContainerHighest = Color(0xFF1D322E),
    outline = DarkOutline,
    outlineVariant = DarkOutlineVariant
)

private val FreelanceFlowLightColorScheme = lightColorScheme(
    primary = Emerald600,
    onPrimary = Color.White,
    primaryContainer = Emerald100,
    onPrimaryContainer = Emerald900,
    secondary = Cobalt500,
    onSecondary = Color.White,
    secondaryContainer = Cobalt100,
    onSecondaryContainer = Cobalt900,
    tertiary = Amber600,
    onTertiary = Color.White,
    tertiaryContainer = Amber100,
    onTertiaryContainer = Amber900,
    error = Coral600,
    onError = Color.White,
    errorContainer = Coral100,
    onErrorContainer = Coral900,
    background = LightBackground,
    onBackground = LightOnBackground,
    surface = LightSurface,
    onSurface = LightOnBackground,
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = LightOnSurfaceVariant,
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color(0xFFFAFCFB),
    surfaceContainer = LightSurface,
    surfaceContainerHigh = Color(0xFFEFF5F2),
    surfaceContainerHighest = Color(0xFFE3ECE8),
    outline = LightOutline,
    outlineVariant = LightOutlineVariant
)

val FreelanceFlowShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun FreelanceFlowTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    content: @Composable () -> Unit
) {
    val isDark = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }

    val colorScheme = if (isDark) FreelanceFlowDarkColorScheme else FreelanceFlowLightColorScheme

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            WindowCompat.getInsetsController(window, view).apply {
                isAppearanceLightStatusBars = !isDark
                isAppearanceLightNavigationBars = !isDark
            }
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = FreelanceFlowTypography,
        shapes = FreelanceFlowShapes,
        content = content
    )
}
