package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private fun buildDarkColorScheme(accent: Color) = darkColorScheme(
    primary = accent,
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

private fun buildLightColorScheme(accent: Color) = lightColorScheme(
    primary = accent,
    onPrimary = Color.White,
    primaryContainer = AccentCrimsonLightContainer,
    onPrimaryContainer = DayTextPrimary,
    secondary = DayTextSecondary,
    onSecondary = Color.White,
    secondaryContainer = DayCardElevated,
    onSecondaryContainer = DayTextPrimary,
    tertiary = Color(0xFF15803D),
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFDCFCE7),
    onTertiaryContainer = Color(0xFF166534),
    background = DayCanvas,
    onBackground = DayTextPrimary,
    surface = DayCardSurface,
    onSurface = DayTextPrimary,
    surfaceVariant = DayCardElevated,
    onSurfaceVariant = DayTextSecondary,
    surfaceContainerLowest = DayCardSurface,
    surfaceContainerLow = DayDeepSurface,
    surfaceContainer = DayCardSurface,
    surfaceContainerHigh = DayCardElevated,
    surfaceContainerHighest = DayCardPressed,
    outline = DayCardBorder,
    outlineVariant = DayCardBorderSubtle,
)

private val ELauncherShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(28.dp),
    extraLarge = RoundedCornerShape(32.dp),
)

@Composable
fun ELauncherTheme(
    darkTheme: Boolean = true,
    accentColor: Color = AccentCrimson,
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = if (darkTheme) {
            buildDarkColorScheme(accentColor)
        } else {
            buildLightColorScheme(accentColor)
        },
        typography = Typography,
        shapes = ELauncherShapes,
        content = content,
    )
}
