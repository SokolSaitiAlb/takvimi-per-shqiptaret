package com.example.learning.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.repository.QuranRepository
import com.example.learning.data.HifzRepository
import com.example.learning.data.LearningRepository
import com.example.learning.domain.LearningLessonItem
import com.example.learning.domain.LessonStatus

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LearningHomeScreen(
    repository: LearningRepository,
    hifzRepository: HifzRepository? = null,
    quranRepository: QuranRepository? = null,
    onBack: () -> Unit = {},
    onLessonClick: (String) -> Unit = {}
) {
    var selectedLessonId by remember { mutableStateOf<String?>(null) }
    var showHifz by remember { mutableStateOf(false) }
    var showVideo by remember { mutableStateOf(false) }

    if (showHifz && hifzRepository != null && quranRepository != null) {
        HifzScreen(hifzRepository = hifzRepository, quranRepository = quranRepository, onBack = { showHifz = false })
        return
    }
    if (showVideo) {
        VideoLearningScreen(onBack = { showVideo = false })
        return
    }

    BackHandler {
        if (selectedLessonId != null) {
            selectedLessonId = null
        } else {
            onBack()
        }
    }

    if (selectedLessonId != null) {
        LessonScreen(
            lessonId = selectedLessonId!!,
            repository = repository,
            onBack = { selectedLessonId = null }
        )
        return
    }

    val lessons by repository.lessons.collectAsState(initial = emptyList())

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Mëso Kuranin", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Kthehu")
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(modifier = Modifier.fillMaxSize().padding(innerPadding).padding(16.dp)) {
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

            if (lessons.isEmpty()) {
                Text(text = "Asnjë mësim i disponueshëm.", style = MaterialTheme.typography.bodyMedium)
            } else {
                LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(lessons, key = { it.lesson.id }) { item ->
                        LessonCard(item = item, onClick = { selectedLessonId = item.lesson.id })
                    }
                }
            }
            if (hifzRepository != null && quranRepository != null) {
                Spacer(modifier = Modifier.height(8.dp))
                androidx.compose.material3.OutlinedButton(onClick = { showHifz = true }, modifier = Modifier.fillMaxWidth()) {
                    Text("Memorizimi (Hifz)")
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            androidx.compose.material3.OutlinedButton(onClick = { showVideo = true }, modifier = Modifier.fillMaxWidth()) {
                Text("Video Learning")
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
