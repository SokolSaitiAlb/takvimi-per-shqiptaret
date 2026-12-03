package com.example.data.notifications

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Calendar
import java.util.TimeZone

/**
 * P3.6C — Friday reminder and end-of-day notification date context.
 *
 * The Friday decision and the end-of-day date must both be resolved in the canonical
 * prayer zone. The device-local calendar/date must never decide either of them.
 */
class P36CNotificationContextTest {

    private val canonicalZone: ZoneId = ZoneId.of("Europe/Belgrade")

    // =======================================
    // Friday reminder — canonical decision
    // =======================================

    @Test
    fun canonicalFridaySchedulesReminderEvenWhenDeviceIsThursday() {
        // 2026-06-19T00:30Z is Friday 02:30 in Europe/Belgrade but Thursday 20:30 in
        // America/New_York, so a device-local decision would wrongly skip the reminder.
        val instant = Instant.parse("2026-06-19T00:30:00Z")

        assertEquals(DayOfWeek.FRIDAY, instant.atZone(canonicalZone).dayOfWeek)
        assertEquals(DayOfWeek.THURSDAY, instant.atZone(ZoneId.of("America/New_York")).dayOfWeek)

        assertTrue(
            "Canonical Friday must schedule the reminder",
            shouldScheduleFridayReminder(instant, canonicalZone)
        )
    }

    @Test
    fun canonicalThursdayDoesNotScheduleReminderEvenWhenDeviceIsFriday() {
        // 2026-06-18T16:00Z is Thursday 18:00 in Europe/Belgrade but Friday 01:00 in
        // Asia/Tokyo, so a device-local decision would wrongly fire the reminder.
        val instant = Instant.parse("2026-06-18T16:00:00Z")
        val deviceZone = ZoneId.of("Asia/Tokyo")

        assertEquals(DayOfWeek.THURSDAY, instant.atZone(canonicalZone).dayOfWeek)
        assertEquals(DayOfWeek.FRIDAY, instant.atZone(deviceZone).dayOfWeek)

        assertFalse(
            "Canonical Thursday must not schedule the reminder",
            shouldScheduleFridayReminder(instant, canonicalZone)
        )
    }

    @Test
    fun sameZoneRegressionKeepsTheFridayDecisionUnchanged() {
        // When device and canonical zone are identical the decision must follow that
        // zone's weekday exactly, as before this phase.
        val fridayInstant = Instant.parse("2026-06-19T09:00:00Z")
        val thursdayInstant = Instant.parse("2026-06-18T09:00:00Z")

        assertTrue(shouldScheduleFridayReminder(fridayInstant, canonicalZone))
        assertFalse(shouldScheduleFridayReminder(thursdayInstant, canonicalZone))

        assertEquals(
            DayOfWeek.FRIDAY,
            fridayInstant.atZone(canonicalZone).dayOfWeek
        )
        assertEquals(
            DayOfWeek.THURSDAY,
            thursdayInstant.atZone(canonicalZone).dayOfWeek
        )
    }

    @Test
    fun fridayReminderDoesNotTriggerOnAnotherCanonicalWeekday() {
        val otherWeekdays = listOf(
            Instant.parse("2026-06-15T09:00:00Z"), // Monday
            Instant.parse("2026-06-16T09:00:00Z"), // Tuesday
            Instant.parse("2026-06-17T09:00:00Z"), // Wednesday
            Instant.parse("2026-06-20T09:00:00Z"), // Saturday
            Instant.parse("2026-06-21T09:00:00Z")  // Sunday
        )

        otherWeekdays.forEach { instant ->
            assertFalse(
                "Canonical ${instant.atZone(canonicalZone).dayOfWeek} must not schedule the Friday reminder",
                shouldScheduleFridayReminder(instant, canonicalZone)
            )
        }
    }

    @Test
    fun deviceLocalCalendarWouldHaveDecidedDifferentlyThanTheCanonicalZone() {
        // Documents the defect this phase removes: the old implementation read the
        // device-local weekday and therefore disagreed with the canonical zone.
        val instant = Instant.parse("2026-06-19T00:30:00Z")
        val deviceZone = TimeZone.getTimeZone("America/New_York")
        val original = TimeZone.getDefault()
        try {
            TimeZone.setDefault(deviceZone)
            val calendar = Calendar.getInstance()
            calendar.time = java.util.Date.from(instant)

            val deviceWouldSchedule = calendar.get(Calendar.DAY_OF_WEEK) == Calendar.FRIDAY
            val canonicalSchedules = shouldScheduleFridayReminder(instant, canonicalZone)

            assertFalse("Device-local weekday must not drive the decision", deviceWouldSchedule)
            assertTrue("Canonical Friday must drive the decision", canonicalSchedules)
            assertNotEquals(deviceWouldSchedule, canonicalSchedules)
        } finally {
            TimeZone.setDefault(original)
        }
    }

