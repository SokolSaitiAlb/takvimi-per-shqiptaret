package com.example.ui.theme

import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

data class Spacing(
    val default: Dp = 0.dp,
    val extraSmall: Dp = 4.dp,
    val small: Dp = 8.dp,
    val compact: Dp = 12.dp,
    val medium: Dp = 16.dp,
    val standard: Dp = 20.dp,
    val large: Dp = 24.dp,
    val extraLarge: Dp = 32.dp,
    val xl: Dp = 40.dp,
    val xxl: Dp = 48.dp,
    val xxxl: Dp = 64.dp
)

data class Elevation(
    val default: Dp = 0.dp,
    val pressed: Dp = 2.dp,
    val small: Dp = 4.dp,
    val medium: Dp = 8.dp,
    val large: Dp = 16.dp
)

val LocalSpacing = compositionLocalOf { Spacing() }
val LocalElevation = compositionLocalOf { Elevation() }
