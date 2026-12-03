package com.example.ui.screens.setup.theme

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CompassCalibration
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Mosque
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun BottomNavStyleBottomSheet(
    selectedStyle: NavigationStyle,
    onStyleSelected: (NavigationStyle) -> Unit,
    onDismissRequest: () -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismissRequest,
        containerColor = Color(0xFF042328),
        scrimColor = Color.Black.copy(alpha = 0.6f),
        dragHandle = {
            Box(
                modifier = Modifier
                    .padding(vertical = 12.dp)
                    .width(40.dp)
                    .height(4.dp)
                    .clip(CircleShape)
                    .background(Color(0xFF567379))
            )
        },
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Live Dynamic Preview Card
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 16.dp),
                contentAlignment = Alignment.Center
            ) {
                NavPreviewComponent(style = selectedStyle)
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Style Selection Chips (FlowRow)
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                NavigationStyle.entries.forEach { style ->
                    val isSelected = style == selectedStyle
                    val goldColor = Color(0xFFE2C068)
                    val darkBackground = Color(0xFF042328)

                    Surface(
                        onClick = { onStyleSelected(style) },
                        shape = CircleShape,
                        color = if (isSelected) goldColor else darkBackground,
                        border = if (isSelected) null else BorderStroke(1.dp, goldColor),
                        modifier = Modifier
                            .padding(horizontal = 4.dp)
                            .animateContentSize(tween(200))
                            .testTag("nav_style_chip_${style.id}")
                    ) {
                        Text(
                            text = style.displayName,
                            color = if (isSelected) Color(0xFF021B20) else Color(0xFFE0E0E0),
                            fontSize = 13.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun NavPreviewComponent(
    style: NavigationStyle,
    modifier: Modifier = Modifier
) {
    val goldColor = Color(0xFFE2C068)
    val navBgColor = when {
        style.isGlass -> Color(0xFF0D373E).copy(alpha = 0.75f)
        else -> Color(0xFF072E34)
    }

    val shape = when {
        style.isCircular -> CircleShape
        style.isFloated -> RoundedCornerShape(20.dp)
        else -> RoundedCornerShape(0.dp)
    }

    val containerModifier = modifier
        .then(
            if (style.isFloated) {
                Modifier.padding(horizontal = if (style.isMini) 20.dp else 12.dp)
            } else {
                Modifier.fillMaxWidth()
            }
        )
        .clip(shape)
        .background(navBgColor)
        .then(
            if (style.isGlass) {
                Modifier.border(1.dp, goldColor.copy(alpha = 0.4f), shape)
            } else {
                Modifier
            }
        )
        .padding(
            horizontal = if (style.isMini) 16.dp else 20.dp,
            vertical = if (style.isMini) 8.dp else 12.dp
        )

    Row(
        modifier = containerModifier,
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        NavItemPreview(
            icon = Icons.Default.Home,
            label = "Home",
            isSelected = true,
            showLabel = style.showLabels,
            isMini = style.isMini,
            goldColor = goldColor
        )
        NavItemPreview(
            icon = Icons.Default.Mosque,
            label = "Prayers",
            isSelected = false,
            showLabel = style.showLabels,
            isMini = style.isMini,
            goldColor = goldColor
        )
        NavItemPreview(
            icon = Icons.Default.CalendarMonth,
            label = "Monthly",
            isSelected = false,
            showLabel = style.showLabels,
            isMini = style.isMini,
            goldColor = goldColor
        )
        NavItemPreview(
            icon = Icons.Default.CompassCalibration,
            label = "Qibla",
            isSelected = false,
            showLabel = style.showLabels,
            isMini = style.isMini,
            goldColor = goldColor
        )
        NavItemPreview(
            icon = Icons.Default.Settings,
            label = "Settings",
            isSelected = false,
            showLabel = style.showLabels,
            isMini = style.isMini,
            goldColor = goldColor
        )
    }
}

@Composable
private fun NavItemPreview(
    icon: ImageVector,
    label: String,
    isSelected: Boolean,
    showLabel: Boolean,
    isMini: Boolean,
    goldColor: Color
) {
    val activeColor = goldColor
    val inactiveColor = Color.White.copy(alpha = 0.7f)

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = if (isSelected) activeColor else inactiveColor,
            modifier = Modifier.size(if (isMini) 20.dp else 24.dp)
        )
        if (showLabel) {
            Spacer(modifier = Modifier.height(3.dp))
            Text(
                text = label,
                color = if (isSelected) activeColor else inactiveColor,
                fontSize = if (isMini) 10.sp else 11.sp,
                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal
            )
        }
    }
}
