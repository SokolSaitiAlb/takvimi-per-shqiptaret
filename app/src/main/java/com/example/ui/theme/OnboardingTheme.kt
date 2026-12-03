package com.example.ui.theme

import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

object OnboardingColors {
    val BackgroundTop = Color(0xFF021B20)
    val BackgroundBottom = Color(0xFF062C33)

    val BackgroundGradient = Brush.verticalGradient(
        colors = listOf(BackgroundTop, BackgroundBottom)
    )

    val PrimaryGold = Color(0xFFE2C068)
    val GoldBorder = Color(0xFFE2C068)
    val CardBackground = Color(0xCC05242A) // Semi-transparent dark teal

    val TextGold = Color(0xFFE2C068)
    val TextWhite = Color(0xFFFFFFFF)
    val TextLightGray = Color(0xFFE0E0E0)
    val TextMuted = Color(0xFF9EA3A8)

    val ActiveDot = Color(0xFFE2C068)
    val InactiveDot = Color(0xFF134B54)

    val CheckmarkGreen = Color(0xFFE2C068) // Gold checkmark icon matching theme
}
