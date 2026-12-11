package com.example.ui.components

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.screens.setup.theme.NavigationStyle

data class NavTabItem(
    val label: String,
    val icon: ImageVector,
    val route: Any,
    val isSelected: Boolean,
    val onClick: () -> Unit
)

@Composable
fun DynamicBottomNavigation(
    style: NavigationStyle,
    tabs: List<NavTabItem>,
    modifier: Modifier = Modifier
) {
    val goldColor = MaterialTheme.colorScheme.secondary
    val darkTealColor = MaterialTheme.colorScheme.surface
    val glassTealColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f)

    val shape = when {
        style.isCircular -> CircleShape
        style.isFloated -> RoundedCornerShape(22.dp)
        else -> RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp)
    }

    val containerColor = if (style.isGlass) glassTealColor else darkTealColor
    val borderStroke = if (style.isGlass) {
        BorderStroke(1.dp, goldColor.copy(alpha = 0.85f))
    } else if (style.isFloated) {
        BorderStroke(1.dp, goldColor.copy(alpha = 0.4f))
    } else {
        BorderStroke(1.dp, MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f))
    }

    val navBarHeight = when {
        style.isMini -> 60.dp
        !style.showLabels -> 56.dp
        else -> 72.dp
    }

    if (style.isFloated) {
        Box(
            modifier = modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(
                    horizontal = if (style.isMini) 20.dp else 12.dp,
                    vertical = if (style.isMini) 8.dp else 12.dp
                )
                .testTag("app_navigation_bar")
                .animateContentSize(animationSpec = tween(300))
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(navBarHeight),
                shape = shape,
                color = containerColor,
                border = borderStroke,
                shadowElevation = 12.dp
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 6.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    tabs.forEach { tab ->
                        val isSelected = tab.isSelected

                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .clip(if (style.isCircular) CircleShape else RoundedCornerShape(12.dp))
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = ripple(bounded = true, color = goldColor),
                                    onClick = tab.onClick
                                )
                                .testTag("nav_item_${tab.label}")
                                .semantics {
                                    contentDescription = tab.label
                                    role = Role.Tab
                                    selected = tab.isSelected
                                },
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(if (isSelected) goldColor.copy(alpha = 0.2f) else Color.Transparent)
                                    .padding(
                                        horizontal = if (style.isMini) 16.dp else 20.dp,
                                        vertical = if (style.isMini) 4.dp else 6.dp
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = tab.icon,
                                    contentDescription = tab.label,
                                    tint = if (isSelected) goldColor else Color(0xFFA0B7BB),
                                    modifier = Modifier.size(if (style.isMini) 22.dp else 26.dp)
                                )
                            }

                            if (style.showLabels) {
                                Spacer(modifier = Modifier.height(3.dp))
                                Text(
                                    text = tab.label,
                                    fontSize = if (style.isMini) 10.sp else 11.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (isSelected) goldColor else Color(0xFFA0B7BB),
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }
        }
    } else {
        Surface(
            modifier = modifier
                .fillMaxWidth()
                .testTag("app_navigation_bar")
                .animateContentSize(animationSpec = tween(300)),
            shape = shape,
            color = containerColor,
            border = borderStroke,
            shadowElevation = 8.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.navigationBars)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(navBarHeight)
                        .padding(horizontal = 6.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    tabs.forEach { tab ->
                        val isSelected = tab.isSelected

                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .clip(if (style.isCircular) CircleShape else RoundedCornerShape(12.dp))
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = ripple(bounded = true, color = goldColor),
                                    onClick = tab.onClick
                                )
                                .testTag("nav_item_${tab.label}"),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(if (isSelected) goldColor.copy(alpha = 0.2f) else Color.Transparent)
                                    .padding(
                                        horizontal = if (style.isMini) 16.dp else 20.dp,
                                        vertical = if (style.isMini) 4.dp else 6.dp
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = tab.icon,
                                    contentDescription = tab.label,
                                    tint = if (isSelected) goldColor else Color(0xFFA0B7BB),
                                    modifier = Modifier.size(if (style.isMini) 22.dp else 26.dp)
                                )
                            }

                            if (style.showLabels) {
                                Spacer(modifier = Modifier.height(3.dp))
                                Text(
                                    text = tab.label,
                                    fontSize = if (style.isMini) 10.sp else 11.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (isSelected) goldColor else Color(0xFFA0B7BB),
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
