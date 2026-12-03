package com.example.ui.screens.setup.qibla

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.OnboardingColors

@Composable
fun QiblaSelectorItem(
    style: QiblaStyle,
    isSelected: Boolean,
    onSelect: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .padding(horizontal = 6.dp)
            .clickable { onSelect() }
            .testTag("qibla_style_item_${style.index}")
    ) {
        Box(
            modifier = Modifier
                .size(68.dp)
                .clip(CircleShape)
                .border(
                    width = if (isSelected) 3.dp else 1.dp,
                    color = if (isSelected) OnboardingColors.PrimaryGold else OnboardingColors.GoldBorder.copy(alpha = 0.5f),
                    shape = CircleShape
                )
                .background(style.backgroundColor),
            contentAlignment = Alignment.Center
        ) {
            // Draw Mini Compass Thumbnail Canvas
            Canvas(modifier = Modifier.size(60.dp)) {
                val w = size.width
                val h = size.height
                val center = Offset(w / 2f, h / 2f)
                val radius = w / 2f - 2f

                // Outer Ring
                drawCircle(
                    color = style.outerRingColor,
                    radius = radius,
                    center = center,
                    style = Stroke(width = 2f)
                )

                // Inner Dial Background
                drawCircle(
                    color = style.innerDialColor,
                    radius = radius - 2f,
                    center = center
                )

                // Mini Ticks
                val tickCount = 12
                for (i in 0 until tickCount) {
                    val angleRad = Math.toRadians((i * 360 / tickCount).toDouble())
                    val innerR = radius - 6f
                    val outerR = radius - 2f
                    val startX = (center.x + innerR * Math.cos(angleRad)).toFloat()
                    val startY = (center.y + innerR * Math.sin(angleRad)).toFloat()
                    val endX = (center.x + outerR * Math.cos(angleRad)).toFloat()
                    val endY = (center.y + outerR * Math.sin(angleRad)).toFloat()
                    drawLine(
                        color = style.tickColor,
                        start = Offset(startX, startY),
                        end = Offset(endX, endY),
                        strokeWidth = 1.5f
                    )
                }

                // Dial specific motif thumbnail preview
                if (style.dialType == CompassDialType.KAABA_FOCUS) {
                    val rectSize = w * 0.35f
                    val path = Path().apply {
                        addRect(Rect(center.x - rectSize / 2f, center.y - rectSize / 2f, center.x + rectSize / 2f, center.y + rectSize / 2f))
                    }
                    drawPath(path, color = Color(0xFF1E1E1E))
                    // Gold band
                    drawLine(style.outerRingColor, Offset(center.x - rectSize / 2f, center.y - rectSize / 4f), Offset(center.x + rectSize / 2f, center.y - rectSize / 4f), strokeWidth = 2f)
                } else if (style.dialType == CompassDialType.ISLAMIC_GEOMETRIC) {
                    // Geometric star pattern background lines
                    val starPath = Path().apply {
                        for (i in 0 until 8) {
                            val a = Math.toRadians((i * 45).toDouble())
                            val rx = (center.x + (radius * 0.6f) * Math.cos(a)).toFloat()
                            val ry = (center.y + (radius * 0.6f) * Math.sin(a)).toFloat()
                            if (i == 0) moveTo(rx, ry) else lineTo(rx, ry)
                        }
                        close()
                    }
                    drawPath(starPath, color = style.outerRingColor.copy(alpha = 0.4f), style = Stroke(width = 1f))
                }

                // Needle Pointer
                val needleLength = radius * 0.65f
                val northNeedle = Path().apply {
                    moveTo(center.x, center.y - needleLength)
                    lineTo(center.x + 4f, center.y)
                    lineTo(center.x - 4f, center.y)
                    close()
                }
                val southNeedle = Path().apply {
                    moveTo(center.x, center.y + needleLength)
                    lineTo(center.x + 4f, center.y)
                    lineTo(center.x - 4f, center.y)
                    close()
                }
                drawPath(northNeedle, color = style.needlePrimaryColor)
                drawPath(southNeedle, color = style.needleSecondaryColor)

                // Center Pin Hub
                drawCircle(
                    color = style.centerHubColor,
                    radius = 3f,
                    center = center
                )

                // Top Kaaba Icon Dot
                drawCircle(
                    color = style.kaabaIconColor,
                    radius = 3.5f,
                    center = Offset(center.x, center.y - radius + 5f)
                )
            }
        }

        Spacer(modifier = Modifier.height(4.dp))

        Text(
            text = style.name.split(" ").first(),
            color = if (isSelected) OnboardingColors.TextGold else OnboardingColors.TextMuted,
            fontSize = 11.sp,
            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
        )
    }
}
