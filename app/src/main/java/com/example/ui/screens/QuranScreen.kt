package com.example.ui.screens

import android.content.Intent
import androidx.compose.animation.*
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.models.QuranSearchTarget
import com.example.data.models.SearchResult
import com.example.data.models.SurahMeta


import com.example.ui.components.MosqueHeader
import com.example.ui.theme.Shapes
import com.example.ui.viewmodels.AppViewModel
import com.example.ui.viewmodels.QuranHomeViewModel
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuranScreen(
    appViewModel: AppViewModel,
    onNavigateToSurah: (Int, Int) -> Unit, // surahNumber, startingVerse
    onNavigateToAnalytics: () -> Unit = {},
    onNavigateToHifdh: () -> Unit = {},
    onNavigateToReflection: () -> Unit = {},
    onNavigateToCollections: () -> Unit = {},
    onNavigateToStudyPlans: () -> Unit = {},
    onNavigateToExport: () -> Unit = {},
    modifier: Modifier = Modifier,
    quranHomeViewModel: QuranHomeViewModel = viewModel()
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    val tabTitles = listOf("Kreu", "Suret", "Kërko", "Të Ruajtura", "Statistika")

    val uiState by quranHomeViewModel.uiState.collectAsState()
    var selectedSurahForDetail by remember { mutableStateOf<SurahMeta?>(null) }

    Scaffold(
        topBar = {
            MosqueHeader(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(90.dp)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    contentAlignment = Alignment.BottomStart
                ) {
                    Column {
                        Text(
                            text = "Kurani Famëlartë",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                        Text(
                            text = "Leximi, Kërkimi & Ruajtja Offline",
                            style = MaterialTheme.typography.labelMedium,
                            color = Color.White.copy(alpha = 0.8f)
                        )
                    }
                }
            }
        },
        modifier = modifier
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(MaterialTheme.colorScheme.background)
        ) {
            // Main sub-tabs for Quran Foundation module
            TabRow(
                selectedTabIndex = selectedTab,
                containerColor = MaterialTheme.colorScheme.surface,
                contentColor = MaterialTheme.colorScheme.primary,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("quran_tabs_row")
            ) {
                tabTitles.forEachIndexed { index, title ->
                    Tab(
                        selected = selectedTab == index,
                        onClick = { selectedTab = index },
                        text = {
                            Text(
                                text = title,
                                fontSize = 12.sp,
                                fontWeight = if (selectedTab == index) FontWeight.Bold else FontWeight.Medium
                            )
                        },
                        modifier = Modifier.testTag("quran_tab_$index")
                    )
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) {
                AnimatedContent(
                    targetState = selectedTab,
                    transitionSpec = {
                        slideInHorizontally(
                            animationSpec = spring(dampingRatio = 0.85f),
                            initialOffsetX = { if (targetState > initialState) it else -it }
                        ) togetherWith slideOutHorizontally(
                            animationSpec = spring(dampingRatio = 0.85f),
                            targetOffsetX = { if (targetState > initialState) -it else it }
                        )
                    },
                    label = "QuranTabAnimation"
                ) { targetTab ->
                    when (targetTab) {
                        0 -> QuranHomeTab(
                            uiState = uiState,
                            quranHomeViewModel = quranHomeViewModel,
                            onNavigateToSurah = onNavigateToSurah,
                            onNavigateToAnalytics = onNavigateToAnalytics,
                            onNavigateToHifdh = onNavigateToHifdh,
                            onNavigateToReflection = onNavigateToReflection,
                            onNavigateToCollections = onNavigateToCollections,
                            onNavigateToStudyPlans = onNavigateToStudyPlans,
                            onNavigateToExport = onNavigateToExport,
                            onOpenSurahDetail = { selectedSurahForDetail = it }
                        )
                        1 -> SurahListTab(
                            uiState = uiState,
                            quranHomeViewModel = quranHomeViewModel,
                            onNavigateToSurah = onNavigateToSurah,
                            onOpenSurahDetail = { selectedSurahForDetail = it }
                        )
                        2 -> QuranSearchTab(
                            uiState = uiState,
                            quranHomeViewModel = quranHomeViewModel,
                            onNavigateToSurah = onNavigateToSurah
                        )
                        3 -> QuranSavedTab(
                            quranHomeViewModel = quranHomeViewModel,
                            onNavigateToSurah = onNavigateToSurah
                        )
                        4 -> QuranStatsTab(
                            uiState = uiState,
                            appViewModel = appViewModel
                        )
                    }
                }
            }
        }
    }

    // Surah Detail Dialog
    selectedSurahForDetail?.let { surah ->
        QuranSurahDetailDialog(
            surah = surah,
            isFavorite = uiState.favoriteSurahNumbers.contains(surah.number),
            onToggleFavorite = { quranHomeViewModel.toggleFavoriteSurah(surah) },
            onDismiss = { selectedSurahForDetail = null },
            onStartReading = { startingVerse ->
                selectedSurahForDetail = null
                onNavigateToSurah(surah.number, startingVerse)
            }
        )
    }
}

