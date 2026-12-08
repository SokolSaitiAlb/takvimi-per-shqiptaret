package com.example.ui.screens.hijri

import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.hijri.HijriConverter
import com.example.data.models.DayPrayerTimes
import com.example.engine.EngineLocator
import com.example.ui.viewmodels.HijriCalendarViewModel
import java.time.LocalDate
import java.time.YearMonth

@Composable
fun HijriCalendarScreen(
    onNavigateBack: () -> Unit,
    onNavigateToEventDetail: (String) -> Unit,
    onNavigateToBirthdateConverter: () -> Unit
) {
    val context = LocalContext.current
    val viewModel: HijriCalendarViewModel = viewModel()
    val eventsEntities by viewModel.events.collectAsStateWithLifecycle()

    val prayerEngine = remember(context) { EngineLocator.getPrayerEngine(context) }
    val canonicalZone = remember(prayerEngine) { prayerEngine.getEffectiveZoneId() }

    var selectedDate by remember(canonicalZone) {
        mutableStateOf(canonicalToday(canonicalZone))
    }
    var displayedMonth by remember(canonicalZone) {
        mutableStateOf(YearMonth.from(selectedDate))
    }
    var monthPrayerTimes by remember {
        mutableStateOf<Map<LocalDate, DayPrayerTimes>>(emptyMap())
    }
    var selectedDayPrayerTimes by remember {
        mutableStateOf<DayPrayerTimes?>(null)
    }

    // One canonical month calculation per displayed month, not per recomposition.
    LaunchedEffect(displayedMonth) {
        monthPrayerTimes = runCatching {
            monthPrayerMap(
                prayerEngine.getPrayerTimesForMonth(
                    displayedMonth.year,
                    displayedMonth.monthValue
                )
            )
        }.getOrDefault(emptyMap())
    }

    // Reuse the month result for the selected day; only dates outside the loaded month
    // need a separate canonical day calculation.
    LaunchedEffect(selectedDate, monthPrayerTimes) {
        selectedDayPrayerTimes = monthPrayerTimes[selectedDate]
            ?: runCatching { prayerEngine.getPrayerTimesForDate(selectedDate) }.getOrNull()
    }

    val hijriToday = HijriConverter.toHijri(selectedDate)
    val hijriTodayStr = HijriConverter.formatHijri(hijriToday).replace(" AH", " H")
    val gregorianDateFormatted = formatGregorianDate(selectedDate)

    // Map DB entities to UI data models if available, fallback to default 2026 events
    val uiEvents = remember(eventsEntities) {
        if (eventsEntities.isNotEmpty()) {
            eventsEntities.map { entity ->
                val hijriMonthName = HijriConverter.getHijriMonthName(entity.hijriMonth)
                val isMajor = entity.name.contains("Ramazani", ignoreCase = true) ||
                        entity.name.contains("Fitër Bajram", ignoreCase = true) ||
                        entity.name.contains("Kurban Bajram", ignoreCase = true)
                IslamicEvent(
                    id = entity.id,
                    title = entity.name,
                    gregorianDate = "${entity.hijriDay} $hijriMonthName 2026",
                    hijriDate = "${entity.hijriDay} $hijriMonthName 1447 H",
                    isMajorEvent = isMajor
                )
            }
        } else {
            defaultIslamicEvents2026
        }
    }

    CalendarScreen(
        selectedDate = selectedDate,
        displayedMonth = displayedMonth,
        hijriTodayText = hijriTodayStr,
        gregorianTodayText = gregorianDateFormatted,
        monthPrayerTimes = monthPrayerTimes,
        selectedDayPrayerTimes = selectedDayPrayerTimes,
        events = uiEvents,
        onPrevMonth = {
            val target = displayedMonth.minusMonths(1)
            displayedMonth = target
            selectedDate = selectedDateInMonth(selectedDate, target)
        },
        onNextMonth = {
            val target = displayedMonth.plusMonths(1)
            displayedMonth = target
            selectedDate = selectedDateInMonth(selectedDate, target)
        },
        onDaySelected = { date ->
            selectedDate = date
            displayedMonth = YearMonth.from(date)
        },
        onSettingsClick = onNavigateBack,
        onEventClick = { event ->
            if (event.id.isNotEmpty()) {
                onNavigateToEventDetail(event.id)
            }
        },
        onTodayResetClick = {
            val today = canonicalToday(canonicalZone)
            selectedDate = today
            displayedMonth = YearMonth.from(today)
        }
    )
}
