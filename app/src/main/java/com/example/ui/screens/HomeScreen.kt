package com.example.ui.screens

import android.content.res.Configuration
import android.content.Intent
import android.net.Uri
import androidx.compose.animation.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.database.PrayerProgressEntity
import com.example.data.hijri.HijriConverter
import com.example.data.models.DailyPrayerState
import com.example.data.models.DayPrayerTimes
import com.example.data.models.PrayerStatus
import com.example.data.models.PrayerType
import com.example.engine.MoonPhaseEngine
import com.example.ui.components.AkshamiQuickSheet
import com.example.ui.components.PersonalTrackerCard
import com.example.ui.components.PrayerStatusDialog
import com.example.ui.components.places.SmartPrayerIntegrationCard
import com.example.ui.theme.AntiqueGold
import com.example.ui.theme.TakvimiTheme
import androidx.compose.ui.res.stringResource
import com.example.R
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.example.ui.viewmodels.AkshamiQuickViewModel
import com.example.ui.viewmodels.AppViewModel
import com.example.ui.viewmodels.MosqueViewModel
import com.example.ui.viewmodels.PrayerTrackerViewModel
import com.example.ui.viewmodels.TrackingViewModel
import com.example.util.MISSING_PRAYER_TIME
import com.example.util.displayPrayerTime
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import kotlinx.coroutines.delay
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.temporal.ChronoField
import java.util.*

/**
 * UI State model representing the data displayed on the HomeScreen.
 */
data class PrayerPillData(
    val name: String,
    val time: String,
    val isNext: Boolean
)

data class HomeScreenUiState(
    val regionName: String = "Prishtinë",
    val countryName: String = "KOSOVË",
    val cityName: String = "PRISHTINA",
    val dateLine1: String = "E Mërkurë, 10",
    val dateLine2: String = "Qershor",
    val currentPrayerName: String = "",
    val nextPrayerName: String = "JACIA",
    val nextPrayerTime: String = "—",
    val countdownText: String = "—",
    val prayerProgress: Float = 0.45f,
    val dailyPrayersPills: List<PrayerPillData> = emptyList(),
    val gregorianDateText: String = "",
    val hijriDateText: String = "23 DHUL-HIXHXHE 1447 H",
    val compactDateFormatted: String = "",
    val displayedPrayers: List<Pair<String, String>> = emptyList(),
    val isToday: Boolean = true,
    val dayOffset: Int = 0,
    val activeEventName: String? = null,
    val activeEventRouteId: String? = null,
    val nearestMosqueName: String? = null,
    val nearestMosqueDistanceMeters: Int = 0,
    val nearestMosqueWalkingMinutes: Int = 0,
    val isMosqueLoading: Boolean = false,
    val minutesUntilNextPrayer: Int = 0,
    val ramadanDaysRemaining: Long = 0L,
    val isRamadanActive: Boolean = false,
    val lastReadTitle: String? = null,
    val dailyAyahSurahName: String? = null,
    val dailyAyahVerseNumber: Int? = null,
    val dailyAyahArabic: String? = null,
    val dailyAyahAlbanian: String? = null
)

/**
 * Format date in Albanian locale:
 * Line 1: "E Mërkurë, 10"
 * Line 2: "Qershor"
 */
fun formatAlbanianHeaderDate(date: LocalDate): Pair<String, String> {
    val dayOfWeekSq = when (date.dayOfWeek) {
        java.time.DayOfWeek.MONDAY -> "E Hënë"
        java.time.DayOfWeek.TUESDAY -> "E Martë"
        java.time.DayOfWeek.WEDNESDAY -> "E Mërkurë"
        java.time.DayOfWeek.THURSDAY -> "E Enjte"
        java.time.DayOfWeek.FRIDAY -> "E Premte"
        java.time.DayOfWeek.SATURDAY -> "E Shtunë"
        java.time.DayOfWeek.SUNDAY -> "E Diel"
    }
    val monthSq = when (date.monthValue) {
        1 -> "Janar"
        2 -> "Shkurt"
        3 -> "Mars"
        4 -> "Prill"
        5 -> "Maj"
        6 -> "Qershor"
        7 -> "Korrik"
        8 -> "Gusht"
        9 -> "Shtator"
        10 -> "Tetor"
        11 -> "Nëntor"
        12 -> "Dhjetor"
        else -> ""
    }
    return Pair("$dayOfWeekSq, ${date.dayOfMonth}", monthSq)
}

/**
 * Stateful HomeScreen composable that collects reactive StateFlows from ViewModels
 * and coordinates user interactions.
 */