// ==========================================
// 1. QURAN HOME DASHBOARD TAB
// ==========================================
@Composable
fun QuranHomeTab(
    uiState: com.example.ui.viewmodels.QuranHomeUiState,
    quranHomeViewModel: QuranHomeViewModel,
    onNavigateToSurah: (Int, Int) -> Unit,
    onNavigateToAnalytics: () -> Unit = {},
    onNavigateToHifdh: () -> Unit = {},
    onNavigateToReflection: () -> Unit = {},
    onNavigateToCollections: () -> Unit = {},
    onNavigateToStudyPlans: () -> Unit = {},
    onNavigateToExport: () -> Unit = {},
    onOpenSurahDetail: (SurahMeta) -> Unit
) {
    val context = LocalContext.current
    val lastReadProgress = uiState.readingProgress

    val favoriteSurahs = remember(uiState.surahs, uiState.favoriteSurahNumbers) {
        uiState.surahs.filter { uiState.favoriteSurahNumbers.contains(it.number) }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Continue Reading Banner / Card
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("continue_reading_card")
                    .clickable {
                        onNavigateToSurah(lastReadProgress.lastSurahNumber, lastReadProgress.lastVerseNumber)
                    },
                shape = Shapes.large,
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer
                )
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.MenuBook,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "VAZHDO LEXIMIN",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f),
                                letterSpacing = 1.sp
                            )
                        }
                        Badge(containerColor = MaterialTheme.colorScheme.primary) {
                            Text(
                                text = "OFLINE",
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 4.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    val lastSurahMeta = uiState.surahs.firstOrNull { it.number == lastReadProgress.lastSurahNumber }
                    Text(
                        text = lastSurahMeta?.albanianName ?: "Sureja El-Fatiha",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )

                    Spacer(modifier = Modifier.height(4.dp))

                    Text(
                        text = "Ajeti ${lastReadProgress.lastVerseNumber} nga ${lastSurahMeta?.verses ?: 7} • ${lastSurahMeta?.meaning ?: "Hapja"}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.75f)
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    // Progress indicator
                    if (lastSurahMeta != null && lastSurahMeta.verses > 0) {
                        val progressFraction = (lastReadProgress.lastVerseNumber.toFloat() / lastSurahMeta.verses.toFloat()).coerceIn(0f, 1f)
                        LinearProgressIndicator(
                            progress = { progressFraction },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(CircleShape),
                            color = MaterialTheme.colorScheme.primary,
                            trackColor = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.15f)
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Vazhdo të lexosh »",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }

        // Quick Shortcuts for Phase 12E Modules
        item {
            Text(
                text = "Përvoja Premium & Studimi",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    PremiumHubCard(
                        title = "Analitika e Kuranit",
                        subtitle = "Koha & Stat",
                        icon = Icons.Default.Analytics,
                        color = Color(0xFF1565C0),
                        onClick = onNavigateToAnalytics,
                        modifier = Modifier.weight(1f)
                    )
                    PremiumHubCard(
                        title = "Qendra e Hifdhit",
                        subtitle = "Memorizimi",
                        icon = Icons.Default.Psychology,
                        color = Color(0xFF7B1FA2),
                        onClick = onNavigateToHifdh,
                        modifier = Modifier.weight(1f)
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    PremiumHubCard(
                        title = "Ditari i Reflektimeve",
                        subtitle = "Shënime",
                        icon = Icons.Default.EditNote,
                        color = Color(0xFF2E7D32),
                        onClick = onNavigateToReflection,
                        modifier = Modifier.weight(1f)
                    )
                    PremiumHubCard(
                        title = "Koleksionet",
                        subtitle = "Tematike",
                        icon = Icons.Default.Bookmark,
                        color = Color(0xFFD84315),
                        onClick = onNavigateToCollections,
                        modifier = Modifier.weight(1f)
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    PremiumHubCard(
                        title = "Planet e Khatmit",
                        subtitle = "Studimi",
                        icon = Icons.Default.CalendarToday,
                        color = Color(0xFF00838F),
                        onClick = onNavigateToStudyPlans,
                        modifier = Modifier.weight(1f)
                    )
                    PremiumHubCard(
                        title = "Eksporti",
                        subtitle = "Të Dhënat",
                        icon = Icons.Default.Download,
                        color = Color(0xFF455A64),
                        onClick = onNavigateToExport,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Streak & Global Reading Overview Cards
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Card(
                    modifier = Modifier.weight(1f),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Favorite,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Rresht", style = MaterialTheme.typography.labelMedium)
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "${uiState.readingStats.streakDays} ditë",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            "Streak i leximit",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                        )
                    }
                }

                Card(
                    modifier = Modifier.weight(1f),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.CheckCircle,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Gjithsej", style = MaterialTheme.typography.labelMedium)
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "${uiState.readingStats.totalAyahsRead} ajete",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.secondary
                        )
                        Text(
                            "Të lexuara rregullisht",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                        )
                    }
                }
            }
        }

        // Favorite Surahs Carousel (If available)
        if (favoriteSurahs.isNotEmpty()) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Suret e Preferuara",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        contentPadding = PaddingValues(horizontal = 2.dp)
                    ) {
                        items(favoriteSurahs) { surah ->
                            Card(
                                modifier = Modifier
                                    .width(160.dp)
                                    .clickable { onNavigateToSurah(surah.number, 1) },
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Text(
                                        text = surah.albanianName,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = surah.arabic,
                                        fontSize = 16.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.secondary
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = "${surah.verses} Ajete",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Daily Ayah (Ajeti i Ditës)
        item {
            uiState.dailyAyah?.let { (surah, ayah) ->
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("daily_ayah_card")
                        .clickable { onNavigateToSurah(surah.number, ayah.verseNumber) },
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                    )
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.WbSunny,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.secondary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Ajeti i Ditës",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.secondary
                                )
                            }
                            IconButton(
                                onClick = {
                                    val textToShare = "${ayah.arabic}\n\n${ayah.translationSq}\n- Sura ${surah.albanianName}, Ajeti ${ayah.verseNumber}"
                                    val intent = Intent().apply {
                                        action = Intent.ACTION_SEND
                                        putExtra(Intent.EXTRA_TEXT, textToShare)
                                        type = "text/plain"
                                    }
                                    context.startActivity(Intent.createChooser(intent, "Shpërndaj"))
                                },
                                modifier = Modifier.size(24.dp)
                            ) {
                                Icon(Icons.Default.Share, contentDescription = "Shpërndaj", modifier = Modifier.size(16.dp))
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        Text(
                            text = ayah.arabic,
                            textAlign = TextAlign.End,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.fillMaxWidth(),
                            lineHeight = 28.sp
                        )

                        Spacer(modifier = Modifier.height(12.dp))

                        Text(
                            text = ayah.translationSq,
                            style = MaterialTheme.typography.bodyMedium,
                            lineHeight = 20.sp,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.85f)
                        )

                        Spacer(modifier = Modifier.height(8.dp))

                        Text(
                            text = "${surah.albanianName} [Ajeti ${ayah.verseNumber}]",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }

        // Random Ayah Card (Ajeti me Zgjedhje Rastësore)
        item {
            uiState.randomAyah?.let { (surah, ayah) ->
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("random_ayah_card"),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.Casino,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Ajeti me Zgjedhje Rastësore",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }

                            Row {
                                IconButton(
                                    onClick = { quranHomeViewModel.refreshRandomAyah() },
                                    modifier = Modifier.size(24.dp)
                                ) {
                                    Icon(Icons.Default.Refresh, contentDescription = "Tjetër", modifier = Modifier.size(16.dp))
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                IconButton(
                                    onClick = {
                                        val textToShare = "${ayah.arabic}\n\n${ayah.translationSq}\n- Sura ${surah.albanianName}, Ajeti ${ayah.verseNumber}"
                                        val intent = Intent().apply {
                                            action = Intent.ACTION_SEND
                                            putExtra(Intent.EXTRA_TEXT, textToShare)
                                            type = "text/plain"
                                        }
                                        context.startActivity(Intent.createChooser(intent, "Shpërndaj"))
                                    },
                                    modifier = Modifier.size(24.dp)
                                ) {
                                    Icon(Icons.Default.Share, contentDescription = "Shpërndaj", modifier = Modifier.size(16.dp))
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        Text(
                            text = ayah.arabic,
                            textAlign = TextAlign.End,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.fillMaxWidth(),
                            lineHeight = 28.sp
                        )

                        Spacer(modifier = Modifier.height(12.dp))

                        Text(
                            text = ayah.translationSq,
                            style = MaterialTheme.typography.bodyMedium,
                            lineHeight = 20.sp,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.85f)
                        )

                        Spacer(modifier = Modifier.height(12.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${surah.albanianName} [Ajeti ${ayah.verseNumber}]",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.secondary
                            )

                            Button(
                                onClick = { onNavigateToSurah(surah.number, ayah.verseNumber) },
                                shape = Shapes.small,
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)
                            ) {
                                Text("Lexo te Sureja", fontSize = 11.sp)
                            }
                        }
                    }
                }
            }
        }
    }
}

// ==========================================
// 2. SURAH DIRECTORY TAB
// ==========================================
@Composable
fun SurahListTab(
    uiState: com.example.ui.viewmodels.QuranHomeUiState,
    quranHomeViewModel: QuranHomeViewModel,
    onNavigateToSurah: (Int, Int) -> Unit,
    onOpenSurahDetail: (SurahMeta) -> Unit
) {
    var sortIndex by remember { mutableIntStateOf(0) }
    var filterRevelation by remember { mutableStateOf("ALL") }

    val filteredList = remember(uiState.filteredSurahs, filterRevelation) {
        if (filterRevelation == "ALL") {
            uiState.filteredSurahs
        } else {
            uiState.filteredSurahs.filter { it.revelation.contains(filterRevelation, ignoreCase = true) }
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        TextField(
            value = uiState.searchQuery,
            onValueChange = { quranHomeViewModel.searchSurahs(it) },
            placeholder = { Text("Kërko sure (psh. Fatiha, Jasin, 36)...") },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
            trailingIcon = {
                if (uiState.searchQuery.isNotEmpty()) {
                    IconButton(onClick = { quranHomeViewModel.searchSurahs("") }) {
                        Icon(Icons.Default.Close, contentDescription = "Pastro")
                    }
                }
            },
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
                .testTag("surah_directory_search"),
            shape = Shapes.medium,
            colors = TextFieldDefaults.colors(
                focusedIndicatorColor = Color.Transparent,
                unfocusedIndicatorColor = Color.Transparent
            )
        )

        LazyRow(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            item {
                FilterChip(
                    selected = filterRevelation == "ALL",
                    onClick = { filterRevelation = "ALL" },
                    label = { Text("Të Gjitha", fontSize = 11.sp) }
                )
            }
            item {
                FilterChip(
                    selected = filterRevelation == "Meke",
                    onClick = { filterRevelation = "Meke" },
                    label = { Text("Mekase", fontSize = 11.sp) }
                )
            }
            item {
                FilterChip(
                    selected = filterRevelation == "Medine",
                    onClick = { filterRevelation = "Medine" },
                    label = { Text("Medinase", fontSize = 11.sp) }
                )
            }
            item {
                FilterChip(
                    selected = sortIndex == 1,
                    onClick = {
                        sortIndex = 1
                        quranHomeViewModel.setSortMode("NAME")
                    },
                    label = { Text("Sipas Emrit", fontSize = 11.sp) }
                )
            }
            item {
                FilterChip(
                    selected = sortIndex == 2,
                    onClick = {
                        sortIndex = 2
                        quranHomeViewModel.setSortMode("VERSES")
                    },
                    label = { Text("Më shumë Ajete", fontSize = 11.sp) }
                )
            }
            item {
                FilterChip(
                    selected = sortIndex == 3,
                    onClick = {
                        sortIndex = 3
                        quranHomeViewModel.setSortMode("REVELATION")
                    },
                    label = { Text("Renditja e Shpalljes", fontSize = 11.sp) }
                )
            }
        }

        if (filteredList.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Nuk u gjet asnjë sure.",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.5f)
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentPadding = PaddingValues(bottom = 16.dp)
            ) {
                items(filteredList) { surah ->
                    val isFav = uiState.favoriteSurahNumbers.contains(surah.number)
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 6.dp)
                            .clickable { onOpenSurahDetail(surah) }
                            .testTag("surah_item_${surah.number}"),
                        shape = Shapes.medium,
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Row(
                            modifier = Modifier.padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .background(
                                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.1f),
                                        shape = RoundedCornerShape(20.dp)
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = surah.number.toString(),
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }

                            Spacer(modifier = Modifier.width(14.dp))

                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = surah.albanianName,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = "${surah.meaning} • ${surah.verses} Ajete • ~${surah.estimatedReadingTimeMinutes} min",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.65f)
                                )
                            }

                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = surah.arabic,
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.secondary
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = surah.revelation,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.45f)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    IconButton(
                                        onClick = { quranHomeViewModel.toggleFavoriteSurah(surah) },
                                        modifier = Modifier.size(20.dp)
                                    ) {
                                        Icon(
                                            imageVector = if (isFav) Icons.Default.Favorite else Icons.Outlined.FavoriteBorder,
                                            contentDescription = "Favorit",
                                            tint = if (isFav) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f),
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

// ==========================================
// 3. OFFLINE GLOBAL QURAN SEARCH TAB
// ==========================================
@Composable
fun QuranSearchTab(
    uiState: com.example.ui.viewmodels.QuranHomeUiState,
    quranHomeViewModel: QuranHomeViewModel,
    onNavigateToSurah: (Int, Int) -> Unit
) {
    var targetMode by remember { mutableStateOf(QuranSearchTarget.ALL) }

    Column(modifier = Modifier.fillMaxSize()) {
        TextField(
            value = uiState.searchQuery,
            onValueChange = { quranHomeViewModel.searchSurahs(it, targetMode) },
            placeholder = { Text("Kërko fjalë, ajet ose përkthim...") },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
            trailingIcon = {
                if (uiState.searchQuery.isNotEmpty()) {
                    IconButton(onClick = { quranHomeViewModel.searchSurahs("", targetMode) }) {
                        Icon(Icons.Default.Close, contentDescription = "Pastro")
                    }
                }
            },
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
                .testTag("global_quran_search_field"),
            shape = Shapes.medium,
            colors = TextFieldDefaults.colors(
                focusedIndicatorColor = Color.Transparent,
                unfocusedIndicatorColor = Color.Transparent
            )
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilterChip(
                selected = targetMode == QuranSearchTarget.ALL,
                onClick = {
                    targetMode = QuranSearchTarget.ALL
                    quranHomeViewModel.searchSurahs(uiState.searchQuery, targetMode)
                },
                label = { Text("Gjithçka", fontSize = 11.sp) }
            )
            FilterChip(
                selected = targetMode == QuranSearchTarget.TRANSLATION,
                onClick = {
                    targetMode = QuranSearchTarget.TRANSLATION
                    quranHomeViewModel.searchSurahs(uiState.searchQuery, targetMode)
                },
                label = { Text("Përkthimi Shqip", fontSize = 11.sp) }
            )
            FilterChip(
                selected = targetMode == QuranSearchTarget.ARABIC,
                onClick = {
                    targetMode = QuranSearchTarget.ARABIC
                    quranHomeViewModel.searchSurahs(uiState.searchQuery, targetMode)
                },
                label = { Text("Teksti Arabisht", fontSize = 11.sp) }
            )
        }

        if (uiState.searchQuery.isBlank()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(32.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                    Icon(
                        imageVector = Icons.Default.Search,
                        contentDescription = null,
                        modifier = Modifier.size(48.dp),
                        tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.3f)
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = "Kërkoni në të gjithë Kuranin offline sipas fjalëve kyçe në shqip, arabisht ose sipas emrave të sureve.",
                        textAlign = TextAlign.Center,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f)
                    )
                }
            }
        } else {
            Text(
                text = "U gjetën ${uiState.searchResults.size} rezultate për \"${uiState.searchQuery}\"",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.secondary,
                modifier = Modifier
                    .padding(horizontal = 16.dp)
                    .padding(bottom = 8.dp)
            )

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentPadding = PaddingValues(bottom = 16.dp)
            ) {
                items(uiState.searchResults) { result ->
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 6.dp)
                            .clickable { onNavigateToSurah(result.surahNumber, result.verseNumber) }
                            .testTag("search_result_item_${result.surahNumber}_${result.verseNumber}"),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "${result.surahName} • Ajeti ${result.verseNumber}",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Badge {
                                    Text(text = result.matchedField.name, fontSize = 9.sp)
                                }

                            }

                            Spacer(modifier = Modifier.height(8.dp))

                            Text(
                                text = result.arabicText,
                                textAlign = TextAlign.End,
                                fontSize = 16.sp,
                                modifier = Modifier.fillMaxWidth(),
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )

                            Spacer(modifier = Modifier.height(4.dp))

                            Text(
                                text = result.albanianText,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.85f)
                            )
                        }
                    }
                }
            }
        }
    }
}

