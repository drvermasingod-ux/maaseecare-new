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
    primary = BrandIndigo,
    onPrimary = Color.White,
    primaryContainer = BrandIndigoLight,
    onPrimaryContainer = BrandIndigoDark,
    secondary = BrandRose,
    onSecondary = Color.White,
    secondaryContainer = BrandRoseLight,
    onSecondaryContainer = BrandRoseDark,
    tertiary = WellnessSage,
    onTertiary = Color.White,
    tertiaryContainer = WellnessSageLight,
    onTertiaryContainer = Color(0xFF0A4D3A),
    background = WarmIvory,
    onBackground = DeepPlumInk,
    surface = CardSurface,
    onSurface = DeepPlumInk,
    surfaceVariant = LavenderMist,
    onSurfaceVariant = MutedPlum,
    outline = SoftBorder,
    error = AlertCrimson,
    onError = Color.White,
    errorContainer = AlertCrimsonLight,
    onErrorContainer = AlertCrimson
)

private val DarkColorScheme = darkColorScheme(
    primary = DarkIndigo,
    onPrimary = BrandIndigoDark,
    primaryContainer = Color(0xFF332D75),
    onPrimaryContainer = BrandIndigoLight,
    secondary = DarkRose,
    onSecondary = Color(0xFF4A0624),
    secondaryContainer = Color(0xFF5A1638),
    onSecondaryContainer = BrandRoseLight,
    tertiary = Color(0xFF6CD4B5),
    onTertiary = Color(0xFF063829),
    tertiaryContainer = Color(0xFF154E3E),
    onTertiaryContainer = WellnessSageLight,
    background = DarkSurface,
    onBackground = DarkTextPrimary,
    surface = DarkCard,
    onSurface = DarkTextPrimary,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkTextMuted,
    outline = Color(0xFF3E3863),
    error = Color(0xFFFF8A80),
    onError = Color(0xFF4E0A0A),
    errorContainer = Color(0xFF5E1B1B),
    onErrorContainer = Color(0xFFFFDAD6)
)

val MaaSeeCareShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(16.dp),
    extraLarge = RoundedCornerShape(20.dp)
)

@Composable
fun MaaSeeCareTheme(
    darkTheme: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    MaterialTheme(
        colorScheme = colorScheme,
        typography = MaaSeeCareTypography,
        shapes = MaaSeeCareShapes,
        content = content
    )
}
