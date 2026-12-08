package com.example.ui.screens.setup.qibla

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.cos
import kotlin.math.sin

@OptIn(ExperimentalTextApi::class)
@Composable
fun QiblaPreview(
    style: QiblaStyle,
    headingAngle: Float,
    qiblaBearing: Float = 137f,
    textMeasurer: TextMeasurer = rememberTextMeasurer(),
    modifier: Modifier = Modifier
) {
    QiblaCompassView(
        style = style,
        currentHeading = headingAngle,
        qiblaBearing = qiblaBearing,
        modifier = modifier,
        textMeasurer = textMeasurer
    )
}

private fun DrawScope.drawDialBackground(
    style: QiblaStyle,
    center: Offset,
    radius: Float
) {
    // Base Dial Fill
    drawCircle(
        color = style.innerDialColor,
        radius = radius,
        center = center
    )

    // Specific Style Background Motifs
    when (style.dialType) {
        CompassDialType.ISLAMIC_GEOMETRIC -> {
            // Draw 12-point Islamic Geometric Star Pattern
            val points = 12
            val innerR = radius * 0.35f
            val outerR = radius * 0.75f
            val starPath = Path()
            for (i in 0 until points * 2) {
                val r = if (i % 2 == 0) outerR else innerR
                val angle = Math.toRadians((i * 360.0 / (points * 2) - 90))
                val x = (center.x + r * cos(angle)).toFloat()
                val y = (center.y + r * sin(angle)).toFloat()
                if (i == 0) starPath.moveTo(x, y) else starPath.lineTo(x, y)
            }
            starPath.close()
            drawPath(
                path = starPath,
                color = style.outerRingColor.copy(alpha = 0.25f),
                style = Stroke(width = 2f)
            )

            // Inner star lattice ring
            drawCircle(
                color = style.outerRingColor.copy(alpha = 0.15f),
                radius = radius * 0.55f,
                center = center,
                style = Stroke(width = 1.5f)
            )
        }

        CompassDialType.KAABA_FOCUS -> {
            // Prominent Central Kaaba Motif Background
            val kw = radius * 0.5f
            val kh = radius * 0.55f
            val kaabaRect = Rect(center.x - kw / 2f, center.y - kh / 2f, center.x + kw / 2f, center.y + kh / 2f)

            // Kaaba Body
            drawRect(
                color = Color(0xFF15181C),
                topLeft = kaabaRect.topLeft,
                size = kaabaRect.size
            )
            // Gold Kiswa Band
            val bandHeight = kh * 0.18f
            drawRect(
                color = Color(0xFFE2C068),
                topLeft = Offset(kaabaRect.left, kaabaRect.top + kh * 0.2f),
                size = Size(kw, bandHeight)
            )
            // Kaaba Door
            drawRect(
                color = Color(0xFFE2C068),
                topLeft = Offset(kaabaRect.left + kw * 0.6f, kaabaRect.top + kh * 0.45f),
                size = Size(kw * 0.22f, kh * 0.45f)
            )
            // Gold Outline
            drawRect(
                color = style.outerRingColor.copy(alpha = 0.5f),
                topLeft = kaabaRect.topLeft,
                size = kaabaRect.size,
                style = Stroke(width = 2f)
            )
        }

        CompassDialType.FUTURISTIC_HUD -> {
            // Radar Grid Circles & Laser Crosshairs
            drawCircle(
                color = Color(0xFF00E5FF).copy(alpha = 0.2f),
                radius = radius * 0.75f,
                center = center,
                style = Stroke(width = 1.5f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 10f), 0f))
            )
            drawCircle(
                color = Color(0xFF00E5FF).copy(alpha = 0.3f),
                radius = radius * 0.45f,
                center = center,
                style = Stroke(width = 1.5f)
            )
            drawLine(
                color = Color(0xFF00E5FF).copy(alpha = 0.25f),
                start = Offset(center.x - radius * 0.85f, center.y),
                end = Offset(center.x + radius * 0.85f, center.y),
                strokeWidth = 1f
            )
            drawLine(
                color = Color(0xFF00E5FF).copy(alpha = 0.25f),
                start = Offset(center.x, center.y - radius * 0.85f),
                end = Offset(center.x, center.y + radius * 0.85f),
                strokeWidth = 1f
            )
        }

        CompassDialType.LUXURY_GULLOCHE -> {
            // Sunburst Guilloché Texture Lines
            val linesCount = 36
            for (i in 0 until linesCount) {
                val angle = Math.toRadians((i * 360.0 / linesCount))
                val endX = (center.x + radius * 0.95f * cos(angle)).toFloat()
                val endY = (center.y + radius * 0.95f * sin(angle)).toFloat()
                drawLine(
                    color = style.outerRingColor.copy(alpha = 0.12f),
                    start = center,
                    end = Offset(endX, endY),
                    strokeWidth = 1.5f
                )
            }
        }

        CompassDialType.CLASSIC_NAUTICAL -> {
            // 16-point Nautical Compass Rose Background Star
            val rosePath = Path()
            val pts = 16
            for (i in 0 until pts) {
                val angle = Math.toRadians((i * 360.0 / pts - 90))
                val r = if (i % 2 == 0) radius * 0.65f else radius * 0.25f
                val x = (center.x + r * cos(angle)).toFloat()
                val y = (center.y + r * sin(angle)).toFloat()
                if (i == 0) rosePath.moveTo(x, y) else rosePath.lineTo(x, y)
            }
            rosePath.close()
            drawPath(
                path = rosePath,
                color = style.outerRingColor.copy(alpha = 0.2f),
                style = Stroke(width = 2f)
            )
        }

        CompassDialType.TACTICAL_MILITARY -> {
            // Crosshair Reticle & Grid
            drawLine(
                color = style.tickColor.copy(alpha = 0.4f),
                start = Offset(center.x - radius * 0.9f, center.y),
                end = Offset(center.x + radius * 0.9f, center.y),
                strokeWidth = 2f
            )
            drawLine(
                color = style.tickColor.copy(alpha = 0.4f),
                start = Offset(center.x, center.y - radius * 0.9f),
                end = Offset(center.x, center.y + radius * 0.9f),
                strokeWidth = 2f
            )
            drawCircle(
                color = style.tickColor.copy(alpha = 0.3f),
                radius = radius * 0.6f,
                center = center,
                style = Stroke(width = 1.5f)
            )
        }

        else -> {
            // Inner Subtle Accent Ring
            drawCircle(
                color = style.outerRingColor.copy(alpha = 0.18f),
                radius = radius * 0.82f,
                center = center,
                style = Stroke(width = 1.5f)
            )
        }
    }
}