@Composable
fun HomeScreen(
    onNavigateToSettings: () -> Unit,
    viewModel: AppViewModel,
    onNavigateToTab: (String) -> Unit,
    onNavigateToRamadanKnowledge: () -> Unit = {},
    onNavigateToArticle: (String, String) -> Unit = { _, _ -> },
    onNavigateToHijriCalendar: () -> Unit = {},
    onNavigateToBirthdateConverter: () -> Unit = {},
    onNavigateToMasjids: () -> Unit = {},
    onNavigateToSearch: () -> Unit = { onNavigateToTab("quran") },
    modifier: Modifier = Modifier
) {
    val activeZoneId = viewModel.prayerEngine.getEffectiveZoneId()
    val akshamiQuickViewModel: AkshamiQuickViewModel = viewModel()
    val akshamiQuickUiState by akshamiQuickViewModel.uiState.collectAsStateWithLifecycle()
    var showAkshamiQuickSheet by remember { mutableStateOf(false) }

    LaunchedEffect(viewModel.locationProvider) {
        akshamiQuickViewModel.attachLocationProvider(viewModel.locationProvider)
    }

    // Canonical City Selection
    val selectedCityId by viewModel.citySelectionRepository.selectedCityIdFlow.collectAsStateWithLifecycle(initialValue = "prishtina")
    val cityDataset = remember(selectedCityId) {
        viewModel.prayerRepository.findCityById(selectedCityId)
    }

    val regionName by viewModel.currentRegionName.collectAsStateWithLifecycle()
    val countryNameUpper = remember(cityDataset) {
        cityDataset?.country?.uppercase() ?: "KOSOVË"
    }
    val cityNameUpper = remember(cityDataset, regionName) {
        cityDataset?.name?.uppercase() ?: regionName.replace("Kosova (", "").replace(")", "").trim().uppercase()
    }

    // Day Offset Navigation (← and →)
    var dayOffset by remember { mutableIntStateOf(0) }
    val lifecycleOwner = LocalLifecycleOwner.current
    var currentDate by remember(activeZoneId) { mutableStateOf(LocalDate.now(activeZoneId)) }
    LaunchedEffect(activeZoneId) {
        while (true) {
            val now = LocalDate.now(activeZoneId)
            if (now != currentDate) currentDate = now
            val nextMidnightMillis = LocalDate.now(activeZoneId).plusDays(1)
                .atStartOfDay(activeZoneId)
                .toInstant()
                .toEpochMilli()
            val delayMillis = (nextMidnightMillis - System.currentTimeMillis()).coerceAtLeast(1_000L)
            delay(delayMillis)
            currentDate = LocalDate.now(activeZoneId)
        }
    }
    DisposableEffect(lifecycleOwner, activeZoneId) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                currentDate = LocalDate.now(activeZoneId)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    val effectiveDate = remember(dayOffset, currentDate) {
        currentDate.plusDays(dayOffset.toLong())
    }

    LaunchedEffect(currentDate, dayOffset) {
        if (dayOffset == 0) {
            viewModel.refreshKmshTodayForCivilDate()
        }
    }

    val (dateLine1, dateLine2) = remember(effectiveDate) {
        formatAlbanianHeaderDate(effectiveDate)
    }

    val hijriDateText = remember(effectiveDate) {
        val hijrahDate = HijriConverter.toHijri(effectiveDate)
        HijriConverter.formatHijri(hijrahDate).replace(" AH", " H").uppercase()
    }

    // Prayer State
    val prayerState by viewModel.prayerState.collectAsStateWithLifecycle()
    // Source-aware KMSH flows (regional when REGIONAL selected)
    val kmshTodayPrayers by viewModel.todayPrayerList.collectAsStateWithLifecycle()
    val kmshNextName by viewModel.nextPrayerName.collectAsStateWithLifecycle()
    val kmshNextTime by viewModel.nextPrayerTime.collectAsStateWithLifecycle()
    val kmshCountdown by viewModel.nextPrayerCountdown.collectAsStateWithLifecycle()
    val prayerTimeSource by viewModel.prayerTimeSource.collectAsStateWithLifecycle()
    val monthTakvimiDays by viewModel.monthTakvimiDays.collectAsStateWithLifecycle()
    val dailyAyahPair by viewModel.dailyAyah.collectAsStateWithLifecycle()

    val mosqueViewModel: MosqueViewModel = viewModel()
    val mosqueUiState by mosqueViewModel.uiState.collectAsStateWithLifecycle()
    val nearestMosque = mosqueViewModel.getNearestMosque()

    val trackingViewModel: TrackingViewModel = viewModel()
    val trackingProgress by trackingViewModel.prayerProgress.collectAsStateWithLifecycle()

    val personalTrackerViewModel: PrayerTrackerViewModel = viewModel()
    val personalTrackerUiState by personalTrackerViewModel.uiState.collectAsStateWithLifecycle()

    val prayerPrefs by viewModel.prayerPreferencesManager.preferencesFlow.collectAsStateWithLifecycle(
        initialValue = com.example.data.preferences.PrayerCalculationSettings(
            calculationMethod = "Regional Reference (Kosova)",
            asrMadhab = "Hanafi",
            highLatitudeRule = "Middle of the night"
        )
    )

    // Query offset prayer times if not today
    var offsetDayPrayers by remember { mutableStateOf<DayPrayerTimes?>(null) }
    LaunchedEffect(effectiveDate, selectedCityId) {
        if (dayOffset != 0) {
            offsetDayPrayers = viewModel.prayerEngine.getPrayerTimesForDate(effectiveDate)
        } else {
            offsetDayPrayers = null
        }
    }

    // Personal daily tracking follows the canonical prayer-zone date instead of the device clock.
    LaunchedEffect(effectiveDate) {
        personalTrackerViewModel.selectDate(effectiveDate.toString())
    }

    // Source-aware prayer list: use KMSH times when KMSH selected, else regional.
    val todayPrayers = if (prayerTimeSource == com.example.data.kmsh.PrayerTimeSource.KMSH_OFFICIAL && kmshTodayPrayers.isNotEmpty()) {
        kmshTodayPrayers
    } else {
        prayerState.todayPrayers
    }
    val displayedPrayers = remember(dayOffset, todayPrayers, offsetDayPrayers) {
        if (dayOffset == 0) {
            if (todayPrayers.isNotEmpty()) todayPrayers.map { (name, time) ->
                name to displayPrayerTime(time)
            } else listOf(
                "Imsaku" to "--:--",
                "Sabahu" to "--:--",
                "Lindja e Diellit" to "--:--",
                "Dreka" to "--:--",
                "Ikindia" to "--:--",
                "Akshami" to "--:--",
                "Jacia" to "--:--"
            )
        } else {
            val dp = offsetDayPrayers
            if (dp != null) {
                listOf(
                    "Imsaku" to displayPrayerTime(dp.imsak),
                    "Sabahu" to displayPrayerTime(dp.fajr),
                    "Lindja e Diellit" to displayPrayerTime(dp.sunrise),
                    "Dreka" to displayPrayerTime(dp.dhuhr),
                    "Ikindia" to displayPrayerTime(dp.asr),
                    "Akshami" to displayPrayerTime(dp.maghrib),
                    "Jacia" to displayPrayerTime(dp.isha)
                )
            } else {
                listOf(
                    "Imsaku" to "--:--",
                    "Sabahu" to "--:--",
                    "Lindja e Diellit" to "--:--",
                    "Dreka" to "--:--",
                    "Ikindia" to "--:--",
                    "Akshami" to "--:--",
                    "Jacia" to "--:--"
                )
            }
        }
    }

    // Obligatory Next Prayer (source-aware)
    val nextName = if (prayerTimeSource == com.example.data.kmsh.PrayerTimeSource.KMSH_OFFICIAL && kmshNextName.isNotBlank()) {
        kmshNextName
    } else {
        prayerState.nextPrayer
    }
    val nextTime = if (prayerTimeSource == com.example.data.kmsh.PrayerTimeSource.KMSH_OFFICIAL && kmshNextTime.isNotBlank()) {
        kmshNextTime
    } else {
        prayerState.nextPrayerTime
    }
    val nextObligatoryName = when (nextName) {
        "Imsaku" -> "Sabahu"
        "Lindja e Diellit" -> "Dreka"
        else -> nextName
    }
    val nextObligatoryTime = displayedPrayers
        .find { it.first.equals(nextObligatoryName, ignoreCase = true) }
        ?.second
        ?.takeIf { it.isNotBlank() }
        ?: displayPrayerTime(nextTime)

    // Countdown formatting (source-aware)
    // Use KMSH countdown only when the KMSH next-prayer state is genuinely available
    // (next name non-blank). Otherwise fall back to the Regional countdown so we never
    // interpret an unavailable sentinel ("") as a valid zero countdown.
    val (remH, remM, remS) = if (prayerTimeSource == com.example.data.kmsh.PrayerTimeSource.KMSH_OFFICIAL && kmshNextName.isNotBlank() && kmshCountdown.isNotBlank()) {
        val parts = kmshCountdown.split(":")
        Triple(parts.getOrNull(0)?.toIntOrNull() ?: 0, parts.getOrNull(1)?.toIntOrNull() ?: 0, parts.getOrNull(2)?.toIntOrNull() ?: 0)
    } else {
        Triple(prayerState.remainingHours, prayerState.remainingMinutes, prayerState.remainingSeconds)
    }
    val hasResolvedNextPrayer =
        nextObligatoryName.isNotBlank() && nextObligatoryTime != MISSING_PRAYER_TIME

    val countdownFormatted = remember(
        remH,
        remM,
        remS,
        dayOffset,
        hasResolvedNextPrayer
    ) {
        if (dayOffset == 0) {
            if (!hasResolvedNextPrayer) {
                MISSING_PRAYER_TIME
            } else if (remH > 0) {
                "$remH orë, $remM min, $remS sek"
            } else if (remM > 0) {
                "$remM min, $remS sek"
            } else {
                "$remS sek"
            }
        } else {
            if (dayOffset > 0) "+$dayOffset ditë" else "$dayOffset ditë"
        }
    }

    val dailyPills = remember(displayedPrayers, nextObligatoryName) {
        listOf("Sabahu", "Dreka", "Ikindia", "Akshami", "Jacia").map { pName ->
            val pTime = displayedPrayers.find { it.first.equals(pName, ignoreCase = true) }?.second ?: "--:--"
            PrayerPillData(
                name = pName,
                time = pTime,
                isNext = pName.equals(nextObligatoryName, ignoreCase = true)
            )
        }
    }

    // Islamic Event for today
    val todayDateStr = remember(effectiveDate) { effectiveDate.toString() }
    val todayTakvimiDay = monthTakvimiDays.find { it.date == todayDateStr }
    val (eventName, eventRouteId) = remember(todayTakvimiDay) {
        if (todayTakvimiDay != null && todayTakvimiDay.events.isNotEmpty()) {
            val name = todayTakvimiDay.events.first()
            val route = when {
                name.contains("Muharrem", ignoreCase = true) || name.contains("Viti i Ri", ignoreCase = true) -> "muharrem"
                name.contains("Mevlud", ignoreCase = true) -> "mevlud"
                name.contains("Miraxh", ignoreCase = true) -> "miraxh"
                name.contains("Berat", ignoreCase = true) -> "berat"
                name.contains("Fitër Bajram", ignoreCase = true) -> "fiter_bajram"
                name.contains("Kurban Bajram", ignoreCase = true) -> "kurban_bajram"
                name.contains("Ashura", ignoreCase = true) -> "ashura"
                name.contains("Ramazani", ignoreCase = true) -> "ramazani"
                else -> null
            }
            Pair(name, route)
        } else {
            Pair(null, null)
        }
    }

    val ramadanDaysRemaining = remember(effectiveDate, activeZoneId) {
        HijriConverter.daysUntilNextRamadan(effectiveDate).coerceAtLeast(0L)
    }

    val isRamadanActive = remember(effectiveDate, activeZoneId) {
        HijriConverter.toHijri(effectiveDate).get(ChronoField.MONTH_OF_YEAR) == 9
    }

    val minutesUntilNext = (remH * 60 + remM).coerceAtLeast(0)

    val uiState = HomeScreenUiState(
        regionName = regionName,
        countryName = countryNameUpper,
        cityName = cityNameUpper,
        dateLine1 = dateLine1,
        dateLine2 = dateLine2,
        currentPrayerName = prayerState.currentPrayer,
        nextPrayerName = nextObligatoryName.uppercase().ifBlank { "—" },
        nextPrayerTime = nextObligatoryTime,
        countdownText = countdownFormatted,
        prayerProgress = prayerState.progress,
        dailyPrayersPills = dailyPills,
        gregorianDateText = "$dateLine1 $dateLine2",
        hijriDateText = hijriDateText,
        compactDateFormatted = "$dateLine1 $dateLine2 · $hijriDateText",
        displayedPrayers = displayedPrayers,
        isToday = dayOffset == 0,
        dayOffset = dayOffset,
        activeEventName = eventName,
        activeEventRouteId = eventRouteId,
        nearestMosqueName = nearestMosque?.name,
        nearestMosqueDistanceMeters = nearestMosque?.distanceMeters ?: 0,
        nearestMosqueWalkingMinutes = nearestMosque?.let { (it.distanceMeters / 80).coerceAtLeast(1) } ?: 0,
        isMosqueLoading = mosqueUiState.isLoading,
        minutesUntilNextPrayer = minutesUntilNext,
        ramadanDaysRemaining = ramadanDaysRemaining,
        isRamadanActive = isRamadanActive,
        lastReadTitle = viewModel.readingProgressRepository.lastReadSection,
        dailyAyahSurahName = dailyAyahPair?.first?.name,
        dailyAyahVerseNumber = dailyAyahPair?.second?.verse,
        dailyAyahArabic = dailyAyahPair?.second?.arabic,
        dailyAyahAlbanian = dailyAyahPair?.second?.albanian
    )

    var showInfoDialog by remember { mutableStateOf(false) }

    if (showInfoDialog) {
        val isKosovo = remember(cityDataset, countryNameUpper, regionName) {
            cityDataset?.countryCode.equals("XK", ignoreCase = true) ||
            cityDataset?.country.equals("Kosovo", ignoreCase = true) ||
            countryNameUpper.contains("KOSOV", ignoreCase = true) ||
            regionName.contains("Kosova", ignoreCase = true)
        }

        CalculationMethodBottomSheet(
            isKosovo = isKosovo,
            countryName = countryNameUpper,
            cityName = cityNameUpper,
            timezone = activeZoneId.id,
            methodName = prayerPrefs.calculationMethod,
            fajrAngle = "18.0°",
            ishaAngle = if (isKosovo) "16.5°" else if (prayerPrefs.calculationMethod.contains("ISNA", ignoreCase = true)) "15.0°" else "17.0°",
            asrMadhab = if (isKosovo) "Hanafi" else prayerPrefs.asrMadhab,
            highLatitudeRule = prayerPrefs.highLatitudeRule,
            onDismiss = { showInfoDialog = false },
            onOpenSettings = {
                showInfoDialog = false
                onNavigateToSettings()
            },
            regionalProposal = viewModel.regionalProposal.collectAsState().value,
            onAcceptRegionalProfile = { viewModel.acceptRegionalProposal() },
            onRejectRegionalProfile = { viewModel.rejectRegionalProposal() },
            onDeferRegionalProfile = { viewModel.deferRegionalProposal() }
        )
    }

    HomeScreenContent(
        uiState = uiState,
        trackingProgress = trackingProgress,
        personalTrackerState = personalTrackerUiState.dailyPrayerState,
        isTrackerDialogVisible = personalTrackerUiState.isDialogVisible,
        onLocationClick = onNavigateToSettings,
        onSearchClick = onNavigateToSearch,
        onInfoClick = { showInfoDialog = true },
        onPrevDayClick = { dayOffset-- },
        onNextDayClick = { dayOffset++ },
        onResetTodayClick = { dayOffset = 0 },
        onQuickActionClick = onNavigateToTab,
        onDateClick = onNavigateToHijriCalendar,
        onEventClick = { category, routeId -> onNavigateToArticle(category, routeId) },
        onRamadanKnowledgeClick = onNavigateToRamadanKnowledge,
        onMasjidsClick = onNavigateToMasjids,
        onAkshamiQuickSheetClick = {
            showAkshamiQuickSheet = true
            akshamiQuickViewModel.refreshNearestMosque()
        },
        onLibraryClick = { onNavigateToTab("library") },
        onQuranClick = { onNavigateToTab("quran") },
        onTrackerNodeClick = { prayerType -> personalTrackerViewModel.onPrayerNodeClicked(prayerType) },
        onTrackerStatusSelect = { status -> personalTrackerViewModel.updatePrayerStatus(status) },
        onTrackerDialogDismiss = { personalTrackerViewModel.dismissDialog() },
        onPrayerToggle = { prayerName, isCompleted ->
            trackingViewModel.togglePrayer(prayerName, isCompleted)
            val futureCompletedCount = listOf(
                if (prayerName.lowercase() in listOf("sabahu", "fajr")) isCompleted else trackingProgress?.fajr == true,
                if (prayerName.lowercase() in listOf("dreka", "dhuhr")) isCompleted else trackingProgress?.dhuhr == true,
                if (prayerName.lowercase() in listOf("ikindia", "asr")) isCompleted else trackingProgress?.asr == true,
                if (prayerName.lowercase() in listOf("akshami", "maghrib")) isCompleted else trackingProgress?.maghrib == true,
                if (prayerName.lowercase() in listOf("jacia", "isha")) isCompleted else trackingProgress?.isha == true
            ).count { it }
            if (futureCompletedCount == 5 && isCompleted) {
                onNavigateToTab("prayer_completion")
            }
        },
        date = effectiveDate,
        modifier = modifier
    )

    if (showAkshamiQuickSheet) {
        val context = LocalContext.current
        AkshamiQuickSheet(
            uiState = akshamiQuickUiState,
            countdownText = uiState.countdownText,
            personalTrackerState = personalTrackerUiState.dailyPrayerState,
            onPrayerNodeClick = { prayerType ->
                personalTrackerViewModel.onPrayerNodeClicked(prayerType)
            },
            onViewTrackerClick = {
                showAkshamiQuickSheet = false
                onNavigateToTab("tracking")
            },
            onRefreshLocation = { akshamiQuickViewModel.refreshNearestMosque() },
            onNavigate = { mosque ->
                showAkshamiQuickSheet = false
                val walkingUri = Uri.parse(
                    "google.navigation:q=${mosque.mosqueLatitude},${mosque.mosqueLongitude}&mode=w"
                )
                val mapsIntent = Intent(Intent.ACTION_VIEW, walkingUri)
                    .setPackage("com.google.android.apps.maps")
                if (mapsIntent.resolveActivity(context.packageManager) != null) {
                    context.startActivity(mapsIntent)
                } else {
                    val webWalkingUri = Uri.parse(
                        "https://www.google.com/maps/dir/?api=1&destination=${mosque.mosqueLatitude},${mosque.mosqueLongitude}&travelmode=walking"
                    )
                    val fallbackIntent = Intent(Intent.ACTION_VIEW, webWalkingUri)
                    if (fallbackIntent.resolveActivity(context.packageManager) != null) {
                        context.startActivity(fallbackIntent)
                    } else {
                        android.widget.Toast.makeText(
                            context,
                            "Nuk u gjet aplikacion për navigim.",
                            android.widget.Toast.LENGTH_SHORT
                        ).show()
                    }
                }
            },
            onDismiss = { showAkshamiQuickSheet = false }
        )
    }
}

