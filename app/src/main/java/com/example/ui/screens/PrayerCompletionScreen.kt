package com.example.ui.screens

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import com.example.ui.viewmodels.TrackingViewModel

@Composable
fun PrayerCompletionScreen(
    trackingViewModel: TrackingViewModel,
    onNavigateHome: () -> Unit,
    onNavigateStats: () -> Unit
) {
    val stats by trackingViewModel.appStatistics.collectAsState()
    var showContent by remember { mutableStateOf(false) }
    var scaleAnim by remember { mutableStateOf(0.5f) }
    
    val haptic = LocalHapticFeedback.current

    val animatedScale by animateFloatAsState(
        targetValue = scaleAnim,
        animationSpec = spring(dampingRatio = 0.5f, stiffness = Spring.StiffnessLow),
        label = "scale"
    )

    LaunchedEffect(Unit) {
        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        delay(100)
        scaleAnim = 1f
        showContent = true
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFF0B4D3C),
                        Color(0xFF04271D)
                    )
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        AnimatedVisibility(
            visible = showContent,
            enter = fadeIn(tween(1000)) + slideInVertically(initialOffsetY = { 100 }),
            modifier = Modifier.padding(24.dp)
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(24.dp)
            ) {
                // Celebration Icon
                Box(
                    modifier = Modifier
                        .size(120.dp)
                        .scale(animatedScale)
                        .clip(CircleShape)
                        .background(Color(0xFFD4AF37).copy(alpha = 0.2f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.CheckCircle,
                        contentDescription = "Success",
                        tint = Color(0xFFD4AF37),
                        modifier = Modifier.size(80.dp)
                    )
                }

                Text(
                    text = "Urime!",
                    fontSize = 36.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFFD4AF37)
                )

                Text(
                    text = "Allahu ta pranoftë namazin.\nTi i ke falur të pesë namazet e ditës.\nMos harro të vazhdosh edhe nesër.",
                    fontSize = 18.sp,
                    color = Color.White.copy(alpha = 0.9f),
                    textAlign = TextAlign.Center,
                    lineHeight = 26.sp
                )

                // Stats row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    StatBadge(icon = Icons.Default.LocalFireDepartment, label = "${stats.currentStreak} ditë", desc = "Streak")
                    StatBadge(icon = Icons.Default.CalendarMonth, label = "${stats.totalPrayers}", desc = "Namaze")
                    StatBadge(icon = Icons.Default.EmojiEvents, label = "${stats.perfectDays}", desc = "Ditë të plota")
                }

                // Dua Card
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White.copy(alpha = 0.1f))
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            "Dua e Ditës",
                            color = Color(0xFFD4AF37),
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp
                        )
                        Text(
                            "اللهم أعني على ذكرك وشكرك وحسن عبادتك",
                            color = Color.White,
                            fontSize = 20.sp,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            "O Allah, më ndihmo të të përmend, të të falënderoj dhe të të adhuroj në mënyrën më të mirë.",
                            color = Color.White.copy(alpha = 0.8f),
                            fontSize = 14.sp,
                            textAlign = TextAlign.Center,
                            fontStyle = androidx.compose.ui.text.font.FontStyle.Italic
                        )
                    }
                }
                
                Spacer(modifier = Modifier.height(16.dp))

                Button(
                    onClick = onNavigateHome,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFD4AF37), contentColor = Color(0xFF04271D)),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Text("Vazhdo nesër", fontSize = 18.sp, fontWeight = FontWeight.Bold)
                }

                TextButton(onClick = onNavigateStats) {
                    Text("Shiko statistikat", color = Color.White.copy(alpha = 0.7f), fontSize = 16.sp)
                }
            }
        }
    }
}

@Composable
fun StatBadge(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, desc: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Icon(icon, contentDescription = desc, tint = Color(0xFFD4AF37), modifier = Modifier.size(32.dp))
        Spacer(modifier = Modifier.height(4.dp))
        Text(label, fontWeight = FontWeight.Bold, color = Color.White, fontSize = 16.sp)
        Text(desc, color = Color.White.copy(alpha = 0.7f), fontSize = 12.sp)
    }
}
