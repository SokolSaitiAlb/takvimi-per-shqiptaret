package com.example.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.ViewCarousel
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.kmsh.KmshCity
import com.example.data.repository.CityLocation
import com.example.ui.components.cosmetics.TakvimiAvatar
import com.example.ui.components.cosmetics.TakvimiProfileBackground
import com.example.ui.screens.setup.theme.BottomNavStyleBottomSheet
import com.example.ui.screens.setup.theme.NavigationStyle
import com.example.ui.viewmodels.AppViewModel

import com.example.ui.viewmodels.OnboardingViewModel
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    viewModel: AppViewModel,
    onBack: () -> Unit,
    onOpenAccount: (() -> Unit)? = null,
    onOpenThemeCustomization: (() -> Unit)? = null,
    onOpenNavigationStyle: (() -> Unit)? = null,
    onOpenUserProfile: (() -> Unit)? = null,
    onOpenAchievements: (() -> Unit)? = null,
    onOpenOfflineCitySelection: (() -> Unit)? = null,
    activeAvatarFrameId: String? = null,
    activeProfileBackgroundId: String? = null
) {
    val locationSettings by viewModel.locationState.collectAsState(
        initial = com.example.data.preferences.LocationSettings("MANUAL", "xk", "prishtine", 42.6629, 21.1655)
    )
    // "AUTOMATIC" is the mode written by first-launch setup and is also a live mode.
    val isAuto = locationSettings.isLiveLocation
    // Phase 3.21: pending regional-profile proposal (null unless an eligible change exists).
    val regionalProposal by viewModel.regionalProposal.collectAsState()
    val regionalActiveMethod by viewModel.prayerPreferencesManager.preferencesFlow.collectAsState(
        initial = com.example.data.preferences.PrayerCalculationSettings(
            calculationMethod = "Regional Reference (Kosova)",
            asrMadhab = "Hanafi",
            highLatitudeRule = "Middle of the night"
        )
    )
    val locationError by viewModel.locationProvider.locationError.collectAsState()
    val isRequesting by viewModel.locationProvider.isRequesting.collectAsState()
    val loadingState by viewModel.locationProvider.loadingState.collectAsState()
    val scope = rememberCoroutineScope()
    
    var availableCities by remember { mutableStateOf<List<CityLocation>>(emptyList()) }
    var showBottomNavStyleSheet by remember { mutableStateOf(false) }

    val onboardingViewModel: OnboardingViewModel = androidx.lifecycle.viewmodel.compose.viewModel()
    val onboardingUiState by onboardingViewModel.uiState.collectAsState()
    val resolvedFrameId = activeAvatarFrameId
    val resolvedBackgroundId = activeProfileBackgroundId
    
    LaunchedEffect(Unit) {
        availableCities = viewModel.locationRepository.getAvailableCities()
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Cilësimet") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Default.ArrowBack, "Back")
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(padding)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            // 1. Llogaria & Cloud Sync Section
            if (onOpenAccount != null) {
                Card(
                    onClick = onOpenAccount,
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Icons.Default.AccountCircle,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(28.dp)
                            )
                            Spacer(Modifier.width(12.dp))
                            Column {
                                Text(
                                    "Llogaria & Cloud Sync",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    "Sinkronizoni leximet, të preferuarat dhe dhikrin tuaj.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = "Hap"
                        )
                    }
                }
            }

            // 2. Theme Customization Card ("Përzgjedhja e Temës")
            Card(
                onClick = { onOpenThemeCustomization?.invoke() },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("theme_customization_card"),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Default.Palette,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(28.dp)
                        )
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text(
                                "Përzgjedhja e Temës",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                "Personalizo ngjyrat, fontet, formatin e kohës dhe sfondet.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Icon(
                        Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = "Hap"
                    )
                }
            }

            // 3. Bottom Nav Style Selector Card
            Card(
                onClick = {
                    if (onOpenNavigationStyle != null) {
                        onOpenNavigationStyle.invoke()
                    } else {
                        showBottomNavStyleSheet = true
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("bottom_nav_style_card"),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Default.ViewCarousel,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(28.dp)
                        )
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text(
                                "Stili i Menysë Poshtë",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                "Aktiv: ${onboardingUiState.themeState.navigationStyle.displayName}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                    TextButton(
                        onClick = { showBottomNavStyleSheet = true },
                        modifier = Modifier.testTag("select_bottom_nav_style_button")
                    ) {
                        Text("Zgjidh")
                    }
                }
            }

            // 4. User Profile Card
            Card(
                onClick = { onOpenUserProfile?.invoke() },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("user_profile_management_card"),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
            ) {
                TakvimiProfileBackground(
                    backgroundId = resolvedBackgroundId,
                    scrimAlpha = 0.35f,
                    showPattern = true,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            TakvimiAvatar(
                                frameId = resolvedFrameId,
                                displayName = onboardingUiState.userProfileState.name,
                                size = 42.dp,
                                modifier = Modifier.testTag("settings_user_profile_avatar")
                            )
                            Spacer(Modifier.width(12.dp))
                            Column {
                                Text(
                                    "Profili i Përdoruesit",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )
                                Text(
                                    "Menaxho emrin, gjininë dhe grupmoshën.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color.White.copy(alpha = 0.8f)
                                )
                            }
                        }
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = "Hap",
                            tint = Color.White.copy(alpha = 0.9f)
                        )
                    }
                }
            }


            // 4b. Achievements & Rewards Center
            if (onOpenAchievements != null) {
                Card(
                    onClick = { onOpenAchievements.invoke() },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("settings_achievements_card"),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                androidx.compose.material.icons.Icons.Default.EmojiEvents,
                                contentDescription = null,
                                tint = Color(0xFFE2C068),
                                modifier = Modifier.size(28.dp)
                            )
                            Spacer(Modifier.width(12.dp))
                            Column {
                                Text(
                                    "Arritjet & Shpërblimet",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    "Ndiq përparimin tënd dhe zbulo shpërblimet e reja.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = "Hap"
                        )
                    }
                }
            }




            // 4b. Offline Datasets (NamazVakti Dynamic Discovery)
            if (onOpenOfflineCitySelection != null) {
                Card(
                    onClick = { onOpenOfflineCitySelection.invoke() },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("offline_datasets_management_card"),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                Icons.Default.LocationOn,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(28.dp)
                            )
                            Spacer(Modifier.width(12.dp))
                            Column {
                                Text(
                                    "Katalogu i Qyteteve Offline",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    "Zgjidh qytetin për llogaritjen offline të kohëve të namazit.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = "Hap"
                        )
                    }
                }
            }

            // Phase 3.21: regional-profile proposal (only when an eligible change is pending).
            regionalProposal?.let { proposal ->
                com.example.ui.components.RegionalProfileProposalCard(
                    proposal = proposal,
                    activeMethodName = regionalActiveMethod.calculationMethod,
                    onAccept = { viewModel.acceptRegionalProposal() },
                    onReject = { viewModel.rejectRegionalProposal() },
                    onDefer = { viewModel.deferRegionalProposal() }
                )
                Spacer(Modifier.height(16.dp))
            }

            // 5. Location Settings Card
            val kosovoProfile = remember(locationSettings) {
                com.example.engine.profiles.KosovoRegionalProfileResolver.resolve(
                    countryCode = locationSettings.country,
                    locality = locationSettings.locality ?: locationSettings.city,
                    municipality = locationSettings.municipality,
                    profileId = locationSettings.selectedProfileId,
                    latitude = locationSettings.latitude,
                    longitude = locationSettings.longitude
                )
            }

            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.LocationOn, "Location", tint = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.width(8.dp))
                        Text("📍 Lokacioni", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    }

                    Spacer(Modifier.height(16.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Zgjedhja Automatike (GPS)", style = MaterialTheme.typography.bodyLarge)
                        Switch(
                            checked = isAuto,
                            onCheckedChange = { checked ->
                                scope.launch {
                                    if (checked) {
                                        // Do not relabel the current manual coordinates as
                                        // GPS before a fix exists. The provider writes a
                                        // validated AUTO snapshot only after reverse
                                        // geocoding and timezone resolution succeed.
                                        viewModel.locationProvider.requestSingleLocationUpdate { _, _ ->
                                            viewModel.refreshAllData()
                                        }
                                    } else {
                                        viewModel.locationRepository.setManualLocation(
                                            locationSettings.country,
                                            locationSettings.city,
                                            locationSettings.latitude,
                                            locationSettings.longitude
                                        )
                                        viewModel.refreshAllData()
                                    }
                                }
                            }
                        )
                    }

                    Spacer(Modifier.height(8.dp))
                    if (isRequesting) {
                        CircularProgressIndicator(modifier = Modifier.align(Alignment.CenterHorizontally))
                        Spacer(Modifier.height(8.dp))
                        Text("Duke kërkuar lokacionin...", modifier = Modifier.align(Alignment.CenterHorizontally))
                    } else {
                        Text("Shteti (Regjioni): ${locationSettings.country.uppercase()}", style = MaterialTheme.typography.bodyMedium)
                        Text("Qyteti: ${locationSettings.city.replaceFirstChar { it.uppercase() }}", style = MaterialTheme.typography.bodyMedium)
                        Text("Mënyra e zgjedhjes: ${if (isAuto) "Automatike (GPS)" else "Manuale"}", style = MaterialTheme.typography.bodyMedium)
                        Text("Koordinatat: ${String.format("%.4f", locationSettings.latitude)}, ${String.format("%.4f", locationSettings.longitude)}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        
                        if (kosovoProfile != null) {
                            Spacer(Modifier.height(10.dp))
                            Surface(
                                shape = androidx.compose.foundation.shape.RoundedCornerShape(8.dp),
                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(10.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            "Referencë Rajonale",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        val offset = kosovoProfile.regionalOffsetMinutes
                                        val offsetStr = if (offset > 0) "+$offset min" else if (offset < 0) "$offset min" else "0 min (Bazë)"
                                        Surface(
                                            shape = androidx.compose.foundation.shape.RoundedCornerShape(4.dp),
                                            color = MaterialTheme.colorScheme.primary
                                        ) {
                                            Text(
                                                offsetStr,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onPrimary,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        "Statusi: APPROXIMATION_ONLY (Llogaritje Kosovë 18°/16.5° · Hanefi)",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.tertiary
                                    )
                                    Spacer(Modifier.height(2.dp))
                                    Text(
                                        "Regjioni: ${kosovoProfile.region} • ${kosovoProfile.displayNameSq}",
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                    Text(
                                        "Referenca: 42.5° N, 21.0° E • Temkin (metadata): ${kosovoProfile.temkinMinutes} min (${kosovoProfile.temkinDegrees}°)",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }

                        if (locationError != null) {
                            Spacer(Modifier.height(4.dp))
                            Text(locationError!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                        }
                        
                        Spacer(Modifier.height(8.dp))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            if (isAuto) {
                                Button(
                                    onClick = {
                                        scope.launch {
                                            viewModel.locationProvider.requestSingleLocationUpdate { _, _ ->
                                                viewModel.refreshAllData()
                                            }
                                        }
                                    },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.Default.Refresh, "Refresh")
                                    Spacer(Modifier.width(8.dp))
                                    Text("Rifresko GPS")
                                }
                            }
                            
                            val context = androidx.compose.ui.platform.LocalContext.current
                            Button(
                                onClick = {
                                    context.startActivity(android.content.Intent(android.provider.Settings.ACTION_LOCATION_SOURCE_SETTINGS))
                                },
                                modifier = Modifier.weight(1f),
                                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary)
                            ) {
                                Text("Cilësimet e GPS", textAlign = androidx.compose.ui.text.style.TextAlign.Center)
                            }
                        }
                    }
                }
            }

            // KMSH official prayer-time source selection (separate from location).
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    val kmshCity by viewModel.kmshPrayerRepository.citySelectionFlow.collectAsState(initial = null)
                    val kmshSource by viewModel.prayerTimeSource.collectAsState()
                    val lastSynced = kmshCity?.lastSyncedAt?.let { java.text.SimpleDateFormat("yyyy-MM-dd HH:mm", java.util.Locale.getDefault()).format(java.util.Date(it)) }

                    // Manual KMSH city picker state
                    var kmshCities by remember { mutableStateOf<List<KmshCity>>(emptyList()) }
                    var kmshCitiesLoading by remember { mutableStateOf(false) }
                    var kmshCitiesError by remember { mutableStateOf<String?>(null) }
                    var cityDropdownExpanded by remember { mutableStateOf(false) }

                    // Load KMSH city catalogue when KMSH is selected
                    LaunchedEffect(kmshSource) {
                        if (kmshSource == com.example.data.kmsh.PrayerTimeSource.KMSH_OFFICIAL) {
                            kmshCitiesLoading = true
                            kmshCitiesError = null
                            val res = viewModel.kmshPrayerRepository.fetchCities(null)
                            kmshCitiesLoading = false
                            if (res.isSuccess) {
                                kmshCities = res.getOrThrow()
                            } else {
                                kmshCitiesError = "Nuk u ngarkuan qytetet KMSH."
                            }
                        }
                    }

                    com.example.ui.components.PrayerTimeSourceSection(
                        selectedSource = kmshSource,
                        kmshCityName = kmshCity?.cityName,
                        kmshTimezone = kmshCity?.timezone,
                        kmshLastSynced = lastSynced,
                        onSourceSelected = { newSource ->
                            scope.launch {
                                viewModel.kmshPrayerRepository.setSource(newSource)
                                if (newSource == com.example.data.kmsh.PrayerTimeSource.KMSH_OFFICIAL && kmshCity == null) {
                                    // Try GPS auto-resolution if GPS is active.
                                    if (locationSettings.isLiveLocation) {
                                        val resolved = viewModel.kmshGpsCityResolver.resolve(
                                            locationSettings.latitude, locationSettings.longitude
                                        )
                                        if (resolved != null) {
                                            viewModel.kmshPrayerRepository.saveCitySelection(
                                                com.example.data.kmsh.KmshCitySelection(
                                                    countryCode = resolved.resolvedCountryCode(),
                                                    cityKey = resolved.key,
                                                    cityName = resolved.name,
                                                    latitude = resolved.lat,
                                                    longitude = resolved.lng,
                                                    timezone = resolved.resolvedTimezone(),
                                                    resolvedAutomatically = true,
                                                    lastSyncedAt = System.currentTimeMillis()
                                                )
                                            )
                                        }
                                    }
                                }
                                viewModel.refreshAllData()
                            }
                        }
                    )

                    // Manual KMSH city picker (shown when KMSH selected)
                    if (kmshSource == com.example.data.kmsh.PrayerTimeSource.KMSH_OFFICIAL) {
                        Spacer(Modifier.height(12.dp))
                        if (kmshCitiesLoading) {
                            CircularProgressIndicator(modifier = Modifier.align(Alignment.CenterHorizontally))
                        } else if (kmshCitiesError != null) {
                            Text(kmshCitiesError!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                            Spacer(Modifier.height(4.dp))
                            TextButton(onClick = {
                                scope.launch {
                                    kmshCitiesLoading = true
                                    kmshCitiesError = null
                                    val res = viewModel.kmshPrayerRepository.fetchCities(null)
                                    kmshCitiesLoading = false
                                    if (res.isSuccess) {
                                        kmshCities = res.getOrThrow()
                                    } else {
                                        kmshCitiesError = "Nuk u ngarkuan qytetet KMSH."
                                    }
                                }
                            }) { Text("Provo përsëri") }
                        } else if (kmshCities.isEmpty()) {
                            Text("Nuk u gjet asnjë qytet KMSH.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        } else {
                            // City dropdown
                            ExposedDropdownMenuBox(
                                expanded = cityDropdownExpanded,
                                onExpandedChange = { cityDropdownExpanded = it }
                            ) {
                                OutlinedTextField(
                                    value = kmshCity?.cityName ?: "Zgjidhni qytetin",
                                    onValueChange = {},
                                    readOnly = true,
                                    label = { Text("Qyteti KMSH") },
                                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = cityDropdownExpanded) },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .menuAnchor()
                                )
                                ExposedDropdownMenu(
                                    expanded = cityDropdownExpanded,
                                    onDismissRequest = { cityDropdownExpanded = false }
                                ) {
                                    kmshCities.forEach { city ->
                                        DropdownMenuItem(
                                            text = { Text("${city.name} (${city.resolvedCountryCode().uppercase()})") },
                                            onClick = {
                                                cityDropdownExpanded = false
                                                scope.launch {
                                                    viewModel.kmshPrayerRepository.saveCitySelection(
                                                        com.example.data.kmsh.KmshCitySelection(
                                                            countryCode = city.resolvedCountryCode(),
                                                            cityKey = city.key,
                                                            cityName = city.name,
                                                            latitude = city.lat,
                                                            longitude = city.lng,
                                                            timezone = city.resolvedTimezone(),
                                                            resolvedAutomatically = false,
                                                            lastSyncedAt = System.currentTimeMillis()
                                                        )
                                                    )
                                                    viewModel.refreshAllData()
                                                }
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Phase 3.25: prayer methodology transparency (read-only, sourced from runtime config).
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    com.example.ui.components.PrayerMethodologyTransparencySection(
                        method = regionalActiveMethod.calculationMethod,
                        asrMadhab = regionalActiveMethod.asrMadhab,
                        highLatitudeRule = regionalActiveMethod.highLatitudeRule,
                        locationSettings = locationSettings
                    )
                }
            }

            Spacer(Modifier.height(16.dp))

            // 6. Qibla Compass Style Customization Section
            val selectedQiblaStyle by viewModel.selectedQiblaStyle.collectAsState()
            val activeQiblaStyle = selectedQiblaStyle ?: com.example.ui.screens.setup.qibla.QiblaStyle.ModernMinimalist
            var showStylePicker by remember { mutableStateOf(false) }

            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("🧭 Stili i Busullës së Kiblës", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text("Zgjidhni nga 11 stile vizuale të busullës", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        TextButton(onClick = { showStylePicker = !showStylePicker }) {
                            Text(if (showStylePicker) "Mbyll" else "Ndrysho")
                        }
                    }

                    val stylesList = com.example.ui.screens.setup.qibla.QiblaStyle.allStyles
                    val currentStyleName = activeQiblaStyle.name
                    Spacer(Modifier.height(8.dp))
                    Text("Stili Aktiv: $currentStyleName", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.primary)

                    if (showStylePicker) {
                        Spacer(Modifier.height(12.dp))
                        androidx.compose.foundation.lazy.LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)
                        ) {
                            items(stylesList, key = { it.id }) { style ->
                                val isSelected = style.id == activeQiblaStyle.id
                                com.example.ui.screens.setup.qibla.QiblaSelectorItem(
                                    style = style,
                                    isSelected = isSelected,
                                    onSelect = {
                                        scope.launch {
                                            viewModel.qiblaPreferencesRepository.saveSelectedStyle(style)
                                        }
                                    }
                                )
                            }
                        }
                    }
                }
            }

            if (!isAuto) {
                HorizontalDivider()
                Text("Zgjedhja Manuale e Qytetit", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)

                Text(
                    "Qytetet e Kosovës (Referencë Rajonale — Përafrim)",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    "Përzgjedhja e profilit cakton koordinatat dhe diferencën rajonale sipas llogaritjes së pavarur rajonale (Statusi: APPROXIMATION_ONLY).",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(4.dp))

                val kosovoProfiles = remember {
                    com.example.engine.profiles.KosovoRegionalPrayerProfile.ALL_PROFILES.filter { it.profileId != "kosovo_default" }
                }

                kosovoProfiles.forEach { profile ->
                    val isSelected = (locationSettings.selectedProfileId == profile.profileId) ||
                            (locationSettings.selectedProfileId == null && locationSettings.country.lowercase() == profile.countryCode.lowercase() && (locationSettings.locality?.equals(profile.locality, ignoreCase = true) == true || locationSettings.city.equals(profile.locality, ignoreCase = true) || locationSettings.city.equals(profile.profileId, ignoreCase = true)))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                scope.launch {
                                    viewModel.locationRepository.setManualLocation(
                                        country = profile.countryCode,
                                        city = profile.locality,
                                        lat = profile.latitude,
                                        lng = profile.longitude,
                                        timezone = profile.timezone,
                                        municipality = profile.municipality,
                                        locality = profile.locality,
                                        selectedProfileId = profile.profileId
                                    )
                                    viewModel.refreshAllData()
                                }
                            }
                            .padding(vertical = 10.dp, horizontal = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(profile.displayNameSq, style = MaterialTheme.typography.bodyLarge, fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal)
                                Spacer(Modifier.width(8.dp))
                                val offset = profile.regionalOffsetMinutes
                                val offsetStr = if (offset > 0) "+$offset min" else if (offset < 0) "$offset min" else "0 min"
                                Surface(
                                    shape = androidx.compose.foundation.shape.RoundedCornerShape(4.dp),
                                    color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant
                                ) {
                                    Text(
                                        offsetStr,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }
                            Text(
                                "Regjioni: ${profile.region} • ${String.format("%.2f", profile.latitude)}°N, ${String.format("%.2f", profile.longitude)}°E",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (isSelected) {
                            Icon(Icons.Default.Check, contentDescription = "Zgjedhur", tint = MaterialTheme.colorScheme.primary)
                        }
                    }
                }

                if (availableCities.isNotEmpty()) {
                    Spacer(Modifier.height(12.dp))
                    Text(
                        "Qytete të Tjera (Dataset)",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.SemiBold
                    )

                    availableCities.forEach { city ->
                        val isSelected = city.countryCode == locationSettings.country && city.cityCode == locationSettings.city
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    scope.launch {
                                        viewModel.locationRepository.setManualLocation(
                                            country = city.countryCode,
                                            city = city.cityCode,
                                            lat = city.latitude,
                                            lng = city.longitude,
                                            timezone = city.timezone
                                        )
                                        viewModel.refreshAllData()
                                    }
                                }
                                .padding(vertical = 12.dp, horizontal = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(city.name, style = MaterialTheme.typography.bodyLarge)
                                Text("Shteti: ${city.countryCode.uppercase()}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            if (isSelected) {
                                Icon(Icons.Default.Check, contentDescription = "Zgjedhur", tint = MaterialTheme.colorScheme.primary)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showBottomNavStyleSheet) {
        BottomNavStyleBottomSheet(
            selectedStyle = onboardingUiState.themeState.navigationStyle,
            onStyleSelected = { style ->
                onboardingViewModel.updateNavigationStyle(style)
                onboardingViewModel.saveThemeSettings()
            },
            onDismissRequest = { showBottomNavStyleSheet = false }
        )
    }
}