// ==========================================
// 4. BOOKMARKS, FAVORITES & NOTES TAB
// ==========================================
@Composable
fun QuranSavedTab(
    quranHomeViewModel: QuranHomeViewModel,
    onNavigateToSurah: (Int, Int) -> Unit
) {
    val coroutineScope = rememberCoroutineScope()
    val bookmarksFlow by quranHomeViewModel.quranReaderRepository.getAllBookmarksFlow().collectAsState(initial = emptyList())
    val notesFlow by quranHomeViewModel.quranReaderRepository.getAllNotesFlow().collectAsState(initial = emptyList())

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Bookmarked Ayahs
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Bookmark, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Shënuesit e Ajeteve (Bookmarks)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            }
        }

        if (bookmarksFlow.isEmpty()) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f))
                ) {
                    Text(
                        text = "Nuk keni asnjë shënues të ruajtur. Ruani ajete gjatë leximit për t'u kthyer shpejt.",
                        modifier = Modifier.padding(16.dp),
                        style = MaterialTheme.typography.bodySmall,
                        textAlign = TextAlign.Center,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            items(bookmarksFlow) { bm ->
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onNavigateToSurah(bm.surahNumber, bm.verseNumber) },
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(bm.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Text(bm.subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f), maxLines = 2, overflow = TextOverflow.Ellipsis)
                        }
                        IconButton(
                            onClick = {
                                coroutineScope.launch {
                                    quranHomeViewModel.quranReaderRepository.removeBookmark(bm.surahNumber, bm.verseNumber)
                                }
                            }
                        ) {
                            Icon(Icons.Default.Delete, contentDescription = "Fshij", tint = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            }
        }

        // Personal Notes
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.EditNote, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Shënimet Personale", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            }
        }

        if (notesFlow.isEmpty()) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f))
                ) {
                    Text(
                        text = "Nuk keni shtuar asnjë shënim personal mbi ajetet.",
                        modifier = Modifier.padding(16.dp),
                        style = MaterialTheme.typography.bodySmall,
                        textAlign = TextAlign.Center,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            items(notesFlow) { note ->
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onNavigateToSurah(note.surahNumber, note.verseNumber) },
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                "Sureja ${note.surahNumber}, Ajeti ${note.verseNumber}",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.secondary
                            )
                            IconButton(
                                onClick = {
                                    coroutineScope.launch {
                                        quranHomeViewModel.quranReaderRepository.saveNoteForAyah(note.surahNumber, note.verseNumber, "")
                                    }
                                },
                                modifier = Modifier.size(20.dp)
                            ) {
                                Icon(Icons.Default.Delete, contentDescription = "Fshij Note", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(16.dp))
                            }
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(note.noteText, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
        }
    }
}

