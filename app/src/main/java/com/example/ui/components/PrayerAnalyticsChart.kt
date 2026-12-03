package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.viewmodels.PrayerAnalyticsViewModel
import java.time.format.TextStyle
import java.util.Locale

@Composable
fun PrayerAnalyticsChart(viewModel: PrayerAnalyticsViewModel) {
    val monthlyData by viewModel.monthlyData.collectAsState()
    val currentMonth by viewModel.currentMonth.collectAsState()

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.6f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = { viewModel.previousMonth() }) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Muaji i kaluar")
                }
                
                Text(
                    text = "${currentMonth.month.getDisplayName(TextStyle.FULL, Locale("sq")).replaceFirstChar { it.uppercase() }} ${currentMonth.year}",
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp
                )

                IconButton(onClick = { viewModel.nextMonth() }) {
                    Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = "Muaji i ardhshëm")
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // D3-inspired Bar Chart for the month
            val primaryColor = MaterialTheme.colorScheme.primary
            val trackColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.1f)

            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(150.dp)
                    .padding(horizontal = 8.dp)
            ) {
                if (monthlyData.isEmpty()) return@Canvas

                val barWidth = size.width / (monthlyData.size * 1.5f)
                val spacing = (size.width - (barWidth * monthlyData.size)) / (monthlyData.size - 1)
                
                monthlyData.forEachIndexed { index, data ->
                    val x = index * (barWidth + spacing)
                    
                    // Draw background track
                    drawRoundRect(
                        color = trackColor,
                        topLeft = Offset(x, 0f),
                        size = Size(barWidth, size.height),
                        cornerRadius = CornerRadius(barWidth / 2, barWidth / 2)
                    )
                    
                    // Draw actual progress
                    val progressHeight = size.height * data.completionPercentage
                    val y = size.height - progressHeight
                    
                    drawRoundRect(
                        color = if (data.completionPercentage == 1f) Color(0xFF4CAF50) else primaryColor,
                        topLeft = Offset(x, y),
                        size = Size(barWidth, progressHeight),
                        cornerRadius = CornerRadius(barWidth / 2, barWidth / 2)
                    )
                }
            }
        }
    }
}
