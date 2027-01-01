package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.compose.animation.*
import androidx.compose.animation.core.spring
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.models.AyahItem
import com.example.ui.components.MosqueHeader
import com.example.ui.components.ParchmentBackground
import com.example.ui.theme.Shapes
import com.example.ui.viewmodels.AppViewModel
import com.example.ui.viewmodels.QuranReaderViewModel
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class, androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
fun QuranReaderScreen(
    surahNumber: Int,
    startingVerseNumber: Int = 1,
    appViewModel: AppViewModel,
    onNavigateBack: () -> Unit,
    onNavigateToStudyMode: (Int, Int) -> Unit = { _, _ -> },
    onNavigateToWordLearning: (Int, Int) -> Unit = { _, _ -> },
    onNavigateToMushaf: () -> Unit = {},
    modifier: Modifier = Modifier,
    readerViewModel: QuranReaderViewModel = viewModel()
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val scrollState = rememberLazyListState()

    val uiState by readerViewModel.uiState.collectAsState()

    // Initialize reader
    LaunchedEffect(surahNumber, startingVerseNumber) {
        readerViewModel.loadSurah(surahNumber, startingVerseNumber)
    }

    // Scroll to starting verse if requested
    LaunchedEffect(startingVerseNumber, uiState.ayahs) {
        if (startingVerseNumber > 1 && uiState.ayahs.isNotEmpty()) {
            val targetIdx = (startingVerseNumber - 1).coerceIn(0, uiState.ayahs.lastIndex)
            coroutineScope.launch {
                scrollState.scrollToItem(targetIdx)
            }
        }
    }

    // Observe scroll position for reading progress auto-save
    LaunchedEffect(scrollState.firstVisibleItemIndex) {
        if (uiState.ayahs.isNotEmpty()) {
            val currentVerseNum = scrollState.firstVisibleItemIndex + 1
            readerViewModel.onVerseScrolled(currentVerseNum, scrollState.firstVisibleItemScrollOffset)
        }
    }

    var showTopSettingsPanel by remember { mutableStateOf(false) }
    var showJumpToAyahDialog by remember { mutableStateOf(false) }
    var selectedActionAyah by remember { mutableStateOf<AyahItem?>(null) }
    var showShareCardDialog by remember { mutableStateOf(false) }
    var showShareToCommunityAyah by remember { mutableStateOf<AyahItem?>(null) }
    var isPublishingToCommunity by remember { mutableStateOf(false) }

    val isAmoled = uiState.isAmoledMode
    val readerBackground = if (isAmoled) Color.Black else Color.Transparent
    val cardBackground = if (isAmoled) Color(0xFF121212) else MaterialTheme.colorScheme.surface.copy(alpha = 0.85f)
    val onSurfaceColor = if (isAmoled) Color.White else LocalContentColor.current

    ParchmentBackground(modifier = modifier, useSecondTexture = false) {
        Scaffold(
            containerColor = Color.Transparent,
            topBar = {
            MosqueHeader(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(95.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 8.dp)
                        .padding(top = 16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onNavigateBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Prapa",
                            tint = Color.White
                        )
                    }

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clickable { showJumpToAyahDialog = true },
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = uiState.surahMeta?.albanianName ?: "Sureja $surahNumber",
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                        Text(
                            text = "${uiState.surahMeta?.meaning ?: ""} • ${uiState.surahMeta?.verses ?: 0} Ajete (Kërce ▾)",
                            fontSize = 11.sp,
                            color = Color.White.copy(alpha = 0.85f)
                        )
                    }

                    // Toggle Favorite Surah
                    IconButton(onClick = { readerViewModel.toggleFavoriteSurah() }) {
                        Icon(
                            imageVector = if (uiState.isFavoriteSurah) Icons.Default.Favorite else Icons.Outlined.FavoriteBorder,
                            contentDescription = "Favorit",
                            tint = if (uiState.isFavoriteSurah) Color(0xFFFF6B6B) else Color.White
                        )
                    }

                    // Open Study Mode (Tafsir & Asbab)
                    IconButton(
                        onClick = {
                            val currentVerse = scrollState.firstVisibleItemIndex + 1
                            onNavigateToStudyMode(surahNumber, currentVerse)
                        },
                        modifier = Modifier.testTag("open_study_mode_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.MenuBook,
                            contentDescription = "Modi i Studimit (Tefsir)",
                            tint = Color(0xFFFFD700)
                        )
                    }

                    // Open Word-by-Word Learning Mode
                    IconButton(
                        onClick = {
                            val currentVerse = scrollState.firstVisibleItemIndex + 1
                            onNavigateToWordLearning(surahNumber, currentVerse)
                        },
                        modifier = Modifier.testTag("open_word_learning_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Translate,
                            contentDescription = "Mësimi Fjalë-për-Fjalë",
                            tint = Color(0xFF81C784)
                        )
                    }

                    // Formatting Settings
                    IconButton(onClick = { showTopSettingsPanel = !showTopSettingsPanel }) {
                        Icon(
                            imageVector = Icons.Default.Tune,
                            contentDescription = "Formatimi",
                            tint = if (showTopSettingsPanel) Color(0xFFD4AF37) else Color.White
                        )
                    }
                }
            }
        },
        bottomBar = {
            // Navigation Bar for Previous / Next Surah
            Surface(
                modifier = Modifier.fillMaxWidth(),
                tonalElevation = 8.dp,
                color = cardBackground
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(
                        onClick = { readerViewModel.navigatePreviousSurah() },
                        enabled = uiState.surahNumber > 1
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.ChevronLeft, contentDescription = null)
                            Text("Sureja e Kaluar")
                        }
                    }

                    Text(
                        text = "Sura ${uiState.surahNumber} / ${uiState.totalSurahsCount}",
                        style = MaterialTheme.typography.labelSmall,
                        color = onSurfaceColor.copy(alpha = 0.6f)
                    )

                    TextButton(
                        onClick = { readerViewModel.navigateNextSurah() },
                        enabled = uiState.surahNumber < 114
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("Sureja e Ardhshme")
                            Icon(Icons.Default.ChevronRight, contentDescription = null)
                        }
                    }
                }
            }
        },
        modifier = Modifier
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(readerBackground)
        ) {
            // Expandable settings drawer
            AnimatedVisibility(
                visible = showTopSettingsPanel,
                enter = expandVertically(animationSpec = spring()),
                exit = shrinkVertically(animationSpec = spring())
            ) {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    shape = Shapes.medium,
                    colors = CardDefaults.cardColors(containerColor = cardBackground)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            "Cilësimet e Leximit",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = onSurfaceColor
                        )

                        // Reading Mode chips
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            val modes = listOf(
                                "Normal" to "default",
                                "Fokus Arabisht" to "arabic_focus",
                                "Fokus Shqip" to "translation_focus"
                            )
                            modes.forEach { (label, value) ->
                                FilterChip(
                                    selected = uiState.readingMode == value,
                                    onClick = { readerViewModel.setReadingMode(value) },
                                    label = { Text(label, fontSize = 11.sp) }
                                )
                            }
                        }

                        // Translation selector (QUL) — only cleared resources are listed
                        Text("Përkthimi:", style = MaterialTheme.typography.labelSmall, color = onSurfaceColor)
                        if (uiState.availableTranslations.isEmpty()) {
                            Text(
                                "Përkthimet nuk janë të disponueshme: licenca e burimeve QUL nuk është konfirmuar (NOT CLEARED).",
                                fontSize = 10.sp,
                                color = onSurfaceColor
                            )
                        } else {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                uiState.availableTranslations.forEach { (id, name) ->
                                    FilterChip(
                                        selected = uiState.selectedTranslationId == id,
                                        onClick = { readerViewModel.setTranslation(id) },
                                        label = { Text(name, fontSize = 10.sp) }
                                    )
                                }
                            }
                        }

                        // Word-by-word toggle
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                if (uiState.isWordByWordAvailable) "Fjalë-për-fjalë (QUL)" else "Fjalë-për-fjalë (QUL — e bllokuar)",
                                style = MaterialTheme.typography.labelSmall,
                                color = onSurfaceColor,
                                modifier = Modifier.weight(1f)
                            )
                            Switch(
                                checked = uiState.wordByWordEnabled && uiState.isWordByWordAvailable,
                                onCheckedChange = { readerViewModel.toggleWordByWord() },
                                enabled = uiState.isWordByWordAvailable
                            )
                        }

                        // Sliders
                        Column {
                            Text("Madhësia e tekstit Arab: ${uiState.arabicFontSize.toInt()}sp", style = MaterialTheme.typography.labelSmall, color = onSurfaceColor)
                            Slider(
                                value = uiState.arabicFontSize,
                                onValueChange = { readerViewModel.setArabicFontSize(it) },
                                valueRange = 18f..38f
                            )
                        }

                        Column {
                            Text("Madhësia e përkthimit Shqip: ${uiState.albanianFontSize.toInt()}sp", style = MaterialTheme.typography.labelSmall, color = onSurfaceColor)
                            Slider(
                                value = uiState.albanianFontSize,
                                onValueChange = { readerViewModel.setAlbanianFontSize(it) },
                                valueRange = 12f..26f
                            )
                        }

                        // Switches
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("AMOLED Pitch-Black Mode", style = MaterialTheme.typography.labelMedium, color = onSurfaceColor)
                            Switch(
                                checked = uiState.isAmoledMode,
                                onCheckedChange = { readerViewModel.toggleAmoledMode() }
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Shfaq Përkthimin", style = MaterialTheme.typography.labelMedium, color = onSurfaceColor)
                            Switch(
                                checked = uiState.isTranslationEnabled,
                                onCheckedChange = { readerViewModel.toggleTranslation() }
                            )
                        }
                    }
                }
            }

            // Bismillah Calligraphy (All Surahs except At-Tawbah 9)
            if (uiState.surahNumber != 9) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 14.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "بِسْمِ اللَّهِ الرَّحْمَٰنِ الرَّحِيمِ",
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.secondary,
                        textAlign = TextAlign.Center
                    )
                }
            }

            if (uiState.isLoading) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            } else {
                // Audio controls (QUL)
                Row(
                    modifier = Modifier.fillMaxWidth().padding(8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val isPlaying by appViewModel.isPlayingAudio.collectAsState()
                    IconButton(onClick = { appViewModel.toggleQuranAudio() }) {
                        Icon(if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow, contentDescription = "Play/Pause")
                    }
                    IconButton(onClick = { appViewModel.playPreviousAyah() }) {
                        Icon(Icons.Default.SkipPrevious, contentDescription = "Previous")
                    }
                    IconButton(onClick = { appViewModel.playNextAyah() }) {
                        Icon(Icons.Default.SkipNext, contentDescription = "Next")
                    }
                    FilterChip(
                        selected = appViewModel.repeatAyah.collectAsState().value,
                        onClick = { appViewModel.toggleRepeatAyah() },
                        label = { Text("Përsërit", fontSize = 10.sp) }
                    )
                    Text(
                        text = appViewModel.selectedReciter.value.name,
                        fontSize = 10.sp,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(onClick = onNavigateToMushaf) {
                        Text("Mushaf", fontSize = 10.sp)
                    }
                }
                if (!uiState.isContentAvailable || uiState.ayahs.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = uiState.unavailableMessage
                                ?: com.example.data.licensing.QuranContentPolicy.UNAVAILABLE_MESSAGE,
                            style = MaterialTheme.typography.bodyMedium,
                            textAlign = TextAlign.Center
                        )
                    }
                } else {
                LazyColumn(
                    state = scrollState,
                    contentPadding = PaddingValues(bottom = 32.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                ) {
                    itemsIndexed(uiState.ayahs) { index, ayah ->
                        val isBookmarked = uiState.bookmarkedVerseNumbers.contains(ayah.verseNumber)
                        val isFavorite = uiState.favoriteVerseNumbers.contains(ayah.verseNumber)
                        val noteText = uiState.ayahNotes[ayah.verseNumber]

                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 6.dp)
                                .clip(Shapes.medium)
                                .combinedClickable(
                                    onLongClick = {
                                        selectedActionAyah = ayah
                                    },
                                    onClick = {
                                        selectedActionAyah = ayah
                                    }
                                )
                                .testTag("full_verse_card_${ayah.verseNumber}"),
                            colors = CardDefaults.cardColors(containerColor = cardBackground)
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                // Header row
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    // Custom Ayah Number badge
                                    Box(
                                        modifier = Modifier
                                            .size(30.dp)
                                            .background(
                                                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
                                                shape = RoundedCornerShape(15.dp)
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = ayah.verseNumber.toString(),
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }

                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        if (!noteText.isNull_or_blank_safe()) {
                                            IconButton(
                                                onClick = { readerViewModel.openNoteEditor(ayah) },
                                                modifier = Modifier.size(28.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.EditNote,
                                                    contentDescription = "Shënimi",
                                                    tint = MaterialTheme.colorScheme.secondary
                                                )
                                            }
                                        }

                                        IconButton(
                                            onClick = { readerViewModel.toggleBookmarkAyah(ayah) },
                                            modifier = Modifier.size(28.dp)
                                        ) {
                                            Icon(
                                                imageVector = if (isBookmarked) Icons.Default.Bookmark else Icons.Outlined.BookmarkBorder,
                                                contentDescription = "Bookmark",
                                                tint = MaterialTheme.colorScheme.primary
                                            )
                                        }

                                        IconButton(
                                            onClick = { readerViewModel.toggleFavoriteAyah(ayah) },
                                            modifier = Modifier.size(28.dp)
                                        ) {
                                            Icon(
                                                imageVector = if (isFavorite) Icons.Default.Favorite else Icons.Outlined.FavoriteBorder,
                                                contentDescription = "Favorit",
                                                tint = if (isFavorite) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary.copy(alpha = 0.6f)
                                            )
                                        }
                                    }
                                }

                                Spacer(modifier = Modifier.height(12.dp))

                                // Arabic scripture
                                if (uiState.readingMode != "translation_focus") {
                                    val arSize = if (uiState.readingMode == "arabic_focus") uiState.arabicFontSize + 4 else uiState.arabicFontSize
                                    Text(
                                        text = ayah.arabic,
                                        fontSize = arSize.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = onSurfaceColor,
                                        textAlign = TextAlign.End,
                                        modifier = Modifier.fillMaxWidth(),
                                        lineHeight = (arSize * 1.5).sp
                                    )
                                    // Word-by-word (QUL)
                                    val words = uiState.wordByWord[ayah.verseNumber]
                                    if (uiState.wordByWordEnabled && !words.isNullOrEmpty()) {
                                        Spacer(modifier = Modifier.height(8.dp))
                                        androidx.compose.foundation.layout.FlowRow(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.End,
                                            verticalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            words.forEach { w ->
                                                Text(
                                                    text = w.text,
                                                    fontSize = ((arSize - 4).coerceAtLeast(12f)).sp,
                                                    color = onSurfaceColor.copy(alpha = 0.8f),
                                                    modifier = Modifier
                                                        .padding(horizontal = 4.dp, vertical = 2.dp)
                                                        .clickable { readerViewModel.selectWord(w) }
                                                )
                                            }
                                        }
                                    }
                                }

                                // Albanian translation
                                if (uiState.readingMode != "arabic_focus" && uiState.isTranslationEnabled) {
                                    if (uiState.readingMode != "translation_focus") {
                                        Spacer(modifier = Modifier.height(12.dp))
                                    }
                                    Text(
                                        text = ayah.translationSq,
                                        fontSize = uiState.albanianFontSize.sp,
                                        fontWeight = FontWeight.Normal,
                                        color = if (isAmoled) Color.LightGray else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.85f),
                                        textAlign = TextAlign.Start,
                                        modifier = Modifier.fillMaxWidth(),
                                        lineHeight = (uiState.albanianFontSize * 1.5).sp
                                    )
                                    // Tafsir access (QUL As-Saadi)
                                    TextButton(onClick = { readerViewModel.loadTafsir(ayah.verseNumber) }) {
                                        Text("Tafsir (As-Saadi)", fontSize = 11.sp)
                                    }
                                }

                                // User note preview
                                if (!noteText.isNull_or_blank_safe()) {
                                    Spacer(modifier = Modifier.height(10.dp))
                                    Surface(
                                        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.5f),
                                        shape = Shapes.small,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(
                                            text = "Shënimi juaj: $noteText",
                                            style = MaterialTheme.typography.bodySmall,
                                            modifier = Modifier.padding(8.dp),
                                            color = MaterialTheme.colorScheme.onSecondaryContainer
                                        )
                                    }
                                }

                                // Footnotes
                                if (ayah.footnotes.isNotEmpty() && uiState.readingMode != "arabic_focus" && uiState.isTranslationEnabled) {
                                    Spacer(modifier = Modifier.height(12.dp))
                                    HorizontalDivider(
                                        color = if (isAmoled) Color.Gray.copy(alpha = 0.2f) else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f),
                                        thickness = 0.5.dp
                                    )
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        ayah.footnotes.forEachIndexed { fIdx, footnoteText ->
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .clickable { readerViewModel.showFootnote(ayah.verseNumber, footnoteText) },
                                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                verticalAlignment = Alignment.Top
                                            ) {
                                                Text(
                                                    text = "[${fIdx + 1}]",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    fontWeight = FontWeight.Bold,
                                                    color = MaterialTheme.colorScheme.primary
                                                )
                                                Text(
                                                    text = footnoteText,
                                                    style = MaterialTheme.typography.bodySmall.copy(
                                                        lineHeight = 16.sp,
                                                        fontStyle = FontStyle.Italic
                                                    ),
                                                    color = if (isAmoled) Color.Gray else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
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
        }
    }

    // ==========================================
    // ACTION SHEET DIALOG FOR AYAH
    // ==========================================
    selectedActionAyah?.let { ayah ->
        AlertDialog(
            onDismissRequest = { selectedActionAyah = null },
            title = {
                Text(
                    text = "${uiState.surahMeta?.albanianName ?: "Sureja"} • Ajeti ${ayah.verseNumber}",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = {
                            val clipManager = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                            val clip = ClipData.newPlainText("Scripture", "${ayah.arabic}\n\n${ayah.translationSq}\n[Sura ${uiState.surahNumber}, Ajeti ${ayah.verseNumber}]")
                            clipManager.setPrimaryClip(clip)
                            Toast.makeText(context, "Ajeti u kopjua!", Toast.LENGTH_SHORT).show()
                            selectedActionAyah = null
                        },
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                        shape = Shapes.medium
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.ContentCopy, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Kopjo Tekstin", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 13.sp)
                        }
                    }

                    Button(
                        onClick = {
                            readerViewModel.openNoteEditor(ayah)
                            selectedActionAyah = null
                        },
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
                        shape = Shapes.medium
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.EditNote, contentDescription = null, tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Shto / Redakto Shënim Personal", color = MaterialTheme.colorScheme.onSecondaryContainer, fontSize = 13.sp)
                        }
                    }

                    Button(
                        onClick = {
                            showShareCardDialog = true
                            selectedActionAyah = null
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("share_ayah_postcard_button"),
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                        shape = Shapes.medium
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Share, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Shpërndaj si Kartolinë", color = MaterialTheme.colorScheme.onPrimaryContainer, fontSize = 13.sp)
                        }
                    }

                }
            },
            confirmButton = {
                TextButton(onClick = { selectedActionAyah = null }) {
                    Text("Mbyll")
                }
            }
        )
    }


    // ==========================================
    // PERSONAL NOTE EDITOR DIALOG
    // ==========================================
    uiState.noteEditorAyah?.let { ayah ->
        AlertDialog(
            onDismissRequest = { readerViewModel.cancelNoteEditor() },
            title = {
                Text(
                    text = "Shënim mbi Ajetin ${ayah.verseNumber}",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = ayah.translationSq,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                    )
                    OutlinedTextField(
                        value = uiState.noteInputText,
                        onValueChange = { readerViewModel.updateNoteInputText(it) },
                        placeholder = { Text("Shkruani mendimet ose shënimet tuaja...") },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(140.dp),
                        shape = Shapes.medium
                    )
                }
            },
            confirmButton = {
                Button(onClick = { readerViewModel.saveNote() }) {
                    Text("Ruaj")
                }
            },
            dismissButton = {
                TextButton(onClick = { readerViewModel.cancelNoteEditor() }) {
                    Text("Anulo")
                }
            }
        )
    }

    // ==========================================
    // FOOTNOTE BOTTOMSHEET / DIALOG
    // ==========================================
    uiState.activeFootnoteText?.let { (verseNum, fnText) ->
        AlertDialog(
            onDismissRequest = { readerViewModel.dismissFootnote() },
            title = {
                Text("Sqarim i Ajetit $verseNum", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            },
            text = {
                Text(fnText, style = MaterialTheme.typography.bodyMedium, lineHeight = 20.sp)
            },
            confirmButton = {
                TextButton(onClick = { readerViewModel.dismissFootnote() }) {
                    Text("Kuptova")
                }
            }
        )
    }

    // ==========================================
    // JUMP TO AYAH DIALOG
    // ==========================================
    if (showJumpToAyahDialog) {
        var inputVerse by remember { mutableStateOf(uiState.currentVerseNumber.toString()) }
        AlertDialog(
            onDismissRequest = { showJumpToAyahDialog = false },
            title = { Text("Kërce te Ajeti", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Shkruaj numrin e ajetit (1 deri ${uiState.surahMeta?.verses ?: 1}):")
                    OutlinedTextField(
                        value = inputVerse,
                        onValueChange = { inputVerse = it },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        shape = Shapes.small
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val targetVerse = inputVerse.toIntOrNull()?.coerceIn(1, uiState.surahMeta?.verses ?: 1) ?: 1
                        coroutineScope.launch {
                            scrollState.scrollToItem((targetVerse - 1).coerceAtLeast(0))
                        }
                        showJumpToAyahDialog = false
                    }
                ) {
                    Text("Kërce")
                }
            },
            dismissButton = {
                TextButton(onClick = { showJumpToAyahDialog = false }) {
                    Text("Anulo")
                }
            }
        )
    }
    // Tafsir dialog (QUL As-Saadi)
    if (!uiState.tafsirText.isNullOrBlank()) {
        AlertDialog(
            onDismissRequest = { readerViewModel.clearTafsir() },
            title = { Text("Tafsir As-Saadi – Ajeti ${uiState.tafsirAyah ?: ""}") },
            text = { Text(uiState.tafsirText ?: "") },
            confirmButton = {
                TextButton(onClick = { readerViewModel.clearTafsir() }) {
                    Text("Mbyll")
                }
            }
        )
    }

    // Word selection dialog (QUL)
    if (uiState.selectedWord != null) {
        AlertDialog(
            onDismissRequest = { readerViewModel.selectWord(null) },
            title = { Text(uiState.selectedWord?.text ?: "") },
            text = { Text("Fjala arabe: ${uiState.selectedWord?.text ?: ""}\nSurah ${uiState.selectedWord?.surah ?: ""}, Ayah ${uiState.selectedWord?.ayah ?: ""}, Word ${uiState.selectedWord?.word ?: ""}") },
            confirmButton = {
                TextButton(onClick = { readerViewModel.selectWord(null) }) { Text("Mbyll") }
            }
        )
    }

    } // Close ParchmentBackground
}

private fun String?.isNull_or_blank_safe(): Boolean {
    return this == null || this.trim().isEmpty()
}
