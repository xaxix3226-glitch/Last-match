package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val DarkColorScheme = darkColorScheme(
    primary = EmeraldAccent,
    onPrimary = Color(0xFF062215),
    primaryContainer = EmeraldAccentDark,
    onPrimaryContainer = TextPrimary,
    secondary = TextSecondary,
    onSecondary = TextPrimary,
    background = PitchDarkBg,
    onBackground = TextPrimary,
    surface = PitchDarkSurface,
    onSurface = TextPrimary,
    surfaceVariant = PitchDarkSurfaceVariant,
    onSurfaceVariant = TextSecondary,
    outline = PitchDarkCardBorder,
    error = NegativeRed,
    onError = Color.White
)

@Composable
fun MyApplicationTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = DarkColorScheme,
        typography = Typography,
        content = content
    )
}
