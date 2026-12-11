package com.example.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.repository.MushafRepository

@Composable
fun MushafScreen(
    repository: MushafRepository,
    initialPage: Int = 1,
    onBack: () -> Unit
) {
    var page by remember { mutableStateOf(initialPage) }
    val (totalPages, _) = remember { repository.getPageInfo() }
    val lines = remember(page) { repository.getPageLines(page) }

    Column(modifier = Modifier.fillMaxSize().padding(8.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            TextButton(onClick = onBack) { Text("Mbyll") }
            Text("Faqe $page / $totalPages", style = MaterialTheme.typography.titleMedium)
            Row {
                TextButton(onClick = { if (page > 1) page-- }) { Text("‹") }
                TextButton(onClick = { if (page < totalPages) page++ }) { Text("›") }
            }
        }
        Spacer(Modifier.height(8.dp))
        lines.forEach { (lineNo, _, range) ->
            val (firstId, lastId) = range
            val words = (firstId..lastId).mapNotNull { repository.getWordText(it) }
            Text(
                text = words.joinToString(" "),
                fontSize = 20.sp,
                textAlign = TextAlign.End,
                modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp)
            )
        }
    }
}
