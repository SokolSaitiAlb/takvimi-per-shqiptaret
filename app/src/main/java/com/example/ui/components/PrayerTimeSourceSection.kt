package com.example.ui.components

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.material3.CardDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.kmsh.PrayerTimeSource

/**
 * Reusable source-selection section for onboarding and Settings.
 * Purely presentational; the host wires selection callbacks.
 */
@Composable
fun PrayerTimeSourceSection(
    selectedSource: PrayerTimeSource,
    kmshCityName: String?,
    kmshTimezone: String?,
    kmshLastSynced: String?,
    onSourceSelected: (PrayerTimeSource) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = "Burimi i kohëve të namazit",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )

        // Option 1: Regional
        SourceOptionCard(
            title = "Llogaritja rajonale",
            status = if (selectedSource == PrayerTimeSource.REGIONAL_CALCULATION) "Aktuale" else "Alternativë",
            description = "Llogaritje e pavarur sipas koordinatave, metodës dhe profilit rajonal të zgjedhur.",
            selected = selectedSource == PrayerTimeSource.REGIONAL_CALCULATION,
            onClick = { onSourceSelected(PrayerTimeSource.REGIONAL_CALCULATION) }
        )

        // Option 2: KMSH
        SourceOptionCard(
            title = "Orari zyrtar KMSH",
            status = if (selectedSource == PrayerTimeSource.KMSH_OFFICIAL) "Aktuale" else "Alternativë",
            description = "Orari i publikuar nga Komuniteti Mysliman i Shqipërisë, për qytetet që ofron API-ja. Të dhënat janë sipas orës lokale të qytetit dhe burimit Diyanet/KMSH.",
            selected = selectedSource == PrayerTimeSource.KMSH_OFFICIAL,
            onClick = { onSourceSelected(PrayerTimeSource.KMSH_OFFICIAL) }
        )

        if (selectedSource == PrayerTimeSource.KMSH_OFFICIAL) {
            if (kmshCityName != null) {
                Text(
                    text = "Qyteti KMSH: $kmshCityName" + (kmshTimezone?.let { " · $it" } ?: "") +
                        (kmshLastSynced?.let { " · Sinkronizuar: $it" } ?: ""),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                Text(
                    text = "Nuk është zgjedhur ende asnjë qytet KMSH. Zgjidhni manualisht ose aktivizoni GPS.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.tertiary
                )
            }
        }

        // Transparency declaration is available in Privacy & onboarding.
    }
}

@Composable
private fun SourceOptionCard(
    title: String,
    status: String,
    description: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = if (selected) MaterialTheme.colorScheme.primaryContainer
            else MaterialTheme.colorScheme.surfaceVariant
        )
    ) {
        Column(Modifier.padding(12.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(title, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyLarge)
                Text(status, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
            }
            Spacer(Modifier.height(4.dp))
            Text(description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}