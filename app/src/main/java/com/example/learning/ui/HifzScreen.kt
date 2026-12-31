package com.example.learning.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.repository.QuranRepository
import com.example.learning.data.HifzRepository
import com.example.learning.domain.HifzSession
import com.example.learning.domain.HifzStatus
import kotlinx.coroutines.launch
import java.util.UUID

@Composable
fun HifzScreen(
    hifzRepository: HifzRepository,
    quranRepository: QuranRepository,
    onBack: () -> Unit = {}
) {
    val scope = rememberCoroutineScope()
    val sessions by hifzRepository.sessions.collectAsState(initial = emptyList())
    val surahs = remember { quranRepository.getSurahs() }
    var selectedSurah by remember { mutableStateOf<Int?>(null) }
    var startAyah by remember { mutableStateOf(1) }
    var endAyah by remember { mutableStateOf(5) }

    Column(modifier = Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("Memorizimi (Hifz)", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        Text("Progresi ruhet lokalisht. Vetëvlerësimi është ndihmë organizative, jo matje objektive.", style = MaterialTheme.typography.bodySmall)

        if (selectedSurah == null) {
            Text("Zgjidh suren:", fontWeight = FontWeight.SemiBold)
            LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                items(surahs.take(20)) { surah ->
                    OutlinedButton(onClick = { selectedSurah = surah.number }, modifier = Modifier.fillMaxWidth()) {
                        Text("${surah.number}. ${surah.name}")
                    }
                }
            }
        } else {
            Text("Sure $selectedSurah — intervali i ajeteve:", fontWeight = FontWeight.SemiBold)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = { if (startAyah > 1) startAyah-- }) { Text("-") }
                Text("Nga: $startAyah")
                OutlinedButton(onClick = { startAyah++ }) { Text("+") }
                Spacer(Modifier.weight(1f))
                OutlinedButton(onClick = { if (endAyah > startAyah) endAyah-- }) { Text("-") }
                Text("Deri: $endAyah")
                OutlinedButton(onClick = { endAyah++ }) { Text("+") }
            }
            Button(onClick = {
                scope.launch {
                    hifzRepository.addSession(HifzSession(
                        id = UUID.randomUUID().toString(),
                        surahNumber = selectedSurah!!,
                        startAyah = startAyah,
                        endAyah = endAyah
                    ))
                    selectedSurah = null
                }
            }) { Text("Krijo sesion memorizimi") }
            OutlinedButton(onClick = { selectedSurah = null }) { Text("Anulo") }
        }

        Text("Sesionet e mia:", fontWeight = FontWeight.SemiBold)
        LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            items(sessions) { s ->
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text("Sure ${s.surahNumber}: ${s.startAyah}-${s.endAyah}", fontWeight = FontWeight.SemiBold)
                        Text("Status: ${s.status}", style = MaterialTheme.typography.bodySmall)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            OutlinedButton(onClick = { scope.launch { hifzRepository.updateStatus(s.id, HifzStatus.LEARNING, "E vështirë") } }, modifier = Modifier.defaultMinSize(minHeight = 48.dp)) { Text("E vështirë") }
                            OutlinedButton(onClick = { scope.launch { hifzRepository.updateStatus(s.id, HifzStatus.LEARNING, "Me ndihmë") } }, modifier = Modifier.defaultMinSize(minHeight = 48.dp)) { Text("Me ndihmë") }
                            OutlinedButton(onClick = { scope.launch { hifzRepository.updateStatus(s.id, HifzStatus.MEMORIZED, "E qëndrueshme") } }, modifier = Modifier.defaultMinSize(minHeight = 48.dp)) { Text("Memorizuar") }
                            OutlinedButton(onClick = { scope.launch { hifzRepository.deleteSession(s.id) } }, modifier = Modifier.defaultMinSize(minHeight = 48.dp)) { Text("Fshi") }
                        }
                    }
                }
            }
        }

        OutlinedButton(onClick = onBack) { Text("Kthehu") }
    }
}
