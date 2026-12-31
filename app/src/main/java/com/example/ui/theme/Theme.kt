package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val TingTongDarkColorScheme = darkColorScheme(
    primary = CoralRose,
    onPrimary = Color.White,
    primaryContainer = CoralRoseDark,
    onPrimaryContainer = Color.White,
    secondary = CyberAqua,
    onSecondary = ObsidianBackground,
    secondaryContainer = CyberAquaDark,
    onSecondaryContainer = Color.White,
    tertiary = WarmGold,
    onTertiary = ObsidianBackground,
    background = ObsidianBackground,
    onBackground = TextPrimary,
    surface = ObsidianSurface,
    onSurface = TextPrimary,
    surfaceVariant = ObsidianSurfaceVariant,
    onSurfaceVariant = TextSecondary,
    surfaceContainerLowest = ObsidianBackground,
    surfaceContainerLow = ObsidianSurface,
    surfaceContainer = ObsidianSurfaceVariant,
    surfaceContainerHigh = ObsidianElevated,
    surfaceContainerHighest = ObsidianBorder,
    outline = ObsidianBorder,
    outlineVariant = Color(0xFF232331),
    error = ErrorRed,
    onError = Color.White,
)

private val TingTongShapes = Shapes(
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun TingTongTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = TingTongDarkColorScheme,
        typography = AppTypography,
        shapes = TingTongShapes,
        content = content,
    )
}