/**
 * Stateless HomeScreen content composable matching reference redesign.
 */
@Composable
fun HomeScreenContent(
    uiState: HomeScreenUiState,
    trackingProgress: PrayerProgressEntity? = null,
    personalTrackerState: DailyPrayerState = DailyPrayerState(),
    isTrackerDialogVisible: Boolean = false,
    onLocationClick: () -> Unit = {},
    onSearchClick: () -> Unit = {},
    onInfoClick: () -> Unit = {},
    onPrevDayClick: () -> Unit = {},
    onNextDayClick: () -> Unit = {},
    onResetTodayClick: () -> Unit = {},
    onQuickActionClick: (String) -> Unit = {},
    onDateClick: () -> Unit = {},
    onEventClick: (String, String) -> Unit = { _, _ -> },
    onRamadanKnowledgeClick: () -> Unit = {},
    onMasjidsClick: () -> Unit = {},
    onAkshamiQuickSheetClick: () -> Unit = onMasjidsClick,
    onLibraryClick: () -> Unit = {},
    onQuranClick: () -> Unit = {},
    onTrackerNodeClick: (PrayerType) -> Unit = {},
    onTrackerStatusSelect: (PrayerStatus) -> Unit = {},
    onTrackerDialogDismiss: () -> Unit = {},
    onPrayerToggle: (String, Boolean) -> Unit = { _, _ -> },
    date: LocalDate,
    modifier: Modifier = Modifier
) {
    val darkCardBackground = Color(0xFF141824)
    val appBackground = Color(0xFF0A0D16)

    Scaffold(
        modifier = modifier,
        containerColor = appBackground,
        contentWindowInsets = WindowInsets(0, 0, 0, 0)
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color(0xFF0F1526),
                            appBackground
                        ),
                        startY = 0f,
                        endY = 600f
                    )
                )
                .verticalScroll(rememberScrollState())
                .padding(bottom = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 640.dp)
                    .padding(horizontal = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Spacer(modifier = Modifier.height(16.dp))

                // ==========================================
                // 1. LOCATION HEADER + TOP ACTIONS ROW
                // ==========================================
                HomeLocationAndActionsHeader(
                    countryName = uiState.countryName,
                    cityName = uiState.cityName,
                    dateLine1 = uiState.dateLine1,
                    dateLine2 = uiState.dateLine2,
                    onLocationClick = onLocationClick,
                    onSearchClick = onSearchClick,
                    onInfoClick = onInfoClick,
                    onSettingsClick = onLocationClick
                )

                Spacer(modifier = Modifier.height(20.dp))

                // ==========================================
                // 2. MAIN NEXT-PRAYER HERO CARD
                // ==========================================
                NextPrayerHeroCard(
                    hijriDateText = uiState.hijriDateText,
                    nextPrayerName = uiState.nextPrayerName,
                    nextPrayerTime = uiState.nextPrayerTime,
                    countdownText = uiState.countdownText,
                    progress = uiState.prayerProgress,
                    isToday = uiState.isToday,
                    onPrevDayClick = onPrevDayClick,
                    onNextDayClick = onNextDayClick,
                    onResetTodayClick = onResetTodayClick
                )

                Spacer(modifier = Modifier.height(24.dp))

                // ==========================================
                // 3. OFFICIAL PRAYER TIMES SECTION
                // ==========================================
                OfficialPrayerTimesSection(
                    displayedPrayers = uiState.displayedPrayers,
                    nextObligatoryName = uiState.nextPrayerName,
                    trackingProgress = trackingProgress,
                    isToday = uiState.isToday,
                    onPrayerToggle = onPrayerToggle
                )

                Spacer(modifier = Modifier.height(20.dp))

                // ==========================================
                // 5. QUICK ACTIONS ROW (Kurani, Kibla, Dhikër, Dua)
                // ==========================================
                HomeQuickActionsRow(
                    onActionClick = onQuickActionClick
                )

                Spacer(modifier = Modifier.height(16.dp))

                // ==========================================
                // 6. COMPACT HIJRI DATE CARD
                // ==========================================
                CompactDateCard(
                    formattedDate = uiState.compactDateFormatted,
                    onClick = onDateClick
                )

                Spacer(modifier = Modifier.height(16.dp))

                // Event Banner if active today
                if (uiState.activeEventName != null && uiState.activeEventRouteId != null) {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                if (uiState.activeEventRouteId == "ramazani") {
                                    onEventClick("adhurimet", "ramazani")
                                } else {
                                    onEventClick("events", uiState.activeEventRouteId)
                                }
                            }
                            .testTag("home_event_banner"),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = darkCardBackground),
                        border = BorderStroke(1.dp, AntiqueGold.copy(alpha = 0.3f))
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .background(AntiqueGold.copy(alpha = 0.15f), CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Event,
                                        contentDescription = null,
                                        tint = AntiqueGold
                                    )
                                }
                                Column {
                                    Text(
                                        text = "Ngjarje e Rëndësishme",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = AntiqueGold,
                                        fontWeight = FontWeight.Bold,
                                        letterSpacing = 1.sp
                                    )
                                    Text(
                                        text = uiState.activeEventName,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                contentDescription = "Lexo më shumë",
                                tint = AntiqueGold
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(16.dp))
                }

                // Smart Prayer & Nearest Mosque Card
                SmartPrayerIntegrationCard(
                    nextPrayerName = uiState.nextPrayerName,
                    minutesUntilNextPrayer = uiState.minutesUntilNextPrayer,
                    nearestMosqueName = uiState.nearestMosqueName,
                    distanceMeters = uiState.nearestMosqueDistanceMeters,
                    walkingTimeMinutes = uiState.nearestMosqueWalkingMinutes,
                    isLoading = uiState.isMosqueLoading,
                    onNavigate = onMasjidsClick,
                    onOpenQuickSheet = onAkshamiQuickSheetClick
                )

                Spacer(modifier = Modifier.height(16.dp))

                // Personal Prayer Tracker Card
                PersonalTrackerCard(
                    dailyPrayerState = personalTrackerState,
                    onPrayerNodeClick = onTrackerNodeClick,
                    onViewTrackerClick = { onQuickActionClick("tracking") }
                )

                if (isTrackerDialogVisible) {
                    PrayerStatusDialog(
                        onStatusSelected = onTrackerStatusSelect,
                        onDismissRequest = onTrackerDialogDismiss
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Moon Phase Card
                MoonPhaseCard(date = date)

                Spacer(modifier = Modifier.height(16.dp))

                // Active Ramadan Dashboard (during Ramadan)
                if (uiState.isRamadanActive) {
                    RamadanDashboardCard(date = date)
                    Spacer(modifier = Modifier.height(16.dp))
                }

                // Today In Islamic History Card
                TodayInIslamicHistoryCard()

                Spacer(modifier = Modifier.height(16.dp))

                // Dua of the Day Card
                DuaOfTheDayCard()

                Spacer(modifier = Modifier.height(16.dp))

                // Recommended Dhikr Card
                RecommendedDhikrCard()

                // Continue Reading Section
                if (uiState.lastReadTitle != null) {
                    Spacer(modifier = Modifier.height(16.dp))
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onLibraryClick() }
                            .testTag("home_continue_reading_card"),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = darkCardBackground),
                        border = BorderStroke(1.dp, AntiqueGold.copy(alpha = 0.2f))
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.MenuBook,
                                contentDescription = "Vazhdo Leximin",
                                tint = AntiqueGold,
                                modifier = Modifier.size(32.dp)
                            )
                            Spacer(modifier = Modifier.width(16.dp))
                            Column {
                                Text(
                                    text = "Vazhdo Leximin",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = Color.White.copy(alpha = 0.7f)
                                )
                                Text(
                                    text = uiState.lastReadTitle,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }

                // Ramadan Countdown Card
                if (uiState.ramadanDaysRemaining > 0) {
                    Spacer(modifier = Modifier.height(16.dp))
                    RamadanCountdownCard(
                        daysRemaining = uiState.ramadanDaysRemaining,
                        onClick = onRamadanKnowledgeClick,
                        date = date
                    )
                }

                // Daily Ayah (Ajeti i Ditës)
                if (uiState.dailyAyahArabic != null && uiState.dailyAyahAlbanian != null) {
                    Spacer(modifier = Modifier.height(16.dp))
                    DailyAyahCard(
                        surahName = uiState.dailyAyahSurahName ?: "",
                        verseNumber = uiState.dailyAyahVerseNumber ?: 1,
                        arabicText = uiState.dailyAyahArabic,
                        albanianText = uiState.dailyAyahAlbanian,
                        onClick = onQuranClick
                    )
                }
            }
        }
    }
}

