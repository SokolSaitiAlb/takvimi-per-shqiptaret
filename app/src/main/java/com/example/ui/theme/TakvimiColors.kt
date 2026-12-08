package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

data class TakvimiColors(
    val background: Color,
    val surface: Color,
    val surfaceVariant: Color,
    val primary: Color,
    val primaryContainer: Color,
    val secondary: Color,
    val accentGold: Color,
    val heritageRed: Color,
    val heritageNavy: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val divider: Color,
    val success: Color,
    val warning: Color,
    val error: Color,
    val isDark: Boolean
)

val LightTakvimiColors = TakvimiColors(
    background = WarmIvory,
    surface = LightSurface,
    surfaceVariant = LightSurfaceVariant,
    primary = DeepEmerald,
    primaryContainer = ForestGreen,
    secondary = ForestGreen,
    accentGold = AntiqueGold,
    heritageRed = AlbanianCrimson,
    heritageNavy = BalkanMidnight,
    textPrimary = LightOnBackground,
    textSecondary = LightOnBackground.copy(alpha = 0.7f),
    divider = LightSurfaceVariant.copy(alpha = 0.6f),
    success = Color(0xFF2E7D32),
    warning = Color(0xFFED6C02),
    error = Color(0xFFD32F2F),
    isDark = false
)

val DarkTakvimiColors = TakvimiColors(
    background = DarkBackground,
    surface = DarkSurface,
    surfaceVariant = DarkSurfaceVariant,
    primary = DarkPrimary,
    primaryContainer = ForestGreen,
    secondary = DarkSecondary,
    accentGold = AntiqueGold,
    heritageRed = AlbanianCrimson,
    heritageNavy = BalkanMidnight,
    textPrimary = DarkOnBackground,
    textSecondary = DarkOnBackground.copy(alpha = 0.7f),
    divider = DarkSurfaceVariant.copy(alpha = 0.6f),
    success = Color(0xFF4CAF50),
    warning = Color(0xFFFF9800),
    error = Color(0xFFF44336),
    isDark = true
)

val LocalTakvimiColors = staticCompositionLocalOf { LightTakvimiColors }

val MaterialTheme.takvimiColors: TakvimiColors
    @Composable
    @ReadOnlyComposable
    get() = LocalTakvimiColors.current
