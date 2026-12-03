package com.example.ui.screens.setup

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Place
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.R
import com.example.data.repository.CityLocation
import com.example.ui.theme.OnboardingColors
import com.example.ui.viewmodels.AppViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * Explicit recovery surface for a persisted location that cannot produce a valid
 * canonical snapshot (for example a legacy AUTO snapshot with no resolved country, or
 * a startup timeout). It never fabricates a country or city: the user can either retry
 * GPS or choose one of the bundled cities manually.
 */
@Composable
fun LocationRecoveryScreen(
    viewModel: AppViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val isRequesting by viewModel.locationProvider.isRequesting.collectAsState()
    val locationError by viewModel.locationProvider.locationError.collectAsState()

    var availableCities by remember { mutableStateOf<List<CityLocation>>(emptyList()) }
    var showCitySelector by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        availableCities = viewModel.locationRepository.getAvailableCities()
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        val granted = permissions[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            permissions[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (granted) {
            viewModel.locationProvider.requestSingleLocationUpdate { _, _ -> }
        }
    }

    fun requestGps() {
        if (viewModel.locationProvider.checkLocationPermission()) {
            viewModel.locationProvider.requestSingleLocationUpdate { _, _ -> }
        } else {
            permissionLauncher.launch(
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
                )
            )
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(OnboardingColors.BackgroundGradient)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .testTag("location_recovery_screen")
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
            Spacer(modifier = Modifier.height(20.dp))
            Text(
                text = stringResource(R.string.location_recovery_title),
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = OnboardingColors.TextWhite,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = stringResource(R.string.location_recovery_desc),
                style = MaterialTheme.typography.bodyMedium,
                color = OnboardingColors.TextLightGray,
                textAlign = TextAlign.Center
            )

            if (isRequesting) {
                Spacer(modifier = Modifier.height(18.dp))
                CircularProgressIndicator(color = OnboardingColors.PrimaryGold)
            }

            locationError?.let { error ->
                Spacer(modifier = Modifier.height(14.dp))
                Text(
                    text = error,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                    textAlign = TextAlign.Center
                )
            }

            Spacer(modifier = Modifier.height(24.dp))
            Button(
                onClick = { requestGps() },
                enabled = !isRequesting,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("location_recovery_retry"),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = OnboardingColors.PrimaryGold,
                    contentColor = OnboardingColors.BackgroundTop
                )
            ) {
                Text(
                    text = stringResource(R.string.location_recovery_retry),
                    fontWeight = FontWeight.Bold
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            OutlinedButton(
                onClick = { showCitySelector = true },
                enabled = !isRequesting,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("location_recovery_choose_city"),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text(
                    text = stringResource(R.string.location_recovery_choose_city),
                    fontWeight = FontWeight.Bold,
                    color = OnboardingColors.PrimaryGold
                )
            }
        }
    }

    if (showCitySelector) {
        Dialog(onDismissRequest = { showCitySelector = false }) {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = OnboardingColors.CardBackground),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(460.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = stringResource(R.string.location_recovery_choose_city),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = OnboardingColors.TextGold,
                        modifier = Modifier.padding(bottom = 10.dp)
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
                                        scope.launch(Dispatchers.IO) {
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
                    Spacer(modifier = Modifier.height(10.dp))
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
