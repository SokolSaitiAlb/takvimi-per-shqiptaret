package com.example.ui.screens

import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.database.QuranStudyPlanEntity
import com.example.ui.theme.Shapes
import com.example.ui.viewmodels.QuranStudyPlansViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuranStudyPlansScreen(
    onBack: () -> Unit,
    onNavigateToVerse: (Int, Int) -> Unit = { _, _ -> },
    modifier: Modifier = Modifier,
    viewModel: QuranStudyPlansViewModel = viewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    val activePlan = uiState.activePlan
    var showCreateDialog by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Planifikuesi i Khatmit (Studimit)", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("study_plans_back_button")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Mbrapa")
                    }
                },
                actions = {
                    IconButton(
                        onClick = { showCreateDialog = true },
                        modifier = Modifier.testTag("add_plan_button")
                    ) {
                        Icon(Icons.Default.Add, contentDescription = "Plan i Ri")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                    titleContentColor = MaterialTheme.colorScheme.onSurface
                )
            )
        },
        modifier = modifier
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(MaterialTheme.colorScheme.background),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Active Plan Progress Card
            item {
                Text(
                    text = "Plani yt Aktiv",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }

            item {
                activePlan?.let { plan ->
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = Shapes.large,
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
                    ) {
                        Column(
                            modifier = Modifier.padding(20.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(
                                        text = plan.title,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "Targeti ditor: ~${plan.dailyTargetVerses} ajete / ditë",
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                }
                                AssistChip(
                                    onClick = { },
                                    label = { Text("${plan.targetDays} Ditë", fontSize = 11.sp) }
                                )
                            }

                            val progressPct = (plan.completedVersesCount.toFloat() / plan.totalVersesCount.toFloat()).coerceIn(0f, 1f)
                            LinearProgressIndicator(
                                progress = { progressPct },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(8.dp)
                                    .clip(CircleShape),
                                color = MaterialTheme.colorScheme.primary
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "Progresi i planit: ${plan.completedVersesCount} ajete",
                                    style = MaterialTheme.typography.labelSmall
                                )
                                Text(
                                    text = "Mbetur: ${plan.totalVersesCount - plan.completedVersesCount} ajete",
                                    style = MaterialTheme.typography.labelSmall
                                )
                            }

                            Text(
                                text = "Pozicioni i fundit: Sureja ${plan.currentSurah}, ajeti ${plan.currentVerse}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )

                            Button(
                                onClick = { onNavigateToVerse(plan.currentSurah, plan.currentVerse) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("continue_study_plan_button")
                            ) {
                                Icon(Icons.Default.MenuBook, contentDescription = null)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Vazhdo leximin")
                            }
                        }
                    }
                } ?: run {
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Box(modifier = Modifier.padding(20.dp), contentAlignment = Alignment.Center) {
                            Text("Nuk keni asnjë plan aktiv. Prek butonin '+' për të krijuar një plan leximi!", style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            }

            // Quick Preset Plans
            item {
                Text(
                    text = "Planet e Gatshme të Leximit",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }

            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    PresetPlanRow("Khatm i Shpejtë (7 Ditë)", 7, 890, onSelect = { viewModel.createPlan("Khatm 7 Ditë", "7_DAYS", 7, 890) })
                    PresetPlanRow("Khatmi i Ramazanit (30 Ditë)", 30, 208, onSelect = { viewModel.createPlan("Khatmi i Ramazanit 30 Ditë", "30_DAYS", 30, 208) })
                    PresetPlanRow("Lexim i Qetë (60 Ditë)", 60, 104, onSelect = { viewModel.createPlan("Lexim 60 Ditë", "60_DAYS", 60, 104) })
                    PresetPlanRow("Program 90 Ditë", 90, 69, onSelect = { viewModel.createPlan("Program 90 Ditë", "90_DAYS", 90, 69) })
                    PresetPlanRow("Lexim Vjetor (365 Ditë)", 365, 17, onSelect = { viewModel.createPlan("Lexim Vjetor 365 Ditë", "365_DAYS", 365, 17) })
                }
            }
        }
    }
}

@Composable
private fun PresetPlanRow(
    title: String,
    days: Int,
    dailyVerses: Int,
    onSelect: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onSelect() },
        shape = Shapes.medium
    ) {
        Row(
            modifier = Modifier
                .padding(16.dp)
                .fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(text = title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
                Text(text = "$days Ditë • ~$dailyVerses ajete/ditë", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Icon(Icons.Default.ChevronRight, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
        }
    }
}
