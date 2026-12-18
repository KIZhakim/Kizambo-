package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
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
    background = SolleGray50,
    onBackground = SolleGray900,
    surface = Color.White,
    onSurface = SolleGray800,
    surfaceVariant = SolleGray100,
    onSurfaceVariant = SolleGray600,
    outline = SolleGray300,
    outlineVariant = SolleGray200,
    error = SolleRed600,
    onError = Color.White,
    errorContainer = SolleRed50,
    onErrorContainer = SolleRed700,
)

private val SolleShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(18.dp),
    extraLarge = RoundedCornerShape(24.dp),
)

@Composable
fun SolleTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = SolleLightColorScheme,
        typography = SolleTypography,
        shapes = SolleShapes,
        content = content,
    )
}
