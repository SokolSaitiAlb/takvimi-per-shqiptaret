package com.example.ui.screens.community

import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.models.community.*
import com.example.ui.components.ParchmentBackground
import com.example.ui.viewmodels.CommunityViewModel
import java.text.NumberFormat

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CommunityDhikrCounterScreen(
    challengeId: String,
    viewModel: CommunityViewModel,
    onNavigateBack: () -> Unit
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current

    val challenge by viewModel.currentChallengeDetail.collectAsState()
    val participant by viewModel.currentParticipantState.collectAsState()
    val todayProgress by viewModel.todayProgress.collectAsState()

    var sessionCount by remember { mutableIntStateOf(0) }
    var vibrationEnabled by remember { mutableStateOf(true) }

    LaunchedEffect(challengeId) {
        viewModel.loadChallengeDetail(challengeId)
    }

    val primaryGreen = Color(0xFF1B5E20)
    val goldAccent = Color(0xFFD4AF37)

    val currentTotal = (todayProgress?.count ?: 0) + sessionCount
    val target = challenge?.dailyTarget ?: 1000
    val progressRatio = DhikrStreakCalculator.getProgressRatio(currentTotal, target)
    val percentageFormatted = DhikrStreakCalculator.formatPercentage(currentTotal, target)

    // Save and commit progress safely
    fun commitAndLeave() {
        if (sessionCount > 0) {
            viewModel.recordProgress(challengeId, sessionCount)
            Toast.makeText(context, "U regjistruan $sessionCount dhikre në llogarinë tuaj!", Toast.LENGTH_SHORT).show()
        }
        onNavigateBack()
    }

    ParchmentBackground {
        Scaffold(
            containerColor = Color.Transparent,
            topBar = {
                TopAppBar(
                    title = {
                        Text(
                            text = challenge?.dhikr ?: "Numëruesi i Dhikrit",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    },
                    navigationIcon = {
                        IconButton(onClick = { commitAndLeave() }) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Mbrapa")
                        }
                    },
                    actions = {
                        IconButton(onClick = { vibrationEnabled = !vibrationEnabled }) {
                            Icon(
                                if (vibrationEnabled) Icons.Default.Vibration else Icons.Outlined.Vibration,
                                contentDescription = "Dridhja",
                                tint = if (vibrationEnabled) primaryGreen else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(onClick = {
                            if (sessionCount > 0) {
                                viewModel.recordProgress(challengeId, sessionCount) {
                                    sessionCount = 0
                                    Toast.makeText(context, "Progresi u ruajt me sukses!", Toast.LENGTH_SHORT).show()
                                }
                            }
                        }) {
                            Icon(Icons.Default.Save, contentDescription = "Ruaj Progresin", tint = primaryGreen)
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.95f)
                    )
                )
            },
            bottomBar = {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    color = MaterialTheme.colorScheme.surface,
                    tonalElevation = 6.dp,
                    shadowElevation = 8.dp
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        OutlinedButton(
                            onClick = { sessionCount = 0 },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Pastro Sesionin")
                        }

                        Button(
                            onClick = { commitAndLeave() },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = primaryGreen)
                        ) {
                            Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Ruaj & Mbyll", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        ) { paddingValues ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
                    .padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                // Header & Dhikr Info
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    challenge?.arabicText?.let { arabic ->
                        if (arabic.isNotBlank()) {
                            Text(
                                text = arabic,
                                style = MaterialTheme.typography.headlineMedium.copy(
                                    fontSize = 28.sp,
                                    lineHeight = 38.sp
                                ),
                                fontWeight = FontWeight.Bold,
                                color = primaryGreen,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
                            )
                        }
                    }

                    challenge?.transliteration?.let { trans ->
                        if (trans.isNotBlank()) {
                            Text(
                                text = trans,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // Target & Streak Summary Badge
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = "Sot: ${NumberFormat.getIntegerInstance().format(currentTotal)} / ${NumberFormat.getIntegerInstance().format(target)} ($percentageFormatted)",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                if (progressRatio >= 1f) {
                                    Icon(
                                        Icons.Default.Star,
                                        contentDescription = null,
                                        tint = goldAccent,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }

                        if (participant != null && participant!!.currentStreak > 0) {
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = Color(0xFFFFE0B2).copy(alpha = 0.6f)
                            ) {
                                Text(
                                    text = "🔥 ${participant!!.currentStreak} ditë",
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFFE65100)
                                )
                            }
                        }
                    }
                }

                // Tactile Interactive Counter Area
                Box(
                    modifier = Modifier
                        .size(250.dp)
                        .clip(CircleShape)
                        .background(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    primaryGreen.copy(alpha = 0.85f),
                                    primaryGreen
                                )
                            )
                        )
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = ripple(bounded = true, color = Color.White)
                        ) {
                            sessionCount++
                            if (vibrationEnabled) {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text(
                            text = NumberFormat.getIntegerInstance().format(currentTotal),
                            style = MaterialTheme.typography.displayMedium.copy(fontSize = 42.sp),
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Prekni për të numëruar",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.85f)
                        )
                        if (sessionCount > 0) {
                            Spacer(modifier = Modifier.height(4.dp))
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = Color.White.copy(alpha = 0.25f)
                            ) {
                                Text(
                                    text = "+$sessionCount në këtë sesion",
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }

                // Quick Increment Helpers & Progress Indicator
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        listOf(1, 10, 33, 100).forEach { step ->
                            FilledTonalButton(
                                onClick = {
                                    sessionCount += step
                                    if (vibrationEnabled) {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    }
                                },
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.filledTonalButtonColors(
                                    containerColor = primaryGreen.copy(alpha = 0.12f),
                                    contentColor = primaryGreen
                                )
                            ) {
                                Text("+$step", fontWeight = FontWeight.Bold)
                            }
                        }
                    }

                    // Progress Bar
                    LinearProgressIndicator(
                        progress = { progressRatio },
                        modifier = Modifier
                            .fillMaxWidth(0.85f)
                            .height(8.dp)
                            .clip(RoundedCornerShape(4.dp)),
                        color = if (progressRatio >= 1f) goldAccent else primaryGreen,
                        trackColor = MaterialTheme.colorScheme.surfaceVariant
                    )
                }
            }
        }
    }
}
