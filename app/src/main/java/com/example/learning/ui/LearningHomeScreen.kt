package com.example.learning.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.learning.data.LearningRepository
import com.example.learning.domain.LearningLessonItem
import com.example.learning.domain.LessonStatus

@Composable
fun LearningHomeScreen(
    repository: LearningRepository,
    onBack: () -> Unit = {},
    onLessonClick: (String) -> Unit = {}
) {
    var selectedLessonId by remember { mutableStateOf<String?>(null) }

    if (selectedLessonId != null) {
        LessonScreen(
            lessonId = selectedLessonId!!,
            repository = repository,
            onBack = { selectedLessonId = null }
        )
        return
    }

    val lessons by repository.lessons.collectAsState(initial = emptyList())

    Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        Text(
            text = "Mëso Kuranin",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = "18 mësime nga alfabeti deri te rregullat bazë të texhvidit.",
            style = MaterialTheme.typography.bodyMedium
        )
        Spacer(modifier = Modifier.height(12.dp))

        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(lessons, key = { it.lesson.id }) { item ->
                LessonCard(item = item, onClick = { selectedLessonId = item.lesson.id })
            }
        }
    }
}

@Composable
private fun LessonCard(item: LearningLessonItem, onClick: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        onClick = onClick
    ) {
        Row(modifier = Modifier.padding(12.dp)) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "${item.lesson.number}. ${item.lesson.titleSq}",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = item.lesson.descriptionSq,
                    style = MaterialTheme.typography.bodySmall
                )
            }
            Text(
                text = statusLabel(item.progress.status),
                style = MaterialTheme.typography.labelSmall
            )
        }
    }
}

private fun statusLabel(status: LessonStatus): String = when (status) {
    LessonStatus.NOT_STARTED -> "I padisponueshëm"
    LessonStatus.IN_PROGRESS -> "Në progres"
    LessonStatus.COMPLETED -> "I përfunduar"
}
