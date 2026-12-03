package com.example.ui.screens

import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.models.QuizQuestion
import com.example.data.models.QuizType
import com.example.data.models.QuranWordItem
import com.example.data.models.RootExplorerItem
import com.example.ui.components.MosqueHeader
import com.example.ui.theme.Shapes
import com.example.ui.viewmodels.AppViewModel
import com.example.ui.viewmodels.WordLearningViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WordLearningScreen(
    surahNumber: Int = 1,
    verseNumber: Int = 1,
    appViewModel: AppViewModel,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: WordLearningViewModel = viewModel()
) {
    val uiState by viewModel.uiState.collectAsState()

    LaunchedEffect(surahNumber, verseNumber) {
        viewModel.loadSession(surahNumber, verseNumber)
    }

    Scaffold(
        topBar = {
            MosqueHeader(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(95.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = onNavigateBack,
                        modifier = Modifier.testTag("word_learning_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Kthehu",
                            tint = Color.White
                        )
                    }

                    Column(
                        modifier = Modifier.weight(1f),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "Mësimi Fjalë-për-Fjalë",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White.copy(alpha = 0.9f)
                        )
                        Text(
                            text = "${uiState.surahMeta?.albanianName ?: "Sure $surahNumber"} • Ajeti ${uiState.verseNumber}/${uiState.totalVersesInSurah}",
                            fontSize = 11.sp,
                            color = Color.White.copy(alpha = 0.8f)
                        )
                    }

                    IconButton(
                        onClick = { viewModel.setTab(4) },
                        modifier = Modifier.testTag("word_learning_stats_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Insights,
                            contentDescription = "Statistikat",
                            tint = Color.White
                        )
                    }
                }
            }
        },
        bottomBar = {
            // Main Tab Bar
            NavigationBar(
                containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.95f),
                tonalElevation = 8.dp
            ) {
                NavigationBarItem(
                    selected = uiState.activeTab == 0,
                    onClick = { viewModel.setTab(0) },
                    icon = { Icon(Icons.Default.MenuBook, contentDescription = "Inspector") },
                    label = { Text("Ajeti", fontSize = 10.sp) },
                    modifier = Modifier.testTag("tab_word_inspector")
                )
                NavigationBarItem(
                    selected = uiState.activeTab == 1,
                    onClick = { viewModel.setTab(1) },
                    icon = { Icon(Icons.Default.Style, contentDescription = "Flashcards") },
                    label = { Text("Kartat", fontSize = 10.sp) },
                    modifier = Modifier.testTag("tab_flashcards")
                )
                NavigationBarItem(
                    selected = uiState.activeTab == 2,
                    onClick = { viewModel.setTab(2) },
                    icon = { Icon(Icons.Default.Quiz, contentDescription = "Quiz") },
                    label = { Text("Kuiz", fontSize = 10.sp) },
                    modifier = Modifier.testTag("tab_quiz")
                )
                NavigationBarItem(
                    selected = uiState.activeTab == 3,
                    onClick = { viewModel.setTab(3) },
                    icon = { Icon(Icons.Default.AccountTree, contentDescription = "Roots") },
                    label = { Text("Rrënjët", fontSize = 10.sp) },
                    modifier = Modifier.testTag("tab_roots")
                )
                NavigationBarItem(
                    selected = uiState.activeTab == 4,
                    onClick = { viewModel.setTab(4) },
                    icon = { Icon(Icons.Default.EmojiEvents, contentDescription = "Stats") },
                    label = { Text("Progresi", fontSize = 10.sp) },
                    modifier = Modifier.testTag("tab_stats")
                )
            }
        },
        modifier = modifier
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            when (uiState.activeTab) {
                0 -> WordByWordInspectorTab(viewModel = viewModel)
                1 -> FlashcardsTab(viewModel = viewModel)
                2 -> PracticeQuizTab(viewModel = viewModel)
                3 -> VocabularyRootsTab(viewModel = viewModel)
                4 -> LearningStatsTab(viewModel = viewModel)
            }
        }

        // Word Detail Bottom Sheet
        if (uiState.isWordDetailBottomSheetOpen && uiState.selectedWord != null) {
            val word = uiState.selectedWord!!
            val isFav = uiState.wordFavorites.any { it.wordId == "${uiState.surahNumber}_${uiState.verseNumber}_${word.position}" }
            WordDetailBottomSheet(
                word = word,
                isFavorite = isFav,
                onDismiss = { viewModel.closeWordDetail() },
                onToggleFavorite = { viewModel.toggleWordFavorite(word) },
                onMarkStatus = { status -> viewModel.markWordStatus(word, status) }
            )
        }
    }
}

