package com.example.ui.screens

import android.widget.Toast
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.Date
import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.activity.compose.BackHandler
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.viewmodels.AppViewModel
import com.example.learning.data.HifzRepositoryImpl
import com.example.learning.data.LearningRepositoryImpl
import com.example.learning.ui.LearningHomeScreen
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.BorderStroke
import com.example.data.models.Dua
import com.example.data.models.Hadith
import com.example.ui.components.MosqueHeader
import kotlinx.coroutines.launch

enum class MoreSubPage {
    MAIN_MENU, DUAT, HADITHE, NJOFTIMET, CILESIMET, STATISTIKA, QURAN_LEARNING
}

@Composable
fun MoreScreenHeader(
    title: String,
    onBack: (() -> Unit)? = null,
    actions: @Composable RowScope.() -> Unit = {}
) {
    MosqueHeader(
        modifier = Modifier
            .fillMaxWidth()
            .height(90.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 8.dp)
                .padding(top = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (onBack != null) {
                IconButton(onClick = onBack) {
                    Icon(
                        imageVector = Icons.Default.ArrowBack,
                        contentDescription = "Prapa",
                        tint = Color.White
                    )
                }
            } else {
                Spacer(modifier = Modifier.width(12.dp))
            }

            Box(
                modifier = Modifier.weight(1f),
                contentAlignment = if (onBack != null) Alignment.Center else Alignment.CenterStart
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                content = actions
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MoreScreen(
    viewModel: AppViewModel,
    modifier: Modifier = Modifier,
    onNavigateToDhikr: () -> Unit = {},
    onNavigateToQuran: () -> Unit = {},
    onNavigateToSettings: () -> Unit = {},
    onNavigateToMasjids: () -> Unit = {},
    onNavigateToCommunity: () -> Unit = {},
    onNavigateToWorshipTracking: () -> Unit = {},
    onNavigateToTrivia: () -> Unit = {},
    onNavigateToProphetTree: () -> Unit = {},
    onNavigateToBackupRestore: () -> Unit = {},
    onNavigateToAchievements: () -> Unit = {},
    onNavigateToLibrary: () -> Unit = {}
) {
    var currentPage by remember { mutableStateOf(MoreSubPage.MAIN_MENU) }

    AnimatedContent(
        targetState = currentPage,
        transitionSpec = {
            if (targetState == MoreSubPage.MAIN_MENU) {
                slideInHorizontally { -it } + fadeIn() togetherWith slideOutHorizontally { it } + fadeOut()
            } else {
                slideInHorizontally { it } + fadeIn() togetherWith slideOutHorizontally { -it } + fadeOut()
            }
        },
        label = "more_subpages_anim"
    ) { page ->
        when (page) {
            MoreSubPage.MAIN_MENU -> MainMenuListView(
                onSelectPage = { currentPage = it },
                onNavigateToDhikr = onNavigateToDhikr,
                onNavigateToMasjids = onNavigateToMasjids,
                onNavigateToCommunity = onNavigateToCommunity,
                onNavigateToWorshipTracking = onNavigateToWorshipTracking,
                onNavigateToTrivia = onNavigateToTrivia,
                onNavigateToProphetTree = onNavigateToProphetTree,
                onNavigateToBackupRestore = onNavigateToBackupRestore,
                onNavigateToAchievements = onNavigateToAchievements,
                onNavigateToLibrary = onNavigateToLibrary
            )
            MoreSubPage.DUAT -> DuatListView(
                viewModel = viewModel,
                onBack = { currentPage = MoreSubPage.MAIN_MENU }
            )
            MoreSubPage.HADITHE -> HaditheListView(
                viewModel = viewModel,
                onBack = { currentPage = MoreSubPage.MAIN_MENU }
            )
            MoreSubPage.QURAN_LEARNING -> {
                val learningContext = LocalContext.current
                val learningRepository = remember(learningContext) { LearningRepositoryImpl(learningContext) }
                val hifzRepository = remember(learningContext) { HifzRepositoryImpl(learningContext, viewModel.quranRepository) }
                LearningHomeScreen(
                    repository = learningRepository,
                    hifzRepository = hifzRepository,
                    quranRepository = viewModel.quranRepository,
                    onBack = { currentPage = MoreSubPage.MAIN_MENU },
                    onLessonClick = { /* placeholder for lesson detail */ }
                )
            }
            MoreSubPage.NJOFTIMET -> NjoftimeHistoryView(
                viewModel = viewModel,
                onBack = { currentPage = MoreSubPage.MAIN_MENU }
            )
            MoreSubPage.CILESIMET -> CilesimetView(
                viewModel = viewModel,
                onBack = { currentPage = MoreSubPage.MAIN_MENU }
            )
            MoreSubPage.STATISTIKA -> StatistikaView(
                viewModel = viewModel,
                onBack = { currentPage = MoreSubPage.MAIN_MENU }
            )
        }
    }
}

// 1. More Screen: Main Grid Grid Menu
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainMenuListView(
    onSelectPage: (MoreSubPage) -> Unit,
    onNavigateToDhikr: () -> Unit,
    onNavigateToMasjids: () -> Unit = {},
    onNavigateToCommunity: () -> Unit = {},
    onNavigateToWorshipTracking: () -> Unit = {},
    onNavigateToTrivia: () -> Unit = {},
    onNavigateToProphetTree: () -> Unit = {},
    onNavigateToBackupRestore: () -> Unit = {},
    onNavigateToAchievements: () -> Unit = {},
    onNavigateToLibrary: () -> Unit = {}
) {
    var showAboutUs by remember { mutableStateOf(false) }

    BackHandler(enabled = showAboutUs) {
        showAboutUs = false
    }
    Scaffold(
        topBar = {
            MoreScreenHeader(title = "Të Tjera")
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(MaterialTheme.colorScheme.background)
                .verticalScroll(rememberScrollState())
                .padding(16.dp)
        ) {
            data class MenuItemData(
                val title: String,
                val subtitle: String,
                val key: Any,
                val icon: androidx.compose.ui.graphics.vector.ImageVector
            )

            val categoryAdhurimi = listOf(
                MenuItemData("Paneli i Adhurimeve", "Ndjekja e namazeve, agjërimit dhe zakoneve", "WORSHIP_TRACKING", Icons.Default.BarChart),
                MenuItemData("Dhikr & Tesbih", "Numërues dixhital për tesbih dhe përkujtim", "DHIKR", Icons.Default.Favorite),
                MenuItemData("Duat & Lutjet", "Lutjet ditore bashkë me audio e përkthime", MoreSubPage.DUAT, Icons.Default.Star)
            )

            val categoryDituria = listOf(
                MenuItemData("Biblioteka Islame", "Libra, artikuj dhe kurse të thelluara", "LIBRARY", Icons.Default.LibraryBooks),
                MenuItemData("Hadithe të Zgjedhura", "Këshilla të vyera profesionale dhe burime", MoreSubPage.HADITHE, Icons.Default.Info),
                MenuItemData("Mëso Kuranin", "Alfabeti, leximi dhe rregullat bazë të texhvidit", MoreSubPage.QURAN_LEARNING, Icons.Default.MenuBook),
                MenuItemData("Pema e Pejgamberëve", "Gjenealogjia me histori të detajuara", "PROPHET_TREE", Icons.Default.AccountTree),
                MenuItemData("Kuizi Islam & Trivia", "Testoni njohuritë në Kur'an, Hadith e Histori", "TRIVIA", Icons.Default.Quiz)
            )

            val categoryKoha = listOf(
                MenuItemData("Evente & Njoftime", "Historiku i njoftimeve dhe përkujtimeve", MoreSubPage.NJOFTIMET, Icons.Default.Event),
                MenuItemData("Statistika & Historiku", "Të dhënat tuaja të bookmarks dhe dëgjimeve", MoreSubPage.STATISTIKA, Icons.Default.Analytics),
                MenuItemData("Arritjet & Badges", "Medaljet dhe trofetë e progresit tuaj", "ACHIEVEMENTS", Icons.Default.EmojiEvents)
            )

            val categoryKomuniteti = listOf(
                MenuItemData("Komuniteti", "Komuniteti dhe diskutimet – Për ty, Kurani, Hadithet dhe sfidat.", "COMMUNITY_HUB", Icons.Default.Groups),
                MenuItemData("Xhami & Vende Afër", "Xhami dhe vende hallall pranë jush", "NEARBY_PLACES", Icons.Default.Place)
            )

            val categoryAplikacioni = listOf(
                MenuItemData("Cilësimet e Aplikacionit", "Konfigurimet e alarmit, qytetit dhe takvimit", MoreSubPage.CILESIMET, Icons.Default.Settings),
                MenuItemData("Kopja Rezervë & Backup", "Eksportoni dhe riktheni të dhënat në JSON/MD/CSV", "BACKUP_RESTORE", Icons.Default.CloudSync),
                MenuItemData("Rreth nesh", "Informacion dhe kontakt për Takvimi për Shqiptarët.", "ABOUT_US", Icons.Default.Info),
            )

            val sections = listOf(
                "🤲 Adhurimi" to categoryAdhurimi,
                "📚 Dituria" to categoryDituria,
                "📅 Koha & Historiku" to categoryKoha,
                "🕌 Komuniteti" to categoryKomuniteti,
                "⚙️ Aplikacioni" to categoryAplikacioni
            )

            sections.forEach { (sectionTitle, items) ->
                com.example.ui.components.TakvimiSectionHeader(title = sectionTitle)
                Spacer(modifier = Modifier.height(4.dp))

                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.12f))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        items.forEachIndexed { index, item ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        when (item.key) {
                                            "COMMUNITY_HUB" -> onNavigateToCommunity()
                                            "LIBRARY" -> onNavigateToLibrary()
                                            "WORSHIP_TRACKING" -> onNavigateToWorshipTracking()
                                            "TRIVIA" -> onNavigateToTrivia()
                                            "PROPHET_TREE" -> onNavigateToProphetTree()
                                            "ACHIEVEMENTS" -> onNavigateToAchievements()
                                            "BACKUP_RESTORE" -> onNavigateToBackupRestore()
                                            "ABOUT_US" -> showAboutUs = true
                                            "DHIKR" -> onNavigateToDhikr()
                                            "NEARBY_PLACES" -> onNavigateToMasjids()
                                            is MoreSubPage -> onSelectPage(item.key as MoreSubPage)
                                        }
                                    }
                                    .testTag("more_menu_item_${if (item.key is MoreSubPage) (item.key as MoreSubPage).name else item.key}")
                                    .padding(vertical = 12.dp, horizontal = 12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.1f), CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = item.icon,
                                        contentDescription = item.title,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }

                                Spacer(modifier = Modifier.width(14.dp))

                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = item.title,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = item.subtitle,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }

                                Icon(
                                    imageVector = Icons.Default.ChevronRight,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.35f)
                                )
                            }

                            if (index < items.size - 1) {
                                HorizontalDivider(
                                    modifier = Modifier.padding(start = 64.dp, end = 12.dp),
                                    color = MaterialTheme.colorScheme.outline.copy(alpha = 0.08f)
                                )
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }
    if (showAboutUs) {
        AboutUsScreen(onBack = { showAboutUs = false })
    }
}

// 2. Supplications (Duat) View
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DuatListView(viewModel: AppViewModel, onBack: () -> Unit) {
    val clipboardManager = LocalClipboardManager.current
    val context = LocalContext.current

    val bookmarks by viewModel.allBookmarks.collectAsState(initial = emptyList())
    val favorites by viewModel.allFavorites.collectAsState(initial = emptyList())
    val dailyDua by viewModel.dailyDua.collectAsState()

    val categories = remember {
        listOf(
            "morning" to "Mëngjes",
            "evening" to "Mbrëmje",
            "before_sleep" to "Para gjumit",
            "after_prayer" to "Pas namazit",
            "travel" to "Udhëtim",
            "protection" to "Mbrojtje",
            "health" to "Shëndet",
            "family" to "Familje",
            "rizq" to "Rizq / Furnizim",
            "forgiveness" to "Pendim / Falje",
            "hope_trust" to "Shpresë & Mbështetje",
            "ramadan" to "Ramazan",
            "hajj_umrah" to "Haxh & Umre"
        )
    }

    var selectedCategory by remember { mutableStateOf("morning") }
    var searchQuery by remember { mutableStateOf("") }
    var expandedDuaId by remember { mutableStateOf<String?>(null) }

    val displayedDuas = remember(selectedCategory, searchQuery) {
        if (searchQuery.isNotBlank()) {
            viewModel.duaRepository.searchDuas(searchQuery)
        } else {
            viewModel.duaRepository.getDuasByCategory(selectedCategory)
        }
    }

    Scaffold(
        topBar = {
            Column {
                MoreScreenHeader(title = "Duat & Lutjet Ditore", onBack = onBack)

                // Search field
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Kërko dua nga titulli, kuptimi, burimi...", fontSize = 13.sp) },
                    leadingIcon = { Icon(imageVector = Icons.Default.Search, contentDescription = "Kërko", modifier = Modifier.size(18.dp)) },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { searchQuery = "" }) {
                                Icon(imageVector = Icons.Default.Close, contentDescription = "Pastro", modifier = Modifier.size(18.dp))
                            }
                        }
                    },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surface
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp)
                        .testTag("dua_search_input")
                )
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(MaterialTheme.colorScheme.background)
        ) {
            // Category list selector row (Only show when there is no active overall search query)
            if (searchQuery.isEmpty()) {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    items(categories) { (catId, catLabel) ->
                        val isSelected = (selectedCategory == catId)
                        FilterChip(
                            selected = isSelected,
                            onClick = { selectedCategory = catId },
                            label = { Text(catLabel) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        )
                    }
                }
            }

            LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                // Highlight daily dua first if not searching
                if (searchQuery.isEmpty() && dailyDua != null) {
                    item {
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.2f)),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.05f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("Lutja e Ditës", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                                    Icon(imageVector = Icons.Default.Star, contentDescription = null, tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(16.dp))
                                }
                                Text(text = dailyDua!!.title, fontSize = 16.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(vertical = 4.dp))
                                Text(text = dailyDua!!.arabic, fontSize = 18.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.secondary, textAlign = TextAlign.End, modifier = Modifier.fillMaxWidth())
                                Text(text = dailyDua!!.translation, fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 4.dp))
                            }
                        }
                    }
                }

                if (displayedDuas.isEmpty()) {
                    item {
                        Box(modifier = Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                            Text("Nuk u gjet asnjë lutje.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }

                items(displayedDuas) { dua ->
                    val isFavorite = favorites.any { it.id == dua.id }
                    val isBookmarked = bookmarks.any { it.type == "dua" && it.referenceId == dua.id }
                    val isExpanded = expandedDuaId == dua.id

                    Card(
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { expandedDuaId = if (isExpanded) null else dua.id }
                            .testTag("dua_item_card_${dua.id}")
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = dua.title,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.weight(1f)
                                )
                                Row {
                                    IconButton(onClick = { viewModel.toggleFavorite(dua.id, "dua", dua.title, dua.translation) }) {
                                        Icon(
                                            imageVector = if (isFavorite) Icons.Default.Star else Icons.Default.StarBorder,
                                            contentDescription = "Favorite",
                                            tint = if (isFavorite) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    IconButton(onClick = { viewModel.toggleBookmark("dua", dua.id, dua.title, dua.translation) }) {
                                        Icon(
                                            imageVector = if (isBookmarked) Icons.Default.Bookmark else Icons.Default.BookmarkBorder,
                                            contentDescription = "Bookmark",
                                            tint = if (isBookmarked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = dua.arabic,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.secondary,
                                textAlign = TextAlign.End,
                                modifier = Modifier.fillMaxWidth()
                            )

                            if (isExpanded) {
                                Spacer(modifier = Modifier.height(10.dp))
                                if (dua.transliteration.isNotEmpty()) {
                                    Text(
                                        text = dua.transliteration,
                                        fontSize = 12.sp,
                                        color = MaterialTheme.colorScheme.secondary.copy(alpha = 0.75f),
                                        modifier = Modifier.padding(bottom = 6.dp)
                                    )
                                }
                                Text(
                                    text = dua.translation,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    lineHeight = 18.sp
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Divider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                                Spacer(modifier = Modifier.height(4.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("Burimi: ${dua.source}", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f))
                                    TextButton(
                                        onClick = {
                                            clipboardManager.setText(AnnotatedString("${dua.title}\n\n${dua.arabic}\n\n${dua.translation}\n\n[Marrë nga: ${dua.source}]"))
                                            Toast.makeText(context, "Dua u kopjua në clipboard!", Toast.LENGTH_SHORT).show()
                                        }
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(imageVector = Icons.Default.Share, contentDescription = null, modifier = Modifier.size(12.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("Kopjo", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                            } else {
                                Text(
                                    text = if (dua.translation.length > 80) "${dua.translation.take(80)}..." else dua.translation,
                                    fontSize = 13.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

// 3. Hadith View list
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HaditheListView(viewModel: AppViewModel, onBack: () -> Unit) {
    val clipboardManager = LocalClipboardManager.current
    val context = LocalContext.current

    val bookmarks by viewModel.allBookmarks.collectAsState(initial = emptyList())
    val favorites by viewModel.allFavorites.collectAsState(initial = emptyList())
    val dailyHadith by viewModel.dailyHadith.collectAsState()

    val categories = remember {
        listOf(
            "faith" to "Besimi",
            "prayer" to "Namazi",
            "character" to "Morali",
            "knowledge" to "Dija",
            "family" to "Familja",
            "charity" to "Sadakaja",
            "patience" to "Durimi",
            "ramadan" to "Ramazani",
            "brotherhood" to "Vllazëria",
            "manners" to "Sjellja"
        )
    }

    var selectedCategory by remember { mutableStateOf("faith") }
    var searchQuery by remember { mutableStateOf("") }
    var expandedHadithId by remember { mutableStateOf<String?>(null) }

    val displayedHadiths = remember(selectedCategory, searchQuery) {
        if (searchQuery.isNotBlank()) {
            viewModel.legacyHadithRepository.searchHadiths(searchQuery)
        } else {
            viewModel.legacyHadithRepository.getHadithsByCategory(selectedCategory)
        }
    }

    Scaffold(
        topBar = {
            Column {
                MoreScreenHeader(title = "Këshillat e Pejgamberit", onBack = onBack)

                // Search field
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Kërko hadithe sipas fjalëve ose njeriut...", fontSize = 13.sp) },
                    leadingIcon = { Icon(imageVector = Icons.Default.Search, contentDescription = "Kërko", modifier = Modifier.size(18.dp)) },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { searchQuery = "" }) {
                                Icon(imageVector = Icons.Default.Close, contentDescription = "Pastro", modifier = Modifier.size(18.dp))
                            }
                        }
                    },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surface
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp)
                        .testTag("hadith_search_input")
                )
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(MaterialTheme.colorScheme.background)
        ) {
            // Category selector row
            if (searchQuery.isEmpty()) {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    items(categories) { (catId, catLabel) ->
                        val isSelected = (selectedCategory == catId)
                        FilterChip(
                            selected = isSelected,
                            onClick = { selectedCategory = catId },
                            label = { Text(catLabel) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        )
                    }
                }
            }

            LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                // Highlight daily hadith
                if (searchQuery.isEmpty() && dailyHadith != null) {
                    item {
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.2f)),
                            colors = CardDefaults.cardColors(containerColor = androidx.compose.ui.graphics.Color.Transparent),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            com.example.ui.components.ParchmentBackground(useSecondTexture = true) {
                                Column(modifier = Modifier.padding(16.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text("Hadithi i Ditës", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                                        Icon(imageVector = Icons.Default.Campaign, contentDescription = null, tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(18.dp))
                                    }
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(text = dailyHadith!!.translation, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface)
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(text = "Transmeton: ${dailyHadith!!.narrator} / Burimi: ${dailyHadith!!.source}", fontSize = 10.sp, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }

                if (displayedHadiths.isEmpty()) {
                    item {
                        Box(modifier = Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                            Text("Nuk u gjet asnjë hadith.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }

                items(displayedHadiths) { hadith ->
                    val isFavorite = favorites.any { it.id == hadith.id }
                    val isBookmarked = bookmarks.any { it.type == "hadith" && it.referenceId == hadith.id }
                    val isExpanded = expandedHadithId == hadith.id

                    Card(
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { expandedHadithId = if (isExpanded) null else hadith.id }
                            .testTag("hadith_item_card_${hadith.id}")
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Transmeton: ${hadith.narrator}",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.weight(1f)
                                )
                                Row {
                                    IconButton(onClick = { viewModel.toggleFavorite(hadith.id, "hadith", "Hadith nga ${hadith.narrator}", hadith.translation) }) {
                                        Icon(
                                            imageVector = if (isFavorite) Icons.Default.Star else Icons.Default.StarBorder,
                                            contentDescription = "Favorite",
                                            tint = if (isFavorite) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    IconButton(onClick = { viewModel.toggleBookmark("hadith", hadith.id, "Hadith nga ${hadith.narrator}", hadith.translation) }) {
                                        Icon(
                                            imageVector = if (isBookmarked) Icons.Default.Bookmark else Icons.Default.BookmarkBorder,
                                            contentDescription = "Bookmark",
                                            tint = if (isBookmarked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(4.dp))
                            
                            if (hadith.text.isNotEmpty()) {
                                Text(
                                    text = hadith.text,
                                    fontSize = 17.sp,
                                    lineHeight = 22.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.secondary,
                                    textAlign = TextAlign.End,
                                    modifier = Modifier.fillMaxWidth().padding(bottom = 6.dp)
                                )
                            }

                            Text(
                                text = if (isExpanded) hadith.translation else (if (hadith.translation.length > 100) "${hadith.translation.take(100)}..." else hadith.translation),
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onSurface,
                                lineHeight = 19.sp
                            )

                            if (isExpanded) {
                                Spacer(modifier = Modifier.height(8.dp))
                                Divider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                                Spacer(modifier = Modifier.height(6.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Burimi: ${hadith.source} (${hadith.reference})",
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.60f)
                                    )
                                    TextButton(
                                        onClick = {
                                            clipboardManager.setText(AnnotatedString("${hadith.text}\n\n[Shpjegimi në shqip]: ${hadith.translation}\n\n[Narrator: ${hadith.narrator}, Burimi: ${hadith.source} - ${hadith.reference}]"))
                                            Toast.makeText(context, "Hadithi u kopjua me referencë!", Toast.LENGTH_SHORT).show()
                                        }
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(imageVector = Icons.Default.Share, contentDescription = null, modifier = Modifier.size(12.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("Shto shpërndarje", fontSize = 11.sp)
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
}

// 4. Config settings offsets adjustments
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CilesimetView(viewModel: AppViewModel, onBack: () -> Unit) {
    val context = LocalContext.current
    val regionName by viewModel.currentRegionName.collectAsState()

    var manualOffsetSabah by remember { mutableStateOf(0f) }
    var manualOffsetDhuhr by remember { mutableStateOf(0f) }
    var manualOffsetAsr by remember { mutableStateOf(0f) }

    Scaffold(
        topBar = {
            MoreScreenHeader(title = "Korrigjimet e Takvimit", onBack = onBack)
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .background(MaterialTheme.colorScheme.background)
                .padding(16.dp)
        ) {
            Text(
                text = "Rregullimet e Minutave",
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Mund të ndryshoni manualisht minutat për të përputhur takvimin me xhamitë tuaja lokale.",
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.65f)
            )
            Spacer(modifier = Modifier.height(16.dp))

            // Sabah Slider offset control
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier.padding(vertical = 6.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(text = "Sabahu / Imsaku offset: ${manualOffsetSabah.toInt()} minuta", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    Slider(
                        value = manualOffsetSabah,
                        onValueChange = { manualOffsetSabah = it },
                        valueRange = -10f..10f
                    )
                }
            }

            // Dhuhr Slider offset control
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier.padding(vertical = 6.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(text = "Dreka offset: ${manualOffsetDhuhr.toInt()} minuta", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    Slider(
                        value = manualOffsetDhuhr,
                        onValueChange = { manualOffsetDhuhr = it },
                        valueRange = -10f..10f
                    )
                }
            }

            // Asr Slider offset control
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier.padding(vertical = 6.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(text = "Ikindia offset: ${manualOffsetAsr.toInt()} minuta", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    Slider(
                        value = manualOffsetAsr,
                        onValueChange = { manualOffsetAsr = it },
                        valueRange = -10f..10f
                    )
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            Text(
                text = "Cilësimet e Njoftimeve të Mençura",
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Konfiguroni kohën dërgesës, aloritmimin, tingullin dhe prioritet për çdo kategori njoftimi.",
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.65f)
            )
            Spacer(modifier = Modifier.height(12.dp))

            val notifSettingsManager = remember { com.example.data.notifications.NotificationSettingsManager(context) }
            
            NotificationConfigCard(
                type = com.example.data.notifications.NotificationSettingsManager.TYPE_PRAYER,
                titleName = "Njoftimet e Namazit",
                icon = Icons.Default.Notifications,
                manager = notifSettingsManager
            )

            NotificationConfigCard(
                type = com.example.data.notifications.NotificationSettingsManager.TYPE_AYAH,
                titleName = "Ajeti i Ditës",
                icon = Icons.Default.Star,
                manager = notifSettingsManager
            )

            NotificationConfigCard(
                type = com.example.data.notifications.NotificationSettingsManager.TYPE_HADITH,
                titleName = "Hadithi i Ditës",
                icon = Icons.Default.Info,
                manager = notifSettingsManager
            )

            NotificationConfigCard(
                type = com.example.data.notifications.NotificationSettingsManager.TYPE_DHIKR,
                titleName = "Dhikri i Ditës",
                icon = Icons.Default.Favorite,
                manager = notifSettingsManager
            )

            NotificationConfigCard(
                type = com.example.data.notifications.NotificationSettingsManager.TYPE_RAMADAN,
                titleName = "Përkujtimet e Ramazanit",
                icon = Icons.Default.DateRange,
                manager = notifSettingsManager
            )

            NotificationConfigCard(
                type = com.example.data.notifications.NotificationSettingsManager.TYPE_EVENTS,
                titleName = "Ngjarjet & Festat Islame",
                icon = Icons.Default.Lock,
                manager = notifSettingsManager
            )

            NotificationConfigCard(
                type = com.example.data.notifications.NotificationSettingsManager.TYPE_FRIDAY,
                titleName = "Përkujtimet e së Premtes",
                icon = Icons.Default.Home,
                manager = notifSettingsManager
            )

            Spacer(modifier = Modifier.height(24.dp))

            Button(
                onClick = {
                    Toast.makeText(context, "Ndryshimet u ruajtën me sukses dhe u aplikuan!", Toast.LENGTH_SHORT).show()
                },
                modifier = Modifier.fillMaxWidth().testTag("save_settings_button")
            ) {
                Text("Ruaj Ndryshimet", fontWeight = FontWeight.Bold)
            }
        }
    }
}

// 5. Statistics View
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StatistikaView(viewModel: AppViewModel, onBack: () -> Unit) {
    val bookmarks by viewModel.allBookmarks.collectAsState(initial = emptyList())
    val favorites by viewModel.allFavorites.collectAsState(initial = emptyList())
    val dhikrSessions by viewModel.dhikrSessions.collectAsState(initial = emptyList())

    val totalDhikrCounts = dhikrSessions.sumOf { it.count }

    Scaffold(
        topBar = {
            MoreScreenHeader(title = "Historiku & Statistikat", onBack = onBack)
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(MaterialTheme.colorScheme.background)
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                imageVector = Icons.Default.Star,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.secondary,
                modifier = Modifier.size(60.dp)
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "Arritjet e Leximit",
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
            Spacer(modifier = Modifier.height(24.dp))

            // Progress stats container cards
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Card(
                    modifier = Modifier.weight(1f),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(modifier = Modifier.padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(text = "Bookmarks", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f))
                        Text(text = bookmarks.size.toString(), fontSize = 28.sp, fontWeight = FontWeight.Black, color = MaterialTheme.colorScheme.primary)
                    }
                }

                Card(
                    modifier = Modifier.weight(1f),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(modifier = Modifier.padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(text = "Favoritet", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f))
                        Text(text = favorites.size.toString(), fontSize = 28.sp, fontWeight = FontWeight.Black, color = MaterialTheme.colorScheme.primary)
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(text = "Tërësia e Dhikrave të Lexuara", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f))
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(text = totalDhikrCounts.toString(), fontSize = 36.sp, fontWeight = FontWeight.Black, color = MaterialTheme.colorScheme.secondary, fontFamily = FontFamily.Monospace)
                }
            }
        }
    }
}

// 5. Smart Notification Settings Config Card Component
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NotificationConfigCard(
    type: String,
    titleName: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    manager: com.example.data.notifications.NotificationSettingsManager
) {
    val context = LocalContext.current
    var config by remember { mutableStateOf(manager.getConfig(type)) }
    var expanded by remember { mutableStateOf(false) }

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
            .testTag("notif_card_$type")
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(
                    imageVector = icon, 
                    contentDescription = null, 
                    tint = MaterialTheme.colorScheme.primary, 
                    modifier = Modifier.size(24.dp)
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(text = titleName, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                    if (config.enabled && type != "prayer") {
                        Text(
                            text = "Ora e dërgimit: ${config.time}", 
                            fontSize = 11.sp, 
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                        )
                    }
                }
                Switch(
                    checked = config.enabled,
                    onCheckedChange = { isChecked ->
                        val newConf = config.copy(enabled = isChecked)
                        config = newConf
                        manager.setConfig(type, newConf)
                        try {
                            com.example.data.notifications.AppNotificationScheduler(context).scheduleTodayAlarms()
                        } catch (e: Exception) {
                            e.printStackTrace()
                        }
                    },
                    modifier = Modifier.testTag("switch_notif_$type")
                )
                IconButton(onClick = { expanded = !expanded }) {
                    Icon(
                        imageVector = if (expanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                        contentDescription = "Detajet"
                    )
                }
            }

            AnimatedVisibility(visible = expanded && config.enabled) {
                Column(modifier = Modifier.padding(top = 12.dp)) {
                    HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                    
                    // Time config (dynamic prayers skipped)
                    if (type != com.example.data.notifications.NotificationSettingsManager.TYPE_PRAYER) {
                        var textTime by remember { mutableStateOf(config.time) }
                        OutlinedTextField(
                            value = textTime,
                            onValueChange = { input ->
                                if (input.length <= 5) {
                                    textTime = input
                                    if (input.matches(Regex("^(0[0-9]|1[0-9]|2[0-3]):[0-5][0-9]$"))) {
                                        val newConf = config.copy(time = input)
                                        config = newConf
                                        manager.setConfig(type, newConf)
                                    }
                                }
                            },
                            label = { Text("Ora (HH:mm)", fontSize = 11.sp) },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("time_input_$type")
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                    }

                    // Sound Toggle
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Tingulli i njoftimit", fontSize = 13.sp)
                        Switch(
                            checked = config.sound,
                            onCheckedChange = { isSecured ->
                                val newConf = config.copy(sound = isSecured)
                                config = newConf
                                manager.setConfig(type, newConf)
                            },
                            modifier = Modifier.testTag("sound_switch_$type")
                        )
                    }

                    // Vibration Toggle
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Vibrimi", fontSize = 13.sp)
                        Switch(
                            checked = config.vibration,
                            onCheckedChange = { isSecured ->
                                val newConf = config.copy(vibration = isSecured)
                                config = newConf
                                manager.setConfig(type, newConf)
                            },
                            modifier = Modifier.testTag("vibe_switch_$type")
                        )
                    }

                    // Priority Toggle
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Prioriteti i lartë", fontSize = 13.sp)
                        Switch(
                            checked = config.priority == com.example.data.notifications.NotificationPriority.HIGH,
                            onCheckedChange = { isHigh ->
                                val newConf = config.copy(
                                    priority = if (isHigh) com.example.data.notifications.NotificationPriority.HIGH else com.example.data.notifications.NotificationPriority.DEFAULT
                                )
                                config = newConf
                                manager.setConfig(type, newConf)
                                try {
                                    com.example.data.notifications.AppNotificationScheduler(context).scheduleTodayAlarms()
                                } catch (e: Exception) {
                                    e.printStackTrace()
                                }
                            },
                            modifier = Modifier.testTag("priority_switch_$type")
                        )
                    }

                    if (type == com.example.data.notifications.NotificationSettingsManager.TYPE_PRAYER) {
                        HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                        Text(
                            text = "Zgjidhni namazet për njoftim:",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(bottom = 6.dp)
                        )

                        val prayersList = listOf("Fajr", "Dhuhr", "Asr", "Maghrib", "Isha")
                        prayersList.forEach { prayerName ->
                            var pEnabled by remember { mutableStateOf(manager.isPrayerEnabled(prayerName)) }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(text = "Namazi i $prayerName", fontSize = 13.sp)
                                Switch(
                                    checked = pEnabled,
                                    onCheckedChange = { isChecked ->
                                        pEnabled = isChecked
                                        manager.setPrayerEnabled(prayerName, isChecked)
                                        try {
                                            com.example.data.notifications.AppNotificationScheduler(context).scheduleTodayAlarms()
                                        } catch (e: Exception) {
                                            e.printStackTrace()
                                        }
                                    },
                                    modifier = Modifier.testTag("switch_prayer_$prayerName")
                                )
                            }
                        }

                        HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                        Text(
                            text = "Tingulli i njoftimit për namazet:",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(bottom = 6.dp)
                        )

                        Column(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 6.dp)
                            ) {
                                RadioButton(
                                    selected = true,
                                    onClick = {
                                        manager.setPrayerSoundOption("system")
                                    }
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Column {
                                    Text("Tingulli i parazgjedhur i sistemit", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                                    Text("Njoftimet e namazit luajnë tingullin standard të njoftimeve të pajisjes.", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

// 6. In-App Notification Center: View History Logs Screen
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NjoftimeHistoryView(
    viewModel: AppViewModel,
    onBack: () -> Unit
) {
    val history by viewModel.notificationHistory.collectAsState(initial = emptyList())

    Scaffold(
        topBar = {
            MoreScreenHeader(
                title = "Qendra e Njoftimeve",
                onBack = onBack,
                actions = {
                    if (history.isNotEmpty()) {
                        IconButton(onClick = { viewModel.clearNotificationHistory() }, modifier = Modifier.testTag("clear_history_button")) {
                            Icon(imageVector = Icons.Default.Delete, contentDescription = "Fshij të gjitha", tint = Color.White)
                        }
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(MaterialTheme.colorScheme.background)
        ) {
            if (history.isEmpty()) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(32.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(72.dp)
                            .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f), RoundedCornerShape(36.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Notifications, 
                            contentDescription = null, 
                            tint = MaterialTheme.colorScheme.primary, 
                            modifier = Modifier.size(36.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(20.dp))
                    Text(
                        text = "Shtrati i Njoftimeve është i zbrazët", 
                        fontSize = 16.sp, 
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Këtu do të gjeni historikun e ajeteve ditore, kohëve të namazit dhe njoftimeve tjera kur ato të dërgohen.",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.55f),
                        textAlign = TextAlign.Center
                    )
                }
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(history) { notif ->
                        val itemIcon = when (notif.type) {
                            "prayer" -> Icons.Default.Notifications
                            "ayah" -> Icons.Default.Star
                            "hadith" -> Icons.Default.Info
                            "dhikr" -> Icons.Default.Favorite
                            "ramadan" -> Icons.Default.DateRange
                            else -> Icons.Default.Home
                        }

                        val itemColor = when (notif.type) {
                            "prayer" -> MaterialTheme.colorScheme.primary
                            "ayah" -> MaterialTheme.colorScheme.secondary
                            "hadith" -> MaterialTheme.colorScheme.tertiary
                            "dhikr" -> MaterialTheme.colorScheme.error
                            "ramadan" -> MaterialTheme.colorScheme.primary
                            else -> MaterialTheme.colorScheme.outline
                        }

                        Card(
                            colors = CardDefaults.cardColors(
                                containerColor = if (notif.isRead) MaterialTheme.colorScheme.surface 
                                                else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    if (!notif.isRead) {
                                        viewModel.markNotificationAsRead(notif.id)
                                    }
                                }
                                .testTag("notification_history_item_${notif.id}")
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.Top
                            ) {
                                Icon(
                                    imageVector = itemIcon,
                                    contentDescription = null,
                                    tint = itemColor,
                                    modifier = Modifier.size(24.dp)
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = notif.title, 
                                            fontSize = 13.sp, 
                                            fontWeight = if (notif.isRead) FontWeight.Bold else FontWeight.Black,
                                            modifier = Modifier.weight(1f)
                                        )
                                        if (!notif.isRead) {
                                            Box(
                                                modifier = Modifier
                                                    .size(8.dp)
                                                    .background(MaterialTheme.colorScheme.error, RoundedCornerShape(4.dp))
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = notif.message, 
                                        fontSize = 12.sp, 
                                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
                                    )
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(
                                        text = SimpleDateFormat("dd MMM, HH:mm", Locale("sq")).format(Date(notif.timestamp)), 
                                        fontSize = 10.sp, 
                                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f)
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
