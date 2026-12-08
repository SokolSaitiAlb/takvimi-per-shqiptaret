package com.example.engine

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Clock
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId

class CountdownEngineTest {

    private fun fixedClock(instant: Instant): Clock = Clock.fixed(instant, ZoneId.of("Europe/Belgrade"))

    @Test
    fun countdownUsesCanonicalZoneAndInjectedClock() = runBlocking {
        val engine = CountdownEngine(clock = fixedClock(Instant.parse("2026-01-01T09:00:00Z")))
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)

        engine.start(
            currentPrayerTime = LocalDateTime.of(2026, 1, 1, 5, 0),
            nextPrayerTime = LocalDateTime.of(2026, 1, 1, 18, 0),
            coroutineScope = scope,
            zoneId = ZoneId.of("Europe/Belgrade")
        )

        delay(1000) // allow the first countdown tick to run on Dispatchers.Default
        val state = engine.countdownState.value
        assertFalse(state.isFinished)
        assertEquals(8, state.remainingHours)
        assertEquals(0, state.remainingMinutes)
        assertEquals(0, state.remainingSeconds)

        scope.cancel()
    }

    @Test
    fun countdownFinishesWithoutFabricatingMidnightWhenNextPrayerPassed() = runBlocking {
        val engine = CountdownEngine(clock = fixedClock(Instant.parse("2026-01-01T09:00:00Z")))
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)

        engine.start(
            currentPrayerTime = LocalDateTime.of(2026, 1, 1, 5, 0),
            nextPrayerTime = LocalDateTime.of(2026, 1, 1, 4, 0),
            coroutineScope = scope,
            zoneId = ZoneId.of("Europe/Belgrade")
        )

        delay(1000) // allow the first countdown tick to run on Dispatchers.Default
        assertTrue(engine.countdownState.value.isFinished)

        scope.cancel()
    }
}
