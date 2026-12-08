package com.takvimi.shqiptaret.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.engine.CanonicalDayPrayerTimes
import com.example.engine.EngineLocator
import com.example.engine.PrayerEngine
import com.example.util.displayPrayerTime
import com.takvimi.shqiptaret.data.CitySelectionRepository
import com.takvimi.shqiptaret.data.PrayerRepository
import com.takvimi.shqiptaret.model.CityDataset
import com.takvimi.shqiptaret.model.CityMetadata
import com.takvimi.shqiptaret.model.QiblaData
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun OfflinePrayerScreen(
    prayerRepository: PrayerRepository,
    citySelectionRepository: CitySelectionRepository,
    onNavigateToCitySelection: () -> Unit,
    modifier: Modifier = Modifier,
    prayerEngine: PrayerEngine = EngineLocator.getPrayerEngine(LocalContext.current)
) {
    val availableCities = remember { prayerRepository.getAvailableCities() }
    val initialCity = remember(availableCities) { availableCities.firstOrNull()?.id ?: "prishtina" }
    val selectedCityId by citySelectionRepository.selectedCityIdFlow.collectAsState(initial = initialCity)
    val today = remember(selectedCityId) { prayerRepository.getTodayLocalDate(selectedCityId) }
    val formattedDate = remember(today) {
        today.format(DateTimeFormatter.ofPattern("EEEE, d MMMM yyyy", Locale("sq", "AL")))
    }

    var cityInfo by remember(selectedCityId) { mutableStateOf<CityDataset?>(null) }
    var cityMetadata by remember(selectedCityId) { mutableStateOf<CityMetadata?>(null) }
    var qiblaData by remember(selectedCityId) { mutableStateOf<QiblaData?>(null) }
    var todayPrayers by remember(selectedCityId, today) { mutableStateOf<CanonicalDayPrayerTimes?>(null) }
    var loadError by remember(selectedCityId) { mutableStateOf<String?>(null) }

    LaunchedEffect(selectedCityId, today) {
        try {
            cityInfo = prayerRepository.findCityById(selectedCityId)
            cityMetadata = prayerRepository.loadCityMetadata(selectedCityId)
            qiblaData = prayerRepository.loadQibla(selectedCityId)
            todayPrayers = prayerEngine.getPrayerTimesForCityAndDate(selectedCityId, today)
            loadError = null
        } catch (e: Exception) {
            todayPrayers = null
            loadError = "Kohët e namazit nuk mund të llogariten: ${e.message}"
        }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        contentPadding = PaddingValues(top = 16.dp, bottom = 32.dp)
    ) {
        // City Header Card
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("selected_city_header_card"),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.LocationOn,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = cityInfo?.name ?: selectedCityId.replaceFirstChar { it.uppercase() },
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                        Text(
                            text = "${cityInfo?.country ?: ""} • ${formattedDate}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                        )
                    }

                    Button(
                        onClick = onNavigateToCitySelection,
                        modifier = Modifier.testTag("change_city_button")
                    ) {
                        Text("Ndrysho")
                    }
                }
            }
        }

        // Error message if any
        if (loadError != null) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)
                ) {
                    Text(
                        text = "Gabim gjatë leximit të të dhënave: $loadError",
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            }
        }

        // Prayer Times Grid/Cards
        if (todayPrayers != null) {
            val prayers = todayPrayers!!
            item {
                Text(
                    text = "Kohët e Namazit Sot (Llogaritje Astronomike)",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }

            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        PrayerRowItem("Imsaku", displayPrayerTime(prayers.imsak), isNext = false)
                        HorizontalDivider()
                        PrayerRowItem("Sabahu (Fajr)", displayPrayerTime(prayers.fajr), isNext = false)
                        HorizontalDivider()
                        PrayerRowItem("Lindja e Diellit (Shuruq)", displayPrayerTime(prayers.sunrise), isNext = false)
                        HorizontalDivider()
                        PrayerRowItem("Dreka (Dhuhr)", displayPrayerTime(prayers.dhuhr), isNext = false)
                        HorizontalDivider()
                        PrayerRowItem("Ikindia (Asr)", displayPrayerTime(prayers.asr), isNext = false)
                        HorizontalDivider()
                        PrayerRowItem("Akshami (Maghrib)", displayPrayerTime(prayers.maghrib), isNext = false)
                        HorizontalDivider()
                        PrayerRowItem("Jacia (Isha)", displayPrayerTime(prayers.isha), isNext = false)
                    }
                }
            }
        }

        // Qibla Compass Card
        if (qiblaData != null) {
            item {
                QiblaCompassView(
                    qiblaData = qiblaData!!,
                    modifier = Modifier.testTag("qibla_compass_section")
                )
            }
        }

        // Metadata & Methodology Info
        if (cityMetadata != null) {
            val meta = cityMetadata!!
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Info,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Të dhënat e Qytetit & Metodologjia",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Text(
                            text = "Motori: PrayerEngine (Llogaritje e pavarur astronomike)",
                            style = MaterialTheme.typography.bodySmall
                        )
                        Text(
                            text = "Koordinatat: ${String.format("%.4f", meta.latitude)}°N, ${String.format("%.4f", meta.longitude)}°E",
                            style = MaterialTheme.typography.bodySmall
                        )
                        Text(
                            text = "Zona Kohore: ${meta.timezone}",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun PrayerRowItem(
    name: String,
    time: String,
    isNext: Boolean
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = Icons.Default.Schedule,
                contentDescription = null,
                tint = if (isNext) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = name,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = if (isNext) FontWeight.Bold else FontWeight.Normal
            )
        }

        Text(
            text = time,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = if (isNext) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
        )
    }
}
