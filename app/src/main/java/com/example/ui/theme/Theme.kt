package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val PixelValeColorScheme = darkColorScheme(
    primary = SunlitGold,
    onPrimary = PixelBorderOuter,
    primaryContainer = SunlitGoldDim,
    onPrimaryContainer = ParchmentText,
    secondary = ArcaneMp,
    onSecondary = PixelBorderOuter,
    secondaryContainer = ArcaneMpDark,
    onSecondaryContainer = ParchmentText,
    tertiary = EmeraldHp,
    onTertiary = PixelBorderOuter,
    tertiaryContainer = EmeraldHpDark,
    onTertiaryContainer = ParchmentText,
    background = ObsidianBg,
    onBackground = ParchmentText,
    surface = DeepSlateSurface,
    onSurface = ParchmentText,
    surfaceVariant = CardSlateElevated,
    onSurfaceVariant = MutedSlateText,
    outline = SunlitGoldDim,
    error = CrimsonDanger,
    onError = ParchmentText,
    errorContainer = CrimsonDark,
    onErrorContainer = ParchmentText
)

private val AnimeShapes = Shapes(
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(16.dp)
)

@Composable
fun PixelValeTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = PixelValeColorScheme,
        typography = AppTypography,
        shapes = AnimeShapes,
        content = content
    )
}
