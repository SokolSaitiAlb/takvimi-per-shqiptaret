package com.example.ui.screens

import android.content.Context
import android.os.Build
import kotlinx.coroutines.launch
import kotlinx.coroutines.GlobalScope
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.data.repository.CityLocation
import com.example.data.repository.LocationRepository
import com.example.sensors.AlignmentState
import com.example.sensors.CalibrationStatus
import com.example.sensors.SensorAccuracy
import com.example.R
import com.example.ui.components.MosqueHeader
import com.example.ui.theme.LocalSpacing
import com.example.ui.theme.Shapes
import com.example.ui.viewmodels.AppViewModel
import kotlinx.coroutines.delay
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BusullaScreen(
    viewModel: AppViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current

    // Dedicated Qibla onboarding (Phase 3.18). Shown once before the compass.
    var qiblaOnboardingCompleted by remember {
        mutableStateOf(
            context.getSharedPreferences("qibla_onboarding", android.content.Context.MODE_PRIVATE)
                .getBoolean("completed", false)
        )
    }
    if (!qiblaOnboardingCompleted) {
        com.example.ui.screens.qibla.QiblaOnboardingScreen(
            viewModel = viewModel,
            onComplete = {
                context.getSharedPreferences("qibla_onboarding", android.content.Context.MODE_PRIVATE)
                    .edit()
                    .putBoolean("completed", true)
                    .apply()
                qiblaOnboardingCompleted = true
            },
            modifier = modifier
        )
        return
    }

    val qiblaState by viewModel.qiblaEngine.qiblaState.collectAsState()
    val isSensorAvailable by viewModel.compassEngine.isSensorAvailable.collectAsState()
    val sensorAccuracy by viewModel.compassEngine.accuracy.collectAsState()
    val calibrationStatus by viewModel.calibrationAssistant.calibrationStatus.collectAsState()
    val calibrationProgress by viewModel.calibrationAssistant.calibrationProgress.collectAsState()

    // Location States
    val selectedQiblaStyle by viewModel.selectedQiblaStyle.collectAsState()
    val activeStyle = selectedQiblaStyle ?: com.example.ui.screens.setup.qibla.QiblaStyle.ModernMinimalist
    val isRequestingLocation by viewModel.locationProvider.isRequesting.collectAsState()
    val locationError by viewModel.locationProvider.locationError.collectAsState()
    val useGps = viewModel.locationRepository.isAutoGPSEnabled()

    var showCitySelector by remember { mutableStateOf(false) }
    var lastHapticTime by remember { mutableStateOf(0L) }
    
    var availableCities by remember { mutableStateOf<List<com.example.data.repository.CityLocation>>(emptyList()) }
    LaunchedEffect(Unit) {
        availableCities = viewModel.locationRepository.getAvailableCities()
    }

    // Simulation azimuth for emulators missing physical gyroscope/magnetometer
    var simAzimuth by remember { mutableStateOf(0f) }
    val activeAzimuth = if (isSensorAvailable) qiblaState.currentHeading else simAzimuth

    // Trigger Qibla Recalculations when slider changes
    LaunchedEffect(simAzimuth) {
        if (!isSensorAvailable) {
            viewModel.calibrationAssistant.processHeadingUpdate(simAzimuth)
        }
    }

    // Register sensor events
    DisposableEffect(Unit) {
        viewModel.compassEngine.start()
        onDispose {
            viewModel.compassEngine.stop()
        }
    }

    // Process heading changes for calibration assistant
    LaunchedEffect(qiblaState.currentHeading) {
        if (isSensorAvailable) {
            viewModel.calibrationAssistant.processHeadingUpdate(qiblaState.currentHeading)
        }
    }

    // Alignment logic
    val qiblaDegrees = qiblaState.qiblaBearing
    val finalRelativeAngle = if (isSensorAvailable) {
        qiblaState.relativeAngle
    } else {
        ((qiblaDegrees - simAzimuth + 360) % 360)
    }

    // Alignment thresholds
    val angleDiff = abs(finalRelativeAngle)
    val deviation = if (angleDiff > 180) 360 - angleDiff else angleDiff
    val alignmentState = when {
        deviation <= 3.5f -> AlignmentState.PERFECT_ALIGNED
        deviation <= 10.0f -> AlignmentState.NEAR_ALIGNED
        else -> AlignmentState.NOT_ALIGNED
    }

    // Trigger haptics during perfect alignment
    LaunchedEffect(alignmentState) {
        if (alignmentState == AlignmentState.PERFECT_ALIGNED) {
            val now = System.currentTimeMillis()
            if (now - lastHapticTime > 1200L) { // Limit vibration and avoid infinite buzzing list
                lastHapticTime = now
                try {
                    val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                        val vibratorManager = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager
                        vibratorManager.defaultVibrator
                    } else {
                        @Suppress("DEPRECATION")
                        context.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
                    }

                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                        vibrator.vibrate(VibrationEffect.createOneShot(100, VibrationEffect.DEFAULT_AMPLITUDE))
                    } else {
                        @Suppress("DEPRECATION")
                        vibrator.vibrate(100)
                    }
                } catch (e: Exception) {
                    // Ignore haptic failures
                }
            }
        }
    }

    // Permission launcher for Location APIs
    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        val fineGranted = permissions[android.Manifest.permission.ACCESS_FINE_LOCATION] == true
        val coarseGranted = permissions[android.Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (fineGranted || coarseGranted) {
            // The provider writes the validated AUTO snapshot itself. A second
            // setAutoLocation() write here would relabel possibly unresolved settings
            // as a fresh GPS fix and strip the resolved timezone.
            viewModel.locationProvider.requestSingleLocationUpdate { _, _ -> }
        }
    }

    Scaffold(
        topBar = {
            MosqueHeader(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(90.dp)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    contentAlignment = Alignment.BottomStart
                ) {
                    Text(
                        text = "Busulla e Kiblës",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }
            }
        },
        modifier = modifier
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .background(MaterialTheme.colorScheme.background)
                .padding(LocalSpacing.current.medium),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Location Selection Row
            Card(
                shape = Shapes.medium,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (useGps) "Pozita ime (GPS)" else "Lokacioni manual",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = qiblaState.locationName,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }

                    Row {
                        IconButton(
                            onClick = {
                                if (viewModel.locationProvider.checkLocationPermission()) {
                                    viewModel.locationProvider.requestSingleLocationUpdate { _, _ -> }
                                } else {
                                    locationPermissionLauncher.launch(
                                        arrayOf(
                                            android.Manifest.permission.ACCESS_FINE_LOCATION,
                                            android.Manifest.permission.ACCESS_COARSE_LOCATION
                                        )
                                    )
                                }
                            }
                        ) {
                            if (isRequestingLocation) {
                                CircularProgressIndicator(modifier = Modifier.size(24.dp), strokeWidth = 2.dp)
                            } else {
                                Icon(
                                    imageVector = Icons.Default.LocationOn,
                                    contentDescription = "Marrë nga GPS",
                                    tint = if (useGps) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.outline
                                )
                            }
                        }

                        IconButton(
                            onClick = { showCitySelector = true }
                        ) {
                            Icon(
                                imageVector = Icons.Default.Edit,
                                contentDescription = "Zgjedh qytetin",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }

            // Location update errors banner
            locationError?.let { err ->
                Card(
                    shape = Shapes.medium,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp)
                ) {
                    Text(
                        text = err,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Compass Frame using dynamic QiblaStyle from DataStore
            com.example.ui.screens.setup.qibla.QiblaCompassView(
                style = activeStyle,
                currentHeading = activeAzimuth,
                qiblaBearing = qiblaDegrees,
                alignmentState = alignmentState,
                modifier = Modifier
                    .size(280.dp)
                    .testTag("qibla_compass_disk")
            )

            Spacer(modifier = Modifier.height(20.dp))

            // Degrees and Alignment Status display
            Text(
                text = when (alignmentState) {
                    AlignmentState.PERFECT_ALIGNED -> "KIBLA ËSHTË GJENDUR!"
                    AlignmentState.NEAR_ALIGNED -> "Oftësuar me Kiblën"
                    else -> "Rrotulloni pajisjen..."
                },
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = when (alignmentState) {
                    AlignmentState.PERFECT_ALIGNED -> MaterialTheme.colorScheme.secondary
                    AlignmentState.NEAR_ALIGNED -> Color(0xFFC48F32)
                    else -> MaterialTheme.colorScheme.primary
                },
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(4.dp))

            Text(
                text = "Drejtimi: ${activeAzimuth.toInt()}°  |  Kiblës: ${qiblaDegrees.toInt()}° nga Veriu",
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f)
            )

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = "Distanca në vijë të drejtë deri në Qabe: ${qiblaState.distanceToKaabaKm.toInt()} km",
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.testTag("qibla_kaaba_distance")
            )

            Spacer(modifier = Modifier.height(16.dp))

            // Calibration & Device physical status indicator
            Card(
                shape = Shapes.medium,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Info,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                "Saktësia e Sensorit:",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        // Badge representation of sensor state
                        val badgeColor = when (sensorAccuracy) {
                            SensorAccuracy.HIGH -> MaterialTheme.colorScheme.secondary
                            SensorAccuracy.MEDIUM -> Color(0xFFC48F32)
                            SensorAccuracy.LOW -> Color.Red
                            SensorAccuracy.UNRELIABLE -> Color.Red
                            else -> MaterialTheme.colorScheme.outline
                        }

                        val badgeText = when (sensorAccuracy) {
                            SensorAccuracy.HIGH -> "E Lartë"
                            SensorAccuracy.MEDIUM -> "Mesatare"
                            SensorAccuracy.LOW -> "E Dobët"
                            SensorAccuracy.UNRELIABLE -> "Pa Besueshme"
                            else -> if (isSensorAvailable) "E rregullt" else "Nuk ka sensor"
                        }

                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(badgeColor.copy(alpha = 0.15f))
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = badgeText,
                                color = badgeColor,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Black
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Text(
                        text = "Qëndroni larg strukturave të mëdha metalike dhe altoparlantëve magnetikë, sepse ata devijojnë fushën magnetike të busullës.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                        lineHeight = 16.sp
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Calibration Assistant Panel
            Card(
                shape = Shapes.medium,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Asistenti i Kalibrimit",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )

                        TextButton(
                            onClick = { viewModel.calibrationAssistant.resetCalibration() }
                        ) {
                            Icon(Icons.Default.Refresh, contentDescription = "Rifillo", modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Rifillo", style = MaterialTheme.typography.labelMedium)
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    // Progress bar
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        LinearProgressIndicator(
                            progress = { calibrationProgress / 100f },
                            modifier = Modifier
                                .weight(1f)
                                .height(8.dp)
                                .clip(RoundedCornerShape(4.dp)),
                            color = MaterialTheme.colorScheme.secondary,
                            trackColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.1f)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = "$calibrationProgress%",
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.secondary
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Text(
                        text = "Lëvizni telefonin rrotull në formën e numrit tetë (8) vazhdimisht derisa progresi të arrijë 100%. Kjo kalibron plotësisht xhiroskopin dhe sensorët e orientimit.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                        lineHeight = 16.sp
                    )
                }
            }

            // Dismissible calibration guidance (Phase 3.18)
            var calibrationGuidanceDismissed by remember { mutableStateOf(false) }
            val showCalibrationGuidance = !calibrationGuidanceDismissed && (
                sensorAccuracy == SensorAccuracy.LOW ||
                sensorAccuracy == SensorAccuracy.UNRELIABLE ||
                calibrationStatus == CalibrationStatus.NEED_ROTATION ||
                calibrationStatus == CalibrationStatus.HEAVY_INTERFERENCE
            )
            if (showCalibrationGuidance) {
                Spacer(modifier = Modifier.height(12.dp))
                Card(
                    shape = Shapes.medium,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    modifier = Modifier.fillMaxWidth().testTag("qibla_calibration_guidance")
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text(
                            text = stringResource(R.string.qibla_calibration_title),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = stringResource(R.string.qibla_calibration_desc),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        TextButton(
                            onClick = { calibrationGuidanceDismissed = true },
                            modifier = Modifier.testTag("qibla_calibration_dismiss")
                        ) {
                            Text(stringResource(R.string.qibla_calibration_dismiss))
                        }
                    }
                }
            }

            // Fallback Emulator Rotation Slider to support test verification and streaming browser demo
            if (!isSensorAvailable) {
                Spacer(modifier = Modifier.height(16.dp))
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = Shapes.medium,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.3f))
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Refresh,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = "Simulator Rrotullimi (Emuluesi)",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "Meqenëse emuluesi i sistemit nuk posedon xhiroskope fizike, përdorni këtë slider për të simuluar rrotullimin e pajisjes në 360 shkallë.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Slider(
                            value = simAzimuth,
                            onValueChange = { simAzimuth = it },
                            valueRange = 0f..360f,
                            modifier = Modifier.testTag("emulator_compass_slider")
                        )
                        Text(
                            text = "Rrotullimi i Telefonit: ${simAzimuth.toInt()}°",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.End,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }

    // City Selector Dialog
    if (showCitySelector) {
        Dialog(
            onDismissRequest = { showCitySelector = false }
        ) {
            Card(
                shape = Shapes.large,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(480.dp)
                    .border(1.dp, MaterialTheme.colorScheme.onSurface.copy(alpha = 0.1f), Shapes.large)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "Zgjedh Lokacionin",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(bottom = 12.dp)
                    )

                    HorizontalDivider(modifier = Modifier.padding(bottom = 8.dp))

                    LazyColumn(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        items(availableCities) { city ->
                            val isSelected = !useGps && qiblaState.locationName == city.name
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (isSelected) MaterialTheme.colorScheme.primary.copy(alpha = 0.1f) else Color.Transparent)
                                    .clickable {
                                        kotlinx.coroutines.GlobalScope.launch(kotlinx.coroutines.Dispatchers.IO) {
                                            viewModel.locationRepository.setManualLocation(
                                                country = city.countryCode,
                                                city = city.cityCode,
                                                lat = city.latitude,
                                                lng = city.longitude,
                                                timezone = city.timezone
                                            )
                                        }
                                        viewModel.locationProvider.clearError()
                                        showCitySelector = false
                                    }
                                    .padding(vertical = 12.dp, horizontal = 10.dp),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Place,
                                    contentDescription = null,
                                    tint = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
                                )
                                Column {
                                    Text(
                                        text = city.name,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                        color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "Këndi: ${viewModel.locationRepository.calculateQiblaBearing(city.latitude, city.longitude).toInt()}°",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f)
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Button(
                        onClick = { showCitySelector = false },
                        modifier = Modifier.align(Alignment.End),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text("Mbyll")
                    }
                }
            }
        }
    }
}
