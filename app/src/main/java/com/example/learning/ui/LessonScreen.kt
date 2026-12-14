package com.example.learning.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.dp
import com.example.learning.data.LearningRepository
import com.example.learning.domain.LearningExercise
import com.example.learning.domain.LessonStatus
import kotlinx.coroutines.launch

@Composable
fun LessonScreen(
    lessonId: String,
    repository: LearningRepository,
    onBack: () -> Unit = {}
) {
    val scope = rememberCoroutineScope()
    val lessons by repository.lessons.collectAsState(initial = emptyList())
    val item = lessons.firstOrNull { it.lesson.id == lessonId }
    val lesson = item?.lesson

    LaunchedEffect(lessonId) {
        repository.setLessonStatus(lessonId, LessonStatus.IN_PROGRESS)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = lesson?.titleSq ?: "Mësimi",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = lesson?.descriptionSq ?: "",
            style = MaterialTheme.typography.bodyMedium
        )

        lesson?.sections?.forEach { section ->
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text(text = section.titleSq, fontWeight = FontWeight.SemiBold)
                    Spacer(modifier = Modifier.height(4.dp))
                    if (section.arabicText != null) {
                        Text(
                            text = section.arabicText,
                            style = MaterialTheme.typography.headlineMedium.copy(textDirection = TextDirection.Rtl),
                            textAlign = TextAlign.End,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                    }
                    Text(text = section.explanationSq, style = MaterialTheme.typography.bodyMedium)
                }
            }
        }

        if (lesson != null && lesson.exercises.isNotEmpty()) {
            Text(
                text = "Ushtrimet",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            ExerciseBlock(
                exercises = lesson.exercises,
                onComplete = { score ->
                    scope.launch {
                        repository.updateProgress(lessonId, lesson.sections.map { it.id }.toSet(), score)
                        repository.setLessonStatus(lessonId, LessonStatus.COMPLETED)
                    }
                }
            )
        } else {
            Spacer(modifier = Modifier.height(8.dp))
            Button(onClick = {
                scope.launch {
                    repository.updateProgress(lessonId, lesson?.sections?.map { it.id }?.toSet() ?: emptySet(), 100)
                    repository.setLessonStatus(lessonId, LessonStatus.COMPLETED)
                }
            }) {
                Text("Shëno si të përfunduar")
            }
        }

        Spacer(modifier = Modifier.height(8.dp))
        OutlinedButton(onClick = onBack) { Text("Kthehu") }
    }
}

@Composable
private fun ExerciseBlock(exercises: List<LearningExercise>, onComplete: (Int) -> Unit) {
    var index by remember { mutableStateOf(0) }
    var score by remember { mutableStateOf(0) }
    var selected by remember { mutableStateOf<String?>(null) }
    var finished by remember { mutableStateOf(false) }

    if (finished) {
        Text(text = "Rezultati: $score / ${exercises.size}", fontWeight = FontWeight.Bold)
        Button(onClick = { onComplete((score * 100) / exercises.size.coerceAtLeast(1)) }) {
            Text("Ruaj rezultatin")
        }
        return
    }

    val ex = exercises[index]
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(text = ex.questionSq, fontWeight = FontWeight.SemiBold)
        ex.options.forEach { opt ->
            OutlinedButton(
                onClick = { selected = opt },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(text = opt + if (selected == opt) "  ✓" else "")
            }
        }
        Button(onClick = {
            if (selected == ex.correctAnswerId) score++
            if (index + 1 < exercises.size) index++ else finished = true
            selected = null
        }, enabled = selected != null) {
            Text("Dërgo")
        }
    }
}
