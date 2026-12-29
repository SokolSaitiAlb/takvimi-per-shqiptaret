package com.example.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DirectionsWalk
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.cache.NearestMosqueSnapshot
import com.example.data.models.DailyPrayerState
import com.example.data.models.PrayerType
import com.example.ui.viewmodels.AkshamiQuickUiState
import com.example.util.GeoDistance
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AkshamiQuickSheet(
    uiState: AkshamiQuickUiState,
    countdownText: String,
    personalTrackerState: DailyPrayerState,
    onPrayerNodeClick: (PrayerType) -> Unit,
    onViewTrackerClick: () -> Unit,
    onRefreshLocation: () -> Unit,
    onNavigate: (NearestMosqueSnapshot) -> Unit,
    onDismiss: () -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = "KOHA PËR AKSHAMI",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = countdownText.ifBlank { "—" },
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            HorizontalDivider()

            Text(
                text = "XHAMIA MË E AFËRT",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontWeight = FontWeight.Bold
            )

            val mosque = uiState.nearestMosque
            if (mosque != null) {
                Text(
                    text = mosque.mosqueName,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.LocationOn,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = formatDistance(mosque.distanceMeters),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.size(10.dp))
                    Icon(
                        imageVector = Icons.Default.DirectionsWalk,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "~${GeoDistance.estimatedWalkingMinutes(mosque.distanceMeters)} min",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Text(
                    text = "Distancë në vijë ajrore; koha e ecjes është përafërsim, jo itinerar rruge.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                val accuracyText = mosque.locationAccuracyMeters?.let {
                    "Saktësia GPS: ±${it.toInt()} m"
                } ?: "Saktësia GPS: e panjohur"
                Text(
                    text = "$accuracyText • ${if (mosque.isLocationFresh(System.currentTimeMillis())) "Lokacion i freskët" else "Lokacion i ruajtur"}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Button(
                    onClick = { onNavigate(mosque) },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = !uiState.isRefreshingLocation
                ) {
                    Icon(Icons.Default.DirectionsWalk, contentDescription = null)
                    Text("Navigo në këmbë", modifier = Modifier.padding(start = 8.dp))
                }
            } else {
                Text(
                    text = "Nuk ka ende xhami të ruajtur në cache.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (uiState.isRefreshingLocation) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                    Text(" Përditësimi i lokacionit...", style = MaterialTheme.typography.bodySmall)
                }
            }
            uiState.locationMessage?.let {
                Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            uiState.errorMessage?.let {
                Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
            }
            OutlinedButton(
                onClick = onRefreshLocation,
                modifier = Modifier.fillMaxWidth(),
                enabled = !uiState.isRefreshingLocation
            ) {
                Icon(Icons.Default.Refresh, contentDescription = null)
                Text(" Rifresko lokacionin")
            }

            HorizontalDivider()
            PersonalTrackerCard(
                dailyPrayerState = personalTrackerState,
                onPrayerNodeClick = onPrayerNodeClick,
                onViewTrackerClick = onViewTrackerClick
            )
            Spacer(modifier = Modifier.height(4.dp))
        }
    }
}

private fun formatDistance(distanceMeters: Int): String =
    if (distanceMeters >= 1000) {
        String.format(Locale.ROOT, "%.1f km larg", distanceMeters / 1000.0)
    } else {
        "${distanceMeters} m larg"
    }
