package com.example.data.repositories

import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import kotlin.math.*

interface OverpassRepository {
    suspend fun fetchTiranaLiveUpdates(
        bbox: String = "[41.25, 19.70, 41.40, 19.90]",
        categoryFilter: String = "ALL"
    ): List<OsmPlace>

    suspend fun fetchOverpassPlaces(
        userLat: Double,
        userLng: Double,
        radiusMeters: Int = 15000,
        categoryFilter: String = "ALL"
    ): List<OsmPlace>
}

class OverpassRepositoryImpl : OverpassRepository {
    private val TAG = "OverpassRepository"

    private val overpassEndpoints = listOf(
        "https://overpass-api.de/api/interpreter",
        "https://overpass.kumi.systems/api/interpreter",
        "https://lz4.overpass-api.de/api/interpreter",
        "https://overpass.openstreetmap.ru/api/interpreter"
    )

    override suspend fun fetchTiranaLiveUpdates(
        bbox: String,
        categoryFilter: String
    ): List<OsmPlace> = withContext(Dispatchers.IO) {
        // Tirana default center: 41.3275, 19.8187
        fetchPlacesInternal(
            query = buildBboxQuery(bbox, categoryFilter),
            userLat = 41.3275,
            userLng = 19.8187,
            categoryFilter = categoryFilter
        )
    }

    override suspend fun fetchOverpassPlaces(
        userLat: Double,
        userLng: Double,
        radiusMeters: Int,
        categoryFilter: String
    ): List<OsmPlace> = withContext(Dispatchers.IO) {
        fetchPlacesInternal(
            query = buildRadiusQuery(userLat, userLng, radiusMeters, categoryFilter),
            userLat = userLat,
            userLng = userLng,
            categoryFilter = categoryFilter
        )
    }

    private fun buildBboxQuery(bbox: String, category: String): String {
        val s = bbox.replace("[", "").replace("]", "").split(",")
        val minLat = s.getOrNull(0)?.trim() ?: "41.25"
        val minLon = s.getOrNull(1)?.trim() ?: "19.70"
        val maxLat = s.getOrNull(2)?.trim() ?: "41.40"
        val maxLon = s.getOrNull(3)?.trim() ?: "19.90"
        val area = "($minLat,$minLon,$maxLat,$maxLon)"
        return buildCategoryQuery(area, category)
    }

    internal fun buildRadiusQuery(lat: Double, lng: Double, radius: Int, category: String): String {
        require(lat.isFinite() && lat in -90.0..90.0)
        require(lng.isFinite() && lng in -180.0..180.0)
        require(radius in 100..100000)
        val area = "(around:$radius,$lat,$lng)"
        return buildCategoryQuery(area, category)
    }

    private fun buildCategoryQuery(area: String, category: String): String {
        val mosqueQueries = """
            node["amenity"="place_of_worship"]["religion"="muslim"]$area;
            way["amenity"="place_of_worship"]["religion"="muslim"]$area;
            relation["amenity"="place_of_worship"]["religion"="muslim"]$area;
            node["building"="mosque"]$area;
            way["building"="mosque"]$area;
            relation["building"="mosque"]$area;
        """.trimIndent()
        val halalQueries = """
            node["diet:halal"~"yes|only",i]$area;
            way["diet:halal"~"yes|only",i]$area;
            relation["diet:halal"~"yes|only",i]$area;
            node["halal"="yes"]$area;
            way["halal"="yes"]$area;
            relation["halal"="yes"]$area;
            node["cuisine"~"halal",i]$area;
            way["cuisine"~"halal",i]$area;
            relation["cuisine"~"halal",i]$area;
        """.trimIndent()
        val selectors = when (category.uppercase()) {
            "MOSQUE" -> mosqueQueries
            "HALAL" -> halalQueries
            else -> "$mosqueQueries\n$halalQueries"
        }
        return """
            [out:json][timeout:20];
            (
            $selectors
            );
            out body center;
        """.trimIndent()
    }

