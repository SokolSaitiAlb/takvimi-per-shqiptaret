package com.example.learning.ui

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

data class LearningVideo(
    val id: String,
    val titleSq: String,
    val descriptionSq: String,
    val category: String,
    val officialUrl: String,
    val rightsStatus: String = "LINK_ONLY"
)

private val videoCatalogue = listOf(
    LearningVideo("v1", "Hyrje në alfabetin arab", "Video hyrëse për shkronjat arabe (lidhje zyrtare).", "Leximi arab", "https://qurancentral.com/videos", "LINK_ONLY"),
    LearningVideo("v2", "Noorani Qaida — mësimet bazë", "Mësimet bazë të Noorani Qaida (lidhje zyrtare).", "Noorani Qaida", "https://qurancentral.com/learn-quran", "LINK_ONLY"),
    LearningVideo("v3", "Texhvid bazë", "Rregullat bazë të texhvidit (lidhje zyrtare).", "Texhvid", "https://qurancentral.com/videos", "LINK_ONLY"),
    LearningVideo("v4", "Recitim dhe dëgjim", "Ushtrime për recitim dhe dëgjim (lidhje zyrtare).", "Recitim", "https://qurancentral.com/videos", "LINK_ONLY"),
    LearningVideo("v5", "Përgatitje për memorizim", "Përgatitje për Hifz (lidhje zyrtare).", "Memorizim", "https://qurancentral.com/memorize-quran", "LINK_ONLY")
)

@Composable
fun VideoLearningScreen(onBack: () -> Unit = {}) {
    val context = LocalContext.current
    Column(modifier = Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("Video Learning", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        Text("Katalog i vogël i kuruar manualisht. Lidhjet hapen në shfletuesin zyrtar. Asnjë video nuk shkarkohet ose riprodohet brenda aplikacionit pa leje.", style = MaterialTheme.typography.bodySmall)
        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(videoCatalogue) { v ->
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(v.titleSq, fontWeight = FontWeight.SemiBold)
                        Text(v.descriptionSq, style = MaterialTheme.typography.bodySmall)
                        Text("Kategoria: ${v.category} | Status: ${v.rightsStatus}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(Modifier.height(8.dp))
                        OutlinedButton(onClick = {
                            try {
                                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(v.officialUrl)))
                            } catch (e: Exception) {
                                // no handler; ignore
                            }
                        }) { Text("Hap lidhjen zyrtare") }
                    }
                }
            }
        }
        OutlinedButton(onClick = onBack) { Text("Kthehu") }
    }
}
