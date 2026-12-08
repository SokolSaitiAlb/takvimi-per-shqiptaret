package com.example.ui.screens.qibla

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.core.content.ContextCompat
import com.example.R
import com.example.data.repository.CityLocation
import com.example.data.repository.LocationRepository
import com.example.sensors.LocationProvider
import com.example.ui.screens.setup.qibla.QiblaStyle
import com.example.ui.theme.OnboardingColors
import com.example.ui.viewmodels.AppViewModel
import kotlinx.coroutines.launch

@Composable
fun QiblaOnboardingScreen(
    viewModel: AppViewModel,
    onComplete: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val reducedMotion = remember {
        try {
            android.provider.Settings.Global.getFloat(
                context.contentResolver,
                android.provider.Settings.Global.ANIMATOR_DURATION_SCALE,
                1f
            ) == 0f
        } catch (e: Exception) {
            false
        }
    }

    var currentPage by remember { mutableStateOf(0) }
    BackHandler(enabled = currentPage > 0) {
        currentPage -= 1
    }
    var locationGranted by remember { mutableStateOf(viewModel.locationProvider.checkLocationPermission()) }
    var locationDenied by remember { mutableStateOf(false) }
    var permanentlyDenied by remember { mutableStateOf(false) }
    var locationStatusText by remember { mutableStateOf<String?>(null) }

    val isRequestingLocation by viewModel.locationProvider.isRequesting.collectAsState()
    val locationError by viewModel.locationProvider.locationError.collectAsState()

    var showCitySelector by remember { mutableStateOf(false) }
    var availableCities by remember { mutableStateOf<List<CityLocation>>(emptyList()) }
    LaunchedEffect(Unit) {
        availableCities = viewModel.locationRepository.getAvailableCities()
    }

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        val fineGranted = permissions[Manifest.permission.ACCESS_FINE_LOCATION] == true
        val coarseGranted = permissions[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (fineGranted || coarseGranted) {
            locationGranted = true
            locationDenied = false
            permanentlyDenied = false
            locationStatusText = context.getString(R.string.qibla_location_granted)
            // LocationProvider already persists a validated AUTO snapshot with the
            // geocoded country/city and the coordinate-derived timezone. Do not relabel
            // the current settings as AUTO here: that second write can copy an unresolved
            // country and drop the timezone, which is the Phase 3.19 cold-start defect.
            viewModel.locationProvider.requestSingleLocationUpdate { _, _ -> }
        } else {
            locationGranted = false
            locationDenied = true
            val activity = context as? Activity
            permanentlyDenied = activity?.let {
                !it.shouldShowRequestPermissionRationale(Manifest.permission.ACCESS_FINE_LOCATION) &&
                        !it.shouldShowRequestPermissionRationale(Manifest.permission.ACCESS_COARSE_LOCATION)
            } ?: false
            locationStatusText = if (permanentlyDenied) {
                context.getString(R.string.qibla_location_permanently_denied)
            } else {
                context.getString(R.string.qibla_location_denied)
            }
        }
    }

    fun requestLocationPermission() {
        locationPermissionLauncher.launch(
            arrayOf(
                Manifest.permission.ACCESS_FINE_LOCATION,
                Manifest.permission.ACCESS_COARSE_LOCATION
            )
        )
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(OnboardingColors.BackgroundGradient)
            .testTag("qibla_onboarding_screen")
    ) {
        AnimatedContent(
            targetState = currentPage,
            transitionSpec = {
                if (reducedMotion) {
                    fadeIn() togetherWith fadeOut()
                } else {
                    fadeIn() togetherWith fadeOut()
                }
            },
            label = "qibla_onboarding_page"
        ) { page ->
            when (page) {
                0 -> QiblaOnboardingIntroPage(
                    onContinue = { currentPage = 1 }
                )
                1 -> QiblaOnboardingLocationPage(
                    locationGranted = locationGranted,
                    locationDenied = locationDenied,
                    permanentlyDenied = permanentlyDenied,
                    isRequesting = isRequestingLocation,
                    locationStatusText = locationError ?: locationStatusText,
                    onRequestPermission = { requestLocationPermission() },
                    onOpenSettings = {
                        val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                            data = Uri.fromParts("package", context.packageName, null)
                        }
                        context.startActivity(intent)
                    },
                    onManualLocation = { showCitySelector = true },
                    onContinue = { currentPage = 2 }
                )
                2 -> QiblaOnboardingCompassPage(
                    onContinue = { currentPage = 3 }
                )
                else -> QiblaOnboardingReadyPage(
                    onStart = {
                        onComplete()
                    }
                )
            }
        }
    }

    // City selector dialog
    if (showCitySelector) {
        Dialog(onDismissRequest = { showCitySelector = false }) {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = OnboardingColors.CardBackground),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(480.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = stringResource(R.string.qibla_location_manual),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = OnboardingColors.TextGold,
                        modifier = Modifier.padding(bottom = 12.dp)
                    )
                    HorizontalDivider(modifier = Modifier.padding(bottom = 8.dp))
                    LazyColumn(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        items(availableCities) { city ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        scope.launch(kotlinx.coroutines.Dispatchers.IO) {
                                            viewModel.locationRepository.setManualLocation(
                                                country = city.countryCode,
                                                city = city.cityCode,
                                                lat = city.latitude,
                                                lng = city.longitude,
                                                timezone = city.timezone
                                            )
                                        }
                                        locationGranted = true
                                        locationStatusText = city.name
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
                                    tint = OnboardingColors.TextGold
                                )
                                Text(
                                    text = city.name,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = OnboardingColors.TextWhite
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    Button(
                        onClick = { showCitySelector = false },
                        modifier = Modifier.align(Alignment.End)
                    ) {
                        Text(stringResource(android.R.string.cancel))
                    }
                }
            }
        }
    }
}

