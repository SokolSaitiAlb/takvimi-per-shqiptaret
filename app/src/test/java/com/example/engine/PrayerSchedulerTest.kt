package com.example.engine

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Clock
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId

class PrayerSchedulerTest {

    private fun fixedClock(instant: Instant): Clock =
        Clock.fixed(instant, ZoneId.of("Europe/Belgrade"))

    @Test
    fun schedulingDelayUsesCanonicalZoneTarget() {
        val scheduler = PrayerScheduler(clock = fixedClock(Instant.parse("2026-01-01T09:00:00Z")))
        var triggered = false
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)

        scheduler.scheduleNextUpdate(
            targetTime = LocalDateTime.of(2026, 1, 1, 18, 0),
            coroutineScope = scope,
            onUpdateTriggered = { triggered = true },
            zoneId = ZoneId.of("Europe/Belgrade")
        )

        assertFalse(triggered)

        scope.cancel()
    }

    @Test
    fun schedulingTriggersImmediatelyWhenTargetPassedInCanonicalZone() {
        val scheduler = PrayerScheduler(clock = fixedClock(Instant.parse("2026-01-01T09:00:00Z")))
        var triggered = false
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)

        scheduler.scheduleNextUpdate(
            targetTime = LocalDateTime.of(2026, 1, 1, 8, 0),
            coroutineScope = scope,
            onUpdateTriggered = { triggered = true },
            zoneId = ZoneId.of("Europe/Belgrade")
        )

        assertTrue(triggered)
    }
}
