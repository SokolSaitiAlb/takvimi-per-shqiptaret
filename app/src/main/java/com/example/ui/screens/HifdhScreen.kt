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
import com.example.data.database.HifdhVerseEntity
import com.example.ui.theme.Shapes
import com.example.ui.viewmodels.HifdhViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HifdhScreen(
    onBack: () -> Unit,
    onNavigateToVerse: (Int, Int) -> Unit = { _, _ -> },
    modifier: Modifier = Modifier,
    viewModel: HifdhViewModel = viewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    val recs = uiState.recommendations

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Qendra e Hifdhit (Memorizimi)", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("hifdh_back_button")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Mbrapa")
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
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(MaterialTheme.colorScheme.background)
        ) {
            // Tab Header
            TabRow(
                selectedTabIndex = uiState.activeTab,
                containerColor = MaterialTheme.colorScheme.surface,
                modifier = Modifier.testTag("hifdh_tab_row")
            ) {
                Tab(
                    selected = uiState.activeTab == 0,
                    onClick = { viewModel.setActiveTab(0) },
                    text = { Text("Progresi", fontSize = 12.sp) },
                    modifier = Modifier.testTag("hifdh_tab_0")
                )
                Tab(
                    selected = uiState.activeTab == 1,
                    onClick = { viewModel.setActiveTab(1) },
                    text = { Text("Përsëritja me Algoritëm", fontSize = 12.sp) },
                    modifier = Modifier.testTag("hifdh_tab_1")
                )
            }

            AnimatedContent(
                targetState = uiState.activeTab,
                label = "HifdhTabAnimation"
            ) { tab ->
                when (tab) {
                    0 -> HifdhProgressTab(
                        uiState = uiState,
                        onUpdateStatus = { s, v, status -> viewModel.updateVerseStatus(s, v, status) },
                        onNavigateToVerse = onNavigateToVerse
                    )
                    1 -> HifdhAlgorithmTab(
                        uiState = uiState,
                        onUpdateStatus = { s, v, status, correct -> viewModel.updateVerseStatus(s, v, status, correct) },
                        onNavigateToVerse = onNavigateToVerse
                    )
                }
            }
        }
    }
}

@Composable
private fun HifdhProgressTab(
    uiState: com.example.ui.viewmodels.HifdhUiState,
    onUpdateStatus: (Int, Int, String) -> Unit,
    onNavigateToVerse: (Int, Int) -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Overall Progress Card
        item {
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
                                text = "Progresi Gjithsej i Hifdhit",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "${uiState.totalMemorizedVerses + uiState.totalMasteredVerses} nga 6236 Ajete",
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                        Text(
                            text = String.format("%.1f%%", uiState.overallProgressPercentage),
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }

                    LinearProgressIndicator(
                        progress = { uiState.overallProgressPercentage / 100f },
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
                        HifdhBadge(count = uiState.totalMemorizedVerses, label = "Të Memorizuara", color = Color(0xFF2E7D32))
                        HifdhBadge(count = uiState.totalLearningVerses, label = "Duke Mësuar", color = Color(0xFF1565C0))
                        HifdhBadge(count = uiState.totalNeedsReviewVerses, label = "Duan Përsëritje", color = Color(0xFFD84315))
                        HifdhBadge(count = uiState.totalMasteredVerses, label = "Të Përvetësuara", color = Color(0xFF7B1FA2))
                    }
                }
            }
        }

        item {
            Text(
                text = "Përsëritja e Rezymesë Ditore",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        }

        if (uiState.allVerses.isEmpty()) {
            item {
                Card(modifier = Modifier.fillMaxWidth()) {
                    Box(modifier = Modifier.padding(24.dp), contentAlignment = Alignment.Center) {
                        Text(
                            text = "Nuk keni ende ajete në Hifdh. Hapni Lexuesin e Kuranit ose Mësimin e Fjalëve për të shënuar ajetet që po memorizoni!",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        } else {
            items(uiState.allVerses) { verse ->
                HifdhVerseCard(
                    verse = verse,
                    onStatusChange = { newStatus -> onUpdateStatus(verse.surahNumber, verse.verseNumber, newStatus) },
                    onOpen = { onNavigateToVerse(verse.surahNumber, verse.verseNumber) }
                )
            }
        }
    }
}

@Composable
private fun HifdhAlgorithmTab(
    uiState: com.example.ui.viewmodels.HifdhUiState,
    onUpdateStatus: (Int, Int, String, Boolean) -> Unit,
    onNavigateToVerse: (Int, Int) -> Unit
) {
    val recs = uiState.recommendations

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Text(
                text = "Sygjerimet e Algoritmit të Përsëritjes",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        }

        // Section: Today's Revision
        item {
            HifdhCategorySection(
                title = "Përsëritja e Sotme (${recs.todaysRevision.size})",
                icon = Icons.Default.Today,
                color = MaterialTheme.colorScheme.primary,
                items = recs.todaysRevision,
                onNavigateToVerse = onNavigateToVerse
            )
        }

        // Section: Weak Verses
        item {
            HifdhCategorySection(
                title = "Ajete që Kërkojnë Vëmendje (${recs.weakVerses.size})",
                icon = Icons.Default.Warning,
                color = Color(0xFFD84315),
                items = recs.weakVerses,
                onNavigateToVerse = onNavigateToVerse
            )
        }

        // Section: Recently Memorized
        item {
            HifdhCategorySection(
                title = "Mësuar Së Fundmi (${recs.recentlyMemorized.size})",
                icon = Icons.Default.CheckCircle,
                color = Color(0xFF2E7D32),
                items = recs.recentlyMemorized,
                onNavigateToVerse = onNavigateToVerse
            )
        }
    }
}

@Composable
private fun HifdhCategorySection(
    title: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    color: Color,
    items: List<HifdhVerseEntity>,
    onNavigateToVerse: (Int, Int) -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = Shapes.medium
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(icon, contentDescription = null, tint = color)
                Text(text = title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            }

            if (items.isEmpty()) {
                Text(
                    text = "Nuk ka ajete në këtë kategori aktualisht.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                items.take(5).forEach { v ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(Shapes.small)
                            .clickable { onNavigateToVerse(v.surahNumber, v.verseNumber) }
                            .padding(vertical = 6.dp, horizontal = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Sura ${v.surahNumber}, Ajeti ${v.verseNumber}",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        AssistChip(
                            onClick = { onNavigateToVerse(v.surahNumber, v.verseNumber) },
                            label = { Text(v.status, fontSize = 10.sp) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HifdhBadge(count: Int, label: String, color: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(text = "$count", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = color)
        Text(text = label, style = MaterialTheme.typography.labelSmall, fontSize = 9.sp)
    }
}

@Composable
private fun HifdhVerseCard(
    verse: HifdhVerseEntity,
    onStatusChange: (String) -> Unit,
    onOpen: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onOpen() }
    ) {
        Row(
            modifier = Modifier
                .padding(12.dp)
                .fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "Sura ${verse.surahNumber} : Ajeti ${verse.verseNumber}",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "E përsëritur ${verse.timesReviewed} herë • Gabime: ${verse.mistakeCount}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            var expanded by remember { mutableStateOf(false) }
            Box {
                Button(onClick = { expanded = true }) {
                    Text(text = verse.status, fontSize = 11.sp)
                }
                DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                    listOf("NOT_STARTED", "LEARNING", "NEEDS_REVIEW", "MEMORIZED", "MASTERED").forEach { status ->
                        DropdownMenuItem(
                            text = { Text(status) },
                            onClick = {
                                expanded = false
                                onStatusChange(status)
                            }
                        )
                    }
                }
            }
        }
    }
}
