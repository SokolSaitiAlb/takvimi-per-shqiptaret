package com.example.ui.screens

import androidx.compose.foundation.layout.*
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
    onBack: () -> Unit
) {
    var page by remember { mutableStateOf(initialPage) }
    val (totalPages, _) = remember { repository.getPageInfo() }
    var content by remember { mutableStateOf<List<List<String>>>(emptyList()) }
    LaunchedEffect(page) {
        content = withContext(Dispatchers.IO) { repository.getPageContent(page) }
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
        Spacer(Modifier.height(8.dp))
        content.forEach { words ->
            Text(
                text = words.joinToString(" "),
                fontSize = 20.sp,
                textAlign = TextAlign.End,
                modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp)
            )
        }
    }
}
