package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import com.example.ui.theme.AntiqueGold

@Composable
fun TakvimiHeritagePattern(
    modifier: Modifier = Modifier,
    color: Color = AntiqueGold,
    alpha: Float = 0.05f
) {
    Canvas(modifier = modifier.fillMaxSize()) {
        val strokeWidth = 1.dp.toPx()
        val step = 60.dp.toPx()
        val effectiveColor = color.copy(alpha = alpha)

        val cols = (size.width / step).toInt() + 2
        val rows = (size.height / step).toInt() + 2

        for (i in 0 until cols) {
            for (j in 0 until rows) {
                val cx = i * step
                val cy = j * step
                val radius = step * 0.35f

                // Draw subtle 8-point diamond star
                draw8PointStar(
                    cx = cx,
                    cy = cy,
                    outerRadius = radius,
                    innerRadius = radius * 0.45f,
                    color = effectiveColor,
                    strokeWidth = strokeWidth
                )

                // Interconnecting linear motif lines
                if (i < cols - 1) {
                    drawLine(
                        color = effectiveColor,
                        start = Offset(cx + radius, cy),
                        end = Offset(cx + step - radius, cy),
                        strokeWidth = strokeWidth * 0.75f
                    )
                }
                if (j < rows - 1) {
                    drawLine(
                        color = effectiveColor,
                        start = Offset(cx, cy + radius),
                        end = Offset(cx, cy + step - radius),
                        strokeWidth = strokeWidth * 0.75f
                    )
                }
            }
        }
    }
}

private fun DrawScope.draw8PointStar(
    cx: Float,
    cy: Float,
    outerRadius: Float,
    innerRadius: Float,
    color: Color,
    strokeWidth: Float
) {
    val path = Path()
    val points = 8
    val angleStep = Math.PI / points

    for (i in 0 until (points * 2)) {
        val r = if (i % 2 == 0) outerRadius else innerRadius
        val angle = i * angleStep
        val x = cx + (r * Math.cos(angle)).toFloat()
        val y = cy + (r * Math.sin(angle)).toFloat()

        if (i == 0) {
            path.moveTo(x, y)
        } else {
            path.lineTo(x, y)
        }
    }
    path.close()

    drawPath(
        path = path,
        color = color,
        style = Stroke(width = strokeWidth)
    )
}
