package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

@Composable
fun ParchmentBackground(
    modifier: Modifier = Modifier,
    useSecondTexture: Boolean = false,
    content: @Composable () -> Unit
) {
    val isDark = isSystemInDarkTheme()
    
    // Gradient overlay colors to replace the texture
    val gradientColors = if (isDark) {
        listOf(
            Color(0xFF1E1510),
            Color(0xFF2D231E),
            Color(0xFF1A120E)
        )
    } else {
        listOf(
            Color(0xFFFDF5E6),
            Color(0xFFF6E8CE),
            Color(0xFFE9D5B3)
        )
    }

    val textColor = if (isDark) {
        Color(0xFFEFEBE4) // Soft light parchment tone for text
    } else {
        Color(0xFF3E2723) // Deep Sepia / Dark Brown for text
    }

    Box(
        modifier = modifier
            .background(Brush.verticalGradient(gradientColors))
    ) {
        CompositionLocalProvider(LocalContentColor provides textColor) {
            content()
        }
    }
}
