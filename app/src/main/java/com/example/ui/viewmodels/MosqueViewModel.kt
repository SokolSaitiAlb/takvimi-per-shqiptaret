package com.example.ui.viewmodels

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.repositories.MosqueRepository
import com.example.data.repositories.MosqueRepositoryImpl
import com.example.data.repositories.OsmPlace
import com.example.sensors.LocationProvider
import com.takvimi.shqiptaret.data.CitySelectionRepository
import com.takvimi.shqiptaret.data.CitySelectionRepositoryImpl
import com.takvimi.shqiptaret.data.PrayerRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.*
import java.util.concurrent.ConcurrentHashMap

enum class PlaceSortOption {
    DISTANCE,
    ALPHABETICAL,
    FAVORITES
}

data class MosqueUiState(
    val places: List<OsmPlace> = emptyList(),
    val allMosquesCount: Int = 0,
    val isLoading: Boolean = false,
    val userLat: Double = 42.666, // Default fallback coordinates
    val userLng: Double = 21.166,
    val selectedCountry: String = "Të Gjitha", // "Të Gjitha", "Maqedoni e Veriut", "Kosovë", "Shqipëri"
    val searchQuery: String = "",
    val selectedRadiusKm: Double? = null, // null = Pa kufi, 5.0, 10.0, 25.0, 50.0
    val selectedCategory: String = "ALL", // "ALL", "MOSQUE", "HALAL"
    val sortOption: PlaceSortOption = PlaceSortOption.DISTANCE,
    val isListView: Boolean = false,
    val selectedPlaceForDetails: OsmPlace? = null,
    val errorMessage: String? = null
)

class MosqueViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = MosqueRepository(application)
    private val repositoryImpl = MosqueRepositoryImpl(application)
    private val locationProvider = LocationProvider(
        application,
        com.example.di.AppDependencies.locationRepository(application)
    )
    private val prayerRepository = PrayerRepository(application)
    private val citySelectionRepository: CitySelectionRepository = CitySelectionRepositoryImpl(application, prayerRepository)

    private val _uiState = MutableStateFlow(MosqueUiState())
    val uiState: StateFlow<MosqueUiState> = _uiState.asStateFlow()

    private var allLoadedPlaces: List<OsmPlace> = emptyList()
    private val liveCategoriesLoaded = ConcurrentHashMap.newKeySet<String>()

    init {
        loadUserLocationAndPlaces()
    }

    fun loadUserLocationAndPlaces() {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, errorMessage = null)

            // 1. Reuse the shared balanced-power LocationProvider API: cached fix first,
            // then a single fresh balanced fix. No high-accuracy request or geocoding wait.
            val lastKnownLocation = locationProvider.getLastKnownLocation()
            val nowMillis = System.currentTimeMillis()
            val cachedFixIsFresh = lastKnownLocation != null &&
                lastKnownLocation.time > 0L &&
                nowMillis >= lastKnownLocation.time &&
                nowMillis - lastKnownLocation.time <= 30 * 60 * 1000L &&
                (!lastKnownLocation.hasAccuracy() || lastKnownLocation.accuracy <= 200f)
            val loc = if (cachedFixIsFresh) {
                lastKnownLocation
            } else {
                locationProvider.getCurrentBalancedLocation() ?: lastKnownLocation
            }

            val (userLat, userLng, defaultCountry) = if (loc != null) {
                val country = detectCountryFromCoords(loc.latitude, loc.longitude)
                Triple(loc.latitude, loc.longitude, country)
            } else {
                // Fallback to Canonical Selected City
                val cityId = citySelectionRepository.getOrFallbackCityId()
                val metadata = try {
                    prayerRepository.loadCityMetadata(cityId)
                } catch (e: Exception) {
                    null
                }
                if (metadata != null) {
                    val country = when (metadata.countryCode.uppercase()) {
                        "MK" -> "Maqedoni e Veriut"
                        "AL" -> "Shqipëri"
                        "KS" -> "Kosovë"
                        "ME" -> "Mal i Zi"
                        else -> "Të Gjitha"
                    }
                    Triple(metadata.latitude, metadata.longitude, country)
                } else {
                    Triple(42.666, 21.166, "Të Gjitha")
                }
            }

            _uiState.value = _uiState.value.copy(
                userLat = userLat,
                userLng = userLng,
                selectedCountry = defaultCountry
            )

            // 2. Load places from database
            loadPlacesInternal()

            // 3. Opportunistic Overpass live enrichment in background
            launch(Dispatchers.IO) {
                try {
                    val livePlaces = repository.fetchOverpassPlaces(
                        userLat = userLat,
                        userLng = userLng,
                        radiusMeters = 20000,
                        categoryFilter = "MOSQUE"
                    )
                    withContext(Dispatchers.Default) {
                        liveCategoriesLoaded.add("MOSQUE")
                        if (livePlaces.isNotEmpty()) {
                            val currentIds = allLoadedPlaces.map { it.id }.toSet()
                            val newPlaces = livePlaces.filter { it.id !in currentIds }
                            if (newPlaces.isNotEmpty()) {
                                allLoadedPlaces = (allLoadedPlaces + newPlaces).sortedBy { it.distanceMeters }
                            }
                        }
                        applyFiltersAndSort()
                    }
                } catch (e: Exception) {
                    // Graceful offline fallback
                }
            }
        }
    }

    private fun detectCountryFromCoords(lat: Double, lng: Double, countryCode: String? = null): String {
        if (!countryCode.isNullOrBlank()) {
            when (countryCode.lowercase()) {
                "mk" -> return "Maqedoni e Veriut"
                "al" -> return "Shqipëri"
                "xk", "ks" -> return "Kosovë"
                "me" -> return "Mal i Zi"
            }
        }
        return when {
            lat in 40.80..42.45 && lng in 20.40..23.15 -> "Maqedoni e Veriut"
            lat in 39.60..42.70 && lng in 19.20..21.10 -> "Shqipëri"
            lat in 41.80..43.30 && lng in 20.00..21.85 -> "Kosovë"
            lat in 41.80..43.55 && lng in 18.40..20.40 -> "Mal i Zi"
            else -> "Të Gjitha"
        }
    }

    private suspend fun loadPlacesInternal() = withContext(Dispatchers.Default) {
        val currentState = _uiState.value
        // Load all available mosques with proximity to user coordinates
        val places = repositoryImpl.getMosquesWithProximity(
            userLat = currentState.userLat,
            userLng = currentState.userLng,
            radiusMeters = Int.MAX_VALUE,
            query = "",
            categoryFilter = "ALL",
            selectedCity = "ALL"
        )
        allLoadedPlaces = places

        applyFiltersAndSort()
    }

    fun refreshMosques() {
        loadUserLocationAndPlaces()
    }

    fun onCountrySelected(country: String) {
        _uiState.value = _uiState.value.copy(selectedCountry = country)
        applyFiltersAndSort()
    }

    fun onRadiusSelected(radiusKm: Double?) {
        _uiState.value = _uiState.value.copy(selectedRadiusKm = radiusKm)
        applyFiltersAndSort()
    }

    fun onSearchQueryChanged(query: String) {
        _uiState.value = _uiState.value.copy(searchQuery = query)
        applyFiltersAndSort()
    }

    fun onCategorySelected(category: String) {
        val normalized = category.uppercase()
        _uiState.value = _uiState.value.copy(selectedCategory = normalized)
        applyFiltersAndSort()

        if (normalized !in setOf("ALL", "HALAL") || liveCategoriesLoaded.contains(normalized)) return

        viewModelScope.launch(Dispatchers.IO) {
            try {
                val livePlaces = repository.fetchOverpassPlaces(
                    userLat = _uiState.value.userLat,
                    userLng = _uiState.value.userLng,
                    radiusMeters = 20000,
                    categoryFilter = normalized
                )
                withContext(Dispatchers.Default) {
                    liveCategoriesLoaded.add(normalized)
                    if (normalized == "ALL") {
                        liveCategoriesLoaded.add("HALAL")
                        liveCategoriesLoaded.add("MOSQUE")
                    }
                    if (livePlaces.isNotEmpty()) {
                        val currentIds = allLoadedPlaces.map { it.id }.toSet()
                        allLoadedPlaces = (allLoadedPlaces + livePlaces.filter { it.id !in currentIds })
                            .sortedBy { it.distanceMeters }
                    }
                    applyFiltersAndSort()
                }
            } catch (_: Exception) {
                // Keep offline results available when Overpass is unavailable.
            }
        }
    }

    fun onSortOptionSelected(sortOption: PlaceSortOption) {
        _uiState.value = _uiState.value.copy(sortOption = sortOption)
        applyFiltersAndSort()
    }

    fun toggleViewMode() {
        _uiState.value = _uiState.value.copy(isListView = !_uiState.value.isListView)
    }

    fun selectPlaceForDetails(place: OsmPlace?) {
        _uiState.value = _uiState.value.copy(selectedPlaceForDetails = place)
    }

    fun selectMosque(place: OsmPlace?) {
        selectPlaceForDetails(place)
    }

    fun getNearestMosque(): OsmPlace? {
        return _uiState.value.places.minByOrNull { it.distanceMeters }
    }

    fun toggleFavorite(place: OsmPlace) {
        viewModelScope.launch {
            repository.toggleFavorite(place)
            loadPlacesInternal()
        }
    }

    override fun onCleared() {
        locationProvider.close()
        super.onCleared()
    }

    private fun applyFiltersAndSort() {
        val state = _uiState.value
        val query = state.searchQuery.trim().lowercase()
        val radiusLimitMeters = state.selectedRadiusKm?.let { (it * 1000).toInt() } ?: Int.MAX_VALUE

        val filtered = allLoadedPlaces.filter { place ->
            // Country / Region filter
            val countryMatches = when (state.selectedCountry) {
                "Kosovë", "Kosovo" -> {
                    place.id.startsWith("ks_") ||
                    (place.latitude in 41.85..43.30 && place.longitude in 20.00..21.85 &&
                     !place.id.startsWith("mk_") && !place.id.startsWith("al_") && !place.id.startsWith("me_") && !place.id.startsWith("pse_"))
                }
                "Shqipëri", "Albania" -> {
                    place.id.startsWith("al_") ||
                    place.operator?.contains("KMSH", ignoreCase = true) == true ||
                    place.city.contains("Tiran", ignoreCase = true) ||
                    place.city.contains("Shqip", ignoreCase = true) ||
                    (place.latitude in 39.60..42.70 && place.longitude in 19.20..21.10 &&
                     !place.id.startsWith("ks_") && !place.id.startsWith("mk_") && !place.id.startsWith("me_"))
                }
                "Maqedoni e Veriut", "North Macedonia", "Maqedoni" -> {
                    place.id.startsWith("mk_") ||
                    place.id.startsWith("way_44") ||
                    place.operator?.contains("BFI", ignoreCase = true) == true ||
                    place.city.contains("Shkup", ignoreCase = true) ||
                    place.city.contains("Skopje", ignoreCase = true) ||
                    place.municipality.contains("Shkup", ignoreCase = true) ||
                    place.municipality.contains("Skopje", ignoreCase = true) ||
                    place.address.contains("Shkup", ignoreCase = true) ||
                    place.address.contains("Skopje", ignoreCase = true) ||
                    (place.latitude in 40.80..42.45 && place.longitude in 20.40..23.15 &&
                     !place.id.startsWith("ks_") && !place.id.startsWith("al_") && !place.id.startsWith("me_"))
                }
                "Mal i Zi", "Montenegro" -> {
                    place.id.startsWith("me_") ||
                    place.city.contains("Mal i Zi", ignoreCase = true) ||
                    (place.latitude in 41.80..43.55 && place.longitude in 18.40..20.40)
                }
                "Të Gjitha", "ALL" -> true
                else -> true
            }

            // Category filter
            val categoryMatches = when (state.selectedCategory) {
                "ALL" -> true
                "MOSQUE" -> place.category.contains("Mosque", ignoreCase = true) || place.category.contains("Xhami", ignoreCase = true)
                "HALAL" -> place.category.contains("Halal", ignoreCase = true)
                else -> true
            }

            // Search query filter (matches name, city, municipality, address, notes)
            val searchMatches = if (query.isBlank()) {
                true
            } else {
                place.name.lowercase().contains(query) ||
                place.city.lowercase().contains(query) ||
                place.municipality.lowercase().contains(query) ||
                place.address.lowercase().contains(query) ||
                (place.notes?.lowercase()?.contains(query) == true)
            }

            // Radius filter (must happen before supplying data to map clustering)
            val radiusMatches = place.distanceMeters <= radiusLimitMeters

            countryMatches && categoryMatches && searchMatches && radiusMatches
        }

        // Sort
        val sorted = when (state.sortOption) {
            PlaceSortOption.DISTANCE -> filtered.sortedBy { it.distanceMeters }
            PlaceSortOption.ALPHABETICAL -> filtered.sortedBy { it.name }
            PlaceSortOption.FAVORITES -> filtered.sortedWith(compareByDescending<OsmPlace> { it.isFavorite }.thenBy { it.distanceMeters })
        }

        _uiState.value = state.copy(
            places = sorted,
            allMosquesCount = allLoadedPlaces.size,
            isLoading = false
        )
    }
}
