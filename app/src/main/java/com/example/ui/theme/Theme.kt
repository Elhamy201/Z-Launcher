package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val ELauncherDarkColorScheme = darkColorScheme(
    primary = AccentCrimson,
    onPrimary = TextPrimary,
    primaryContainer = AccentCrimsonDim,
    onPrimaryContainer = AccentCrimsonSoft,
    secondary = TextSecondary,
    onSecondary = OledBlack,
    secondaryContainer = CardSurfaceElevated,
    onSecondaryContainer = TextPrimary,
    tertiary = StatusOnline,
    onTertiary = OledBlack,
    tertiaryContainer = StatusOnlineContainer,
    onTertiaryContainer = StatusOnline,
    background = OledBlack,
    onBackground = TextPrimary,
    surface = CardSurface,
    onSurface = TextPrimary,
    surfaceVariant = CardSurfaceElevated,
    onSurfaceVariant = TextSecondary,
    surfaceContainerLowest = OledBlack,
    surfaceContainerLow = OledDeepSurface,
    surfaceContainer = CardSurface,
    surfaceContainerHigh = CardSurfaceElevated,
    surfaceContainerHighest = CardSurfacePressed,
    outline = CardBorder,
    outlineVariant = CardBorderSubtle,
)

private val ELauncherShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(28.dp),
    extraLarge = RoundedCornerShape(32.dp),
)

@Composable
fun ELauncherTheme(
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = ELauncherDarkColorScheme,
        typography = Typography,
        shapes = ELauncherShapes,
        content = content,
    )
}
