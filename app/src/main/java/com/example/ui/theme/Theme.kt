package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val HexLabColorScheme = darkColorScheme(
    primary = CyberCyan,
    onPrimary = ObsidianBg,
    primaryContainer = CyberCyanDim,
    onPrimaryContainer = CyberCyan,
    secondary = CrimsonCorrupt,
    onSecondary = ObsidianBg,
    secondaryContainer = CrimsonDim,
    onSecondaryContainer = CrimsonCorrupt,
    tertiary = VioletParallel,
    onTertiary = ObsidianBg,
    tertiaryContainer = VioletDim,
    onTertiaryContainer = VioletParallel,
    background = ObsidianBg,
    onBackground = TextPrimary,
    surface = ObsidianSurface,
    onSurface = TextPrimary,
    surfaceVariant = GraphiteCard,
    onSurfaceVariant = TextSecondary,
    surfaceContainerLow = ObsidianSurface,
    surfaceContainer = GraphiteCard,
    surfaceContainerHigh = GraphiteElevated,
    outline = HairlineBorder,
    outlineVariant = HairlineBorder.copy(alpha = 0.5f),
    error = CrimsonCorrupt,
    onError = ObsidianBg,
    errorContainer = CrimsonDim,
    onErrorContainer = CrimsonCorrupt
)

val HexLabShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(26.dp)
)

@Composable
fun HexSplitLabTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = HexLabColorScheme,
        typography = AppTypography,
        shapes = HexLabShapes,
        content = content
    )
}
