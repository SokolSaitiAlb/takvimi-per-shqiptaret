package com.example.engine

import kotlinx.coroutines.*
import java.time.Clock
import java.time.Duration
import java.time.LocalDateTime
import java.time.ZoneId
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class CountdownState(
    val remainingHours: Int = 0,
    val remainingMinutes: Int = 0,
    val remainingSeconds: Int = 0,
    val progress: Float = 0f,
    val isFinished: Boolean = false
)

class CountdownEngine(
    private val clock: java.time.Clock = java.time.Clock.systemUTC()
) {

    private val _countdownState = MutableStateFlow(CountdownState())
    val countdownState: StateFlow<CountdownState> = _countdownState.asStateFlow()

    private var countdownJob: Job? = null

    fun start(
        currentPrayerTime: LocalDateTime,
        nextPrayerTime: LocalDateTime,
        coroutineScope: CoroutineScope,
        zoneId: ZoneId? = null
    ) {
        countdownJob?.cancel()

        countdownJob = coroutineScope.launch(Dispatchers.Default) {
            while (isActive) {
                // Always resolve "now" in the zone the prayer times belong to so the
                // countdown never mixes a canonical-zone target with a device-local now.
                val zone = zoneId ?: ZoneId.systemDefault()
                val now = clock.instant().atZone(zone).toLocalDateTime()

                if (now.isAfter(nextPrayerTime) || now.isEqual(nextPrayerTime)) {
                    _countdownState.value = CountdownState(isFinished = true)
                    break
                }

                val totalDuration = Duration.between(currentPrayerTime, nextPrayerTime).toMillis()
                val elapsedDuration = Duration.between(currentPrayerTime, now).toMillis()
                val remainingDuration = Duration.between(now, nextPrayerTime)

                val progress = if (totalDuration > 0) {
                    (elapsedDuration.toFloat() / totalDuration.toFloat()).coerceIn(0f, 1f)
                } else {
                    1f
                }

                val remainingSecondsTotal = remainingDuration.seconds
                val remainingHours = (remainingSecondsTotal / 3600).toInt()
                val remainingMinutes = ((remainingSecondsTotal % 3600) / 60).toInt()
                val remainingSeconds = (remainingSecondsTotal % 60).toInt()

                _countdownState.value = CountdownState(
                    remainingHours = remainingHours,
                    remainingMinutes = remainingMinutes,
                    remainingSeconds = remainingSeconds,
                    progress = progress,
                    isFinished = false
                )

                delay(1000L) // Update every second
            }
        }
    }

    fun stop() {
        countdownJob?.cancel()
        countdownJob = null
    }
}
