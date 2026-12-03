package com.example.domain.usecase

import android.location.Location
import com.example.data.repositories.MosqueRepository
import com.example.data.repositories.OsmPlace
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class GetNearbyMosquesUseCase(
    private val repository: MosqueRepository
) {
    suspend operator fun invoke(
        userLat: Double,
        userLng: Double,
        radiusMeters: Int = 25000,
        query: String = "",
        categoryFilter: String = "ALL"
    ): List<OsmPlace> = withContext(Dispatchers.Default) {
        val places = repository.getNearbyMosques(
            userLat = userLat,
            userLng = userLng,
            radiusMeters = radiusMeters,
            query = query,
            categoryFilter = categoryFilter
        )

        // Calculate accurate distances on Dispatchers.Default coroutine thread
        val results = FloatArray(1)
        places.map { place ->
            Location.distanceBetween(
                userLat, userLng,
                place.latitude, place.longitude,
                results
            )
            val dist = results[0].toInt()
            place.copy(distanceMeters = dist)
        }.sortedBy { it.distanceMeters }
    }
}
