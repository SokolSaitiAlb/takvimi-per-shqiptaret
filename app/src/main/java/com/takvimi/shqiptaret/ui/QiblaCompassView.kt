package com.takvimi.shqiptaret.ui

import android.app.Activity
import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Build
import android.view.Surface
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Navigation
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.takvimi.shqiptaret.model.QiblaData
import com.takvimi.shqiptaret.util.QiblaCompass
import kotlin.math.cos
import kotlin.math.sin

/**
 * Modern Compose Qibla Compass component.
 * Senses device rotation and geomagnetic field, aligns magnetic heading to True North
 * via magnetic declination, and renders the dynamic relative Qibla bearing.
 */
@Composable
fun QiblaCompassView(
    qiblaData: QiblaData,
    modifier: Modifier = Modifier
) {
    QiblaCompassView(
        qiblaAzimuthDegrees = qiblaData.azimuth,
        magneticDeclination = qiblaData.magneticDeclinationDegrees,
        modifier = modifier
    )
}

@Composable
fun QiblaCompassView(
    qiblaAzimuthDegrees: Float,
    modifier: Modifier = Modifier,
    magneticDeclination: Float = 0f
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var deviceTrueHeading by remember { mutableFloatStateOf(0f) }

    DisposableEffect(lifecycleOwner, context, magneticDeclination) {
        val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
        val rotationSensor = sensorManager?.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)
            ?: sensorManager?.getDefaultSensor(Sensor.TYPE_GEOMAGNETIC_ROTATION_VECTOR)
            ?: sensorManager?.getDefaultSensor(Sensor.TYPE_ORIENTATION)

        val listener = object : SensorEventListener {
            private val rotationMatrix = FloatArray(9)
            private val remappedMatrix = FloatArray(9)
            private val orientationAngles = FloatArray(3)
            private var lastSmoothedHeading = 0f
            private var hasInitialHeading = false

            private fun getDisplayRotation(): Int {
                return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    try {
                        context.display?.rotation ?: Surface.ROTATION_0
                    } catch (e: Exception) {
                        Surface.ROTATION_0
                    }
                } else {
                    @Suppress("DEPRECATION")
                    (context as? Activity)?.windowManager?.defaultDisplay?.rotation ?: Surface.ROTATION_0
                }
            }

            override fun onSensorChanged(event: SensorEvent) {
                if (event.sensor.type == Sensor.TYPE_ROTATION_VECTOR ||
                    event.sensor.type == Sensor.TYPE_GEOMAGNETIC_ROTATION_VECTOR
                ) {
                    SensorManager.getRotationMatrixFromVector(rotationMatrix, event.values)

                    // Remap coordinate system based on current display orientation
                    val (axisX, axisY) = when (getDisplayRotation()) {
                        Surface.ROTATION_90 -> Pair(SensorManager.AXIS_Y, SensorManager.AXIS_MINUS_X)
                        Surface.ROTATION_180 -> Pair(SensorManager.AXIS_MINUS_X, SensorManager.AXIS_MINUS_Y)
                        Surface.ROTATION_270 -> Pair(SensorManager.AXIS_MINUS_Y, SensorManager.AXIS_X)
                        else -> Pair(SensorManager.AXIS_X, SensorManager.AXIS_Y)
                    }
                    SensorManager.remapCoordinateSystem(rotationMatrix, axisX, axisY, remappedMatrix)
                    SensorManager.getOrientation(remappedMatrix, orientationAngles)

                    val azimuthRad = orientationAngles[0]
                    val azimuthDeg = Math.toDegrees(azimuthRad.toDouble()).toFloat()
                    val rawMagneticHeading = QiblaCompass.normalizeDegrees(azimuthDeg)

                    // Convert magnetic heading to True North heading using declination
                    val targetTrueHeading = QiblaCompass.magneticToTrueHeading(rawMagneticHeading, magneticDeclination)

                    if (!hasInitialHeading) {
                        lastSmoothedHeading = targetTrueHeading
                        hasInitialHeading = true
                    } else {
                        lastSmoothedHeading = QiblaCompass.smoothHeading(lastSmoothedHeading, targetTrueHeading, 0.25f)
                    }
                    deviceTrueHeading = lastSmoothedHeading
                } else if (event.sensor.type == Sensor.TYPE_ORIENTATION) {
                    @Suppress("DEPRECATION")
                    val rawMagneticHeading = QiblaCompass.normalizeDegrees(event.values[0])
                    val targetTrueHeading = QiblaCompass.magneticToTrueHeading(rawMagneticHeading, magneticDeclination)
                    deviceTrueHeading = if (!hasInitialHeading) {
                        hasInitialHeading = true
                        targetTrueHeading
                    } else {
                        QiblaCompass.smoothHeading(deviceTrueHeading, targetTrueHeading, 0.25f)
                    }
                }
            }

            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}
        }

        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                if (rotationSensor != null && sensorManager != null) {
                    sensorManager.registerListener(listener, rotationSensor, SensorManager.SENSOR_DELAY_UI)
                }
            } else if (event == Lifecycle.Event.ON_PAUSE) {
                sensorManager?.unregisterListener(listener)
            }
        }

        lifecycleOwner.lifecycle.addObserver(observer)
        if (rotationSensor != null && sensorManager != null) {
            sensorManager.registerListener(listener, rotationSensor, SensorManager.SENSOR_DELAY_UI)
        }

        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            sensorManager?.unregisterListener(listener)
        }
    }

    val animatedDialRotation by animateFloatAsState(
        targetValue = -deviceTrueHeading,
        animationSpec = tween(durationMillis = 150),
        label = "dialRotation"
    )

    // Compute relative Qibla angle against device True North heading
    val relativeQiblaAngle = QiblaCompass.calculateRelativeQibla(deviceTrueHeading, qiblaAzimuthDegrees)
    val isPointingToQibla = remember(relativeQiblaAngle) {
        relativeQiblaAngle in 355f..360f || relativeQiblaAngle in 0f..5f
    }

    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "Busulla e Kiblës",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Këndi i Kiblës: ${qiblaAzimuthDegrees.toInt()}° nga Veriu i Vërtetë",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (magneticDeclination != 0f) {
                Text(
                    text = "Pjerrësia magnetike: ${if (magneticDeclination > 0) "+" else ""}${String.format(java.util.Locale.US, "%.1f", magneticDeclination)}°",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            Box(
                modifier = Modifier
                    .size(240.dp)
                    .background(
                        color = if (isPointingToQibla) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
                        shape = CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                // Dial Canvas rotating with device true heading
                Canvas(
                    modifier = Modifier
                        .fillMaxSize()
                        .rotate(animatedDialRotation)
                ) {
                    val radius = size.minDimension / 2f
                    val center = Offset(size.width / 2f, size.height / 2f)

                    // Outer circle boundary
                    drawCircle(
                        color = Color.Gray.copy(alpha = 0.3f),
                        radius = radius - 8.dp.toPx(),
                        center = center,
                        style = Stroke(width = 2.dp.toPx())
                    )

                    // Cardinal points ticks (every 30 deg)
                    for (i in 0 until 12) {
                        val angleDeg = i * 30.0
                        val angleRad = Math.toRadians(angleDeg - 90.0)
                        val tickLen = if (i % 3 == 0) 14.dp.toPx() else 8.dp.toPx()
                        val outerX = center.x + (radius - 12.dp.toPx()) * cos(angleRad).toFloat()
                        val outerY = center.y + (radius - 12.dp.toPx()) * sin(angleRad).toFloat()
                        val innerX = center.x + (radius - 12.dp.toPx() - tickLen) * cos(angleRad).toFloat()
                        val innerY = center.y + (radius - 12.dp.toPx() - tickLen) * sin(angleRad).toFloat()

                        drawLine(
                            color = if (i == 0) Color.Red else Color.Gray,
                            start = Offset(innerX, innerY),
                            end = Offset(outerX, outerY),
                            strokeWidth = if (i == 0) 3.dp.toPx() else 1.5.dp.toPx()
                        )
                    }

                    // Draw Qibla pointer marker on dial (relative to True North)
                    val qiblaRad = Math.toRadians((qiblaAzimuthDegrees - 90.0))
                    val qiblaOuterX = center.x + (radius - 10.dp.toPx()) * cos(qiblaRad).toFloat()
                    val qiblaOuterY = center.y + (radius - 10.dp.toPx()) * sin(qiblaRad).toFloat()
                    val qiblaInnerX = center.x + (radius - 36.dp.toPx()) * cos(qiblaRad).toFloat()
                    val qiblaInnerY = center.y + (radius - 36.dp.toPx()) * sin(qiblaRad).toFloat()

                    drawLine(
                        color = Color(0xFF10B981),
                        start = Offset(qiblaInnerX, qiblaInnerY),
                        end = Offset(qiblaOuterX, qiblaOuterY),
                        strokeWidth = 5.dp.toPx()
                    )
                }

                // Dynamic center navigation arrow pointing to relative Qibla direction
                Icon(
                    imageVector = Icons.Default.Navigation,
                    contentDescription = "Qibla direction pointer",
                    tint = if (isPointingToQibla) MaterialTheme.colorScheme.primary else Color(0xFF10B981),
                    modifier = Modifier
                        .size(48.dp)
                        .rotate(relativeQiblaAngle)
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            Surface(
                shape = CircleShape,
                color = if (isPointingToQibla) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface
            ) {
                Text(
                    text = if (isPointingToQibla) "✓ E drejtuar drejt Qabesë!" else "Drejtimi: ${relativeQiblaAngle.toInt()}°",
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                    color = if (isPointingToQibla) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp
                )
            }
        }
    }
}