@Composable
private fun QiblaOnboardingIntroPage(onContinue: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = Icons.Default.Explore,
            contentDescription = null,
            tint = OnboardingColors.PrimaryGold,
            modifier = Modifier.size(72.dp)
        )
        Spacer(modifier = Modifier.height(24.dp))
        Text(
            text = stringResource(R.string.qibla_onboarding_title),
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
            color = OnboardingColors.TextWhite,
            textAlign = TextAlign.Center,
            modifier = Modifier.testTag("qibla_onboarding_title")
        )
        Spacer(modifier = Modifier.height(12.dp))
        Text(
            text = stringResource(R.string.qibla_onboarding_desc),
            style = MaterialTheme.typography.bodyLarge,
            color = OnboardingColors.TextLightGray,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(32.dp))
        Button(
            onClick = onContinue,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("qibla_onboarding_continue"),
            colors = ButtonDefaults.buttonColors(containerColor = OnboardingColors.PrimaryGold)
        ) {
            Text(
                text = stringResource(R.string.qibla_onboarding_continue),
                color = OnboardingColors.BackgroundTop,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun QiblaOnboardingLocationPage(
    locationGranted: Boolean,
    locationDenied: Boolean,
    permanentlyDenied: Boolean,
    isRequesting: Boolean,
    locationStatusText: String?,
    onRequestPermission: () -> Unit,
    onOpenSettings: () -> Unit,
    onManualLocation: () -> Unit,
    onContinue: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = Icons.Default.LocationOn,
            contentDescription = null,
            tint = OnboardingColors.PrimaryGold,
            modifier = Modifier.size(64.dp)
        )
        Spacer(modifier = Modifier.height(24.dp))
        Text(
            text = stringResource(R.string.qibla_location_title),
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
            color = OnboardingColors.TextWhite,
            textAlign = TextAlign.Center,
            modifier = Modifier.testTag("qibla_location_title")
        )
        Spacer(modifier = Modifier.height(12.dp))
        Text(
            text = stringResource(R.string.qibla_location_desc),
            style = MaterialTheme.typography.bodyLarge,
            color = OnboardingColors.TextLightGray,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = stringResource(R.string.qibla_location_explain),
            style = MaterialTheme.typography.bodyMedium,
            color = OnboardingColors.TextMuted,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(24.dp))

        if (!locationGranted) {
            Button(
                onClick = onRequestPermission,
                enabled = !isRequesting,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("qibla_location_request"),
                colors = ButtonDefaults.buttonColors(containerColor = OnboardingColors.PrimaryGold)
            ) {
                if (isRequesting) {
                    CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp, color = OnboardingColors.BackgroundTop)
                } else {
                    Text(
                        text = stringResource(R.string.qibla_location_request),
                        color = OnboardingColors.BackgroundTop,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            TextButton(
                onClick = onManualLocation,
                modifier = Modifier.testTag("qibla_location_manual")
            ) {
                Text(
                    text = stringResource(R.string.qibla_location_manual),
                    color = OnboardingColors.TextGold
                )
            }
            if (permanentlyDenied) {
                Spacer(modifier = Modifier.height(8.dp))
                TextButton(
                    onClick = onOpenSettings,
                    modifier = Modifier.testTag("qibla_location_open_settings")
                ) {
                    Text(
                        text = stringResource(R.string.qibla_location_open_settings),
                        color = OnboardingColors.TextGold
                    )
                }
            }
        } else {
            Text(
                text = locationStatusText ?: stringResource(R.string.qibla_location_granted),
                color = OnboardingColors.PrimaryGold,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center,
                modifier = Modifier.testTag("qibla_location_granted")
            )
        }

        locationStatusText?.let { status ->
            if (locationDenied && !locationGranted) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = status,
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.testTag("qibla_location_denied")
                )
            }
        }

        Spacer(modifier = Modifier.height(24.dp))
        Button(
            onClick = onContinue,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("qibla_location_continue"),
            colors = ButtonDefaults.buttonColors(containerColor = OnboardingColors.PrimaryGold)
        ) {
            Text(
                text = stringResource(R.string.qibla_onboarding_continue),
                color = OnboardingColors.BackgroundTop,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun QiblaOnboardingCompassPage(onContinue: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = Icons.Default.Explore,
            contentDescription = null,
            tint = OnboardingColors.PrimaryGold,
            modifier = Modifier.size(64.dp)
        )
        Spacer(modifier = Modifier.height(24.dp))
        Text(
            text = stringResource(R.string.qibla_compass_title),
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
            color = OnboardingColors.TextWhite,
            textAlign = TextAlign.Center,
            modifier = Modifier.testTag("qibla_compass_title")
        )
        Spacer(modifier = Modifier.height(12.dp))
        Text(
            text = stringResource(R.string.qibla_compass_explain),
            style = MaterialTheme.typography.bodyLarge,
            color = OnboardingColors.TextLightGray,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(16.dp))
        Card(
            shape = RoundedCornerShape(12.dp),
            colors = CardDefaults.cardColors(containerColor = OnboardingColors.CardBackground),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = stringResource(R.string.qibla_calibration_title),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = OnboardingColors.TextGold
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = stringResource(R.string.qibla_calibration_desc),
                    style = MaterialTheme.typography.bodyMedium,
                    color = OnboardingColors.TextLightGray
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = stringResource(R.string.qibla_interference_note),
                    style = MaterialTheme.typography.bodySmall,
                    color = OnboardingColors.TextMuted
                )
            }
        }
        Spacer(modifier = Modifier.height(12.dp))
        Text(
            text = stringResource(R.string.qibla_camera_optional),
            style = MaterialTheme.typography.bodySmall,
            color = OnboardingColors.TextMuted,
            textAlign = TextAlign.Center,
            modifier = Modifier.testTag("qibla_camera_optional")
        )
        Spacer(modifier = Modifier.height(24.dp))
        Button(
            onClick = onContinue,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("qibla_compass_continue"),
            colors = ButtonDefaults.buttonColors(containerColor = OnboardingColors.PrimaryGold)
        ) {
            Text(
                text = stringResource(R.string.qibla_onboarding_continue),
                color = OnboardingColors.BackgroundTop,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun QiblaOnboardingReadyPage(onStart: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = Icons.Default.CheckCircle,
            contentDescription = null,
            tint = OnboardingColors.PrimaryGold,
            modifier = Modifier.size(72.dp)
        )
        Spacer(modifier = Modifier.height(24.dp))
        Text(
            text = stringResource(R.string.qibla_ready_title),
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
            color = OnboardingColors.TextWhite,
            textAlign = TextAlign.Center,
            modifier = Modifier.testTag("qibla_ready_title")
        )
        Spacer(modifier = Modifier.height(12.dp))
        Text(
            text = stringResource(R.string.qibla_ready_desc),
            style = MaterialTheme.typography.bodyLarge,
            color = OnboardingColors.TextLightGray,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(32.dp))
        Button(
            onClick = onStart,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("qibla_ready_start"),
            colors = ButtonDefaults.buttonColors(containerColor = OnboardingColors.PrimaryGold)
        ) {
            Text(
                text = stringResource(R.string.qibla_ready_start),
                color = OnboardingColors.BackgroundTop,
                fontWeight = FontWeight.Bold
            )
        }
    }
}