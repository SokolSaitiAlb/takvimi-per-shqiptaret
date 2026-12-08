package com.example.engine

import kotlinx.coroutines.*
import java.time.Clock
import java.time.Duration
import java.time.LocalDateTime
import java.time.ZoneId

class PrayerScheduler(
    private val clock: java.time.Clock = java.time.Clock.systemUTC()
) {

    private var scheduleJob: Job? = null

    fun scheduleNextUpdate(
        targetTime: LocalDateTime,
        coroutineScope: CoroutineScope,
        onUpdateTriggered: () -> Unit,
        zoneId: ZoneId? = null
    ) {
        scheduleJob?.cancel()

        val zone = zoneId ?: ZoneId.systemDefault()
        val now = clock.instant().atZone(zone).toLocalDateTime()
        val delayMillis = Duration.between(now, targetTime).toMillis()

        if (delayMillis > 0) {
            scheduleJob = coroutineScope.launch(Dispatchers.Default) {
                delay(delayMillis + 500) // add 500ms safety buffer
                onUpdateTriggered()
            }
        } else {
            // Already past target, trigger immediately
            onUpdateTriggered()
        }
    }

    fun stop() {
        scheduleJob?.cancel()
        scheduleJob = null
    }
}