// -----------------------------------------------------------------------------
// TAB 0: WORD-BY-WORD AYAH INSPECTOR
// -----------------------------------------------------------------------------
@Composable
fun WordByWordInspectorTab(viewModel: WordLearningViewModel) {
    val uiState by viewModel.uiState.collectAsState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Spacer(modifier = Modifier.height(6.dp))

        // Ayah Navigation & Control Chips
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = { viewModel.previousAyah() }, enabled = uiState.verseNumber > 1) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Mëparshëm", modifier = Modifier.size(20.dp))
                }
                Text(
                    text = "Ajeti ${uiState.verseNumber} / ${uiState.totalVersesInSurah}",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold
                )
                IconButton(onClick = { viewModel.nextAyah() }, enabled = uiState.verseNumber < uiState.totalVersesInSurah) {
                    Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = "Tjetri", modifier = Modifier.size(20.dp))
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                FilterChip(
                    selected = uiState.hideTranslationMode,
                    onClick = { viewModel.toggleHideTranslationMode() },
                    label = { Text("Fshih Përkthimin", fontSize = 10.5.sp) },
                    modifier = Modifier.testTag("toggle_hide_translation")
                )
                FilterChip(
                    selected = uiState.hideMeaningsMode,
                    onClick = { viewModel.toggleHideMeaningsMode() },
                    label = { Text("Vetë-Testim", fontSize = 10.5.sp) },
                    modifier = Modifier.testTag("toggle_self_test")
                )
            }
        }

        if (uiState.isLoading) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                contentPadding = PaddingValues(bottom = 24.dp)
            ) {
                // Header Banner
                item {
                    Card(
                        shape = Shapes.medium,
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Text(
                                text = "💡 Prek çdo fjalë për të parë Rrënjën, Gramatikën dhe Shembujt",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }
                }

                // Ayah Translation Card (if not hidden)
                if (!uiState.hideTranslationMode) {
                    item {
                        Surface(
                            shape = Shapes.medium,
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text(
                                    text = "Përkthimi i Plotë i Ajetit ${uiState.verseNumber}:",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                val fullSq = uiState.currentAyahData.words.joinToString(" ") { it.meaningSq }
                                Text(text = "\"$fullSq\"", fontSize = 13.5.sp, lineHeight = 19.sp)
                            }
                        }
                    }
                }

                // Flow of Words in Grid or Wrap layout
                item {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "Fjalët e Ajetit (${uiState.currentAyahData.words.size} fjalë):",
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.secondary
                        )

                        uiState.currentAyahData.words.chunked(2).forEach { pair ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                pair.forEach { word ->
                                    val isRevealed = uiState.revealedWordPositions.contains(word.position)
                                    val isHiddenMode = uiState.hideMeaningsMode && !isRevealed

                                    WordCardItem(
                                        word = word,
                                        isHiddenMode = isHiddenMode,
                                        modifier = Modifier.weight(1f),
                                        onClick = {
                                            if (isHiddenMode) {
                                                viewModel.revealWordMeaning(word.position)
                                            } else {
                                                viewModel.openWordDetail(word)
                                            }
                                        }
                                    )
                                }
                                if (pair.size == 1) {
                                    Spacer(modifier = Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun WordCardItem(
    word: QuranWordItem,
    isHiddenMode: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Card(
        shape = Shapes.medium,
        colors = CardDefaults.cardColors(
            containerColor = if (isHiddenMode) MaterialTheme.colorScheme.surfaceVariant else MaterialTheme.colorScheme.surface
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = modifier
            .clickable { onClick() }
            .testTag("word_card_${word.position}")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primaryContainer,
                modifier = Modifier.size(24.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = "${word.position}",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
            }

            Text(
                text = word.arabic,
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
                textAlign = TextAlign.Center
            )

            Text(
                text = word.transliteration,
                fontSize = 11.sp,
                color = MaterialTheme.colorScheme.secondary,
                fontWeight = FontWeight.Medium
            )

            Divider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))

            if (isHiddenMode) {
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = MaterialTheme.colorScheme.tertiaryContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "🔒 Prek për ta zbuluar",
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onTertiaryContainer,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(vertical = 4.dp)
                    )
                }
            } else {
                Text(
                    text = word.meaningSq,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center
                )

                if (word.root.isNotBlank()) {
                    Text(
                        text = "🌱 Rrënja: ${word.root}",
                        fontSize = 10.sp,
                        color = MaterialTheme.colorScheme.outline
                    )
                }
            }
        }
    }
}

// -----------------------------------------------------------------------------
// TAB 1: FLASHCARDS MODE
// -----------------------------------------------------------------------------
@Composable
fun FlashcardsTab(viewModel: WordLearningViewModel) {
    val uiState by viewModel.uiState.collectAsState()
    val card = uiState.flashcardsList.getOrNull(uiState.currentFlashcardIndex)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Flashcard Counter
        Text(
            text = "Karta ${uiState.currentFlashcardIndex + 1} nga ${uiState.flashcardsList.size}",
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary
        )

        LinearProgressIndicator(
            progress = { if (uiState.flashcardsList.isNotEmpty()) (uiState.currentFlashcardIndex + 1).toFloat() / uiState.flashcardsList.size else 0f },
            modifier = Modifier.fillMaxWidth().clip(CircleShape)
        )

        Spacer(modifier = Modifier.height(10.dp))

        if (card != null) {
            // Main Interactive Flashcard
            Card(
                shape = Shapes.medium,
                colors = CardDefaults.cardColors(
                    containerColor = if (uiState.isFlashcardFlipped) MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.7f) else MaterialTheme.colorScheme.surface
                ),
                elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(280.dp)
                    .clickable { viewModel.flipFlashcard() }
                    .testTag("interactive_flashcard")
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(20.dp),
                    contentAlignment = Alignment.Center
                ) {
                    if (!uiState.isFlashcardFlipped) {
                        // FRONT SIDE: Arabic & Transliteration
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("BALLI (ARABISHT)", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.outline)
                            Spacer(modifier = Modifier.height(24.dp))
                            Text(
                                text = card.arabic,
                                fontSize = 42.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary,
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                text = card.transliteration,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.secondary
                            )
                            Spacer(modifier = Modifier.height(24.dp))
                            Text("🔄 Prek kartën për ta kthyer", fontSize = 12.sp, color = MaterialTheme.colorScheme.outline)
                        }
                    } else {
                        // BACK SIDE: Meaning, Root, Grammar, Example
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("PRAPA (KUPTIMI)", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.tertiary)
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                text = "\"${card.meaningSq}\"",
                                fontSize = 24.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onTertiaryContainer,
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            Text("🌱 Rrënja: ${card.root.ifBlank { card.arabic }}", fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                            Text("📐 Gramatika: ${card.grammar}", fontSize = 13.sp, color = MaterialTheme.colorScheme.outline)
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Action Buttons (Known / Unknown / Next)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Button(
                    onClick = { viewModel.nextFlashcard("KNOWN") },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2E7D32)),
                    modifier = Modifier.weight(1f).testTag("flashcard_known_button")
                ) {
                    Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("E Mësuar")
                }

                OutlinedButton(
                    onClick = { viewModel.nextFlashcard("UNKNOWN") },
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                    modifier = Modifier.weight(1f).testTag("flashcard_unknown_button")
                ) {
                    Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("S'e Dita")
                }
            }
        } else {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("Nuk ka karta për këtë sure.")
            }
        }
    }
}

