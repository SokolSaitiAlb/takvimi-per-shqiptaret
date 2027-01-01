package com.example.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.repository.MushafRepository

@Composable
fun MushafScreen(
    repository: MushafRepository,
    initialPage: Int = 1,
    onBack: () -> Unit,
    onAyahSelected: (Int, Int) -> Unit = { _, _ -> }
) {
    val available = remember { repository.isAvailable() }
    if (!available) {
        Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
            TextButton(onClick = onBack) { Text("Mbyll") }
            Spacer(Modifier.height(24.dp))
            Text(
                text = "Mushaf nuk është i disponueshëm: licenca e burimeve të Mushafit nuk është konfirmuar (NOT CLEARED).",
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
        }
        return
    }
    var page by remember { mutableStateOf(initialPage) }
    val (totalPages, _) = remember { repository.getPageInfo() }
    var content by remember { mutableStateOf<List<List<String>>>(emptyList()) }
    var lines by remember { mutableStateOf<List<Pair<Int, Pair<Int, Int>>>>(emptyList()) }
    var selectedAyah by remember { mutableStateOf<Pair<Int, Int>?>(null) }
    var showSurahDialog by remember { mutableStateOf(false) }
    var showJuzDialog by remember { mutableStateOf(false) }

    LaunchedEffect(page) {
        val l = withContext(Dispatchers.IO) { repository.getPageLines(page) }
        lines = l
        content = l.map { (_, range) -> withContext(Dispatchers.IO) { repository.getWordsText(range.first, range.second) } }
    }

    Column(modifier = Modifier.fillMaxSize().padding(8.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            TextButton(onClick = onBack) { Text("Mbyll") }
            Text("Faqe $page / $totalPages", style = MaterialTheme.typography.titleMedium)
            Row {
                TextButton(onClick = { if (page > 1) page-- }) { Text("‹") }
                TextButton(onClick = { if (page < totalPages) page++ }) { Text("›") }
            }
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TextButton(onClick = { showSurahDialog = true }) { Text("Surah") }
            TextButton(onClick = { showJuzDialog = true }) { Text("Juz") }
        }
        Spacer(Modifier.height(8.dp))
        content.forEachIndexed { idx, words ->
            val line = lines.getOrNull(idx)
            Text(
                text = words.joinToString(" "),
                fontSize = 20.sp,
                textAlign = TextAlign.End,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 2.dp)
                    .clickable {
                        val firstId = line?.second?.first ?: 0
                        val ayah = if (firstId > 0) repository.getWordAyah(firstId) else null
                        if (ayah != null) selectedAyah = ayah
                    }
            )
        }
    }

    if (showSurahDialog) {
        AlertDialog(
            onDismissRequest = { showSurahDialog = false },
            title = { Text("Zgjidh Surah") },
            text = {
                LazyColumn {
                    items(114) { i ->
                        val s = i + 1
                        TextButton(onClick = {
                            val p = repository.getSurahStartPage(s)
                            if (p != null) page = p
                            showSurahDialog = false
                        }) { Text("Surah $s") }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showSurahDialog = false }) { Text("Mbyll") } }
        )
    }

    if (showJuzDialog) {
        AlertDialog(
            onDismissRequest = { showJuzDialog = false },
            title = { Text("Zgjidh Juz") },
            text = {
                LazyColumn {
                    items(30) { i ->
                        val j = i + 1
                        TextButton(onClick = {
                            val p = repository.getJuzStartPage(j)
                            if (p != null) page = p
                            showJuzDialog = false
                        }) { Text("Juz $j") }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showJuzDialog = false }) { Text("Mbyll") } }
        )
    }

    if (selectedAyah != null) {
        AlertDialog(
            onDismissRequest = { selectedAyah = null },
            title = { Text("Ayah ${selectedAyah!!.first}:${selectedAyah!!.second}") },
            text = { Text("Ajeti u zgjodh. Mund të hapni reader-in për përkthim/tafsir.") },
            confirmButton = {
                TextButton(onClick = {
                    onAyahSelected(selectedAyah!!.first, selectedAyah!!.second)
                    selectedAyah = null
                }) { Text("Hap në Reader") }
            },
            dismissButton = {
                TextButton(onClick = { selectedAyah = null }) { Text("Mbyll") }
            }
        )
    }
}