private fun DrawScope.drawCompassTicks(
    style: QiblaStyle,
    center: Offset,
    radius: Float,
    textMeasurer: TextMeasurer
) {
    // Draw 360 Degree Ticks
    val majorTickLength = 14f
    val minorTickLength = 7f

    for (degree in 0 until 360 step 5) {
        val angleRad = Math.toRadians((degree - 90).toDouble())
        val isMajor = degree % 30 == 0
        val isCardinal = degree % 90 == 0

        val tickLen = if (isCardinal) majorTickLength + 4f else if (isMajor) majorTickLength else minorTickLength
        val outerR = radius - 8f
        val innerR = outerR - tickLen

        val startX = (center.x + innerR * cos(angleRad)).toFloat()
        val startY = (center.y + innerR * sin(angleRad)).toFloat()
        val endX = (center.x + outerR * cos(angleRad)).toFloat()
        val endY = (center.y + outerR * sin(angleRad)).toFloat()

        drawLine(
            color = if (isCardinal) style.cardinalTextColor else style.tickColor,
            start = Offset(startX, startY),
            end = Offset(endX, endY),
            strokeWidth = if (isCardinal) 3.5f else if (isMajor) 2f else 1f
        )

        // Cardinal Text (N, E, S, W)
        if (isCardinal) {
            val label = when (degree) {
                0 -> "N"
                90 -> "E"
                180 -> "S"
                270 -> "W"
                else -> ""
            }
            val textR = radius - 38f
            val textX = (center.x + textR * cos(angleRad)).toFloat()
            val textY = (center.y + textR * sin(angleRad)).toFloat()

            val textResult = textMeasurer.measure(
                text = AnnotatedString(label),
                style = TextStyle(
                    color = if (degree == 0) style.cardinalTextColor else style.cardinalTextColor.copy(alpha = 0.85f),
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold
                )
            )

            drawText(
                textLayoutResult = textResult,
                topLeft = Offset(textX - textResult.size.width / 2f, textY - textResult.size.height / 2f)
            )
        } else if (isMajor && degree % 30 == 0) {
            // Draw Degree Numbers (30, 60, 120, 150, 210, 240, 300, 330)
            val textR = radius - 34f
            val textX = (center.x + textR * cos(angleRad)).toFloat()
            val textY = (center.y + textR * sin(angleRad)).toFloat()

            val textResult = textMeasurer.measure(
                text = AnnotatedString(degree.toString()),
                style = TextStyle(
                    color = style.tickColor.copy(alpha = 0.8f),
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Medium
                )
            )

            drawText(
                textLayoutResult = textResult,
                topLeft = Offset(textX - textResult.size.width / 2f, textY - textResult.size.height / 2f)
            )
        }
    }
}

