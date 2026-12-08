package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.components.ParchmentBackground
import com.example.ui.viewmodels.TrackingViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TrackingStatisticsScreen(
    trackingViewModel: TrackingViewModel,
    analyticsViewModel: com.example.ui.viewmodels.PrayerAnalyticsViewModel,
    onBack: () -> Unit
) {
    val stats by trackingViewModel.appStatistics.collectAsState()
    
    ParchmentBackground {
        Scaffold(
            containerColor = Color.Transparent,
            topBar = {
                TopAppBar(
                    title = { Text("Statistikat", fontWeight = FontWeight.Bold) },
                    navigationIcon = {
                        IconButton(onClick = onBack) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Kthehu")
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent)
                )
            }
        ) { paddingValues ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Main stats overview
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    StatCard(
                        modifier = Modifier.weight(1f),
                        title = "Streak",
                        value = "${stats.currentStreak}",
                        subtitle = "Ditë rresht",
                        color = Color(0xFFE57373)
                    )
                    StatCard(
                        modifier = Modifier.weight(1f),
                        title = "Maksimal",
                        value = "${stats.maxStreak}",
                        subtitle = "Rekordi",
                        color = Color(0xFF81C784)
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    StatCard(
                        modifier = Modifier.weight(1f),
                        title = "Namaze",
                        value = "${stats.totalPrayers}",
                        subtitle = "Të falura",
                        color = Color(0xFF64B5F6)
                    )
                    StatCard(
                        modifier = Modifier.weight(1f),
                        title = "Ditë perfekte",
                        value = "${stats.perfectDays}",
                        subtitle = "5/5 namaze",
                        color = Color(0xFFFFD54F)
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))
                

                Spacer(modifier = Modifier.height(16.dp))
                Text("Aktiviteti Mujor", fontSize = 20.sp, fontWeight = FontWeight.Bold)
                com.example.ui.components.PrayerAnalyticsChart(viewModel = analyticsViewModel)

                Spacer(modifier = Modifier.height(16.dp))
                Text("Kategoritë", fontSize = 20.sp, fontWeight = FontWeight.Bold)
                
                DashboardCard("🕌 Namazi", 80)
                DashboardCard("📖 Kurani", 45)
                DashboardCard("📚 Hadithi", 60)
                DashboardCard("🤲 Dua", 30)
                
                Spacer(modifier = Modifier.height(32.dp))
            }
        }
    }
}

@Composable
fun StatCard(modifier: Modifier, title: String, value: String, subtitle: String, color: Color) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = color.copy(alpha = 0.1f))
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(title, fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f))
            Text(value, fontSize = 28.sp, fontWeight = FontWeight.Bold, color = color)
            Text(subtitle, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f))
        }
    }
}

@Composable
fun DashboardCard(title: String, progress: Int) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.6f))
    ) {
        Row(
            modifier = Modifier.padding(16.dp).fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(title, fontSize = 18.sp, fontWeight = FontWeight.Bold)
            Box(contentAlignment = Alignment.Center) {
                CircularProgressIndicator(
                    progress = { progress / 100f },
                    modifier = Modifier.size(64.dp),
                    color = MaterialTheme.colorScheme.primary,
                    trackColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.1f)
                )
                Text("$progress%", fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}
