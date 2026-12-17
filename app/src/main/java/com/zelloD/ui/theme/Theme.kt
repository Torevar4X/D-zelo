package com.zelloD.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

// Carbon Pure (AMOLED black + acid lime) is the app's only theme
private val CarbonPureColorScheme = darkColorScheme(
    primary = CarbonPrimary,
    onPrimary = Color.Black,
    secondary = CarbonSecondary,
    onSecondary = Color.White,
    background = CarbonBackground,
    onBackground = CarbonOnBackground,
    surface = CarbonSurface,
    onSurface = CarbonOnBackground,
    tertiary = CarbonAccent,
    onTertiary = Color.Black,
    // Every remaining slot set explicitly, otherwise Material falls back to its default purple
    primaryContainer = Color(0xFF0B2A1C),
    onPrimaryContainer = CarbonPrimary,
    secondaryContainer = Color(0xFF1E1E1E),
    onSecondaryContainer = CarbonOnBackground,
    tertiaryContainer = Color(0xFF062A30),
    onTertiaryContainer = CarbonAccent,
    surfaceVariant = Color(0xFF1A1A1A),
    onSurfaceVariant = Color(0xFFB3B3B3),
    surfaceTint = CarbonPrimary,
    inverseSurface = CarbonOnBackground,
    inverseOnSurface = CarbonBackground,
    inversePrimary = Color(0xFF00A35A),
    outline = Color(0xFF3A3A3A),
    outlineVariant = Color(0xFF262626),
    error = StatusError,
    onError = Color.White,
    errorContainer = Color(0xFF3A1210),
    onErrorContainer = Color(0xFFFFB4AB),
    scrim = Color.Black,
    surfaceBright = Color(0xFF2A2A2A),
    surfaceDim = CarbonBackground,
    surfaceContainerLowest = CarbonBackground,
    surfaceContainerLow = Color(0xFF0C0C0C),
    surfaceContainer = CarbonSurface,
    surfaceContainerHigh = Color(0xFF1A1A1A),
    surfaceContainerHighest = Color(0xFF222222)
)

@Composable
fun ZeloDownTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = CarbonPureColorScheme,
        typography = Typography,
        content = content
    )
}
