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

private val SolleLightColorScheme = lightColorScheme(
    primary = SolleRed700,
    onPrimary = Color.White,
    primaryContainer = SolleRed100,
    onPrimaryContainer = SolleRed900,
    secondary = SolleGreen600,
    onSecondary = Color.White,
    secondaryContainer = SolleGreen100,
    onSecondaryContainer = SolleGreen700,
    tertiary = SolleYellow500,
    onTertiary = SolleGray900,
    tertiaryContainer = SolleYellow50,
    onTertiaryContainer = SolleGray900,
    background = SolleParchment,
    onBackground = SolleGray900,
    surface = Color.White,
    onSurface = SolleGray800,
    surfaceVariant = SolleParchmentVariant,
    onSurfaceVariant = SolleGray500,
    outline = SolleParchmentBorderStrong,
    outlineVariant = SolleParchmentBorder,
    error = SolleRed600,
    onError = Color.White,
    errorContainer = SolleRed50,
    onErrorContainer = SolleRed700,
)

private val SolleDarkColorScheme = darkColorScheme(
    primary = SolleRedDarkPrimary,
    onPrimary = SolleRed900,
    primaryContainer = SolleRedDarkContainer,
    onPrimaryContainer = Color(0xFFFFD9E0),
    secondary = Color(0xFF4ADE80),
    onSecondary = Color(0xFF052E16),
    secondaryContainer = Color(0xFF14532D),
    onSecondaryContainer = Color(0xFFBBF7D0),
    tertiary = SolleYellow400,
    onTertiary = Color(0xFF422006),
    tertiaryContainer = Color(0xFF4A3710),
    onTertiaryContainer = Color(0xFFFEF08A),
    background = SolleDarkBackground,
    onBackground = SolleDarkOnBackground,
    surface = SolleDarkSurface,
    onSurface = SolleDarkOnBackground,
    surfaceVariant = SolleDarkSurfaceVariant,
    onSurfaceVariant = SolleDarkOnSurfaceVariant,
    outline = SolleDarkOutline,
    outlineVariant = SolleDarkOutlineVariant,
    error = Color(0xFFF87171),
    onError = Color(0xFF450A0A),
    errorContainer = Color(0xFF5A1626),
    onErrorContainer = Color(0xFFFECACA),
)

private val SolleShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(18.dp),
    extraLarge = RoundedCornerShape(24.dp),
)

@Composable
fun SolleTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = if (darkTheme) SolleDarkColorScheme else SolleLightColorScheme,
        typography = SolleTypography,
        shapes = SolleShapes,
        content = content,
    )
}
