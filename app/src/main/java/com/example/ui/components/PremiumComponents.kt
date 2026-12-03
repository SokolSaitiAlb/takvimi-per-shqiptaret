package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.ui.theme.*

/**
 * Core Glass Card implementing Apple Liquid Glass aesthetics combined with
 * Material 3 expressive shaping.
 */
@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit
) {
    val surfaceColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.8f)
    val borderColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f)

    val cardModifier = modifier
        .clip(Shapes.large)
        .background(surfaceColor)
        .border(1.dp, borderColor, Shapes.large)
        .padding(LocalSpacing.current.large)

    if (onClick != null) {
        Surface(
            modifier = modifier.shadow(LocalElevation.current.medium, Shapes.large),
            color = Color.Transparent,
            shape = Shapes.large,
            onClick = onClick
        ) {
            Box(modifier = cardModifier, content = content)
        }
    } else {
        Box(
            modifier = cardModifier.shadow(LocalElevation.current.medium, Shapes.large),
            content = content
        )
    }
}

/**
 * Premium Button with large corner radiuses and robust spacing
 */
@Composable
fun PrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Button(
        onClick = onClick,
        modifier = modifier
            .fillMaxWidth()
            .height(56.dp),
        shape = Shapes.medium,
        colors = ButtonDefaults.buttonColors(
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary
        ),
        elevation = ButtonDefaults.buttonElevation(defaultElevation = LocalElevation.current.small, pressedElevation = 0.dp)
    ) {
        Text(text = text, style = MaterialTheme.typography.labelLarge)
    }
}