// ==========================================
// 5. STATISTICS & LOGS TAB
// ==========================================
@Composable
fun QuranStatsTab(
    uiState: com.example.ui.viewmodels.QuranHomeUiState,
    appViewModel: AppViewModel
) {
    val sessions by appViewModel.readingSessions.collectAsState(initial = emptyList())

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
            ) {
                Row(
                    modifier = Modifier.padding(20.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(64.dp)
                            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.15f), shape = CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Favorite,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(32.dp)
                        )
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Rresht Leximi",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.7f)
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "${uiState.readingStats.streakDays} ditë rresht!",
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Text(
                            text = if (uiState.readingStats.lastReadTimestamp > 0) {
                                val date = Date(uiState.readingStats.lastReadTimestamp)
                                "Së fundmi lexuar më: " + SimpleDateFormat("d MMMM HH:mm", Locale("sq")).format(date)
                            } else {
                                "Nuk keni lexuar ende."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.6f)
                        )
                    }
                }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "Seancat e Leximit",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    "${sessions.size} seanca",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }

        if (sessions.isEmpty()) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.DateRange,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.3f),
                            modifier = Modifier.size(48.dp)
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = "Ende nuk keni seanca leximi të regjistruara.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                        )
                    }
                }
            }
        } else {
            items(sessions) { session ->
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "Sureja ${session.surahNumber}",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "${session.ayahsRead} ajete lexuar • ${(session.durationMs / 1000) / 60} min",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                            )
                        }
                        Text(
                            text = SimpleDateFormat("HH:mm • dd/MM", Locale("sq")).format(Date(session.timestamp)),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }
    }
}

