package com.example.data.repositories

import android.content.Context
import com.example.data.database.AppDatabase
import com.example.data.database.MosqueEntity
import com.example.data.database.PlaceDao
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.*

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
            .map { entity ->
                val dist = calculateHaversineDistance(userLat, userLng, entity.latitude, entity.longitude)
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
                    isFavorite = dao.isPlaceFavorite(entity.id),
                    isOffline = true
                )
            }

        mapped
            .filter { it.distanceMeters <= radiusMeters || query.isNotBlank() || selectedCity != "ALL" }
            .sortedBy { it.distanceMeters }
    }

    suspend fun syncTiranaLiveOverpass(): List<OsmPlace> {
        return overpassRepository.fetchTiranaLiveUpdates()
    }

    private fun calculateHaversineDistance(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Int {
        val R = 6371000.0 // Earth radius in meters
        val dLat = Math.toRadians(lat2 - lat1)
        val dLon = Math.toRadians(lon2 - lon1)
        val a = sin(dLat / 2).pow(2) + cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) * sin(dLon / 2).pow(2)
        val c = 2 * atan2(sqrt(a), sqrt(1 - a))
        return (R * c).toInt()
    }
}
