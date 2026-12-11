package com.example.ui.components

import android.content.Intent
import android.content.ActivityNotFoundException
import android.widget.Toast
import android.net.Uri
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.repositories.OsmPlace

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlaceDetailsBottomSheet(
    place: OsmPlace,
    onDismiss: () -> Unit,
    onNavigateClick: (OsmPlace) -> Unit,
    onToggleFavorite: (OsmPlace) -> Unit
) {
    val context = LocalContext.current

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        modifier = Modifier.testTag("place_details_bottom_sheet")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 12.dp)
                .verticalScroll(rememberScrollState())
        ) {
            // Header: Name & Favorite button
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = place.name,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer,
                        shape = MaterialTheme.shapes.extraSmall
                    ) {
                        Text(
                            text = place.category,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                }

                IconButton(
                    onClick = { onToggleFavorite(place) },
                    modifier = Modifier.testTag("favorite_toggle_button")
                ) {
                    Icon(
                        imageVector = if (place.isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                        contentDescription = "E preferuar",
                        tint = if (place.isFavorite) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Action Buttons Row: Navigate, Call, Website
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = {
                        onDismiss()
                        onNavigateClick(place)
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("btn_navigate_place"),
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                ) {
                    Icon(
                        imageVector = Icons.Default.Navigation,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(text = "Navigo")
                }

                if (!place.phone.isNullOrBlank()) {
                    OutlinedButton(
                        onClick = {
                            val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:${place.phone}"))
                            context.startActivity(intent)
                        },
                        modifier = Modifier.testTag("btn_call_place")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Phone,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                if (!place.website.isNullOrBlank()) {
                    OutlinedButton(
                        onClick = {
                            val webUrl = if (!place.website.startsWith("http")) "https://${place.website}" else place.website
                            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(webUrl))
                            context.startActivity(intent)
                        },
                        modifier = Modifier.testTag("btn_website_place")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Language,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            OutlinedButton(
                onClick = {
                    val subject = "Raportim / korrigjim i vendit: ${place.name}"
                    val body = buildString {
                        appendLine("Përshëndetje,")
                        appendLine()
                        appendLine("Dëshiroj të raportoj ose korrigjoj të dhënat e këtij vendi:")
                        appendLine("Emri: ${place.name}")
                        appendLine("Kategoria: ${place.category}")
                        appendLine("Adresa: ${place.address}, ${place.city}, ${place.municipality}")
                        appendLine("Koordinatat: ${place.latitude}, ${place.longitude}")
                        appendLine("Burimi në aplikacion: ${if (place.isOffline) "Dataset offline" else "OpenStreetMap / Overpass live"}")
                        appendLine()
                        appendLine("Korrigjimi i propozuar:")
                    }
                    val reportUri = Uri.parse(
                        "mailto:takvimipershqiptaret@gmail.com?subject=${Uri.encode(subject)}&body=${Uri.encode(body)}"
                    )
                    try {
                        context.startActivity(Intent(Intent.ACTION_SENDTO, reportUri))
                    } catch (_: ActivityNotFoundException) {
                        Toast.makeText(context, "Nuk u gjet aplikacion për dërgimin e email-it.", Toast.LENGTH_LONG).show()
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("btn_report_place")
            ) {
                Icon(Icons.Default.Flag, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Raporto / korrigjo të dhënat")
            }
            Text(
                "Hapet një email i paraplotësuar. Asgjë nuk dërgohet pa konfirmimin tënd.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(20.dp))
            HorizontalDivider()
            Spacer(modifier = Modifier.height(16.dp))

            // Place Details List
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                // Address & City
                DetailRow(
                    icon = Icons.Default.LocationOn,
                    label = "Adresa & Qyteti",
                    value = "${place.address}, ${place.city} (${place.municipality})"
                )

                // Coordinates & Distance
                DetailRow(
                    icon = Icons.Default.Explore,
                    label = "Koordinatat & Distanca",
                    value = "${place.latitude}, ${place.longitude} • ~${place.distanceMeters} m larg"
                )

                // Operator
                if (!place.operator.isNullOrBlank()) {
                    DetailRow(
                        icon = Icons.Default.AccountBalance,
                        label = "Operatori / Organi",
                        value = place.operator
                    )
                }

                // Opening Hours
                if (!place.openingHours.isNullOrBlank()) {
                    DetailRow(
                        icon = Icons.Default.Schedule,
                        label = "Orari i Hapjes",
                        value = place.openingHours
                    )
                }

                // Prayer Facilities
                if (!place.prayerFacilities.isNullOrBlank()) {
                    DetailRow(
                        icon = Icons.Default.Mosque,
                        label = "Kushtet e Lutjes",
                        value = place.prayerFacilities
                    )
                }

                // Wudu & Women's Prayer Area
                val wuduText = if (place.wudu == "yes") "Ka Abdes'hane ✅" else if (place.wudu == "no") "Nuk ka Abdes'hane ❌" else null
                val womenText = if (place.femalePrayerRoom == "yes") "Ka Hapsirë për Gra ✅" else if (place.femalePrayerRoom == "no") "Nuk ka Hapsirë për Gra ❌" else null

                if (wuduText != null || womenText != null) {
                    DetailRow(
                        icon = Icons.Default.CheckCircle,
                        label = "Shërbimet & Lehtësirat",
                        value = listOfNotNull(wuduText, womenText).joinToString(" • ")
                    )
                }

                // Wheelchair
                if (!place.wheelchair.isNullOrBlank()) {
                    DetailRow(
                        icon = Icons.Default.Accessible,
                        label = "Qasja për Karrocë",
                        value = when (place.wheelchair) {
                            "yes" -> "Përshtatur për karrocë ✅"
                            "limited" -> "Kufizuar ⚠️"
                            else -> "Jo e përshtatur ❌"
                        }
                    )
                }

                // Notes
                if (!place.notes.isNullOrBlank()) {
                    DetailRow(
                        icon = Icons.Default.Info,
                        label = "Shënime / Histori",
                        value = place.notes
                    )
                }

                // Data Source Badge
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(top = 8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.CloudDownload,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                        tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (place.isOffline) "Burimi: Kosovo OpenStreetMap Dataset (Offline)" else "Burimi: Live OpenStreetMap Overpass API",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                    )
                }
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

@Composable
private fun DetailRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    value: String
) {
    Row(
        verticalAlignment = Alignment.Top,
        modifier = Modifier.fillMaxWidth()
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier
                .size(22.dp)
                .padding(top = 2.dp)
        )
        Spacer(modifier = Modifier.width(12.dp))
        Column {
            Text(
                text = label,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
            )
            Text(
                text = value,
                fontSize = 14.sp,
                fontWeight = FontWeight.Normal,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}
