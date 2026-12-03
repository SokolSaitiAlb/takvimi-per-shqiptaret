package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.ui.unit.dp

val CompactShape = RoundedCornerShape(8.dp)
val StandardShape = RoundedCornerShape(16.dp)
val HeroShape = RoundedCornerShape(24.dp)
val ExpressiveShape = RoundedCornerShape(32.dp)

val Shapes = Shapes(
    extraSmall = CompactShape,
    small = RoundedCornerShape(12.dp),
    medium = StandardShape,
    large = HeroShape,
    extraLarge = ExpressiveShape
)