/**
 * 1. Location Header & Top Actions Row
 * Top left: KOSOVË • PRISHTINA / E Mërkurë, 10 / Qershor
 * Top right: [ 🔍 ] [ ℹ️ ] [ ⚙️ ]
 */
@Composable
fun HomeLocationAndActionsHeader(
    countryName: String,
    cityName: String,
    dateLine1: String,
    dateLine2: String,
    onLocationClick: () -> Unit,
    onSearchClick: () -> Unit,
    onInfoClick: () -> Unit,
    onSettingsClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .testTag("home_location_header"),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top
    ) {
        // Location & Date Header (Clickable to switch city/location)
        Column(
            modifier = Modifier
                .weight(1f)
                .clip(RoundedCornerShape(12.dp))
                .clickable(onClick = onLocationClick)
                .padding(end = 8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = "$countryName • $cityName",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = AntiqueGold,
                    letterSpacing = 1.2.sp
                )
                Icon(
                    imageVector = Icons.Default.ArrowDropDown,
                    contentDescription = "Zgjidh Qytetin",
                    tint = AntiqueGold,
                    modifier = Modifier.size(16.dp)
                )
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = dateLine1,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )
            Text(
                text = dateLine2,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )
        }

        // Action Buttons: [ 🔍 ] [ ℹ️ ] [ ⚙️ ]
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Search button
            Surface(
                onClick = onSearchClick,
                shape = RoundedCornerShape(12.dp),
                color = Color(0xFF1B2030),
                modifier = Modifier
                    .size(44.dp)
                    .testTag("top_search_button")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Default.Search,
                        contentDescription = "Kërko",
                        tint = Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            // Information button
            Surface(
                onClick = onInfoClick,
                shape = RoundedCornerShape(12.dp),
                color = Color(0xFF1B2030),
                modifier = Modifier
                    .size(44.dp)
                    .testTag("top_info_button")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Default.Info,
                        contentDescription = "Informacion rreth metodës",
                        tint = AntiqueGold,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            // Settings button (Filled Accent)
            Surface(
                onClick = onSettingsClick,
                shape = RoundedCornerShape(12.dp),
                color = AntiqueGold,
                modifier = Modifier
                    .size(44.dp)
                    .testTag("top_settings_button")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Default.Settings,
                        contentDescription = "Cilësimet",
                        tint = Color(0xFF10141E),
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
        }
    }
}

