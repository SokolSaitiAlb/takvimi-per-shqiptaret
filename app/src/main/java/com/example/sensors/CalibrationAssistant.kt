package com.example.sensors

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.math.abs

enum class CalibrationStatus {
    CALIBRATED, NEED_ROTATION, HEAVY_INTERFERENCE, UNCALIBRATED
}

class CalibrationAssistant(private val compassEngine: CompassEngine) {

    private val _calibrationStatus = MutableStateFlow(CalibrationStatus.UNCALIBRATED)
    val calibrationStatus: StateFlow<CalibrationStatus> = _calibrationStatus.asStateFlow()

    private val _calibrationProgress = MutableStateFlow(0) // percentage 0-100%
    val calibrationProgress: StateFlow<Int> = _calibrationProgress.asStateFlow()

    private var initialHeading = -1f
    private var totalRotationCount = 0f

    init {
        // Collect sensor updates to track if the user is moving/rotating the device for calibration
        compassEngine.accuracy.value.let { accuracy ->
            updateStatus(accuracy)
        }
    }

    fun onSensorAccuracyChanged(sensorAccuracy: SensorAccuracy) {
        updateStatus(sensorAccuracy)
    }

    fun processHeadingUpdate(heading: Float) {
        if (initialHeading == -1f) {
            initialHeading = heading
            return
        }

        val diff = abs(heading - initialHeading)
        if (diff > 0.5f && diff < 180f) {
            totalRotationCount += diff
            initialHeading = heading

            // If user rotates the phone, we gradually increase the progress towards a fully-calibrated cycle
            val baseProgress = (totalRotationCount / 7.2f).toInt() // 720 degrees of rotation (two full loops) is 100%
            _calibrationProgress.value = minOf(100, baseProgress)

            if (_calibrationProgress.value >= 100 && _calibrationStatus.value == CalibrationStatus.UNCALIBRATED) {
                _calibrationStatus.value = CalibrationStatus.CALIBRATED
            }
        }
    }

    fun resetCalibration() {
        initialHeading = -1f
        totalRotationCount = 0f
        _calibrationProgress.value = 0
        _calibrationStatus.value = if (compassEngine.accuracy.value == SensorAccuracy.HIGH || compassEngine.accuracy.value == SensorAccuracy.MEDIUM) {
            CalibrationStatus.CALIBRATED
        } else {
            CalibrationStatus.NEED_ROTATION
        }
    }

    private fun updateStatus(accuracy: SensorAccuracy) {
        val nextStatus = when (accuracy) {
            SensorAccuracy.HIGH -> {
                _calibrationProgress.value = 100
                CalibrationStatus.CALIBRATED
            }
            SensorAccuracy.MEDIUM -> {
                if (_calibrationProgress.value < 50) _calibrationProgress.value = 50
                CalibrationStatus.CALIBRATED
            }
            SensorAccuracy.LOW -> CalibrationStatus.NEED_ROTATION
            SensorAccuracy.UNRELIABLE -> CalibrationStatus.HEAVY_INTERFERENCE
            SensorAccuracy.UNKNOWN -> CalibrationStatus.UNCALIBRATED
        }
        _calibrationStatus.value = nextStatus
    }
}
