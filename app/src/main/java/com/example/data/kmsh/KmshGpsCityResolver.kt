package com.example.data.kmsh

/**
 * Resolves the nearest supported KMSH city for a given GPS fix.
 * Returns null if no city with bundled coordinates is reachable / in range.
 */
class KmshGpsCityResolver(private val repository: KmshPrayerRepository) {
    suspend fun resolve(latitude: Double, longitude: Double, country: String? = null): KmshCity? {
        val res = repository.fetchCities(country)
        val cities = res.getOrElse { return null }
        if (cities.isEmpty()) return null
        return repository.resolveNearestCity(
            latitude = latitude,
            longitude = longitude,
            cities = cities,
            coordinateLookup = { KmshCityCoordinates.lookup(it) }
        )
    }
}