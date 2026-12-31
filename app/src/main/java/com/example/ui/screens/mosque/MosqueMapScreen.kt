package com.example.ui.screens.mosque

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.view.ViewGroup
import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.example.data.repositories.OsmPlace
import com.example.ui.components.PlaceDetailsBottomSheet
import com.example.ui.viewmodels.MosqueViewModel
import org.maplibre.android.MapLibre
import org.maplibre.android.camera.CameraPosition
import org.maplibre.android.camera.CameraUpdateFactory
import org.maplibre.android.geometry.LatLng
import org.maplibre.android.maps.MapLibreMap
import org.maplibre.android.maps.MapView
import org.maplibre.android.maps.Style
import org.maplibre.android.style.expressions.Expression
import org.maplibre.android.style.layers.CircleLayer
import org.maplibre.android.style.layers.Property
import org.maplibre.android.style.layers.PropertyFactory
import org.maplibre.android.style.layers.SymbolLayer
import org.maplibre.android.style.sources.GeoJsonOptions
import org.maplibre.android.style.sources.GeoJsonSource
import org.maplibre.geojson.Feature
import org.maplibre.geojson.FeatureCollection
import org.maplibre.geojson.Point

private const val MOSQUE_SOURCE_ID = "canonical-mosques-source"
private const val CLUSTER_LAYER_ID = "mosques-cluster-circle-layer"
private const val CLUSTER_COUNT_LAYER_ID = "mosques-cluster-count-text-layer"
private const val UNCLUSTERED_POINT_LAYER_ID = "mosques-unclustered-point-layer"
private const val UNCLUSTERED_LABEL_LAYER_ID = "mosques-unclustered-label-layer"

private const val USER_LOCATION_SOURCE_ID = "user-location-geojson-source"
private const val USER_LOCATION_PULSE_LAYER_ID = "user-location-pulse-layer"
private const val USER_LOCATION_DOT_LAYER_ID = "user-location-dot-layer"