private fun DrawScope.drawKaabaMarkerOnRing(
    style: QiblaStyle,
    center: Offset,
    radius: Float,
    qiblaBearing: Float
) {
    // Kaaba icon position on compass ring at qiblaBearing (e.g. 137 degrees from North)
    val angleRad = Math.toRadians((qiblaBearing - 90).toDouble())
    val markerR = radius - 18f
    val markerX = (center.x + markerR * cos(angleRad)).toFloat()
    val markerY = (center.y + markerR * sin(angleRad)).toFloat()

    val iconSize = 22f

    // Kaaba Box Base
    val kaabaPath = Path().apply {
        addRect(Rect(markerX - iconSize / 2f, markerY - iconSize / 2f, markerX + iconSize / 2f, markerY + iconSize / 2f))
    }
    drawPath(kaabaPath, color = Color(0xFF15181C))

    // Gold Kiswa Top Band
    drawLine(
        color = style.kaabaIconColor,
        start = Offset(markerX - iconSize / 2f, markerY - iconSize / 4f),
        end = Offset(markerX + iconSize / 2f, markerY - iconSize / 4f),
        strokeWidth = 3f
    )

    // Gold Border Stroke
    drawPath(
        path = kaabaPath,
        color = style.kaabaIconColor,
        style = Stroke(width = 2f)
    )

    // Outer Glow / Highlight Ring around Kaaba Marker
    drawCircle(
        color = style.kaabaIconColor.copy(alpha = 0.35f),
        radius = iconSize * 0.85f,
        center = Offset(markerX, markerY),
        style = Stroke(width = 1.5f)
    )
}

private fun DrawScope.drawNeedlePointer(
    style: QiblaStyle,
    center: Offset,
    radius: Float,
    headingAngle: Float,
    qiblaBearing: Float
) {
    val needleRadius = radius * 0.72f

    when (style.needleType) {
        CompassNeedleType.STAR_POINTER -> {
            // Dual-tone Compass Rose Star Pointer (Screenshot Default)
            // North Pointer (White/Gold)
            val northStar = Path().apply {
                moveTo(center.x, center.y - needleRadius)
                lineTo(center.x + 12f, center.y - 15f)
                lineTo(center.x, center.y)
                close()
            }
            val northStarLeft = Path().apply {
                moveTo(center.x, center.y - needleRadius)
                lineTo(center.x - 12f, center.y - 15f)
                lineTo(center.x, center.y)
                close()
            }
            drawPath(northStar, color = style.needlePrimaryColor)
            drawPath(northStarLeft, color = style.needleSecondaryColor)

            // South Pointer
            val southStar = Path().apply {
                moveTo(center.x, center.y + needleRadius)
                lineTo(center.x + 12f, center.y + 15f)
                lineTo(center.x, center.y)
                close()
            }
            val southStarLeft = Path().apply {
                moveTo(center.x, center.y + needleRadius)
                lineTo(center.x - 12f, center.y + 15f)
                lineTo(center.x, center.y)
                close()
            }
            drawPath(southStar, color = style.needleSecondaryColor.copy(alpha = 0.7f))
            drawPath(southStarLeft, color = style.needlePrimaryColor.copy(alpha = 0.5f))

            // East / West Wings
            val eastWing = Path().apply {
                moveTo(center.x + needleRadius * 0.6f, center.y)
                lineTo(center.x + 10f, center.y - 10f)
                lineTo(center.x, center.y)
                close()
            }
            val westWing = Path().apply {
                moveTo(center.x - needleRadius * 0.6f, center.y)
                lineTo(center.x - 10f, center.y - 10f)
                lineTo(center.x, center.y)
                close()
            }
            drawPath(eastWing, color = style.needlePrimaryColor.copy(alpha = 0.9f))
            drawPath(westWing, color = style.needleSecondaryColor.copy(alpha = 0.9f))
        }

        CompassNeedleType.SLIM_MINIMAL -> {
            // Slim Minimal Line Needle
            drawLine(
                color = style.needlePrimaryColor,
                start = center,
                end = Offset(center.x, center.y - needleRadius),
                strokeWidth = 4f
            )
            drawLine(
                color = style.needleSecondaryColor,
                start = center,
                end = Offset(center.x, center.y + needleRadius * 0.8f),
                strokeWidth = 3f
            )
            drawCircle(color = style.needlePrimaryColor, radius = 6f, center = Offset(center.x, center.y - needleRadius))
        }

        CompassNeedleType.FUTURISTIC_LASER -> {
            // Neon Laser Pointer with Crosshairs
            drawLine(
                color = Color(0xFF00E5FF),
                start = center,
                end = Offset(center.x, center.y - needleRadius),
                strokeWidth = 5f
            )
            drawLine(
                color = Color(0xFF7B2CBF),
                start = center,
                end = Offset(center.x, center.y + needleRadius * 0.7f),
                strokeWidth = 3f
            )
            drawCircle(color = Color(0xFF00E5FF), radius = 8f, center = Offset(center.x, center.y - needleRadius))
        }

        else -> {
            // Standard Dual Tone Spear Needle
            val northNeedle = Path().apply {
                moveTo(center.x, center.y - needleRadius)
                lineTo(center.x + 10f, center.y)
                lineTo(center.x - 10f, center.y)
                close()
            }
            val southNeedle = Path().apply {
                moveTo(center.x, center.y + needleRadius * 0.85f)
                lineTo(center.x + 10f, center.y)
                lineTo(center.x - 10f, center.y)
                close()
            }
            drawPath(northNeedle, color = style.needlePrimaryColor)
            drawPath(southNeedle, color = style.needleSecondaryColor)
        }
    }
}