// -----------------------------------------------------------------------------
// TAB 2: PRACTICE QUIZZES
// -----------------------------------------------------------------------------
@Composable
fun PracticeQuizTab(viewModel: WordLearningViewModel) {
    val uiState by viewModel.uiState.collectAsState()

    if (uiState.selectedQuizType == null || uiState.isQuizCompleted) {
        // Quiz Selector Screen
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text("📝 Zgjidh Llojin e Kuizit:", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)

            if (uiState.isQuizCompleted) {
                Card(
                    shape = Shapes.medium,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text("🎉 Kuizi përfundoi!", fontSize = 18.sp, fontWeight = FontWeight.Bold)
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Rezultati yt: ${uiState.quizScore} / ${uiState.quizQuestions.size} përgjigje të sakta",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            LazyColumn(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(QuizType.values()) { quizType ->
                    Card(
                        shape = Shapes.medium,
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { viewModel.startQuiz(quizType) }
                            .testTag("quiz_type_${quizType.name}")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(text = quizType.title, fontSize = 14.5.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(text = quizType.description, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        }
                    }
                }
            }
        }
    } else {
        // Active Quiz Question View
        val q = uiState.quizQuestions.getOrNull(uiState.currentQuizIndex)
        if (q != null) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Pyetja ${uiState.currentQuizIndex + 1} / ${uiState.quizQuestions.size}",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "Pikët: ${uiState.quizScore}",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.secondary
                    )
                }

                LinearProgressIndicator(
                    progress = { (uiState.currentQuizIndex + 1).toFloat() / uiState.quizQuestions.size },
                    modifier = Modifier.fillMaxWidth().clip(CircleShape)
                )

                // Question Box
                Card(
                    shape = Shapes.medium,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = q.questionText,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center
                        )
                        if (q.contextArabic.isNotBlank()) {
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = q.contextArabic,
                                fontSize = 26.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }

                // Options List
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    q.options.forEachIndexed { index, option ->
                        val isSelected = uiState.selectedOptionIndex == index
                        val isSubmitted = uiState.isQuizAnswerSubmitted
                        val isCorrect = index == q.correctAnswerIndex

                        val containerColor = when {
                            isSubmitted && isCorrect -> Color(0xFFC8E6C9)
                            isSubmitted && isSelected && !isCorrect -> Color(0xFFFFCDD2)
                            isSelected -> MaterialTheme.colorScheme.secondaryContainer
                            else -> MaterialTheme.colorScheme.surface
                        }

                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = containerColor,
                            border = androidx.compose.foundation.BorderStroke(
                                width = if (isSelected) 2.dp else 1.dp,
                                color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(enabled = !isSubmitted) { viewModel.selectQuizOption(index) }
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "${('A' + index)}. $option",
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.weight(1f))

                // Submit / Next Question Button
                if (!uiState.isQuizAnswerSubmitted) {
                    Button(
                        onClick = { viewModel.submitQuizAnswer() },
                        enabled = uiState.selectedOptionIndex != null,
                        modifier = Modifier.fillMaxWidth().testTag("submit_quiz_answer")
                    ) {
                        Text("Konfirmo Përgjigjen")
                    }
                } else {
                    Button(
                        onClick = { viewModel.nextQuizQuestion() },
                        modifier = Modifier.fillMaxWidth().testTag("next_quiz_question")
                    ) {
                        Text("Vazhdo te Pyetja Tjetër")
                    }
                }
            }
        }
    }
}