    private fun fetchPlacesInternal(
        query: String,
        userLat: Double,
        userLng: Double,
        categoryFilter: String
    ): List<OsmPlace> {
        val rawList = mutableListOf<Triple<String, String, OsmPlace>>()

        for (endpoint in overpassEndpoints) {
            try {
                Log.d(TAG, "Attempting Overpass server: $endpoint")
                val url = URL(endpoint)
                val conn = (url.openConnection() as HttpURLConnection).apply {
                    requestMethod = "POST"
                    doOutput = true
                    connectTimeout = 6000
                    readTimeout = 6000
                    setRequestProperty("Content-Type", "application/x-www-form-urlencoded")
                }

                conn.outputStream.use { os ->
                    os.write("data=$query".toByteArray(Charsets.UTF_8))
                }

                if (conn.responseCode == 200) {
                    val response = conn.inputStream.bufferedReader().use { it.readText() }
                    val rootObj = JSONObject(response)
                    val elements = rootObj.optJSONArray("elements") ?: JSONArray()

                    for (i in 0 until elements.length()) {
                        val elem = elements.getJSONObject(i)
                        val osmType = elem.optString("type", "node")
                        val osmId = elem.optLong("id")
                        val id = "osm_${osmType}_$osmId"

                        val lat = elem.optDouble("lat", elem.optJSONObject("center")?.optDouble("lat") ?: Double.NaN)
                        val lon = elem.optDouble("lon", elem.optJSONObject("center")?.optDouble("lon") ?: Double.NaN)
                        val tags = elem.optJSONObject("tags") ?: JSONObject()

                        val nameSq = tags.optString("name:sq", "")
                        val nameDefault = tags.optString("name", "")
                        val nameMk = tags.optString("name:mk", "")
                        val nameEn = tags.optString("name:en", "")
                        val name = when {
                            nameSq.isNotBlank() -> nameSq
                            nameDefault.isNotBlank() -> nameDefault
                            nameMk.isNotBlank() -> nameMk
                            nameEn.isNotBlank() -> nameEn
                            else -> tags.optString("int_name", "")
                        }
                        if (lat.isNaN() || lon.isNaN() || name.isBlank()) continue

                        val dist = calculateDistanceMeters(userLat, userLng, lat, lon)
                        val address = tags.optString("addr:street", "") + " " + tags.optString("addr:housenumber", "")

                        val fallbackCity = when {
                            lat in 40.80..42.45 && lon in 20.40..23.15 -> "Shkup"
                            lat in 39.60..42.70 && lon in 19.20..21.10 -> "Tiranë"
                            lat in 41.80..43.55 && lon in 18.40..20.40 -> "Podgoricë"
                            else -> "Kosovë"
                        }
                        val city = tags.optString("addr:city", fallbackCity)
                        val municipality = tags.optString("addr:suburb", city)
                        val fallbackOperator = when {
                            lat in 40.80..42.45 && lon in 20.40..23.15 -> "BFI Shkup"
                            lat in 39.60..42.70 && lon in 19.20..21.10 -> "KMSH"
                            lat in 41.80..43.55 && lon in 18.40..20.40 -> "Bashkësia Islame në Mal të Zi"
                            else -> "Bashkësia Lokale"
                        }

                        val place = OsmPlace(
                            id = id,
                            name = name,
                            city = city,
                            municipality = municipality,
                            latitude = lat,
                            longitude = lon,
                            address = if (address.isBlank()) "$lat, $lon" else address,
                            category = classifyPlaceCategory(tags, categoryFilter),
                            phone = tags.optString("phone", tags.optString("contact:phone", null)),
                            website = tags.optString("website", tags.optString("contact:website", null)),
                            email = tags.optString("email", null),
                            operator = tags.optString("operator", fallbackOperator),
                            wheelchair = tags.optString("wheelchair", "yes"),
                            openingHours = tags.optString("opening_hours", "Mo-Su 04:30-22:30"),
                            prayerFacilities = "Sallë lutjeje, Abdesthane, Zërim digital",
                            wudu = tags.optString("wudu", "yes"),
                            femalePrayerRoom = tags.optString("female_prayer_room", "yes"),
                            notes = tags.optString("description", null),
                            distanceMeters = dist,
                            isFavorite = false,
                            isOffline = false
                        )

                        rawList.add(Triple(osmType, id, place))
                    }

                    Log.d(TAG, "Overpass endpoint $endpoint returned ${rawList.size} elements.")
                    break
                }
            } catch (e: Exception) {
                Log.w(TAG, "Endpoint $endpoint failed: ${e.message}, failing over to next mirror...")
            }
        }

        // Deduplication Engine (Relation > Way > Node)
        return rawList
            .groupBy { it.third.name.lowercase().trim() + "_" + (it.third.latitude * 100).toInt() }
            .values
            .map { group ->
                group.maxByOrNull { (osmType, _, _) ->
                    when (osmType) {
                        "relation" -> 3
                        "way" -> 2
                        else -> 1
                    }
                }!!.third
            }
            .sortedBy { it.distanceMeters }
    }

    internal fun classifyPlaceCategory(tags: JSONObject, categoryFilter: String): String {
        val halalTagged =
            tags.optString("diet:halal").equals("yes", ignoreCase = true) ||
            tags.optString("diet:halal").equals("only", ignoreCase = true) ||
            tags.optString("halal").equals("yes", ignoreCase = true) ||
            tags.optString("cuisine").contains("halal", ignoreCase = true)

        if (categoryFilter.equals("HALAL", ignoreCase = true) || halalTagged) {
            val shop = tags.optString("shop").lowercase()
            val amenity = tags.optString("amenity").lowercase()
            return when {
                shop == "butcher" -> "Halal Butcher"
                shop in setOf("supermarket", "convenience", "greengrocer") -> "Halal Market"
                amenity in setOf("restaurant", "fast_food", "cafe") -> "Halal Restaurant"
                else -> "Halal Place"
            }
        }
        return "Mosque"
    }

    private fun calculateDistanceMeters(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Int {
        val R = 6371000.0
        val dLat = Math.toRadians(lat2 - lat1)
        val dLon = Math.toRadians(lon2 - lon1)
        val a = sin(dLat / 2).pow(2) + cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) * sin(dLon / 2).pow(2)
        val c = 2 * atan2(sqrt(a), sqrt(1 - a))
        return (R * c).toInt()
    }
}