/**
 * 2. Next Prayer Hero Card matching reference screenshot layout:
 * - Top header row: ←  23 DHUL-HIXHXHE 1447 H  →
 * - Visual prayer progress arc graphic
 * - Next Prayer title label + Prayer name + Time pill (next calculated time)
 * - Countdown text (-1 orë, 10 min, 42 sek)
 * - Horizontal progress bar
 */
@Composable
fun NextPrayerHeroCard(
    hijriDateText: String,
    nextPrayerName: String,
    nextPrayerTime: String,
    countdownText: String,
    progress: Float,
    isToday: Boolean,
    onPrevDayClick: () -> Unit,
    onNextDayClick: () -> Unit,
    onResetTodayClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("home_next_prayer_hero_card"),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF121622)),
        border = BorderStroke(1.dp, AntiqueGold.copy(alpha = 0.25f))
    ) {
        Column(
            modifier = Modifier
                .padding(20.dp)
                .fillMaxWidth()
        ) {
            // Hijri Date Header Row with Day Navigation
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    onClick = onPrevDayClick,
                    shape = CircleShape,
                    color = Color(0xFF1C2232),
                    modifier = Modifier
                        .size(40.dp)
                        .testTag("prev_day_button")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.ArrowBack,
                            contentDescription = "Dita e mëparshme",
                            tint = Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                Text(
                    text = hijriDateText,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = AntiqueGold,
                    letterSpacing = 1.1.sp,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f)
                )

                Surface(
                    onClick = onNextDayClick,
                    shape = CircleShape,
                    color = Color(0xFF1C2232),
                    modifier = Modifier
                        .size(40.dp)
                        .testTag("next_day_button")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.ArrowForward,
                            contentDescription = "Dita e ardhshme",
                            tint = Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            if (!isToday) {
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center
                ) {
                    Surface(
                        onClick = onResetTodayClick,
                        shape = RoundedCornerShape(12.dp),
                        color = AntiqueGold.copy(alpha = 0.2f),
                        border = BorderStroke(1.dp, AntiqueGold)
                    ) {
                        Text(
                            text = "Kthehu në ditën e sotme",
                            style = MaterialTheme.typography.labelMedium,
                            color = AntiqueGold,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Prayer Day Arc Curve Graphic
            PrayerDayProgressArc(
                progress = progress,
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(16.dp))

            // Next Prayer Label & Time Pill
            Text(
                text = "NAMAZI I RADHËS",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = AntiqueGold,
                letterSpacing = 1.2.sp
            )

            Spacer(modifier = Modifier.height(4.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = nextPrayerName,
                    style = MaterialTheme.typography.headlineLarge,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color.White
                )

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = Color(0xFF222B3D)
                ) {
                    Text(
                        text = nextPrayerTime,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Countdown Block
            Text(
                text = "KOHË E MBETUR",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = Color.White.copy(alpha = 0.6f),
                letterSpacing = 1.1.sp
            )

            Spacer(modifier = Modifier.height(4.dp))

            Text(
                text = countdownText,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )

            Spacer(modifier = Modifier.height(16.dp))

            // Horizontal Progress Bar with end dot
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .background(Color(0xFF222B3D))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .fillMaxWidth(fraction = progress.coerceIn(0.01f, 1.0f))
                        .background(
                            Brush.horizontalGradient(
                                colors = listOf(
                                    AntiqueGold.copy(alpha = 0.6f),
                                    AntiqueGold
                                )
                            )
                        )
                )
            }
        }
    }
}

/**
 * Custom Canvas drawing for prayer day arc timeline curve with glowing active dot.
 */
@Composable
fun PrayerDayProgressArc(
    progress: Float,
    modifier: Modifier = Modifier
) {
    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(80.dp)
    ) {
        val width = size.width
        val height = size.height

        val startX = 24.dp.toPx()
        val endX = width - 24.dp.toPx()
        val baselineY = height - 12.dp.toPx()
        val apexY = 16.dp.toPx()

        // Draw dotted baseline
        drawDottedLine(
            start = Offset(startX, baselineY),
            end = Offset(endX, baselineY),
            color = Color.White.copy(alpha = 0.15f),
            strokeWidth = 2.dp.toPx()
        )

        // Draw background arc path
        val bgPath = Path().apply {
            moveTo(startX, baselineY)
            quadraticTo((startX + endX) / 2f, apexY, endX, baselineY)
        }

        drawPath(
            path = bgPath,
            color = Color.White.copy(alpha = 0.12f),
            style = Stroke(
                width = 3.dp.toPx(),
                cap = StrokeCap.Round
            )
        )

        // Quadratic Parametric curve P(t) = (1-t)^2 * P0 + 2(1-t)t * P1 + t^2 * P2
        val t = progress.coerceIn(0f, 1f)
        val p0 = Offset(startX, baselineY)
        val p1 = Offset((startX + endX) / 2f, apexY)
        val p2 = Offset(endX, baselineY)

        val activeX = (1 - t) * (1 - t) * p0.x + 2 * (1 - t) * t * p1.x + t * t * p2.x
        val activeY = (1 - t) * (1 - t) * p0.y + 2 * (1 - t) * t * p1.y + t * t * p2.y

        // Draw active arc segment up to t
        val activePath = Path().apply {
            moveTo(startX, baselineY)
            var step = 0.0f
            while (step <= t) {
                val cx = (1 - step) * (1 - step) * p0.x + 2 * (1 - step) * step * p1.x + step * step * p2.x
                val cy = (1 - step) * (1 - step) * p0.y + 2 * (1 - step) * step * p1.y + step * step * p2.y
                lineTo(cx, cy)
                step += 0.02f
            }
            lineTo(activeX, activeY)
        }

        drawPath(
            path = activePath,
            color = AntiqueGold,
            style = Stroke(
                width = 3.5.dp.toPx(),
                cap = StrokeCap.Round
            )
        )

        // Draw glowing outer halo & gold dot
        drawCircle(
            color = AntiqueGold.copy(alpha = 0.35f),
            radius = 12.dp.toPx(),
            center = Offset(activeX, activeY)
        )
        drawCircle(
            color = AntiqueGold,
            radius = 6.dp.toPx(),
            center = Offset(activeX, activeY)
        )
        drawCircle(
            color = Color.White,
            radius = 2.dp.toPx(),
            center = Offset(activeX, activeY)
        )
    }
}

private fun DrawScope.drawDottedLine(
    start: Offset,
    end: Offset,
    color: Color,
    strokeWidth: Float
) {
    val dashWidth = 6.dp.toPx()
    val gapWidth = 6.dp.toPx()
    val pathEffect = PathEffect.dashPathEffect(floatArrayOf(dashWidth, gapWidth), 0f)
    drawLine(
        color = color,
        start = start,
        end = end,
        strokeWidth = strokeWidth,
        pathEffect = pathEffect
    )
}

/**
 * 3. Prayer Times Section ("KOHËT E NAMAZIT")
 */
@Composable
fun OfficialPrayerTimesSection(
    displayedPrayers: List<Pair<String, String>>,
    nextObligatoryName: String,
    trackingProgress: PrayerProgressEntity?,
    isToday: Boolean,
    onPrayerToggle: (String, Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val prayerSubtitles = mapOf(
        "Imsaku" to "Mbyllja e syfyrit",
        "Sabahu" to "Namaz i mëngjesit",
        "Lindja e Diellit" to "Shfaqja e diellit",
        "Dreka" to "Hyrja e mesditës",
        "Ikindia" to "Namaz i pasdites",
        "Akshami" to "Namaz i perëndimit",
        "Jacia" to "Namaz i natës"
    )

    val prayerAbbrs = mapOf(
        "Imsaku" to "IM",
        "Sabahu" to "SA",
        "Lindja e Diellit" to "LD",
        "Dreka" to "DR",
        "Ikindia" to "IK",
        "Akshami" to "AK",
        "Jacia" to "JA"
    )

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("home_prayer_times_list")
    ) {
        Text(
            text = "KOHËT E NAMAZIT",
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            color = Color.White.copy(alpha = 0.7f),
            letterSpacing = 1.2.sp,
            modifier = Modifier.padding(bottom = 12.dp)
        )

        Column(
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            displayedPrayers.forEach { (name, time) ->
                val isNext = isToday && name.equals(nextObligatoryName, ignoreCase = true)
                val abbr = prayerAbbrs[name] ?: name.take(2).uppercase()
                val subtitle = prayerSubtitles[name] ?: ""

                val isCompleted = when (name.lowercase()) {
                    "imsaku", "sabahu", "fajr" -> trackingProgress?.fajr == true
                    "dreka", "dhuhr" -> trackingProgress?.dhuhr == true
                    "ikindia", "asr" -> trackingProgress?.asr == true
                    "akshami", "maghrib" -> trackingProgress?.maghrib == true
                    "jacia", "isha" -> trackingProgress?.isha == true
                    else -> false
                }

                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = if (isNext) Color(0xFF1B2232) else Color(0xFF121622)
                    ),
                    border = BorderStroke(
                        width = if (isNext) 1.5.dp else 1.dp,
                        color = if (isNext) AntiqueGold else Color.White.copy(alpha = 0.08f)
                    )
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            // Circular abbreviation badge
                            Box(
                                modifier = Modifier
                                    .size(42.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (isNext) AntiqueGold.copy(alpha = 0.2f) else Color(0xFF1E2536)
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = abbr,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isNext) AntiqueGold else Color.White
                                )
                            }

                            Spacer(modifier = Modifier.width(14.dp))

                            Column {
                                Text(
                                    text = name,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )
                                if (subtitle.isNotEmpty()) {
                                    Text(
                                        text = subtitle,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = Color.White.copy(alpha = 0.5f)
                                    )
                                }
                            }
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(
                                text = time,
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = if (isNext) AntiqueGold else Color.White
                            )

                            // Tracking checkbox for non-informational times
                            if (name !in listOf("Imsaku", "Lindja e Diellit")) {
                                Checkbox(
                                    checked = isCompleted,
                                    onCheckedChange = { checked -> onPrayerToggle(name, checked) },
                                    colors = CheckboxDefaults.colors(
                                        checkedColor = AntiqueGold,
                                        uncheckedColor = Color.White.copy(alpha = 0.3f),
                                        checkmarkColor = Color(0xFF10141E)
                                    )
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Quick Action Grid/Row (Kurani, Kibla, Dhikër, Dua)
 */
@Composable
fun HomeQuickActionsRow(
    onActionClick: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        val actions = listOf(
            Triple("Kurani", Icons.Default.MenuBook, "quran"),
            Triple("Kibla", Icons.Default.Explore, "busulla"),
            Triple("Dhikër", Icons.Default.Vibration, "dhikr"),
            Triple("Dua", Icons.Default.AutoStories, "library")
        )

        actions.forEach { (label, icon, route) ->
            Card(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(16.dp))
                    .clickable { onActionClick(route) },
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFF121622)),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.08f))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = label,
                        tint = AntiqueGold,
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }
            }
        }
    }
}