// ==========================================
// 6. SURAH DETAIL OVERLAY DIALOG
// ==========================================
@Composable
fun QuranSurahDetailDialog(
    surah: SurahMeta,
    isFavorite: Boolean,
    onToggleFavorite: () -> Unit,
    onDismiss: () -> Unit,
    onStartReading: (startingVerse: Int) -> Unit
) {
    var jumpInputVerse by remember { mutableStateOf("1") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = surah.albanianName,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = surah.arabic,
                        fontSize = 18.sp,
                        color = MaterialTheme.colorScheme.secondary,
                        fontWeight = FontWeight.Bold
                    )
                }

                IconButton(onClick = onToggleFavorite) {
                    Icon(
                        imageVector = if (isFavorite) Icons.Default.Favorite else Icons.Outlined.FavoriteBorder,
                        contentDescription = "Favorit",
                        tint = if (isFavorite) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                    )
                }
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                HorizontalDivider(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.1f))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Kuptimi:", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f))
                    Text(surah.meaning, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Numri i Ajeteve:", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f))
                    Text("${surah.verses} Ajete", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Vendi i Shpalljes:", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f))
                    Text(surah.revelation, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Koha e Udhëhequr:", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f))
                    Text("~${surah.estimatedReadingTimeMinutes} minuta", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Xhuz / Hizb:", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f))
                    Text("Xhuz ${surah.juzStart} • Hizb ${surah.hizbStart}", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.1f))

                // Jump directly to Ayah
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("Kërce te ajeti:", style = MaterialTheme.typography.bodyMedium)
                    OutlinedTextField(
                        value = jumpInputVerse,
                        onValueChange = { jumpInputVerse = it },
                        modifier = Modifier.width(80.dp),
                        singleLine = true,
                        shape = Shapes.small
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val verseNum = jumpInputVerse.toIntOrNull()?.coerceIn(1, surah.verses) ?: 1
                    onStartReading(verseNum)
                }
            ) {
                Text("Nis Leximin")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Anulo")
            }
        }
    )
}

@Composable
fun PremiumHubCard(
    title: String,
    subtitle: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    color: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier
            .height(84.dp)
            .clickable { onClick() },
        shape = Shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(color.copy(alpha = 0.15f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(20.dp))
            }
            Column {
                Text(text = title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold, maxLines = 1)
                Text(text = subtitle, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
            }
        }
    }
}

