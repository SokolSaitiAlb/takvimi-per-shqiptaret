package com.example.ui.screens

import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.viewmodels.WorshipTrackerViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WorshipTrackingDashboardScreen(
    onNavigateBack: () -> Unit,
    onNavigateToAchievements: (() -> Unit)? = null,
    viewModel: WorshipTrackerViewModel = viewModel()
) {
    val prayerList by viewModel.prayerProgress.collectAsState()
    val appStats by viewModel.appStats.collectAsState()
    val fastingLogs by viewModel.fastingLogs.collectAsState()
    val achievements by viewModel.achievements.collectAsState()

    var selectedTab by remember { mutableIntStateOf(0) }
    val tabs = listOf("Pasqyra Përmbledhëse", "Namazet", "Agjërimi", "Arritjet & Badges")

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Paneli i Adhurimit & Ndjekjes", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(
                        onClick = onNavigateBack,
                        modifier = Modifier.testTag("back_button")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Mbrapa")
                    }
                },
                actions = {
                    if (onNavigateToAchievements != null) {
                        IconButton(
                            onClick = onNavigateToAchievements,
                            modifier = Modifier.testTag("open_achievements_from_worship_tracker")
                        ) {
                            Icon(
                                imageVector = Icons.Default.EmojiEvents,
                                contentDescription = "Arritjet & Shpërblimet",
                                tint = Color(0xFFE2C068)
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            ScrollableTabRow(
                selectedTabIndex = selectedTab,
                edgePadding = 16.dp,
                containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
            ) {
                tabs.forEachIndexed { index, title ->
                    Tab(
                        selected = selectedTab == index,
                        onClick = { selectedTab = index },
                        text = { Text(title, fontWeight = if (selectedTab == index) FontWeight.Bold else FontWeight.Normal) }
                    )
                }
            }

            when (selectedTab) {
                0 -> SummaryOverviewTab(appStats, prayerList.size, fastingLogs.size, achievements.size, onNavigateToAchievements)
                1 -> PrayersTrackingTab(prayerList)
                2 -> FastingTrackingTab(fastingLogs, onToggleFasting = { date, type -> viewModel.toggleFastingForDate(date, type) }, todayDate = viewModel.getTodayDateString())
                3 -> AchievementsTab(achievements, onNavigateToAchievements)
            }
        }
    }
}

@Composable
private fun SummaryOverviewTab(
    appStats: com.example.data.database.AppStatisticsEntity?,
    totalPrayersCount: Int,
    fastingCount: Int,
    achievementCount: Int,
    onNavigateToAchievements: (() -> Unit)? = null
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        if (onNavigateToAchievements != null) {
            item {
                Card(
                    onClick = onNavigateToAchievements,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("worship_summary_achievements_banner"),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.EmojiEvents,
                                contentDescription = null,
                                tint = Color(0xFFE2C068),
                                modifier = Modifier.size(28.dp)
                            )
                            Spacer(Modifier.width(12.dp))
                            Column {
                                Text(
                                    text = "Qendra e Arritjeve & Shpërblimeve",
                                    fontWeight = FontWeight.Bold,
                                    style = MaterialTheme.typography.titleSmall
                                )
                                Text(
                                    text = "Shiko përparimin, kornizat dhe sfondet e profilit.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.8f)
                                )
                            }
                        }
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Hap",
                            modifier = Modifier.padding(start = 8.dp)
                        )
                    }
                }
            }
        }

        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(56.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primary),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Default.LocalFireDepartment, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(32.dp))
                    }
                    Spacer(modifier = Modifier.width(16.dp))
                    Column {
                        Text(
                            text = "${appStats?.currentStreak ?: 0} DITË RRESHT",
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Text(
                            text = "Ndjekje e vazhdueshme e adhurimeve dhe zakoneve ditsore",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                        )
                    }
                }
            }
        }

        item {
            Text("Statistikat Kryesore të Adhurimit", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        }

        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                StatMetricCard(
                    title = "Namazet total",
                    value = "$totalPrayersCount",
                    icon = Icons.Default.Mosque,
                    color = Color(0xFF2E7D32),
                    modifier = Modifier.weight(1f)
                )
                StatMetricCard(
                    title = "Ditë Agjërimi",
                    value = "$fastingCount",
                    icon = Icons.Default.NightsStay,
                    color = Color(0xFF1565C0),
                    modifier = Modifier.weight(1f)
                )
            }
        }

        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                StatMetricCard(
                    title = "Arritjet & Badges",
                    value = "$achievementCount Unlocked",
                    icon = Icons.Default.EmojiEvents,
                    color = Color(0xFFF57F17),
                    modifier = Modifier.weight(1f)
                )
                StatMetricCard(
                    title = "Rekordi i Seri",
                    value = "${appStats?.maxStreak ?: 0} Ditë",
                    icon = Icons.Default.Star,
                    color = Color(0xFF6A1B9A),
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun StatMetricCard(
    title: String,
    value: String,
    icon: ImageVector,
    color: Color,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(28.dp))
            Spacer(modifier = Modifier.height(8.dp))
            Text(value, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            Text(title, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun PrayersTrackingTab(prayerList: List<com.example.data.database.PrayerProgressEntity>) {
    if (prayerList.isEmpty()) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text("Asnjë të dhënë për namazet e regjistruara ende.", color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    } else {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(prayerList) { item ->
                Card(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(item.date, fontWeight = FontWeight.Bold)
                            val completedCount = listOf(item.fajr, item.dhuhr, item.asr, item.maghrib, item.isha).count { it }
                            Text("$completedCount / 5 Namaze të Kryera", style = MaterialTheme.typography.bodyMedium)
                        }
                        Icon(
                            imageVector = if (listOf(item.fajr, item.dhuhr, item.asr, item.maghrib, item.isha).all { it }) Icons.Default.CheckCircle else Icons.Default.Schedule,
                            contentDescription = null,
                            tint = if (listOf(item.fajr, item.dhuhr, item.asr, item.maghrib, item.isha).all { it }) Color(0xFF2E7D32) else Color(0xFFF57F17)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun FastingTrackingTab(
    fastingLogs: List<com.example.data.database.FastingLogEntity>,
    onToggleFasting: (String, String) -> Unit,
    todayDate: String
) {
    val isTodayFasting = fastingLogs.any { it.date == todayDate }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("Regjistruesi i Agjërimit Ditor", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text("Data e sotme: $todayDate", style = MaterialTheme.typography.bodySmall)
                    Spacer(modifier = Modifier.height(12.dp))
                    Button(
                        onClick = { onToggleFasting(todayDate, "RAMADAN") },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("toggle_fasting_today_button"),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isTodayFasting) Color(0xFF2E7D32) else MaterialTheme.colorScheme.primary
                        )
                    ) {
                        Icon(
                            imageVector = if (isTodayFasting) Icons.Default.CheckCircle else Icons.Default.NightsStay,
                            contentDescription = null
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(if (isTodayFasting) "Sot jeni duke Agjëruar (Regjistruar)" else "Shëno sot si Ditë Agjërimi")
                    }
                }
            }
        }

        item {
            Text("Historiati i Agjërimit", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleSmall)
        }

        items(fastingLogs) { log ->
            Card(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(log.date, fontWeight = FontWeight.Bold)
                        Text("Lloji: ${log.type}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    AssistChip(
                        onClick = { },
                        label = { Text("E kryer") },
                        leadingIcon = { Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp)) }
                    )
                }
            }
        }
    }
}

@Composable
private fun AchievementsTab(
    achievements: List<com.example.data.database.AchievementEntity>,
    onNavigateToAchievements: (() -> Unit)? = null
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (onNavigateToAchievements != null) {
            item {
                OutlinedButton(
                    onClick = onNavigateToAchievements,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("open_full_achievements_button"),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.EmojiEvents,
                        contentDescription = null,
                        tint = Color(0xFFE2C068),
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Hap Qendrën e Plotë të Arritjeve & Shpërblimeve")
                }
            }
        }

        if (achievements.isEmpty()) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 40.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        "Vazhdoni me adhurimet për të zhbllokuar medaljet tuaja të para!",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center
                    )
                }
            }
        } else {
            items(achievements) { item ->
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(Color(0xFFF57F17)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Default.EmojiEvents, contentDescription = null, tint = Color.White)
                        }
                        Spacer(modifier = Modifier.width(16.dp))
                        Column {
                            Text(item.title, fontWeight = FontWeight.Bold)
                            Text(item.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }
    }
}
