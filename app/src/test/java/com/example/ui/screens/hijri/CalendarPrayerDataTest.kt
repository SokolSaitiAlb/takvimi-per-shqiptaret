package com.example.ui.screens.hijri

import com.example.data.hijri.HijriConverter
import com.example.data.models.DayPrayerTimes
import com.example.data.models.HolidayEvent
import org.junit.Assert.*
import org.junit.Test
import java.io.File
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.temporal.ChronoField

class CalendarPrayerDataTest {

    private fun dayPrayerTimes(
        date: String,
        imsak: String = "04:50",
        fajr: String = "05:00",
        sunrise: String = "06:10",
        dhuhr: String = "12:30",
        asr: String = "15:20",
        maghrib: String = "18:40",
        isha: String = "20:10"
    ) = DayPrayerTimes(
        date = date,
        imsak = imsak,
        fajr = fajr,
        sunrise = sunrise,
        dhuhr = dhuhr,
        asr = asr,
        maghrib = maghrib,
        isha = isha
    )

    @Test
    fun calendarGridUsesSelectedMonthYearAndHijriConversion() {
        val month = YearMonth.of(2027, 2)
        val selectedDate = LocalDate.of(2027, 2, 15)

        val days = buildCalendarMonthDays(month, selectedDate)

        assertEquals(28, days.count { !it.isFaded })
        assertEquals(0, days.size % 7)
        assertEquals(1, days.first { !it.isFaded }.dayNumber)
        assertEquals(28, days.last { !it.isFaded }.dayNumber)
        assertEquals(selectedDate, days.single { it.isSelected }.date)
        assertEquals(
            HijriConverter.toHijri(selectedDate).get(ChronoField.DAY_OF_MONTH),
            days.single { it.isSelected }.hijriDayNumber
        )
        assertTrue(days.filter { it.isFaded }.all { it.date?.monthValue != 2 || it.date?.year != 2027 })
    }

    @Test
    fun monthNavigationKeepsSelectedDateInsideTargetMonth() {
        val selectedDate = LocalDate.of(2026, 1, 31)

        assertEquals(
            LocalDate.of(2026, 2, 28),
            selectedDateInMonth(selectedDate, YearMonth.of(2026, 2))
        )
        assertEquals(
            LocalDate.of(2028, 2, 29),
            selectedDateInMonth(selectedDate, YearMonth.of(2028, 2))
        )
    }

    @Test
    fun missingCanonicalPrayerDataDoesNotFallBackToAugustTimetable() {
        assertTrue(toPrayerTimeInfos(null).isEmpty())

        val missingValues = dayPrayerTimes(
            date = "2026-08-20",
            fajr = "",
            dhuhr = "00:00"
        )
        val infos = toPrayerTimeInfos(missingValues)

        assertEquals(6, infos.size)
        assertEquals("—", infos.first { it.name == "Sabahu" }.time)
        assertEquals("—", infos.first { it.name == "Dreka" }.time)
        assertFalse(infos.any { it.time == "05:40" || it.time == "13:02" || it.time == "00:00" })
    }

    @Test
    fun nullPrayerFieldsRenderAsMissingInCalendar() {
        val nulls = DayPrayerTimes(
            date = "2026-12-21",
            imsak = null,
            fajr = null,
            sunrise = null,
            dhuhr = null,
            asr = null,
            maghrib = null,
            isha = null
        )

        val infos = toPrayerTimeInfos(nulls)

        assertEquals(6, infos.size)
        assertTrue(infos.all { it.time == "—" })
    }

    @Test
    fun dailyAndMonthlyViewsResolveTheSameCanonicalDay() {
        val selectedDate = LocalDate.of(2026, 8, 20)
        val canonicalDay = dayPrayerTimes(selectedDate.toString())
        val monthPrayerTimes = monthPrayerMap(
            listOf(
                canonicalDay,
                dayPrayerTimes("2026-08-21")
            )
        )
        val separatelyFetchedDay = dayPrayerTimes(selectedDate.toString(), fajr = "09:99")

        assertSame(
            canonicalDay,
            resolveDayPrayerTimes(selectedDate, monthPrayerTimes, separatelyFetchedDay)
        )
        assertSame(
            separatelyFetchedDay,
            resolveDayPrayerTimes(LocalDate.of(2026, 9, 1), monthPrayerTimes, separatelyFetchedDay)
        )
        assertNull(resolveDayPrayerTimes(LocalDate.of(2026, 9, 1), monthPrayerTimes, null))
    }