/**
 * Compact Hijri & Gregorian Date Metadata Card
 */
@Composable
fun CompactDateCard(
    formattedDate: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .testTag("home_compact_date_card")
            .testTag("calendar_menu_button"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF121622)),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.08f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    imageVector = Icons.Default.DateRange,
                    contentDescription = "Kalendari",
                    tint = AntiqueGold,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                    text = formattedDate,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                contentDescription = null,
                tint = Color.White.copy(alpha = 0.5f),
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

/**
 * Ramadan Countdown Card
 */
@Composable
fun RamadanCountdownCard(
    daysRemaining: Long,
    onClick: () -> Unit,
    date: LocalDate,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .testTag("home_ramadan_countdown_card"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF121622)),
        border = BorderStroke(1.dp, AntiqueGold.copy(alpha = 0.3f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(AntiqueGold.copy(alpha = 0.15f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.NightsStay,
                        contentDescription = null,
                        tint = AntiqueGold,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                val currentHijri = remember(date) { HijriConverter.toHijri(date) }
                val ramadanYear = remember(currentHijri) {
                    HijriConverter.resolveRamadanYear(
                        currentHijri.get(java.time.temporal.ChronoField.YEAR_OF_ERA),
                        currentHijri.get(java.time.temporal.ChronoField.MONTH_OF_YEAR)
                    )
                }
                Column {
                    Text(
                        text = "Ramazani $ramadanYear H",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                    Text(
                        text = "Edhe $daysRemaining ditë deri në muajin e bekuar",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.6f)
                    )
                }
            }
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                contentDescription = null,
                tint = AntiqueGold,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

/**
 * Daily Ayah Card
 */
@Composable
fun DailyAyahCard(
    surahName: String,
    verseNumber: Int,
    arabicText: String,
    albanianText: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .testTag("home_daily_ayah_card"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF121622)),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.08f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "AJETI I DITËS",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = AntiqueGold,
                    letterSpacing = 1.2.sp
                )
                Text(
                    text = "$surahName • $verseNumber",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = Color.White.copy(alpha = 0.7f)
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            Text(
                text = arabicText,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = AntiqueGold,
                textAlign = TextAlign.End,
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = albanianText,
                style = MaterialTheme.typography.bodyMedium,
                color = Color.White.copy(alpha = 0.85f)
            )
        }
    }
}

