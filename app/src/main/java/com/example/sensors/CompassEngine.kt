package com.example.sensors

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin

enum class SensorAccuracy {
    LOW, MEDIUM, HIGH, UNRELIABLE, UNKNOWN
}

class CompassEngine(private val context: Context) : SensorEventListener {

    private val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager

    // Flows for UI consumption
    private val _azimuth = MutableStateFlow(0f)
    val azimuth: StateFlow<Float> = _azimuth.asStateFlow()

    private val _accuracy = MutableStateFlow(SensorAccuracy.UNKNOWN)
    val accuracy: StateFlow<SensorAccuracy> = _accuracy.asStateFlow()

    private val _isSensorAvailable = MutableStateFlow(true)
    val isSensorAvailable: StateFlow<Boolean> = _isSensorAvailable.asStateFlow()

    // Magnetic and Accelerometer arrays for fallback calculation
    private var gravity = FloatArray(3)
    private var geomagnetic = FloatArray(3)
    private var hasGravity = false
    private var hasGeomagnetic = false

    // Exponential Moving Average (EMA) smoothing parameters
    private val alpha = 0.15f // Lower value = smoother but more lag. 0.15 is ideal for responsiveness & stability.
    private var smoothedSin = 0.0
    private var smoothedCos = 0.0
    private var firstSample = true

    fun start() {
        val rotationVector = sensorManager.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)
        val accelerometer = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        val magnetometer = sensorManager.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD)
        val orientation = sensorManager.getDefaultSensor(Sensor.TYPE_ORIENTATION)

        firstSample = true

        when {
            rotationVector != null -> {
                sensorManager.registerListener(this, rotationVector, SensorManager.SENSOR_DELAY_UI)
                _isSensorAvailable.value = true
            }
            accelerometer != null && magnetometer != null -> {
                sensorManager.registerListener(this, accelerometer, SensorManager.SENSOR_DELAY_UI)
                sensorManager.registerListener(this, magnetometer, SensorManager.SENSOR_DELAY_UI)
                _isSensorAvailable.value = true
            }
            orientation != null -> {
                sensorManager.registerListener(this, orientation, SensorManager.SENSOR_DELAY_UI)
                _isSensorAvailable.value = true
            }
            else -> {
                _isSensorAvailable.value = false
            }
        }
    }

    fun stop() {
        sensorManager.unregisterListener(this)
    }

    override fun onSensorChanged(event: SensorEvent?) {
        if (event == null) return

        var rawAzimuthDeg = 0f
        var calculated = false

        when (event.sensor.type) {
            Sensor.TYPE_ROTATION_VECTOR -> {
                val rotationMatrix = FloatArray(9)
                SensorManager.getRotationMatrixFromVector(rotationMatrix, event.values)
                val orientation = FloatArray(3)
                SensorManager.getOrientation(rotationMatrix, orientation)
                rawAzimuthDeg = Math.toDegrees(orientation[0].toDouble()).toFloat()
                calculated = true
            }
            Sensor.TYPE_ACCELEROMETER -> {
                System.arraycopy(event.values, 0, gravity, 0, event.values.size)
                hasGravity = true
                if (hasGravity && hasGeomagnetic) {
                    rawAzimuthDeg = calculateFallbackAzimuth()
                    calculated = true
                }
            }
            Sensor.TYPE_MAGNETIC_FIELD -> {
                System.arraycopy(event.values, 0, geomagnetic, 0, event.values.size)
                hasGeomagnetic = true
                if (hasGravity && hasGeomagnetic) {
                    rawAzimuthDeg = calculateFallbackAzimuth()
                    calculated = true
                }
            }
            Sensor.TYPE_ORIENTATION -> {
                rawAzimuthDeg = event.values[0]
                calculated = true
            }
        }

        if (calculated) {
            // Normalize raw degrees to [0, 360)
            val normalizedRaw = (rawAzimuthDeg + 360) % 360

            // Apply Cartesian smoothing (Sine and Cosine EMA) to resolve the 360/0 jump glitch perfectly
            val rad = Math.toRadians(normalizedRaw.toDouble())
            val currentSin = sin(rad)
            val currentCos = cos(rad)

            if (firstSample) {
                smoothedSin = currentSin
                smoothedCos = currentCos
                firstSample = false
            } else {
                smoothedSin += alpha * (currentSin - smoothedSin)
                smoothedCos += alpha * (currentCos - smoothedCos)
            }

            var smoothedAngleRad = atan2(smoothedSin, smoothedCos)
            var smoothedAngleDeg = Math.toDegrees(smoothedAngleRad).toFloat()
            smoothedAngleDeg = (smoothedAngleDeg + 360) % 360

            _azimuth.value = smoothedAngleDeg
        }
    }

    private fun calculateFallbackAzimuth(): Float {
        val r = FloatArray(9)
        val i = FloatArray(9)
        val success = SensorManager.getRotationMatrix(r, i, gravity, geomagnetic)
        if (success) {
            val orientation = FloatArray(3)
            SensorManager.getOrientation(r, orientation)
            return Math.toDegrees(orientation[0].toDouble()).toFloat()
        }
        return 0f
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {
        val mappedAccuracy = when (accuracy) {
            SensorManager.SENSOR_STATUS_ACCURACY_HIGH -> SensorAccuracy.HIGH
            SensorManager.SENSOR_STATUS_ACCURACY_MEDIUM -> SensorAccuracy.MEDIUM
            SensorManager.SENSOR_STATUS_ACCURACY_LOW -> SensorAccuracy.LOW
            SensorManager.SENSOR_STATUS_UNRELIABLE -> SensorAccuracy.UNRELIABLE
            else -> SensorAccuracy.UNKNOWN
        }
        _accuracy.value = mappedAccuracy
    }
}
