package com.example.learning.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

/**
 * Phase 4 (DRAFT): recording UI skeleton. Requires RECORD_AUDIO permission and
 * MediaRecorder integration. No audio is recorded or uploaded without explicit consent.
 */
@Composable
fun RecordingScreen(
    onBack: () -> Unit = {}
) {
    Column(
        modifier = Modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("Regjistrimi i shqiptimit", style = MaterialTheme.typography.headlineSmall)
        Text(
            "Faza 4 është në zhvillim. Regjistrimi kërkon leje mikrofoni dhe përpunim lokal. " +
                "Asnjë audio nuk dërgohet në server pa pëlqim të qartë.",
            style = MaterialTheme.typography.bodyMedium
        )
        Button(onClick = { /* TODO: request RECORD_AUDIO and start MediaRecorder */ }) {
            Text("Nis regjistrimin (së shpejti)")
        }
        Spacer(modifier = Modifier.height(8.dp))
        Button(onClick = onBack) { Text("Kthehu") }
    }
}