    @Test
    fun canonicalMonthBoundaryUsesCanonicalZoneNotDeviceZone() {
        val instant = Instant.parse("2025-12-31T23:30:00Z")
        val clock = Clock.fixed(instant, ZoneId.of("UTC"))

        val belgradeDate = canonicalToday(ZoneId.of("Europe/Belgrade"), clock)
        val utcDate = canonicalToday(ZoneId.of("UTC"), clock)

        assertEquals(LocalDate.of(2026, 1, 1), belgradeDate)
        assertEquals(LocalDate.of(2025, 12, 31), utcDate)
        assertEquals(YearMonth.of(2026, 1), YearMonth.from(belgradeDate))
        assertEquals(YearMonth.of(2025, 12), YearMonth.from(utcDate))
    }

    @Test
    fun eventDatesAreResolvedForTheDisplayedMonth() {
        val events = listOf(
            IslamicEvent(
                id = "mevlud",
                title = "Nata e Mevludit",
                gregorianDate = "24 Gusht 2026",
                hijriDate = "11 Rebiul-evvel 1448 H"
            )
        )

        assertEquals(
            setOf(LocalDate.of(2026, 8, 24)),
            eventDatesForMonth(events, YearMonth.of(2026, 8))
        )
        assertTrue(eventDatesForMonth(events, YearMonth.of(2026, 9)).isEmpty())
    }

    @Test
    fun hijriFormattedEventDatesResolveIntoTheDisplayedGregorianMonth() {
        val databaseEvent = IslamicEvent(
            id = "mevlud",
            title = "Nata e Mevludit",
            gregorianDate = "11 Rebiul-Evvel 2026",
            hijriDate = "11 Rebiul-Evvel 1447 H"
        )

        assertEquals(
            setOf(LocalDate.of(2026, 8, 24)),
            eventDatesForMonth(listOf(databaseEvent), YearMonth.of(2026, 8))
        )
        assertTrue(eventDatesForMonth(listOf(databaseEvent), YearMonth.of(2026, 9)).isEmpty())
    }

    @Test
    fun holidayEventsAreFilteredByDisplayedMonthAndYear() {
        val events = listOf(
            HolidayEvent(date = "2026-01-01", eventId = "new_year_gregorian", label = "Viti i Ri 2026"),
            HolidayEvent(date = "2026-12-25", eventId = "christmas", label = "Krishtlindjet")
        )

        assertEquals(
            listOf("Viti i Ri 2026"),
            holidayEventsForMonth(events, YearMonth.of(2026, 1)).map { it.label }
        )
        assertTrue(holidayEventsForMonth(events, YearMonth.of(2026, 12)).none { it.label == "Viti i Ri 2026" })
        assertEquals(
            listOf("Krishtlindjet"),
            holidayEventsForMonth(events, YearMonth.of(2026, 12)).map { it.label }
        )
        assertTrue(holidayEventsForMonth(events, YearMonth.of(2025, 12)).isEmpty())
    }

    @Test
    fun calendarSourcesDoNotReferenceTheAugustFallbackTimetable() {
        val relativePaths = listOf(
            "src/main/java/com/example/ui/screens/hijri/CalendarScreen.kt",
            "src/main/java/com/example/ui/screens/hijri/HijriCalendarScreen.kt"
        )
        val roots = listOf("", "app/", "../app/")
        val files = roots.flatMap { root -> relativePaths.map { File(root + it) } }
            .filter { it.exists() }
            .distinctBy { it.canonicalPath }

        assertEquals("Calendar sources not found from test working directory", 2, files.size)
        files.forEach { file ->
            assertFalse(
                "${file.path} still references defaultAugustPrayerTimes",
                file.readText().contains("defaultAugustPrayerTimes")
            )
        }
    }
}
