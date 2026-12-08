package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.viewmodels.TriviaQuizViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TriviaQuizScreen(
    onNavigateBack: () -> Unit,
    viewModel: TriviaQuizViewModel = viewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    val triviaStats by viewModel.triviaStats.collectAsState(initial = null)

    val categories = listOf("Të gjitha", "Quran", "Hadith", "Prophets", "Seerah", "Ramadan", "Fiqh", "Aqidah")
    val difficulties = listOf("Të gjitha", "Easy", "Medium", "Hard")

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Kuizi Islam & Trivia 🧠", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack, modifier = Modifier.testTag("back_button")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Mbrapa")
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            // Stats bar
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("Niveli ${triviaStats?.level ?: 1}", fontWeight = FontWeight.Bold)
                        Text("${triviaStats?.xp ?: 0} XP", style = MaterialTheme.typography.bodySmall)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Star, contentDescription = null, tint = Color(0xFFF57F17))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("${triviaStats?.stars ?: 0}", fontWeight = FontWeight.Bold)
                    }
                }
            }

            if (uiState.isQuizFinished) {
                // Quiz Finish View
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(32.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Icon(Icons.Default.EmojiEvents, contentDescription = null, tint = Color(0xFFF57F17), modifier = Modifier.size(80.dp))
                    Spacer(modifier = Modifier.height(16.dp))
                    Text("Urime! Përfunduat Kuizin!", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(8.dp))
                    Text("Pikët tuaja: ${uiState.score}", style = MaterialTheme.typography.titleLarge)
                    Spacer(modifier = Modifier.height(24.dp))
                    Button(
                        onClick = { viewModel.restartQuiz() },
                        modifier = Modifier.testTag("restart_quiz_button")
                    ) {
                        Text("Fillo një Kuiz të Ri")
                    }
                }
            } else {
                // Categories & Difficulty Selection
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(categories) { cat ->
                        FilterChip(
                            selected = uiState.selectedCategory == cat,
                            onClick = { viewModel.selectCategory(cat) },
                            label = { Text(cat) }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                val currentQ = uiState.questions.getOrNull(uiState.currentQuestionIndex)

                if (currentQ == null) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text("Nuk u gjetën pyetje për këtë kategori.")
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        item {
                            LinearProgressIndicator(
                                progress = { (uiState.currentQuestionIndex + 1).toFloat() / uiState.questions.size },
                                modifier = Modifier.fillMaxWidth()
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                "Pyetja ${uiState.currentQuestionIndex + 1} nga ${uiState.questions.size}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        item {
                            Card(modifier = Modifier.fillMaxWidth()) {
                                Column(modifier = Modifier.padding(20.dp)) {
                                    Text(currentQ.questionText, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                }
                            }
                        }

                        items(currentQ.options.size) { idx ->
                            val optionText = currentQ.options[idx]
                            val isSelected = uiState.selectedAnswerIndex == idx
                            val isSubmitted = uiState.isAnswerSubmitted
                            val isCorrect = idx == currentQ.correctAnswerIndex

                            val cardColor = when {
                                isSubmitted && isCorrect -> Color(0xFF2E7D32)
                                isSubmitted && isSelected && !isCorrect -> Color(0xFFC62828)
                                isSelected -> MaterialTheme.colorScheme.primaryContainer
                                else -> MaterialTheme.colorScheme.surfaceVariant
                            }

                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { viewModel.selectAnswer(idx) }
                                    .testTag("option_$idx"),
                                colors = CardDefaults.cardColors(containerColor = cardColor)
                            ) {
                                Row(
                                    modifier = Modifier.padding(16.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("${'A' + idx}. ", fontWeight = FontWeight.Bold)
                                    Text(optionText, modifier = Modifier.weight(1f))
                                }
                            }
                        }

                        item {
                            Spacer(modifier = Modifier.height(8.dp))
                            if (!uiState.isAnswerSubmitted) {
                                Button(
                                    onClick = { viewModel.submitAnswer() },
                                    enabled = uiState.selectedAnswerIndex != null,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("submit_answer_button")
                                ) {
                                    Text("Përgjigju")
                                }
                            } else {
                                Column {
                                    Card(
                                        modifier = Modifier.fillMaxWidth(),
                                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                                    ) {
                                        Column(modifier = Modifier.padding(16.dp)) {
                                            Text("Sqarimi:", fontWeight = FontWeight.Bold)
                                            Spacer(modifier = Modifier.height(4.dp))
                                            Text(currentQ.explanation)
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(12.dp))
                                    Button(
                                        onClick = { viewModel.nextQuestion() },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("next_question_button")
                                    ) {
                                        Text("Pyetja Tjetër")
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
