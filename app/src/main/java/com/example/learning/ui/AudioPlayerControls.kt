package com.example.learning.ui

import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

/**
 * Placeholder audio controls. Actual playback requires licensed audio assets (Phase 3).
 * Marked as DRAFT; no audio is shipped yet.
 */
@Composable
fun AudioPlayerControls(
    audioAssetId: String?,
    onPlay: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    OutlinedButton(onClick = onPlay, modifier = modifier, enabled = audioAssetId != null) {
        Text(if (audioAssetId != null) "Dëgjo" else "Audio në përgatitje")
    }
}