/**
 * Additional context cards
 */
@Composable
fun MoonPhaseCard(
    date: LocalDate,
    modifier: Modifier = Modifier
) {
    val moonInfo = MoonPhaseEngine.getMoonPhase(date)
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF121622)),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.08f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(AntiqueGold.copy(alpha = 0.15f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Brightness3,
                    contentDescription = null,
                    tint = AntiqueGold,
                    modifier = Modifier.size(20.dp)
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column {
                Text(
                    text = "Faza e Hënës",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
                Spacer(modifier = Modifier.height(4.dp))
                val moonInfo = MoonPhaseEngine.getMoonPhase(date)
                Text(
                    text = moonInfo.phase.phaseName,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "${moonInfo.illuminationPercentage}% E Ndriçuar",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.6f)
                )
            }
        }
    }
}

@Composable
fun RamadanDashboardCard(
    date: LocalDate,
    modifier: Modifier = Modifier
) {
    val hijri = HijriConverter.toHijri(date)
    val day = hijri.get(java.time.temporal.ChronoField.DAY_OF_MONTH)
    val daysRemaining = 30 - day
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF1B2232)),
        border = BorderStroke(1.dp, AntiqueGold)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = "MUAJI I BEKUAR RAMAZAN",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = AntiqueGold,
                letterSpacing = 1.2.sp
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Agjërimi i sotëm në mbarim",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )
        }
    }
}

@Composable
fun TodayInIslamicHistoryCard(modifier: Modifier = Modifier) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF121622)),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.08f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(AntiqueGold.copy(alpha = 0.15f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.HistoryEdu,
                    contentDescription = null,
                    tint = AntiqueGold,
                    modifier = Modifier.size(20.dp)
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column {
                Text(
                    text = "Në Këtë Ditë në Histori",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
                Text(
                    text = "Ngjarje të rëndësishme nga kalendari hixhri",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.6f)
                )
            }
        }
    }
}

@Composable
fun DuaOfTheDayCard(modifier: Modifier = Modifier) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF121622)),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.08f))
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = "DUA E DITËS",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = AntiqueGold,
                letterSpacing = 1.2.sp
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "«O Zoti ynë, na jep të mira në këtë botë dhe të mira në botën tjetër, dhe na mbro nga dënimi i zjarrit.»",
                style = MaterialTheme.typography.bodyMedium,
                color = Color.White.copy(alpha = 0.85f)
            )
        }
    }
}

@Composable
fun RecommendedDhikrCard(modifier: Modifier = Modifier) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF121622)),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.08f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(AntiqueGold.copy(alpha = 0.15f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Vibration,
                    contentDescription = null,
                    tint = AntiqueGold,
                    modifier = Modifier.size(20.dp)
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column {
                Text(
                    text = "Dhikri i Rekomanduar",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
                Text(
                    text = "SubhanAllahi ve bihamdihi (33x)",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.6f)
                )
            }
        }
    }
}

