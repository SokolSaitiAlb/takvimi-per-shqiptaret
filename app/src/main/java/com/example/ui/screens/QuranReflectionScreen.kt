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
import com.example.data.database.QuranReflectionEntity
import com.example.ui.theme.Shapes
import com.example.ui.viewmodels.QuranReflectionViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuranReflectionScreen(
    onBack: () -> Unit,
    onNavigateToVerse: (Int, Int) -> Unit = { _, _ -> },
    modifier: Modifier = Modifier,
    viewModel: QuranReflectionViewModel = viewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    var showAddDialog by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Ditari i Reflektimeve", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("reflection_back_button")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Mbrapa")
                    }
                },
                actions = {
                    IconButton(
                        onClick = { showAddDialog = true },
                        modifier = Modifier.testTag("add_reflection_button")
                    ) {
                        Icon(Icons.Default.Add, contentDescription = "Shto Reflektim")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                    titleContentColor = MaterialTheme.colorScheme.onSurface
                )
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showAddDialog = true },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = Color.White,
                modifier = Modifier.testTag("reflection_fab")
            ) {
                Icon(Icons.Default.Edit, contentDescription = "Reflektim i Ri")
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
            // Search & Mood Filters
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = uiState.searchQuery,
                    onValueChange = { viewModel.search(it) },
                    placeholder = { Text("Kërko në refleksionet tuaja...") },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("reflection_search_field"),
                    shape = Shapes.medium,
                    singleLine = true
                )

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    val moods = listOf("Të Gjitha", "Grateful", "Humble", "Inspired", "Peaceful", "Repentant")
                    moods.forEach { m ->
                        val isSelected = (m == "Të Gjitha" && uiState.selectedMoodFilter == null) || (uiState.selectedMoodFilter == m)
                        FilterChip(
                            selected = isSelected,
                            onClick = {
                                viewModel.setMoodFilter(if (m == "Të Gjitha") null else m)
                            },
                            label = { Text(m, fontSize = 11.sp) }
                        )
                    }
                }
            }

            // Reflections List Timeline
            if (uiState.filteredReflections.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Nuk u gjet asnjë reflektim. Prek butonin '+' për të shkruar reflektimin tuaj të parë rreth ajeteve kranore!",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(uiState.filteredReflections) { ref ->
                        ReflectionCard(
                            reflection = ref,
                            onOpen = { onNavigateToVerse(ref.surahNumber, ref.verseNumber) },
                            onDelete = { viewModel.deleteReflection(ref.id) }
                        )
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        AddReflectionDialog(
            onDismiss = { showAddDialog = false },
            onSave = { surah, verse, text, mood, tags ->
                viewModel.saveReflection(surah, verse, text, mood, tags)
                showAddDialog = false
            }
        )
    }
}

@Composable
private fun ReflectionCard(
    reflection: QuranReflectionEntity,
    onOpen: () -> Unit,
    onDelete: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onOpen() },
        shape = Shapes.medium
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AssistChip(
                        onClick = { },
                        label = { Text("Sura ${reflection.surahNumber}:${reflection.verseNumber}", fontSize = 11.sp, fontWeight = FontWeight.Bold) }
                    )
                    AssistChip(
                        onClick = { },
                        label = { Text(reflection.mood, fontSize = 10.sp) },
                        colors = AssistChipDefaults.assistChipColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)
                    )
                }

                IconButton(onClick = onDelete) {
                    Icon(Icons.Default.Delete, contentDescription = "Fshi", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
                }
            }

            Text(
                text = reflection.reflectionText,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface
            )

            if (reflection.tagsCsv.isNotBlank()) {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    reflection.tagsCsv.split(",").forEach { tag ->
                        SuggestionChip(
                            onClick = { },
                            label = { Text("#$tag", fontSize = 10.sp) }
                        )
                    }
                }
            }

            Text(
                text = reflection.dateLabel,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AddReflectionDialog(
    onDismiss: () -> Unit,
    onSave: (Int, Int, String, String, List<String>) -> Unit
) {
    var surahText by remember { mutableStateOf("1") }
    var verseText by remember { mutableStateOf("1") }
    var reflectionText by remember { mutableStateOf("") }
    var mood by remember { mutableStateOf("Grateful") }
    var tagsText by remember { mutableStateOf("Shpresë, Lutje") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Shkruaj Reflektim") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = surahText,
                        onValueChange = { surahText = it },
                        label = { Text("Sura") },
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = verseText,
                        onValueChange = { verseText = it },
                        label = { Text("Ajeti") },
                        modifier = Modifier.weight(1f)
                    )
                }

                OutlinedTextField(
                    value = reflectionText,
                    onValueChange = { reflectionText = it },
                    label = { Text("Reflektimi yt personal...") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(120.dp),
                    maxLines = 5
                )

                OutlinedTextField(
                    value = tagsText,
                    onValueChange = { tagsText = it },
                    label = { Text("Etiketat (të ndara me presje)") },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val s = surahText.toIntOrNull() ?: 1
                    val v = verseText.toIntOrNull() ?: 1
                    val tags = tagsText.split(",").map { it.trim() }.filter { it.isNotEmpty() }
                    if (reflectionText.isNotBlank()) {
                        onSave(s, v, reflectionText, mood, tags)
                    }
                }
            ) {
                Text("Ruaj")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Anulo")
            }
        }
    )
}