    @Test
    fun canonicalFridayAlarmEpochUsesTheCanonicalZone() {
        // The Friday reminder time (08:30 default) must resolve in the canonical zone.
        val friday = LocalDate.of(2026, 6, 19)
        val expected = friday.atTime(8, 30).atZone(canonicalZone).toInstant().toEpochMilli()

        val actual = prayerAlarmEpochMillis("2026-06-19", "08:30", canonicalZone)

        assertEquals(expected, actual)
    }

    // =======================================
    // End-of-day notification date context
    // =======================================

    @Test
    fun endOfDayUsesTheExplicitCanonicalDate() {
        assertEquals(
            "2026-06-21",
            resolveCanonicalNotificationDateString("2026-06-21", canonicalZone)
        )
    }

    @Test
    fun endOfDayCanonicalDateWinsOverTheDeviceDate() {
        val original = TimeZone.getDefault()
        try {
            // A device in a far-away zone reports a different local date.
            TimeZone.setDefault(TimeZone.getTimeZone("Pacific/Kiritimati"))

            val resolved = resolveCanonicalNotificationDateString("2026-06-21", canonicalZone)

            assertEquals("2026-06-21", resolved)
            assertNotEquals(
                LocalDate.now(ZoneId.systemDefault()).toString(),
                resolved
            )
        } finally {
            TimeZone.setDefault(original)
        }
    }

    @Test
    fun endOfDayDateSurvivesADeviceTimezoneChangeAfterScheduling() {
        val original = TimeZone.getDefault()
        try {
            TimeZone.setDefault(TimeZone.getTimeZone("Europe/Belgrade"))
            val scheduled = resolveCanonicalNotificationDateString("2026-06-21", canonicalZone)

            // The user travels and the device timezone changes after the alarm was created.
            TimeZone.setDefault(TimeZone.getTimeZone("America/Los_Angeles"))
            val afterTravel = resolveCanonicalNotificationDateString("2026-06-21", canonicalZone)

            assertEquals("The scheduled canonical date must stay stable", scheduled, afterTravel)
            assertEquals("2026-06-21", afterTravel)
        } finally {
            TimeZone.setDefault(original)
        }
    }

    @Test
    fun endOfDayFallsBackToTheCanonicalZoneTodayWhenTheExtraIsMissing() {
        val original = TimeZone.getDefault()
        try {
            TimeZone.setDefault(TimeZone.getTimeZone("Pacific/Kiritimati"))

            val resolved = resolveCanonicalNotificationDateString(null, canonicalZone)

            assertEquals(
                LocalDate.now(canonicalZone).format(DateTimeFormatter.ISO_LOCAL_DATE),
                resolved
            )
        } finally {
            TimeZone.setDefault(original)
        }
    }

    @Test
    fun endOfDayFallsBackToTheCanonicalZoneTodayWhenTheExtraIsInvalid() {
        val canonicalToday = LocalDate.now(canonicalZone).format(DateTimeFormatter.ISO_LOCAL_DATE)

        listOf("", "   ", "not-a-date", "2026-13-45", "21/06/2026").forEach { invalid ->
            assertEquals(
                "Invalid date extra '$invalid' must fall back to the canonical today",
                canonicalToday,
                resolveCanonicalNotificationDateString(invalid, canonicalZone)
            )
        }
    }

    @Test
    fun endOfDayNotificationIdentityIsPreserved() {
        // The notification id and the intent contract must not change, so existing
        // pending intents and notification slots keep working.
        assertEquals("notif_type_extra", NotificationPublisherReceiver.EXTRA_TYPE)
        assertEquals("notif_date_extra", NotificationPublisherReceiver.EXTRA_DATE)
        assertEquals("end_of_day_summary", NotificationPublisherReceiver.TYPE_END_OF_DAY_SUMMARY)
        assertEquals("prayer_alert", NotificationPublisherReceiver.TYPE_PRAYER_ALERT)
        assertEquals("friday_reminder", NotificationPublisherReceiver.TYPE_FRIDAY)
    }
}
