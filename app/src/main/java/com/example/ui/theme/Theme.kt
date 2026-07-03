package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val DarkColorScheme = darkColorScheme(
    primary = CasinoGold,
    secondary = CasinoGreen,
    tertiary = CasinoFeltDark,
    background = DarkSlateBg,
    surface = DarkSlateSurface,
    onPrimary = Color(0xFF1A1300),
    onSecondary = Color.White,
    onTertiary = Color.White,
    onBackground = Color(0xFFECEFF1),
    onSurface = Color(0xFFECEFF1),
    surfaceVariant = DarkSlateSurfaceVariant,
    onSurfaceVariant = Color(0xFFCFD8DC)
)

@Composable
fun MyApplicationTheme(
    content: @Composable () -> Unit
) {
    // Force the luxurious dark casino theme for consistent aesthetic
    MaterialTheme(
        colorScheme = DarkColorScheme,
        typography = Typography,
        content = content
    )
}
