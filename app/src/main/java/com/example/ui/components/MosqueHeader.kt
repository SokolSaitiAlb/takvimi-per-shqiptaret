package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.unit.dp

@Composable
fun MosqueHeader(
    modifier: Modifier = Modifier,
    domeColor: Color = Color(0x22FAFBF9), // soft warm white glow
    lineColor: Color = Color(0xBBD4AF37),  // beautiful semi-transparent gold
    content: @Composable () -> Unit = {}
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(140.dp)
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        MaterialTheme.colorScheme.primary,
                        MaterialTheme.colorScheme.primary.copy(alpha = 0.8f)
                    )
                )
            )
    ) {
        Canvas(modifier = Modifier.fillMaxWidth().height(140.dp)) {
            val width = size.width
            val height = size.height

            // Let's draw an elegant mosque silhouette with dome and 2 minarets
            val mosquePath = Path().apply {
                // Background ground line
                moveTo(0f, height * 0.9f)
                lineTo(width, height * 0.9f)
                
                // Left Minaret
                moveTo(width * 0.15f, height * 0.9f)
                lineTo(width * 0.15f, height * 0.25f) // minaret shaft left
                lineTo(width * 0.13f, height * 0.25f) // balcony shelf
                lineTo(width * 0.17f, height * 0.25f) // balcony shelf right
                moveTo(width * 0.15f, height * 0.25f)
                lineTo(width * 0.15f, height * 0.12f) // minaret tip shaft
                lineTo(width * 0.13f, height * 0.12f) // balcony shelf 2
                lineTo(width * 0.17f, height * 0.12f)
                moveTo(width * 0.15f, height * 0.12f)
                lineTo(width * 0.15f, height * 0.05f) // spire peak
                
                // Left Minaret Shaft Right Boundary
                moveTo(width * 0.18f, height * 0.9f)
                lineTo(width * 0.18f, height * 0.25f)
                
                // Return to draw dome body base
                moveTo(width * 0.22f, height * 0.9f)
                lineTo(width * 0.22f, height * 0.65f) // left wall
                
                // Main Dome
                cubicTo(
                    width * 0.25f, height * 0.35f, // control point 1
                    width * 0.75f, height * 0.35f, // control point 2
                    width * 0.78f, height * 0.65f  // end point
                )
                
                // Right Wall
                lineTo(width * 0.78f, height * 0.9f)
                
                // Right Minaret
                moveTo(width * 0.82f, height * 0.9f)
                lineTo(width * 0.82f, height * 0.25f) // minaret shaft left
                lineTo(width * 0.80f, height * 0.25f) // balcony shelf left
                lineTo(width * 0.84f, height * 0.25f) // balcony shelf right
                moveTo(width * 0.82f, height * 0.25f)
                lineTo(width * 0.82f, height * 0.12f) // cap
                lineTo(width * 0.80f, height * 0.12f)
                lineTo(width * 0.84f, height * 0.12f)
                moveTo(width * 0.82f, height * 0.12f)
                lineTo(width * 0.82f, height * 0.05f) // spire peak
                
                // Right Minaret Shaft Right Boundary
                moveTo(width * 0.85f, height * 0.9f)
                lineTo(width * 0.85f, height * 0.25f)
            }

            // Draw soft watercolor fill for dome body
            val filledDomePath = Path().apply {
                moveTo(width * 0.22f, height * 0.9f)
                lineTo(width * 0.22f, height * 0.65f)
                cubicTo(
                    width * 0.25f, height * 0.35f,
                    width * 0.75f, height * 0.35f,
                    width * 0.78f, height * 0.65f
                )
                lineTo(width * 0.78f, height * 0.9f)
                close()
            }
            
            drawPath(
                path = filledDomePath,
                color = domeColor
            )

            // Draw outline sketches for architectural look
            drawPath(
                path = mosquePath,
                color = lineColor,
                style = androidx.compose.ui.graphics.drawscope.Stroke(
                    width = 2.5f,
                    miter = 1f,
                    cap = androidx.compose.ui.graphics.StrokeCap.Round,
                    join = androidx.compose.ui.graphics.StrokeJoin.Round
                )
            )

            // Draw some local geometric ornament lines in background
            drawLine(
                color = lineColor.copy(alpha = 0.2f),
                start = androidx.compose.ui.geometry.Offset(0f, height * 0.45f),
                end = androidx.compose.ui.geometry.Offset(width, height * 0.45f),
                strokeWidth = 1f
            )
            drawLine(
                color = lineColor.copy(alpha = 0.15f),
                start = androidx.compose.ui.geometry.Offset(0f, height * 0.52f),
                end = androidx.compose.ui.geometry.Offset(width, height * 0.52f),
                strokeWidth = 1.5f
            )
        }
        content()
    }
}
