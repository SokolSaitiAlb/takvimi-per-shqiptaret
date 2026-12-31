package com.example.sensors

import com.batoulapps.adhan.Coordinates
import com.batoulapps.adhan.Qibla
import com.example.data.repository.LocationRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlin.math.abs

enum class AlignmentState {
    NOT_ALIGNED, NEAR_ALIGNED, PERFECT_ALIGNED
}

data class QiblaState(
    val currentHeading: Float = 0f,
    val qiblaBearing: Float = 0f,
    val relativeAngle: Float = 0f,
    val alignmentState: AlignmentState = AlignmentState.NOT_ALIGNED,
    val locationName: String = "",
    val distanceToKaabaKm: Double = 0.0
)

class QiblaEngine(
    private val compassEngine: CompassEngine,
    private val locationRepository: LocationRepository,
    private val coroutineScope: CoroutineScope
) {
    private val _qiblaState = MutableStateFlow(QiblaState())
    val qiblaState: StateFlow<QiblaState> = _qiblaState.asStateFlow()

    init {
        compassEngine.azimuth
            .onEach { azimuth ->
                recalculateState(azimuth)
            }
            .launchIn(coroutineScope)
    }

    fun triggerManualRecalculate() {
        coroutineScope.launch(Dispatchers.Default) {
            recalculateState(compassEngine.azimuth.value)
        }
    }

    private suspend fun recalculateState(azimuth: Float) {
        locationRepository.awaitInitialized()
        if (!locationRepository.isReady) return
        val locState = locationRepository.locationSettings.first()
        val coordinates = Coordinates(locState.latitude, locState.longitude)
        val bearing = Qibla(coordinates).direction.toFloat()

        val relativeAngle = (bearing - azimuth + 360) % 360

        val diff = abs(relativeAngle)
        val dev = if (diff > 180) 360 - diff else diff

        val alignment = when {
            dev <= 3.0f -> AlignmentState.PERFECT_ALIGNED
            dev <= 10.0f -> AlignmentState.NEAR_ALIGNED
            else -> AlignmentState.NOT_ALIGNED
        }

        _qiblaState.value = QiblaState(
            currentHeading = azimuth,
            qiblaBearing = bearing,
            relativeAngle = relativeAngle,
            alignmentState = alignment,
            locationName = locState.city.replaceFirstChar { char -> char.uppercase() },
            distanceToKaabaKm = QiblaDistanceCalculator.calculateKm(locState.latitude, locState.longitude)
        )
    }
}
