package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val LightColorScheme = lightColorScheme(
    primary = CobaltRoyal,
    onPrimary = Color.White,
    primaryContainer = SkySoft,
    onPrimaryContainer = NavyDeep,
    secondary = GoldPrimary,
    onSecondary = NavyDeep,
    secondaryContainer = GoldContainer,
    onSecondaryContainer = GoldOnContainer,
    tertiary = CobaltBright,
    onTertiary = Color.White,
    background = PorcelainBg,
    onBackground = TextPrimaryLight,
    surface = SurfaceWhite,
    onSurface = TextPrimaryLight,
    surfaceVariant = SkySoft,
    onSurfaceVariant = TextSecondaryLight,
    outline = BlueBorder,
    outlineVariant = Color(0xFFE6ECF6),
    error = StatusRejected,
    onError = Color.White
)

private val DarkColorScheme = darkColorScheme(
    primary = GoldPrimary,
    onPrimary = NavyDeep,
    primaryContainer = DarkSurfaceVariant,
    onPrimaryContainer = GoldLight,
    secondary = CobaltBright,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFF3A2B00),
    onSecondaryContainer = GoldLight,
    tertiary = GoldLight,
    onTertiary = NavyDeep,
    background = NavyMidnight,
    onBackground = TextPrimaryDark,
    surface = DarkSurface,
    onSurface = TextPrimaryDark,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = TextSecondaryDark,
    outline = Color(0xFF28477A),
    outlineVariant = Color(0xFF1D355C),
    error = Color(0xFFF87171),
    onError = NavyMidnight
)

val AppShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun RozKamaoTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    MaterialTheme(
        colorScheme = colorScheme,
        typography = AppTypography,
        shapes = AppShapes,
        content = content
    )
}