// -----------------------------------------------------------------------------
// TAB 3: VOCABULARY & ROOTS EXPLORER
// -----------------------------------------------------------------------------
@Composable
fun VocabularyRootsTab(viewModel: WordLearningViewModel) {
    val uiState by viewModel.uiState.collectAsState()
    val vStats = uiState.vocabularyStats

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        contentPadding = PaddingValues(bottom = 24.dp)
    ) {
        // Surah Vocabulary Overview Card
        if (vStats != null) {
            item {
                Card(
                    shape = Shapes.medium,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = "📊 Statistikat e Fjalorit: ${vStats.surahName}",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column {
                                Text("Gjithsej Fjalë: ${vStats.totalWords}", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                                Text("Fjalë Unike: ${vStats.uniqueWords}", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                            }
                            Column {
                                Text("Emra: ${vStats.nounsCount}", fontSize = 12.5.sp)
                                Text("Folje: ${vStats.verbsCount}", fontSize = 12.5.sp)
                                Text("Parafjalë: ${vStats.particlesCount}", fontSize = 12.5.sp)
                            }
                        }
                    }
                }
            }
        }

        // Popular Arabic Roots List
        item {
            Text(
                text = "🌳 Eksploruesi i Rrënjëve të Fjalëve (Root Explorer):",
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
        }

        items(uiState.popularRoots) { root ->
            Card(
                shape = Shapes.medium,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(36.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = root.rootArabic,
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onPrimary
                                )
                            }
                        }

                        Text(
                            text = "Rrënja: ${root.root}",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold
                        )

                        Text(
                            text = "${root.totalOccurrences} herë",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.secondary,
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    Text(text = "Kuptimi: ${root.meaningSq}", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)

                    if (root.derivedWords.isNotEmpty()) {
                        Text("Fjalë të derivuara me këtë rrënjë:", fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.outline)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(root.derivedWords) { dWord ->
                                SuggestionChip(
                                    onClick = {},
                                    label = { Text("${dWord.arabic} (${dWord.meaningSq})", fontSize = 11.sp) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

// -----------------------------------------------------------------------------
// TAB 4: STATISTICS & PROGRESS
// -----------------------------------------------------------------------------
@Composable
fun LearningStatsTab(viewModel: WordLearningViewModel) {
    val uiState by viewModel.uiState.collectAsState()
    val stats = uiState.learningStats

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        contentPadding = PaddingValues(bottom = 24.dp)
    ) {
        item {
            Card(
                shape = Shapes.medium,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(18.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("🏆 Progresi yt në Mësimin e Kur'anit", fontSize = 16.sp, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("${stats.totalWordsLearned}", fontSize = 26.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                            Text("Fjalë të Mësuara", fontSize = 11.sp)
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("${stats.dailyStreak} ditë", fontSize = 26.sp, fontWeight = FontWeight.Bold, color = Color(0xFFFF9800))
                            Text("Seri Ditore 🔥", fontSize = 11.sp)
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("${stats.totalQuizScore}", fontSize = 26.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.secondary)
                            Text("Pikë Kuizi", fontSize = 11.sp)
                        }
                    }
                }
            }
        }

        item {
            Text(
                text = "⭐ Fjalët e preferuara (${uiState.wordFavorites.size}):",
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
        }

        items(uiState.wordFavorites) { fav ->
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(text = fav.arabic, fontSize = 20.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                        Text(text = "${fav.transliteration} — \"${fav.meaningSq}\"", fontSize = 13.sp)
                    }
                    Text(text = "Sure ${fav.surahNumber}:${fav.verseNumber}", fontSize = 11.sp, color = MaterialTheme.colorScheme.outline)
                }
            }
        }
    }
}
