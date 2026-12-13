package com.example.ui.screens.hijri

import com.example.data.hijri.HijriConverter
import com.example.data.models.DayPrayerTimes
import com.example.data.models.HolidayEvent
import com.example.util.displayPrayerTime
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeFormatterBuilder
import java.time.temporal.ChronoField
import java.util.Locale

private val albanianLocale = Locale("sq", "AL")
private val monthYearFormatter = DateTimeFormatter.ofPattern("MMMM yyyy", albanianLocale)
private val fullDateFormatter = DateTimeFormatter.ofPattern("EEEE, d MMMM yyyy", albanianLocale)
private val eventDateFormatter = DateTimeFormatterBuilder()
    .parseCaseInsensitive()
    .appendPattern("d MMMM yyyy")
    .toFormatter(albanianLocale)
private val hijriEventDatePattern = Regex("""(\d{1,2})\s+(.+?)\s+(\d{3,4})\s*H""")

/**
 * Today in the canonical calculation timezone, never the device default timezone.
 * The optional clock exists so month/year boundaries can be tested deterministically.
 */
fun canonicalToday(zoneId: ZoneId, clock: Clock? = null): LocalDate {
    return (clock?.instant() ?: Instant.now()).atZone(zoneId).toLocalDate()
}

fun formatMonthYear(month: YearMonth): String {
    return month.atDay(1)
        .format(monthYearFormatter)
        .replaceFirstChar { it.uppercase() }
}

fun formatGregorianDate(date: LocalDate): String {
    return date.format(fullDateFormatter)
}

/**
 * Indexes a canonical month result by its ISO date so daily and monthly views read the
 * same calculated values.
 */
fun monthPrayerMap(days: List<DayPrayerTimes>): Map<LocalDate, DayPrayerTimes> {
    return days.associateBy { LocalDate.parse(it.date) }
}

/**
 * The monthly canonical result is authoritative for the selected day when available.
 * A separately fetched day result is only a fallback for dates outside the loaded month.
 */
fun resolveDayPrayerTimes(
    selectedDate: LocalDate,
    monthPrayerTimes: Map<LocalDate, DayPrayerTimes>,
    fallback: DayPrayerTimes?
): DayPrayerTimes? {
    return monthPrayerTimes[selectedDate] ?: fallback
}

/**
 * Keeps the selected day inside a newly displayed month, clamping overflow days
 * (for example 31 January -> 28/29 February).
 */
fun selectedDateInMonth(selectedDate: LocalDate, month: YearMonth): LocalDate {
    return month.atDay(selectedDate.dayOfMonth.coerceAtMost(month.lengthOfMonth()))
}

/**
 * Resolves event marker dates for the displayed Gregorian month. Database events carry
 * Hijri month/day values, so those are converted with the canonical Hijri converter and
 * matched against the month instead of trusting the display-only Gregorian string.
 */
fun eventDatesForMonth(events: List<IslamicEvent>, month: YearMonth): Set<LocalDate> {
    if (events.isEmpty()) return emptySet()

    val dates = mutableSetOf<LocalDate>()
    val hijriYearAtMonthStart = HijriConverter.toHijri(month.atDay(1)).get(ChronoField.YEAR_OF_ERA)
    val candidateHijriYears = (hijriYearAtMonthStart - 1)..(hijriYearAtMonthStart + 1)

    events.forEach { event ->
        runCatching { LocalDate.parse(event.gregorianDate, eventDateFormatter) }
            .getOrNull()
            ?.takeIf { YearMonth.from(it) == month }
            ?.let(dates::add)

        val hijriMatch = hijriEventDatePattern.matchEntire(event.hijriDate.trim()) ?: return@forEach
        val day = hijriMatch.groupValues[1].toIntOrNull() ?: return@forEach
        val monthName = hijriMatch.groupValues[2].trim()
        val hijriMonth = (1..12).firstOrNull { index ->
            HijriConverter.getHijriMonthName(index).equals(monthName, ignoreCase = true)
        } ?: return@forEach

        candidateHijriYears.forEach { hijriYear ->
            runCatching { HijriConverter.toGregorian(hijriYear, hijriMonth, day) }
                .getOrNull()
                ?.takeIf { YearMonth.from(it) == month }
                ?.let(dates::add)
        }
    }

    return dates
}

/**
 * Filters civil/holiday events to those whose ISO date falls inside [month].
 * Uses java.time types so month and year boundaries are handled correctly.
 */
fun holidayEventsForMonth(events: List<HolidayEvent>, month: YearMonth): List<HolidayEvent> {
    return events.filter { event ->
        runCatching { YearMonth.from(LocalDate.parse(event.date)) == month }.getOrDefault(false)
    }
}

/**
 * Builds a real month grid from [month]. Leading/trailing cells are faded adjacent-month
 * dates; current-month cells carry their actual Hijri day and selection state.
 */
fun buildCalendarMonthDays(
    month: YearMonth,
    selectedDate: LocalDate,
    eventDates: Set<LocalDate> = emptySet()
): List<CalendarDay> {
    val days = mutableListOf<CalendarDay>()

    val leadingDays = month.atDay(1).dayOfWeek.value - 1
    if (leadingDays > 0) {
        val previousMonth = month.minusMonths(1)
        val firstLeadingDay = previousMonth.lengthOfMonth() - leadingDays + 1
        for (day in firstLeadingDay..previousMonth.lengthOfMonth()) {
            days += CalendarDay(
                dayNumber = day,
                isFaded = true,
                date = previousMonth.atDay(day)
            )
        }
    }

    for (day in 1..month.lengthOfMonth()) {
        val date = month.atDay(day)
        days += CalendarDay(
            dayNumber = day,
            isSelected = date == selectedDate,
            isSpecialEvent = date in eventDates,
            hijriDayNumber = HijriConverter.toHijri(date).get(ChronoField.DAY_OF_MONTH),
            date = date
        )
    }

    val trailingDays = (7 - (days.size % 7)) % 7
    if (trailingDays > 0) {
        val nextMonth = month.plusMonths(1)
        for (day in 1..trailingDays) {
            days += CalendarDay(
                dayNumber = day,
                isFaded = true,
                date = nextMonth.atDay(day)
            )
        }
    }

    return days
}

/**
 * Maps canonical values to the calendar cards. Missing values stay explicit; they are
 * never replaced with a fabricated timetable or a synthetic "00:00". The shared
 * [displayPrayerTime] helper keeps Calendar and widget output consistent.
 */
fun toPrayerTimeInfos(times: DayPrayerTimes?): List<PrayerTimeInfo> {
    if (times == null) return emptyList()
    return listOf(
        PrayerTimeInfo("Imsaku", displayPrayerTime(times.imsak)),
        PrayerTimeInfo("Sabahu", displayPrayerTime(times.fajr)),
        PrayerTimeInfo("Dreka", displayPrayerTime(times.dhuhr)),
        PrayerTimeInfo("Ikindia", displayPrayerTime(times.asr)),
        PrayerTimeInfo("Akshami", displayPrayerTime(times.maghrib)),
        PrayerTimeInfo("Jacia", displayPrayerTime(times.isha))
    )
}