/**
 * Calculation Methodology Bottom Sheet (Button ℹ️)
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CalculationMethodBottomSheet(
    countryName: String,
    cityName: String,
    timezone: String,
    methodName: String,
    fajrAngle: String,
    ishaAngle: String,
    asrMadhab: String,
    highLatitudeRule: String,
    isKosovo: Boolean = false,
    onDismiss: () -> Unit,
    onOpenSettings: () -> Unit,
    regionalProposal: com.example.engine.profiles.RegionalProfileProposal? = null,
    onAcceptRegionalProfile: () -> Unit = {},
    onRejectRegionalProfile: () -> Unit = {},
    onDeferRegionalProfile: () -> Unit = {}
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = Color(0xFF121622),
        contentColor = Color.White
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 16.dp)
                .testTag("calculation_method_bottom_sheet")
        ) {
            // Phase 3.21: regional-profile proposal inside the calculation-method experience.
            if (regionalProposal != null) {
                com.example.ui.components.RegionalProfileProposalCard(
                    proposal = regionalProposal,
                    activeMethodName = methodName,
                    onAccept = onAcceptRegionalProfile,
                    onReject = onRejectRegionalProfile,
                    onDefer = onDeferRegionalProfile
                )
                Spacer(Modifier.height(16.dp))
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(AntiqueGold.copy(alpha = 0.2f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Info,
                        contentDescription = null,
                        tint = AntiqueGold,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Column {
                    Text(
                        text = "Si llogariten kohët e namazit?",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                    Text(
                        text = "Metodologjia dhe parametrat astronomikë",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.6f)
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Intro explanation
            Text(
                text = "Takvimi për Shqiptarët llogarit kohët e namazit duke përdorur pozicionin astronomik të Diellit, koordinatat gjeografike të vendndodhjes dhe zonën kohore lokale.",
                style = MaterialTheme.typography.bodyMedium,
                color = Color.White.copy(alpha = 0.85f),
                modifier = Modifier.testTag("methodology_intro")
            )

            Spacer(modifier = Modifier.height(16.dp))

            // Location Info Card
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("active_location_card"),
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFF1B2030))
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text(
                        text = "LOKACIONI I AKTIVIZUAR",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = AntiqueGold
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "$countryName • $cityName",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                    Text(
                        text = "Zona kohore: $timezone",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.6f)
                    )
                }
            }

            if (isKosovo) {
                Spacer(modifier = Modifier.height(14.dp))

                // Base Methodology Callout
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("kosovo_base_method_note"),
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF0F2620)),
                    border = BorderStroke(1.dp, AntiqueGold.copy(alpha = 0.4f))
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "Metoda bazë: Muslim World League (MWL), me konfigurimin e personalizuar të Takvimi për Shqiptarët: Fajr 18° / Isha 16.5°.",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium,
                            color = Color(0xFFFFF8E7)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Technical Summary Card
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("kosovo_technical_summary_card"),
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF1B2030))
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "Konfigurimi për Kosovën",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = AntiqueGold
                            )
                        }

                        HorizontalDivider(color = Color.White.copy(alpha = 0.1f), modifier = Modifier.padding(vertical = 2.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Metoda bazë", style = MaterialTheme.typography.bodyMedium, color = Color.White.copy(alpha = 0.7f))
                            Text("Muslim World League (MWL)", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold, color = Color.White)
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth().testTag("kosovo_summary_fajr"),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Fajr", style = MaterialTheme.typography.bodyMedium, color = Color.White.copy(alpha = 0.7f))
                            Text("18.0°", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold, color = AntiqueGold)
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth().testTag("kosovo_summary_isha"),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Isha", style = MaterialTheme.typography.bodyMedium, color = Color.White.copy(alpha = 0.7f))
                            Text("16.5°", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold, color = AntiqueGold)
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth().testTag("kosovo_summary_asr"),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Asr", style = MaterialTheme.typography.bodyMedium, color = Color.White.copy(alpha = 0.7f))
                            Text("Hanafi", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold, color = Color.White)
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth().testTag("kosovo_summary_timezone"),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Zona kohore", style = MaterialTheme.typography.bodyMedium, color = Color.White.copy(alpha = 0.7f))
                            Text("Sipas qytetit aktiv", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold, color = Color.White)
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Koordinatat", style = MaterialTheme.typography.bodyMedium, color = Color.White.copy(alpha = 0.7f))
                            Text("Sipas qytetit aktiv", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold, color = Color.White)
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Llogaritja", style = MaterialTheme.typography.bodyMedium, color = Color.White.copy(alpha = 0.7f))
                            Text("Offline / canonical dataset", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold, color = Color.White)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Prayer-by-Prayer Methodology Breakdown
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("kosovo_prayer_breakdown_section"),
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF1B2030))
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = "METODOLOGJIA SIPAS KOHËVE",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = AntiqueGold
                        )

                        // 1. Imsaku
                        Column(
                            modifier = Modifier.testTag("kosovo_imsak_explanation"),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "🌅 Imsaku — Mbyllja e syfyrit",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                            Text(
                                text = "Imsaku paraqitet si kohë paraprake për mbylljen e syfyrit. Nëse dataset-i i qytetit e përcakton veçmas nga Sabahu, aplikacioni respekton vlerën e takvimit përkatës.",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.8f)
                            )
                        }

                        HorizontalDivider(color = Color.White.copy(alpha = 0.08f))

                        // 2. Sabahu
                        Column(
                            modifier = Modifier.testTag("kosovo_fajr_explanation"),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "🌅 Sabahu — Namazi i mëngjesit",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                            Text(
                                text = "Koha përcaktohet sipas agimit astronomik, kur Dielli ndodhet 18° nën horizont në konfigurimin aktual të Takvimi për Shqiptarët.",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.8f)
                            )
                        }

                        HorizontalDivider(color = Color.White.copy(alpha = 0.08f))

                        // 3. Lindja e Diellit
                        Column(
                            modifier = Modifier.testTag("kosovo_sunrise_explanation"),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "☀️ Lindja e Diellit",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                            Text(
                                text = "Kjo nuk është kohë namazi. Ajo shënon përfundimin e kohës së Sabahut dhe përcaktohet astronomikisht duke marrë parasysh parametrat e përdorur për lindjen e diskut diellor.",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.8f)
                            )
                        }

                        HorizontalDivider(color = Color.White.copy(alpha = 0.08f))

                        // 4. Dreka
                        Column(
                            modifier = Modifier.testTag("kosovo_dhuhr_explanation"),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "🕛 Dreka — Namazi i mesditës",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                            Text(
                                text = "Koha lidhet me kalimin e Diellit në meridianin lokal, pra me mesditën e vërtetë diellore, sipas koordinatave dhe zonës kohore të vendndodhjes.",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.8f)
                            )
                        }

                        HorizontalDivider(color = Color.White.copy(alpha = 0.08f))

                        // 5. Ikindia
                        Column(
                            modifier = Modifier.testTag("kosovo_asr_explanation"),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "🌤️ Ikindia — Namazi i pasdites",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                            Text(
                                text = "Llogaritja bazohet në gjatësinë e hijes së objektit.\n\nTakvimi për Shqiptarët përdor metodën Hanafi për Ikindinë në konfigurimin përkatës.",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.8f)
                            )
                        }

                        HorizontalDivider(color = Color.White.copy(alpha = 0.08f))

                        // 6. Akshami
                        Column(
                            modifier = Modifier.testTag("kosovo_maghrib_explanation"),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "🌇 Akshami — Namazi i perëndimit",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                            Text(
                                text = "Koha përcaktohet nga perëndimi astronomik i Diellit, duke përdorur koordinatat gjeografike dhe parametrat astronomikë të llogaritjes.",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.8f)
                            )
                        }

                        HorizontalDivider(color = Color.White.copy(alpha = 0.08f))

                        // 7. Jacia
                        Column(
                            modifier = Modifier.testTag("kosovo_isha_explanation"),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "🌙 Jacia — Namazi i natës",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                            Text(
                                text = "Në konfigurimin aktual të Takvimi për Shqiptarët për Kosovën, Jacia përdor këndin 16.5° nën horizont.",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.8f)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Location Consistency Card
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("kosovo_location_consistency_note"),
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF161B26))
                ) {
                    Text(
                        text = "Orari ndryshon sipas qytetit dhe datës, sepse pozicioni i Diellit ndryshon sipas koordinatave gjeografike dhe kohës lokale.",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.7f),
                        modifier = Modifier.padding(14.dp)
                    )
                }
            } else {
                Spacer(modifier = Modifier.height(12.dp))

                // Generic Methodology Parameters Card for Non-Kosovo
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("generic_parameters_card"),
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF1B2030))
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "PARAMETRAT ZYRTIARË",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = AntiqueGold
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Metoda e llogaritjes:", style = MaterialTheme.typography.bodyMedium, color = Color.White.copy(alpha = 0.7f))
                            Text(methodName, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold, color = Color.White)
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Këndi i Sabahut (Fajr):", style = MaterialTheme.typography.bodyMedium, color = Color.White.copy(alpha = 0.7f))
                            Text(fajrAngle, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold, color = Color.White)
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Këndi i Jacisë (Isha):", style = MaterialTheme.typography.bodyMedium, color = Color.White.copy(alpha = 0.7f))
                            Text(ishaAngle, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold, color = Color.White)
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Shkolla e Asrit (Madhab):", style = MaterialTheme.typography.bodyMedium, color = Color.White.copy(alpha = 0.7f))
                            Text(asrMadhab, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold, color = Color.White)
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Rregulli i gjerësive të larta:", style = MaterialTheme.typography.bodyMedium, color = Color.White.copy(alpha = 0.7f))
                            Text(highLatitudeRule, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold, color = Color.White)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                Text(
                    text = "Takvimi për Shqiptarët përdor takvimin zyrtar të Bashkësisë Islame për rajonin e zgjedhur me saktësi astronomike dhe rregullim të zonës kohore lokale.",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.6f)
                )
            }

            Spacer(modifier = Modifier.height(20.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedButton(
                    onClick = onOpenSettings,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("methodology_settings_button"),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = AntiqueGold),
                    border = BorderStroke(1.dp, AntiqueGold)
                ) {
                    Text("Cilësimet")
                }

                Button(
                    onClick = onDismiss,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("methodology_dismiss_button"),
                    colors = ButtonDefaults.buttonColors(containerColor = AntiqueGold, contentColor = Color(0xFF10141E))
                ) {
                    Text("Kuptova", fontWeight = FontWeight.Bold)
                }
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}
