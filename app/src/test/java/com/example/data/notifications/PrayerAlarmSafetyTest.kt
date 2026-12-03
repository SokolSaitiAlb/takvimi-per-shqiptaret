package com.example.data.notifications

import org.junit.Assert.*
import org.junit.Test
import java.time.LocalDateTime
import java.time.ZoneId

/**
 * P3.5 scheduling regression suite. The production alarm conversion must return
 * null for unavailable prayer times, never 0L or a midnight epoch.
 */
class PrayerAlarmSafetyTest {

    private val zone = ZoneId.of("Europe/Belgrade")
    private val dateStr = "2026-06-21"

    @Test
    fun missingBlankMidnightAndInvalidTimesProduceNoAlarmEpoch() {
        val unavailable = listOf(null, "", "   ", "00:00", "09:99", "not-a-time", "24:00")

        unavailable.forEach { raw ->
            assertNull(
                "Prayer value '$raw' must not produce an alarm epoch",
                prayerAlarmEpochMillis(dateStr, raw, zone)
            )
        }
    }

    @Test
    fun validPrayerTimeProducesTheExpectedEpoch() {
        val expected = LocalDateTime.of(2026, 6, 21, 2, 41)
            .atZone(zone)
            .toInstant()
            .toEpochMilli()

        val actual = prayerAlarmEpochMillis(dateStr, "02:41", zone)

        assertNotNull(actual)
        assertEquals(expected, actual!!.toLong())
    }

    @Test
    fun missingImsakProducesNoSuhoorAlarm() {
        assertNull(suhoorAlarmEpochMillis(dateStr, null, zone))
        assertNull(suhoorAlarmEpochMillis(dateStr, "", zone))
        assertNull(suhoorAlarmEpochMillis(dateStr, "00:00", zone))
        assertNull(suhoorAlarmEpochMillis(dateStr, "not-a-time", zone))
    }

    @Test
    fun validImsakProducesSuhoorFortyFiveMinutesEarlier() {
        val imsakEpoch = prayerAlarmEpochMillis(dateStr, "02:31", zone)
        assertNotNull(imsakEpoch)

        val suhoorEpoch = suhoorAlarmEpochMillis(dateStr, "02:31", zone)

        assertNotNull(suhoorEpoch)
        assertEquals(imsakEpoch!! - 45L * 60L * 1000L, suhoorEpoch!!.toLong())
    }

    @Test
    fun missingMaghribProducesNoIftarAlarmEpoch() {
        assertNull(prayerAlarmEpochMillis(dateStr, null, zone))
        assertNull(prayerAlarmEpochMillis(dateStr, "00:00", zone))
        assertNull(prayerAlarmEpochMillis(dateStr, "not-a-time", zone))
    }

    @Test
    fun invalidDateProducesNoAlarmEpoch() {
        assertNull(prayerAlarmEpochMillis("not-a-date", "02:41", zone))
        assertNull(suhoorAlarmEpochMillis("not-a-date", "02:31", zone))
    }
}
