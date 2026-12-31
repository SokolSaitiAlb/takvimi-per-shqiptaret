package com.example.data.repositories

import android.content.Context
import com.example.data.database.AppDatabase
import com.example.data.database.MosqueEntity
import com.example.data.database.PlaceDao
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import com.example.util.GeoDistance

class MosqueRepositoryImpl(
    private val context: Context,
    private val mosqueRepository: MosqueRepository = MosqueRepository(context),
    private val overpassRepository: OverpassRepository = OverpassRepositoryImpl()
) {
    private val dao: PlaceDao = AppDatabase.getDatabase(context).placeDao()

    suspend fun getMosquesWithProximity(
        userLat: Double,
        userLng: Double,
        radiusMeters: Int = 25000,
        query: String = "",
        categoryFilter: String = "ALL",
        selectedCity: String = "ALL"
    ): List<OsmPlace> = withContext(Dispatchers.Default) {
        // Ensure database populated
        mosqueRepository.initializeDatabaseFromAssets()

        val entities = if (query.isNotBlank()) {
            try {
                val ftsResults = dao.searchMosquesFts("*$query*")
                if (ftsResults.isNotEmpty()) ftsResults else dao.searchMosques(query)
            } catch (e: Exception) {
                dao.searchMosques(query)
            }
        } else if (selectedCity != "ALL") {
            dao.getMosquesByCity(selectedCity)
        } else {
            dao.getAllMosques()
        }

        val favoriteIds = dao.getFavoritePlaceIds().toHashSet()
        val mapped = entities
            .filter { entity ->
                val cityMatches = if (selectedCity == "ALL") true 
                else {
                    val direct = entity.city.contains(selectedCity, ignoreCase = true) || entity.municipality.contains(selectedCity, ignoreCase = true)
                    val skopjeAlias = (selectedCity.equals("Skopje", ignoreCase = true) || selectedCity.equals("Shkup", ignoreCase = true)) &&
                        (entity.city.contains("Shkup", ignoreCase = true) || entity.municipality.contains("Shkup", ignoreCase = true) || entity.city.contains("Skopje", ignoreCase = true))
                    direct || skopjeAlias
                }
                
                val categoryMatches = when (categoryFilter) {
                    "ALL" -> true
                    "MOSQUE" -> entity.category == "Mosque"
                    "HALAL" -> entity.category.contains("Halal")
                    "BOOKSTORE" -> entity.category.contains("Bookstore") || entity.category.contains("Librari")
                    else -> entity.category.contains(categoryFilter, ignoreCase = true)
                }

                cityMatches && categoryMatches
            }
            .filter { entity ->
                GeoDistance.isValidCoordinate(entity.latitude, entity.longitude) &&
                    GeoDistance.isValidCoordinate(userLat, userLng)
            }
            .map { entity ->
                val dist = GeoDistance.distanceMeters(userLat, userLng, entity.latitude, entity.longitude) ?: return@map null
                OsmPlace(
                    id = entity.id,
                    name = entity.name,
                    city = entity.city,
                    municipality = entity.municipality,
                    latitude = entity.latitude,
                    longitude = entity.longitude,
                    address = if (entity.address.isNotBlank()) entity.address else "${entity.city}, ${entity.municipality}",
                    category = entity.category,
                    phone = entity.phone,
                    website = entity.website,
                    email = entity.email,
                    operator = entity.operator,
                    wheelchair = entity.wheelchair,
                    openingHours = entity.opening_hours,
                    prayerFacilities = entity.prayer_facilities,
                    wudu = entity.wudu,
                    femalePrayerRoom = entity.female_prayer_room,
                    notes = entity.notes,
                    distanceMeters = dist,
                    isFavorite = favoriteIds.contains(entity.id),
                    isOffline = true
                )
            }
            .filterNotNull()

        mapped
            .filter { it.distanceMeters <= radiusMeters || query.isNotBlank() || selectedCity != "ALL" }
            .sortedBy { it.distanceMeters }
    }

    suspend fun syncTiranaLiveOverpass(): List<OsmPlace> {
        return overpassRepository.fetchTiranaLiveUpdates()
    }

}