private const val OSM_STYLE_URL = "https://demotiles.maplibre.org/style.json"

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MosqueMapScreen(
    viewModel: MosqueViewModel,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsState()
    val context = LocalContext.current
    var mapLibreMap by remember { mutableStateOf<MapLibreMap?>(null) }
    var showBottomSheet by remember { mutableStateOf(false) }

    // Open bottom sheet whenever a place is selected
    LaunchedEffect(uiState.selectedPlaceForDetails) {
        if (uiState.selectedPlaceForDetails != null) {
            showBottomSheet = true
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        val titleText = if (uiState.selectedCategory == "HALAL") {
                        when (uiState.selectedCountry) {
                            "Maqedoni e Veriut", "North Macedonia", "Maqedoni" -> "Vende hallall në Maqedoni të Veriut"
                            "Shqipëri", "Albania" -> "Vende hallall në Shqipëri"
                            "Kosovë", "Kosovo" -> "Vende hallall në Kosovë"
                            else -> "Vende hallall në Afërsi"
                        }
                    } else when (uiState.selectedCountry) {
                            "Maqedoni e Veriut", "North Macedonia", "Maqedoni" -> "Xhamitë në Maqedoni të Veriut"
                            "Shqipëri", "Albania" -> "Xhamitë në Shqipëri"
                            "Kosovë", "Kosovo" -> "Xhamitë në Kosovë"
                            else -> "Xhamitë në Afërsi"
                        }
                        Text(
                            text = titleText,
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp
                        )
                        val countText = when (uiState.selectedCategory) {
                            "HALAL" -> "${uiState.places.size} vende hallall"
                            "MOSQUE" -> if (uiState.allMosquesCount > 0) {
                                "${uiState.places.size} nga ${uiState.allMosquesCount} xhami"
                            } else {
                                "${uiState.places.size} xhami"
                            }
                            else -> "${uiState.places.size} vende"
                        }
                        Text(
                            text = countText,
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (uiState.selectedCategory == "HALAL") {
                            Text(
                                text = "Shënim: të dhënat nga OpenStreetMap nuk janë certifikim zyrtar hallall.",
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Kthehu"
                        )
                    }
                },
                actions = {
                    // Toggle Map / List view
                    IconButton(
                        onClick = { viewModel.toggleViewMode() },
                        modifier = Modifier.testTag("toggle_view_mode_button")
                    ) {
                        Icon(
                            imageVector = if (uiState.isListView) Icons.Default.Map else Icons.AutoMirrored.Filled.List,
                            contentDescription = if (uiState.isListView) "Shiko Hartën" else "Shiko Listën"
                        )
                    }
                    IconButton(
                        onClick = { viewModel.refreshMosques() },
                        modifier = Modifier.testTag("refresh_mosques_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = "Rifresko Xhamitë"
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
        },
        modifier = modifier.fillMaxSize()
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            if (uiState.isListView) {
                // LIST VIEW
                MosqueListView(
                    places = uiState.places,
                    isLoading = uiState.isLoading,
                    searchQuery = uiState.searchQuery,
                    selectedRadiusKm = uiState.selectedRadiusKm,
                    selectedCountry = uiState.selectedCountry,
                    selectedCategory = uiState.selectedCategory,
                    onSearchQueryChanged = { viewModel.onSearchQueryChanged(it) },
                    onCategorySelected = { viewModel.onCategorySelected(it) },
                    onRadiusSelected = { viewModel.onRadiusSelected(it) },
                    onCountrySelected = { viewModel.onCountrySelected(it) },
                    onPlaceClick = { place ->
                        viewModel.selectMosque(place)
                        viewModel.toggleViewMode() // Switch to map and focus
                    },
                    onNavigateClick = { place ->
                        launchNavigationIntent(context, place.latitude, place.longitude, place.name)
                    }
                )
            } else {
                // MAP VIEW WITH MAPLIBRE CLUSTERING
                MosqueMapWithClustering(
                    places = uiState.places,
                    userLat = uiState.userLat,
                    userLng = uiState.userLng,
                    selectedPlace = uiState.selectedPlaceForDetails,
                    searchQuery = uiState.searchQuery,
                    selectedRadiusKm = uiState.selectedRadiusKm,
                    selectedCountry = uiState.selectedCountry,
                    selectedCategory = uiState.selectedCategory,
                    onCategorySelected = { viewModel.onCategorySelected(it) },
                    onMapLoaded = { map -> mapLibreMap = map },
                    onMosqueSelected = { place -> viewModel.selectMosque(place) },
                    onMapClick = { viewModel.selectMosque(null) },
                    onSearchQueryChanged = { viewModel.onSearchQueryChanged(it) },
                    onRadiusSelected = { viewModel.onRadiusSelected(it) },
                    onCountrySelected = { viewModel.onCountrySelected(it) },
                    onRecenterClick = {
                        mapLibreMap?.let { map ->
                            val target = LatLng(uiState.userLat, uiState.userLng)
                            map.animateCamera(CameraUpdateFactory.newLatLngZoom(target, 12.5), 500)
                        }
                    },
                    onNearestMosqueClick = {
                        val nearest = viewModel.getNearestMosque()
                        if (nearest != null) {
                            viewModel.selectMosque(nearest)
                            mapLibreMap?.let { map ->
                                val target = LatLng(nearest.latitude, nearest.longitude)
                                map.animateCamera(CameraUpdateFactory.newLatLngZoom(target, 16.0), 600)
                            }
                        }
                    }
                )
            }

            // BOTTOM SHEET FOR SELECTED MOSQUE
            if (showBottomSheet && uiState.selectedPlaceForDetails != null) {
                PlaceDetailsBottomSheet(
                    place = uiState.selectedPlaceForDetails!!,
                    onDismiss = {
                        showBottomSheet = false
                        viewModel.selectMosque(null)
                    },
                    onNavigateClick = { place ->
                        launchNavigationIntent(context, place.latitude, place.longitude, place.name)
                    },
                    onToggleFavorite = { place ->
                        viewModel.toggleFavorite(place)
                    }
                )
            }
        }
    }
}

@Composable
fun MosqueMapWithClustering(
    places: List<OsmPlace>,
    userLat: Double,
    userLng: Double,
    selectedPlace: OsmPlace?,
    searchQuery: String,
    selectedRadiusKm: Double?,
    selectedCountry: String,
    selectedCategory: String,
    onCategorySelected: (String) -> Unit,
    onMapLoaded: (MapLibreMap) -> Unit,
    onMosqueSelected: (OsmPlace) -> Unit,
    onMapClick: () -> Unit,
    onSearchQueryChanged: (String) -> Unit,
    onRadiusSelected: (Double?) -> Unit,
    onCountrySelected: (String) -> Unit,
    onRecenterClick: () -> Unit,
    onNearestMosqueClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var mapInstance by remember { mutableStateOf<MapLibreMap?>(null) }
    val mapView = remember {
        try {
            MapLibre.getInstance(context)
        } catch (e: Exception) {
            // Already initialized
        }
        MapView(context).apply {
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
        }
    }

    // Manage MapView Lifecycle
    DisposableEffect(lifecycleOwner, mapView) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_CREATE -> mapView.onCreate(null)
                Lifecycle.Event.ON_START -> mapView.onStart()
                Lifecycle.Event.ON_RESUME -> mapView.onResume()
                Lifecycle.Event.ON_PAUSE -> mapView.onPause()
                Lifecycle.Event.ON_STOP -> mapView.onStop()
                Lifecycle.Event.ON_DESTROY -> mapView.onDestroy()
                else -> {}
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            mapView.onDestroy()
        }
    }

    // Initialize MapLibre Style & Clustering Layers
    LaunchedEffect(mapView) {
        mapView.getMapAsync { map ->
            mapInstance = map
            onMapLoaded(map)

            map.setStyle(
                Style.Builder().fromUri(OSM_STYLE_URL)
            ) { style ->
                setupClusteredMosqueLayers(style, places, userLat, userLng)
            }

            // Set initial camera to center of Kosovo / user location
            val initialLatLng = LatLng(userLat, userLng)
            map.cameraPosition = CameraPosition.Builder()
                .target(initialLatLng)
                .zoom(10.5)
                .build()

            // Handle Map Clicks for Clusters and Individual Mosques
            map.addOnMapClickListener { latLng ->
                val point = map.projection.toScreenLocation(latLng)

                // 1. Check if clicked on a cluster
                val clusterFeatures = map.queryRenderedFeatures(
                    point,
                    CLUSTER_LAYER_ID,
                    CLUSTER_COUNT_LAYER_ID
                )
                if (clusterFeatures.isNotEmpty()) {
                    val currentZoom = map.cameraPosition.zoom
                    val nextZoom = (currentZoom + 2.5).coerceAtMost(16.5)
                    map.animateCamera(CameraUpdateFactory.newLatLngZoom(latLng, nextZoom), 450)
                    return@addOnMapClickListener true
                }

                // 2. Check if clicked on an individual mosque marker or label
                val mosqueFeatures = map.queryRenderedFeatures(
                    point,
                    UNCLUSTERED_POINT_LAYER_ID,
                    UNCLUSTERED_LABEL_LAYER_ID
                )
                if (mosqueFeatures.isNotEmpty()) {
                    val feature = mosqueFeatures.first()
                    val mosqueId = feature.getStringProperty("id")
                    val clickedPlace = places.find { it.id == mosqueId }
                    if (clickedPlace != null) {
                        onMosqueSelected(clickedPlace)
                        return@addOnMapClickListener true
                    }
                }

                // 3. Tapped empty space -> deselect
                onMapClick()
                true
            }
        }
    }

    // Update GeoJSON Source whenever filtered places change (Clustering happens on filtered data)
    LaunchedEffect(places, mapInstance) {
        val map = mapInstance ?: return@LaunchedEffect
        val style = map.style ?: return@LaunchedEffect
        val source = style.getSourceAs<GeoJsonSource>(MOSQUE_SOURCE_ID) ?: return@LaunchedEffect

        val features = places.map { place ->
            val feature = Feature.fromGeometry(Point.fromLngLat(place.longitude, place.latitude))
            feature.addStringProperty("id", place.id)
            feature.addStringProperty("name", place.name)
            feature.addStringProperty("city", place.city)
            feature.addStringProperty("municipality", place.municipality)
            feature.addStringProperty("address", place.address)
            feature.addNumberProperty("distanceMeters", place.distanceMeters)
            feature.addStringProperty("category", place.category)
            feature
        }
        source.setGeoJson(FeatureCollection.fromFeatures(features))
    }

    // Update User Location layer
    LaunchedEffect(userLat, userLng, mapInstance) {
        val map = mapInstance ?: return@LaunchedEffect
        val style = map.style ?: return@LaunchedEffect
        val userSource = style.getSourceAs<GeoJsonSource>(USER_LOCATION_SOURCE_ID) ?: return@LaunchedEffect
        userSource.setGeoJson(Feature.fromGeometry(Point.fromLngLat(userLng, userLat)))
    }

    // Camera animation when a mosque is selected
    LaunchedEffect(selectedPlace, mapInstance) {
        val map = mapInstance ?: return@LaunchedEffect
        if (selectedPlace != null) {
            val target = LatLng(selectedPlace.latitude, selectedPlace.longitude)
            map.animateCamera(CameraUpdateFactory.newLatLngZoom(target, 15.5), 500)
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        // Map Canvas
        AndroidView(
            factory = { mapView },
            modifier = Modifier
                .fillMaxSize()
                .testTag("maplibre_map_view")
        )

        // Overlay: Search Bar & Filter Chips at the top
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp)
        ) {
            // Search Input
            Card(
                shape = RoundedCornerShape(16.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 6.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Search,
                        contentDescription = if (selectedCategory == "HALAL") "Kërko vende hallall" else "Kërko xhami",
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    TextField(
                        value = searchQuery,
                        onValueChange = onSearchQueryChanged,
                        placeholder = { Text(if (selectedCategory == "HALAL") "Kërko vende hallall, qytet ose fshat..." else "Kërko xhami, qytet ose fshat...", fontSize = 14.sp) },
                        colors = TextFieldDefaults.colors(
                            focusedContainerColor = Color.Transparent,
                            unfocusedContainerColor = Color.Transparent,
                            focusedIndicatorColor = Color.Transparent,
                            unfocusedIndicatorColor = Color.Transparent
                        ),
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("search_mosque_input")
                    )
                    if (searchQuery.isNotEmpty()) {
                        IconButton(
                            onClick = { onSearchQueryChanged("") },
                            modifier = Modifier.testTag("clear_search_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Clear,
                                contentDescription = "Pastro kërkimin",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Country Filter Chips Row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val countryOptions = listOf(
                    "Të Gjitha" to "Të Gjitha",
                    "Maqedoni e Veriut" to "Maqedoni e V.",
                    "Kosovë" to "Kosovë",
                    "Shqipëri" to "Shqipëri"
                )
                countryOptions.forEach { (country, label) ->
                    val isSelected = selectedCountry == country
                    FilterChip(
                        selected = isSelected,
                        onClick = {
                            onCountrySelected(country)
                            mapInstance?.let { map ->
                                val target = when (country) {
                                    "Maqedoni e Veriut" -> LatLng(41.9982, 21.4260)
                                    "Kosovë" -> LatLng(42.6660, 21.1660)
                                    "Shqipëri" -> LatLng(41.3275, 19.8189)
                                    else -> LatLng(userLat, userLng)
                                }
                                map.animateCamera(CameraUpdateFactory.newLatLngZoom(target, 11.5), 600)
                            }
                        },
                        label = { Text(label, fontSize = 12.sp, fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal) },
                        leadingIcon = if (isSelected) {
                            {
                                Icon(
                                    imageVector = Icons.Default.Check,
                                    contentDescription = null,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                        } else null,
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                        ),
                        modifier = Modifier.testTag("country_chip_${label.replace(" ", "_").replace(".", "")}")
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            PlaceCategoryFilterRow(
                selectedCategory = selectedCategory,
                onCategorySelected = onCategorySelected,
                modifier = Modifier.padding(bottom = 6.dp)
            )

            // Radius & Filter Chips Scrollable Row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Radius Chips
                val radiusOptions = listOf(
                    null to "Pa kufi",
                    5.0 to "5 km",
                    10.0 to "10 km",
                    25.0 to "25 km",
                    50.0 to "50 km"
                )
                radiusOptions.forEach { (radius, label) ->
                    val isSelected = selectedRadiusKm == radius
                    FilterChip(
                        selected = isSelected,
                        onClick = { onRadiusSelected(radius) },
                        label = { Text(label, fontSize = 12.sp, fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal) },
                        leadingIcon = if (isSelected) {
                            {
                                Icon(
                                    imageVector = Icons.Default.Check,
                                    contentDescription = null,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                        } else null,
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                        ),
                        modifier = Modifier.testTag("radius_chip_${label.replace(" ", "_")}")
                    )
                }
            }
        }

        // Floating Action Buttons (Recenter & Nearest Mosque)
        Column(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 16.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Nearest Mosque FAB
            SmallFloatingActionButton(
                onClick = onNearestMosqueClick,
                containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                modifier = Modifier.testTag("nearest_mosque_fab")
            ) {
                Icon(
                    imageVector = Icons.Default.NearMe,
                    contentDescription = "Xhamia më e afërt"
                )
            }

            // Recenter on User Location FAB
            FloatingActionButton(
                onClick = onRecenterClick,
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.testTag("recenter_location_fab")
            ) {
                Icon(
                    imageVector = Icons.Default.MyLocation,
                    contentDescription = "Vendndodhja ime"
                )
            }
        }
    }
}

/**
 * Configure native MapLibre GeoJsonSource with clustering enabled and styles
 */
private fun setupClusteredMosqueLayers(
    style: Style,
    places: List<OsmPlace>,
    userLat: Double,
    userLng: Double
) {
    // 1. Mosques GeoJsonSource with Clustering Options
    val features = places.map { place ->
        val feature = Feature.fromGeometry(Point.fromLngLat(place.longitude, place.latitude))
        feature.addStringProperty("id", place.id)
        feature.addStringProperty("name", place.name)
        feature.addStringProperty("city", place.city)
        feature.addStringProperty("municipality", place.municipality)
        feature.addStringProperty("address", place.address)
        feature.addNumberProperty("distanceMeters", place.distanceMeters)
        feature.addStringProperty("category", place.category)
        feature
    }

    val clusterGeoJsonOptions = GeoJsonOptions()
        .withCluster(true)
        .withClusterRadius(45) // cluster radius in dp
        .withClusterMaxZoom(14) // stop clustering at zoom 15+

    val mosqueSource = GeoJsonSource(
        MOSQUE_SOURCE_ID,
        FeatureCollection.fromFeatures(features),
        clusterGeoJsonOptions
    )
    style.addSource(mosqueSource)

    // 2. Clusters Circle Layer (Emerald & Gold accents)
    val clusterLayer = CircleLayer(CLUSTER_LAYER_ID, MOSQUE_SOURCE_ID).apply {
        setFilter(Expression.has("point_count"))
        setProperties(
            PropertyFactory.circleColor(
                Expression.step(
                    Expression.get("point_count"),
                    Expression.color(0xFF0F766E.toInt()), // Emerald for < 10
                    Expression.stop(10, Expression.color(0xFF0D9488.toInt())), // Teal for 10-25
                    Expression.stop(25, Expression.color(0xFF059669.toInt())), // Emerald 600 for 25-50
                    Expression.stop(50, Expression.color(0xFFD97706.toInt())), // Amber/Gold for 50-100
                    Expression.stop(100, Expression.color(0xFFB45309.toInt())) // Deep Gold for 100+
                )
            ),
            PropertyFactory.circleRadius(
                Expression.step(
                    Expression.get("point_count"),
                    Expression.literal(20f),
                    Expression.stop(10, Expression.literal(23f)),
                    Expression.stop(25, Expression.literal(26f)),
                    Expression.stop(50, Expression.literal(29f)),
                    Expression.stop(100, Expression.literal(33f))
                )
            ),
            PropertyFactory.circleStrokeColor(Expression.color(0xFFFFFFFF.toInt())),
            PropertyFactory.circleStrokeWidth(2.5f),
            PropertyFactory.circleOpacity(0.95f)
        )
    }
    style.addLayer(clusterLayer)

    // 3. Cluster Count Text Layer
    val clusterCountLayer = SymbolLayer(CLUSTER_COUNT_LAYER_ID, MOSQUE_SOURCE_ID).apply {
        setFilter(Expression.has("point_count"))
        setProperties(
            PropertyFactory.textField(Expression.toString(Expression.get("point_count"))),
            PropertyFactory.textSize(13.5f),
            PropertyFactory.textColor(Expression.color(0xFFFFFFFF.toInt())),
            PropertyFactory.textFont(arrayOf("Open Sans Semibold")),
            PropertyFactory.textIgnorePlacement(true),
            PropertyFactory.textAllowOverlap(true)
        )
    }
    style.addLayer(clusterCountLayer)

    // 4. Unclustered Individual Mosque Circle Layer (visible when zoomed in or when single/isolated)
    val unclusteredCircleLayer = CircleLayer(UNCLUSTERED_POINT_LAYER_ID, MOSQUE_SOURCE_ID).apply {
        setFilter(Expression.not(Expression.has("point_count")))
        setProperties(
            PropertyFactory.circleColor(Expression.color(0xFF047857.toInt())), // M3 emerald
            PropertyFactory.circleRadius(8.5f),
            PropertyFactory.circleStrokeColor(Expression.color(0xFFFFFFFF.toInt())),
            PropertyFactory.circleStrokeWidth(2f),
            PropertyFactory.circleOpacity(0.95f)
        )
    }
    style.addLayer(unclusteredCircleLayer)

    // 5. Unclustered Mosque Name Label Layer
    val unclusteredLabelLayer = SymbolLayer(UNCLUSTERED_LABEL_LAYER_ID, MOSQUE_SOURCE_ID).apply {
        setFilter(Expression.not(Expression.has("point_count")))
        setMinZoom(12f)
        setProperties(
            PropertyFactory.textField(Expression.get("name")),
            PropertyFactory.textSize(11.5f),
            PropertyFactory.textColor(Expression.color(0xFF1E293B.toInt())),
            PropertyFactory.textFont(arrayOf("Open Sans Semibold")),
            PropertyFactory.textHaloColor(Expression.color(0xFFFFFFFF.toInt())),
            PropertyFactory.textHaloWidth(2f),
            PropertyFactory.textOffset(arrayOf(0f, 1.3f)),
            PropertyFactory.textAnchor(Property.TEXT_ANCHOR_TOP)
        )
    }
    style.addLayer(unclusteredLabelLayer)

    // 6. User Location GeoJsonSource & Layers (Separated from mosque cluster source)
    val userLocationSource = GeoJsonSource(
        USER_LOCATION_SOURCE_ID,
        Feature.fromGeometry(Point.fromLngLat(userLng, userLat))
    )
    style.addSource(userLocationSource)

    val userPulseLayer = CircleLayer(USER_LOCATION_PULSE_LAYER_ID, USER_LOCATION_SOURCE_ID).apply {
        setProperties(
            PropertyFactory.circleColor(Expression.color(0x332563EB.toInt())),
            PropertyFactory.circleRadius(18f),
            PropertyFactory.circleStrokeColor(Expression.color(0x552563EB.toInt())),
            PropertyFactory.circleStrokeWidth(1.2f)
        )
    }
    style.addLayer(userPulseLayer)

    val userDotLayer = CircleLayer(USER_LOCATION_DOT_LAYER_ID, USER_LOCATION_SOURCE_ID).apply {
        setProperties(
            PropertyFactory.circleColor(Expression.color(0xFF2563EB.toInt())),
            PropertyFactory.circleRadius(8.5f),
            PropertyFactory.circleStrokeColor(Expression.color(0xFFFFFFFF.toInt())),
            PropertyFactory.circleStrokeWidth(2.5f)
        )
    }
    style.addLayer(userDotLayer)
}

@Composable
private fun PlaceCategoryFilterRow(
    selectedCategory: String,
    onCategorySelected: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        listOf(
            "ALL" to "Të gjitha",
            "MOSQUE" to "Xhami",
            "HALAL" to "Vende hallall"
        ).forEach { (category, label) ->
            FilterChip(
                selected = selectedCategory == category,
                onClick = { onCategorySelected(category) },
                label = { Text(label, fontSize = 12.sp) },
                modifier = Modifier.testTag("place_category_chip_$category")
            )
        }
    }
}

@Composable
fun MosqueListView(
    places: List<OsmPlace>,
    isLoading: Boolean,
    searchQuery: String,
    selectedRadiusKm: Double?,
    selectedCountry: String,
    selectedCategory: String,
    onSearchQueryChanged: (String) -> Unit,
    onCategorySelected: (String) -> Unit,
    onRadiusSelected: (Double?) -> Unit,
    onCountrySelected: (String) -> Unit,
    onPlaceClick: (OsmPlace) -> Unit,
    onNavigateClick: (OsmPlace) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        // Search bar
        OutlinedTextField(
            value = searchQuery,
            onValueChange = onSearchQueryChanged,
            placeholder = { Text("Kërko vend sipas emrit ose qytetit...") },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = "Kërko") },
            trailingIcon = if (searchQuery.isNotEmpty()) {
                {
                    IconButton(onClick = { onSearchQueryChanged("") }) {
                        Icon(Icons.Default.Clear, contentDescription = "Pastro")
                    }
                }
            } else null,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("list_search_input")
        )

        Spacer(modifier = Modifier.height(10.dp))

        // Country Filter Chips
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            val countryOptions = listOf(
                "Të Gjitha" to "Të Gjitha",
                "Maqedoni e Veriut" to "Maqedoni e V.",
                "Kosovë" to "Kosovë",
                "Shqipëri" to "Shqipëri"
            )
            countryOptions.forEach { (country, label) ->
                val isSelected = selectedCountry == country
                FilterChip(
                    selected = isSelected,
                    onClick = { onCountrySelected(country) },
                    label = { Text(label, fontSize = 12.sp, fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal) },
                    leadingIcon = if (isSelected) {
                        { Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(14.dp)) }
                    } else null,
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                        selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                    ),
                    modifier = Modifier.testTag("list_country_chip_${label.replace(" ", "_").replace(".", "")}")
                )
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        PlaceCategoryFilterRow(
            selectedCategory = selectedCategory,
            onCategorySelected = onCategorySelected,
            modifier = Modifier.padding(bottom = 6.dp)
        )

        // Radius Chips
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            val radiusOptions = listOf(
                null to "Pa kufi",
                5.0 to "5 km",
                10.0 to "10 km",
                25.0 to "25 km",
                50.0 to "50 km"
            )
            radiusOptions.forEach { (radius, label) ->
                val isSelected = selectedRadiusKm == radius
                FilterChip(
                    selected = isSelected,
                    onClick = { onRadiusSelected(radius) },
                    label = { Text(label, fontSize = 12.sp) },
                    leadingIcon = if (isSelected) {
                        { Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(14.dp)) }
                    } else null
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        if (isLoading) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator()
            }
        } else if (places.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = Icons.Default.SearchOff,
                        contentDescription = null,
                        modifier = Modifier.size(48.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Nuk u gjet asnjë vend me këto filtra.",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 14.sp
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(places, key = { it.id }) { place ->
                    MosqueListItemCard(
                        place = place,
                        onClick = { onPlaceClick(place) },
                        onNavigateClick = { onNavigateClick(place) }
                    )
                }
            }
        }
    }
}

@Composable
fun MosqueListItemCard(
    place: OsmPlace,
    onClick: () -> Unit,
    onNavigateClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)),
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag("mosque_card_${place.id}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Icon
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Place,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(24.dp)
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            // Details
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = place.name,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "${place.city} • ${place.address}",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                val formattedDistance = if (place.distanceMeters >= 1000) {
                    "%.1f km".format(place.distanceMeters / 1000.0)
                } else {
                    "${place.distanceMeters} m"
                }
                Text(
                    text = "Distanca: $formattedDistance",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            // Navigate Button
            IconButton(
                onClick = onNavigateClick,
                modifier = Modifier.testTag("navigate_button_${place.id}")
            ) {
                Icon(
                    imageVector = Icons.Default.Directions,
                    contentDescription = "Navigo",
                    tint = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}

private fun launchNavigationIntent(
    context: Context,
    latitude: Double,
    longitude: Double,
    label: String
) {
    try {
        val uri = Uri.parse("geo:$latitude,$longitude?q=$latitude,$longitude($label)")
        val mapIntent = Intent(Intent.ACTION_VIEW, uri)
        mapIntent.setPackage("com.google.android.apps.maps")
        if (mapIntent.resolveActivity(context.packageManager) != null) {
            context.startActivity(mapIntent)
        } else {
            val browserUri = Uri.parse("https://www.google.com/maps/dir/?api=1&destination=$latitude,$longitude")
            context.startActivity(Intent(Intent.ACTION_VIEW, browserUri))
        }
    } catch (e: Exception) {
        val browserUri = Uri.parse("https://www.google.com/maps/search/?api=1&query=$latitude,$longitude")
        context.startActivity(Intent(Intent.ACTION_VIEW, browserUri))
    }
}
