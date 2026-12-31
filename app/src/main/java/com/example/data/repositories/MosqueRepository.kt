package com.example.data.repositories

import android.content.Context
import android.util.Log
import com.example.data.database.AppDatabase
import com.example.data.database.FavoritePlaceEntity
import com.example.data.database.MosqueEntity
import com.example.data.database.PlaceDao
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import org.json.JSONArray
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL
import kotlin.math.*

data class OsmPlace(
    val id: String,
    val name: String,
    val city: String,
    val municipality: String,
    val latitude: Double,
    val longitude: Double,
    val address: String,
    val category: String, // Mosque, Halal Restaurant, Halal Market, Halal Bakery, Islamic Center, Islamic Bookstore
    val phone: String? = null,
    val website: String? = null,
    val email: String? = null,
    val operator: String? = null,
    val wheelchair: String? = null,
    val openingHours: String? = null,
    val prayerFacilities: String? = null,
    val wudu: String? = null,
    val femalePrayerRoom: String? = null,
    val notes: String? = null,
    val distanceMeters: Int = 0,
    val isFavorite: Boolean = false,
    val isOffline: Boolean = true
)

data class NearestMosqueEtaInfo(
    val mosque: OsmPlace,
    val distanceMeters: Int,
    val walkingTimeMinutes: Int,
    val drivingTimeMinutes: Int,
    val walkingEtaText: String,
    val drivingEtaText: String
)

class MosqueRepository(private val context: Context) {
    private val dao: PlaceDao = AppDatabase.getDatabase(context).placeDao()
    private val TAG = "MosqueRepository"

    private companion object {
        // Five canonical assets (1,902) plus 38 supplemental Skopje records.
        const val EXPECTED_OFFLINE_PLACE_COUNT = 1_940
    }

    // Overpass Multi-Server Endpoints with Automatic Fallback
    private val overpassEndpoints = listOf(
        "https://overpass-api.de/api/interpreter",
        "https://overpass.kumi.systems/api/interpreter",
        "https://lz4.overpass-api.de/api/interpreter",
        "https://overpass.openstreetmap.ru/api/interpreter"
    )

    suspend fun initializeDatabaseFromAssets() = withContext(Dispatchers.IO) {
        try {
            val count = dao.getMosqueCount()
            val skopjeSample = dao.getMosqueById("mk_way_44026574")
            // Avoid reparsing all bundled JSON assets on every repository initialization.
            // Rebuild only when the known bundled dataset is incomplete or the Skopje sentinel is absent.
            if (count < EXPECTED_OFFLINE_PLACE_COUNT || skopjeSample == null) {
                val mosquesList = mutableListOf<MosqueEntity>()

                // 1. Load canonical Kosovo Mosques JSON (597 verified mosques)
                try {
                    val jsonString = context.assets.open("mosques/kosovo.json").bufferedReader().use { it.readText() }
                    val jsonArray = JSONArray(jsonString)
                    for (i in 0 until jsonArray.length()) {
                        val obj = jsonArray.getJSONObject(i)
                        val id = obj.optString("id", "ks_$i")
                        val name = obj.optString("name", "Xhami")
                        val city = obj.optString("city", "Kosovë")
                        val address = obj.optString("address", city)
                        val lat = obj.optDouble("latitude", 42.666)
                        val lng = obj.optDouble("longitude", 21.166)
                        val phone = if (obj.isNull("phone")) null else obj.optString("phone", null)
                        val website = if (obj.isNull("website")) null else obj.optString("website", null)

                        mosquesList.add(
                            MosqueEntity(
                                id = id,
                                name = name,
                                city = city,
                                municipality = city,
                                latitude = lat,
                                longitude = lng,
                                address = address,
                                phone = phone,
                                website = website,
                                email = null,
                                imam = null,
                                operator = if (obj.isNull("operator")) "Bashkësia Lokale" else obj.optString("operator", "Bashkësia Lokale"),
                                osm_id = id,
                                wheelchair = if (obj.isNull("wheelchair")) null else obj.optString("wheelchair", null),
                                opening_hours = if (obj.isNull("opening_hours")) null else obj.optString("opening_hours", null),
                                prayer_facilities = if (obj.isNull("prayer_facilities")) null else obj.optString("prayer_facilities", null),
                                wudu = if (obj.isNull("wudu")) null else obj.optString("wudu", null),
                                female_prayer_room = if (obj.isNull("female_prayer_room")) null else obj.optString("female_prayer_room", null),
                                notes = if (obj.isNull("notes")) null else obj.optString("notes", null),
                                category = "Mosque",
                                last_updated = "2026-08-16"
                            )
                        )
                    }
                } catch (e: Exception) {
                    Log.e(TAG, "Error parsing mosques/kosovo.json: ${e.message}")
                }

                // 2. Load canonical North Macedonia Mosques JSON (350 verified mosques)
                try {
                    val jsonString = context.assets.open("mosques/north_macedonia.json").bufferedReader().use { it.readText() }
                    val jsonArray = JSONArray(jsonString)
                    for (i in 0 until jsonArray.length()) {
                        val obj = jsonArray.getJSONObject(i)
                        val id = obj.optString("id", "mk_$i")
                        val name = obj.optString("name", "Xhami")
                        val city = obj.optString("city", "Maqedoni e Veriut")
                        val address = obj.optString("address", city)
                        val lat = obj.optDouble("latitude", 41.996)
                        val lng = obj.optDouble("longitude", 21.431)
                        val phone = if (obj.isNull("phone")) null else obj.optString("phone", null)
                        val website = if (obj.isNull("website")) null else obj.optString("website", null)

                        mosquesList.add(
                            MosqueEntity(
                                id = id,
                                name = name,
                                city = city,
                                municipality = city,
                                latitude = lat,
                                longitude = lng,
                                address = address,
                                phone = phone,
                                website = website,
                                email = null,
                                imam = null,
                                operator = if (obj.isNull("operator")) "BFI" else obj.optString("operator", "BFI"),
                                osm_id = id,
                                wheelchair = if (obj.isNull("wheelchair")) null else obj.optString("wheelchair", null),
                                opening_hours = if (obj.isNull("opening_hours")) null else obj.optString("opening_hours", null),
                                prayer_facilities = if (obj.isNull("prayer_facilities")) null else obj.optString("prayer_facilities", null),
                                wudu = if (obj.isNull("wudu")) null else obj.optString("wudu", null),
                                female_prayer_room = if (obj.isNull("female_prayer_room")) null else obj.optString("female_prayer_room", null),
                                notes = if (obj.isNull("notes")) null else obj.optString("notes", null),
                                category = "Mosque",
                                last_updated = "2026-08-17"
                            )
                        )
                    }
                } catch (e: Exception) {
                    Log.e(TAG, "Error parsing mosques/north_macedonia.json: ${e.message}")
                }

                // 3. Load canonical Albania Mosques JSON (672 verified mosques)
                try {
                    val jsonString = context.assets.open("mosques/albania.json").bufferedReader().use { it.readText() }
                    val jsonArray = JSONArray(jsonString)
                    for (i in 0 until jsonArray.length()) {
                        val obj = jsonArray.getJSONObject(i)
                        val id = obj.optString("id", "al_$i")
                        val name = obj.optString("name", "Xhami")
                        val city = obj.optString("city", "Shqipëri")
                        val address = obj.optString("address", city)
                        val lat = obj.optDouble("latitude", 41.3275)
                        val lng = obj.optDouble("longitude", 19.8189)
                        val phone = if (obj.isNull("phone")) null else obj.optString("phone", null)
                        val website = if (obj.isNull("website")) null else obj.optString("website", null)

                        mosquesList.add(
                            MosqueEntity(
                                id = id,
                                name = name,
                                city = city,
                                municipality = city,
                                latitude = lat,
                                longitude = lng,
                                address = address,
                                phone = phone,
                                website = website,
                                email = null,
                                imam = null,
                                operator = if (obj.isNull("operator")) "KMSH" else obj.optString("operator", "KMSH"),
                                osm_id = id,
                                wheelchair = if (obj.isNull("wheelchair")) null else obj.optString("wheelchair", null),
                                opening_hours = if (obj.isNull("opening_hours")) null else obj.optString("opening_hours", null),
                                prayer_facilities = if (obj.isNull("prayer_facilities")) null else obj.optString("prayer_facilities", null),
                                wudu = if (obj.isNull("wudu")) null else obj.optString("wudu", null),
                                female_prayer_room = if (obj.isNull("female_prayer_room")) null else obj.optString("female_prayer_room", null),
                                notes = if (obj.isNull("notes")) null else obj.optString("notes", null),
                                category = "Mosque",
                                last_updated = "2026-08-17"
                            )
                        )
                    }
                } catch (e: Exception) {
                    Log.e(TAG, "Error parsing mosques/albania.json: ${e.message}")
                }

                // 4. Load canonical Montenegro Mosques JSON (211 verified mosques)
                try {
                    val jsonString = context.assets.open("mosques/montenegro.json").bufferedReader().use { it.readText() }
                    val jsonArray = JSONArray(jsonString)
                    for (i in 0 until jsonArray.length()) {
                        val obj = jsonArray.getJSONObject(i)
                        val id = obj.optString("id", "me_$i")
                        val name = obj.optString("name", "Džamija / Xhami")
                        val city = obj.optString("city", "Mal i Zi")
                        val address = obj.optString("address", city)
                        val lat = obj.optDouble("latitude", 42.4411)
                        val lng = obj.optDouble("longitude", 19.2636)
                        val phone = if (obj.isNull("phone")) null else obj.optString("phone", null)
                        val website = if (obj.isNull("website")) null else obj.optString("website", null)

                        mosquesList.add(
                            MosqueEntity(
                                id = id,
                                name = name,
                                city = city,
                                municipality = city,
                                latitude = lat,
                                longitude = lng,
                                address = address,
                                phone = phone,
                                website = website,
                                email = null,
                                imam = null,
                                operator = if (obj.isNull("operator")) "Mezhihati / Bashkësia Islame në Mal të Zi" else obj.optString("operator", "Mezhihati / Bashkësia Islame në Mal të Zi"),
                                osm_id = id,
                                wheelchair = if (obj.isNull("wheelchair")) null else obj.optString("wheelchair", null),
                                opening_hours = if (obj.isNull("opening_hours")) null else obj.optString("opening_hours", null),
                                prayer_facilities = if (obj.isNull("prayer_facilities")) null else obj.optString("prayer_facilities", null),
                                wudu = if (obj.isNull("wudu")) null else obj.optString("wudu", null),
                                female_prayer_room = if (obj.isNull("female_prayer_room")) null else obj.optString("female_prayer_room", null),
                                notes = if (obj.isNull("notes")) null else obj.optString("notes", null),
                                category = "Mosque",
                                last_updated = "2026-08-17"
                            )
                        )
                    }
                } catch (e: Exception) {
                    Log.e(TAG, "Error parsing mosques/montenegro.json: ${e.message}")
                }

                // 5. Load canonical Preševo Valley Mosques JSON (72 verified mosques)
                try {
                    val jsonString = context.assets.open("mosques/presheva.json").bufferedReader().use { it.readText() }
                    val jsonArray = JSONArray(jsonString)
                    for (i in 0 until jsonArray.length()) {
                        val obj = jsonArray.getJSONObject(i)
                        val id = obj.optString("id", "pse_$i")
                        val name = obj.optString("name", "Xhami")
                        val city = obj.optString("city", "Luginë e Preshevës")
                        val address = obj.optString("address", city)
                        val lat = obj.optDouble("latitude", 42.3089)
                        val lng = obj.optDouble("longitude", 21.6456)
                        val phone = if (obj.isNull("phone")) null else obj.optString("phone", null)
                        val website = if (obj.isNull("website")) null else obj.optString("website", null)

                        mosquesList.add(
                            MosqueEntity(
                                id = id,
                                name = name,
                                city = city,
                                municipality = city,
                                latitude = lat,
                                longitude = lng,
                                address = address,
                                phone = phone,
                                website = website,
                                email = null,
                                imam = null,
                                operator = if (obj.isNull("operator")) "Bashkësia Islame" else obj.optString("operator", "Bashkësia Islame"),
                                osm_id = id,
                                wheelchair = if (obj.isNull("wheelchair")) null else obj.optString("wheelchair", null),
                                opening_hours = if (obj.isNull("opening_hours")) null else obj.optString("opening_hours", null),
                                prayer_facilities = if (obj.isNull("prayer_facilities")) null else obj.optString("prayer_facilities", null),
                                wudu = if (obj.isNull("wudu")) null else obj.optString("wudu", null),
                                female_prayer_room = if (obj.isNull("female_prayer_room")) null else obj.optString("female_prayer_room", null),
                                notes = if (obj.isNull("notes")) null else obj.optString("notes", null),
                                category = "Mosque",
                                last_updated = "2026-08-17"
                            )
                        )
                    }
                } catch (e: Exception) {
                    Log.e(TAG, "Error parsing mosques/presheva.json: ${e.message}")
                }

                // 6. Load canonical verified Skopje Mosques JSON (osm/skopje_mosques.json - 38 high-precision mosques)
                try {
                    val jsonString = context.assets.open("osm/skopje_mosques.json").bufferedReader().use { it.readText() }
                    val jsonArray = JSONArray(jsonString)
                    for (i in 0 until jsonArray.length()) {
                        val obj = jsonArray.getJSONObject(i)
                        val rawId = obj.optString("id", "way_$i")
                        val id = if (rawId.startsWith("mk_")) rawId else "mk_$rawId"
                        val name = obj.optString("name", "Xhami")
                        val city = obj.optString("city", "Shkup")
                        val municipality = obj.optString("municipality", "Shkup")
                        val rawAddress = obj.optString("address", "Shkup, 1000")
                        val address = if (!rawAddress.contains("Skopje", ignoreCase = true)) {
                            "$rawAddress (Skopje)"
                        } else rawAddress
                        val lat = obj.optDouble("latitude", 42.0015)
                        val lng = obj.optDouble("longitude", 21.4414)
                        val phone = if (obj.isNull("phone")) null else obj.optString("phone", null)
                        val website = if (obj.isNull("website")) null else obj.optString("website", null)
                        val email = if (obj.isNull("email")) null else obj.optString("email", null)
                        val imam = if (obj.isNull("imam")) null else obj.optString("imam", null)
                        val operator = if (obj.isNull("operator")) null else obj.optString("operator", null)
                        val wheelchair = if (obj.isNull("wheelchair")) null else obj.optString("wheelchair", null)
                        val openingHours = if (obj.isNull("opening_hours")) null else obj.optString("opening_hours", null)
                        val prayerFacilities = if (obj.isNull("prayer_facilities")) null else obj.optString("prayer_facilities", null)
                        val wudu = if (obj.isNull("wudu")) null else obj.optString("wudu", null)
                        val femalePrayerRoom = if (obj.isNull("female_prayer_room")) null else obj.optString("female_prayer_room", null)
                        val notes = if (obj.isNull("notes")) null else obj.optString("notes", null)

                        mosquesList.add(
                            MosqueEntity(
                                id = id,
                                name = name,
                                city = city,
                                municipality = municipality,
                                latitude = lat,
                                longitude = lng,
                                address = address,
                                phone = phone,
                                website = website,
                                email = email,
                                imam = imam,
                                operator = operator ?: "BFI Shkup",
                                osm_id = rawId,
                                wheelchair = wheelchair,
                                opening_hours = openingHours,
                                prayer_facilities = prayerFacilities,
                                wudu = wudu,
                                female_prayer_room = femalePrayerRoom,
                                notes = notes,
                                category = "Mosque",
                                last_updated = "2026-08-01"
                            )
                        )
                    }
                } catch (e: Exception) {
                    Log.e(TAG, "Error parsing osm/skopje_mosques.json: ${e.message}")
                }

                if (mosquesList.isNotEmpty()) {
                    dao.insertMosques(mosquesList)
                    Log.d(TAG, "Successfully inserted ${mosquesList.size} offline places into Room database.")
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error initializing Tirana/Skopje/Kosovo/NM mosques dataset: ${e.message}", e)
        }
    }

    suspend fun getNearbyMosques(
        userLat: Double,
        userLng: Double,
        radiusMeters: Int = 25000,
        query: String = "",
        categoryFilter: String = "ALL"
    ): List<OsmPlace> = withContext(Dispatchers.IO) {
        initializeDatabaseFromAssets()

        val entities = if (query.isNotBlank()) {
            try {
                val ftsResults = dao.searchMosquesFts("$query*")
                if (ftsResults.isNotEmpty()) ftsResults else dao.searchMosques(query)
            } catch (e: Exception) {
                dao.searchMosques(query)
            }
        } else {
            dao.getAllMosques()
        }

        val favoriteIds = dao.getFavoritePlaceIds().toHashSet()
        val result = entities
            .filter { entity ->
                if (categoryFilter == "ALL") true
                else if (categoryFilter == "MOSQUE") entity.category == "Mosque"
                else if (categoryFilter == "HALAL") entity.category.contains("Halal")
                else if (categoryFilter == "BOOKSTORE") entity.category.contains("Bookstore") || entity.category.contains("Librari")
                else entity.category.contains(categoryFilter, ignoreCase = true)
            }
            .map { entity ->
                val dist = calculateDistanceMeters(userLat, userLng, entity.latitude, entity.longitude)
                val isFav = favoriteIds.contains(entity.id)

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
                    isFavorite = isFav,
                    isOffline = true
                )
            }

        result.filter { it.distanceMeters <= radiusMeters || query.isNotBlank() }
            .sortedBy { it.distanceMeters }
    }

    // Overpass Query with Multi-Server Fallback & Deduplication Engine (Relation > Way > Node)
    suspend fun fetchOverpassPlaces(
        userLat: Double,
        userLng: Double,
        radiusMeters: Int = 15000,
        categoryFilter: String = "ALL"
    ): List<OsmPlace> = withContext(Dispatchers.IO) {
        val rawList = mutableListOf<Triple<String, String, OsmPlace>>() // (osmType, id, place)
        val query = buildOverpassQuery(userLat, userLng, radiusMeters, categoryFilter)

        for (endpoint in overpassEndpoints) {
            try {
                Log.d(TAG, "Trying Overpass endpoint: $endpoint")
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
                    val rootObj = org.json.JSONObject(response)
                    val elements = rootObj.optJSONArray("elements") ?: JSONArray()

                    for (i in 0 until elements.length()) {
                        val elem = elements.getJSONObject(i)
                        val osmType = elem.optString("type", "node") // relation, way, node
                        val osmId = elem.optLong("id")
                        val id = "osm_${osmType}_$osmId"

                        val lat = elem.optDouble("lat", elem.optJSONObject("center")?.optDouble("lat") ?: Double.NaN)
                        val lon = elem.optDouble("lon", elem.optJSONObject("center")?.optDouble("lon") ?: Double.NaN)
                        val tags = elem.optJSONObject("tags") ?: org.json.JSONObject()

                        val nameSq = tags.optString("name:sq", "")
                        val nameDefault = tags.optString("name", "")
                        val nameMk = tags.optString("name:mk", "")
                        val nameEn = tags.optString("name:en", "")
                        val name = when {
                            nameSq.isNotBlank() -> nameSq
                            nameDefault.isNotBlank() -> nameDefault
                            nameMk.isNotBlank() -> nameMk
                            nameEn.isNotBlank() -> nameEn
                            else -> ""
                        }
                        if (lat.isNaN() || lon.isNaN() || name.isBlank()) continue

                        val amenity = tags.optString("amenity", "")
                        val shop = tags.optString("shop", "")
                        val building = tags.optString("building", "")
                        val category = when {
                            amenity == "place_of_worship" || tags.optString("religion") == "muslim" || building == "mosque" -> "Mosque"
                            tags.optString("diet:halal") == "yes" || amenity == "restaurant" || amenity == "fast_food" -> "Halal Restaurant"
                            shop == "books" -> "Islamic Bookstore"
                            else -> "Halal Place"
                        }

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
                            category = category,
                            phone = tags.optString("phone", tags.optString("contact:phone", null)),
                            website = tags.optString("website", tags.optString("contact:website", null)),
                            email = tags.optString("email", null),
                            operator = tags.optString("operator", fallbackOperator),
                            wheelchair = tags.optString("wheelchair", null),
                            openingHours = tags.optString("opening_hours", null),
                            prayerFacilities = null,
                            wudu = tags.optString("wudu", null),
                            femalePrayerRoom = tags.optString("female_prayer_room", null),
                            notes = tags.optString("description", null),
                            distanceMeters = dist,
                            isFavorite = dao.isPlaceFavorite(id),
                            isOffline = false
                        )

                        rawList.add(Triple(osmType, id, place))
                    }

                    // Successful fetch from endpoint! Break out of server fallback loop
                    Log.d(TAG, "Overpass server $endpoint returned ${rawList.size} raw elements.")
                    break
                }
            } catch (e: Exception) {
                Log.w(TAG, "Overpass server $endpoint failed: ${e.message}, attempting next server...")
            }
        }

        // Deduplication Engine: Group by normalized name and location, prioritize Relation > Way > Node
        val deduplicated = rawList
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

        deduplicated
    }

    private fun buildOverpassQuery(lat: Double, lng: Double, radius: Int, category: String): String {
        return when (category) {
            "MOSQUE" -> """
                [out:json][timeout:15];
                (
                  node["amenity"="place_of_worship"]["religion"="muslim"](around:$radius,$lat,$lng);
                  way["amenity"="place_of_worship"]["religion"="muslim"](around:$radius,$lat,$lng);
                  relation["amenity"="place_of_worship"]["religion"="muslim"](around:$radius,$lat,$lng);
                  node["building"="mosque"](around:$radius,$lat,$lng);
                  way["building"="mosque"](around:$radius,$lat,$lng);
                );
                out body center;
            """.trimIndent()
            "HALAL" -> """
                [out:json][timeout:15];
                (
                  node["diet:halal"="yes"](around:$radius,$lat,$lng);
                  way["diet:halal"="yes"](around:$radius,$lat,$lng);
                );
                out body center;
            """.trimIndent()
            else -> """
                [out:json][timeout:15];
                (
                  node["amenity"="place_of_worship"]["religion"="muslim"](around:$radius,$lat,$lng);
                  way["amenity"="place_of_worship"]["religion"="muslim"](around:$radius,$lat,$lng);
                  relation["amenity"="place_of_worship"]["religion"="muslim"](around:$radius,$lat,$lng);
                  node["building"="mosque"](around:$radius,$lat,$lng);
                  way["building"="mosque"](around:$radius,$lat,$lng);
                  node["diet:halal"="yes"](around:$radius,$lat,$lng);
                );
                out body center;
            """.trimIndent()
        }
    }

    suspend fun getNearestMosqueEta(userLat: Double, userLng: Double): NearestMosqueEtaInfo? = withContext(Dispatchers.IO) {
        val mosques = getNearbyMosques(userLat, userLng, radiusMeters = 50000, categoryFilter = "MOSQUE")
        val nearest = mosques.minByOrNull { it.distanceMeters } ?: return@withContext null

        // This is only a straight-line estimate; real walking ETA requires route data.
        val walkMins = com.example.util.GeoDistance.estimatedWalkingMinutes(nearest.distanceMeters)
        val driveSpeedMpm = 666.66 // Approximation only; do not present as routed ETA.
        val driveMins = max(1, (nearest.distanceMeters / driveSpeedMpm).toInt())

        NearestMosqueEtaInfo(
            mosque = nearest,
            distanceMeters = nearest.distanceMeters,
            walkingTimeMinutes = walkMins,
            drivingTimeMinutes = driveMins,
            walkingEtaText = "🚶 $walkMins min",
            drivingEtaText = "🚗 $driveMins min"
        )
    }

    suspend fun toggleFavorite(place: OsmPlace) = withContext(Dispatchers.IO) {
        val isFav = dao.isPlaceFavorite(place.id)
        if (isFav) {
            dao.deleteFavoritePlaceById(place.id)
        } else {
            dao.insertFavoritePlace(
                FavoritePlaceEntity(
                    id = place.id,
                    name = place.name,
                    type = place.category,
                    latitude = place.latitude,
                    longitude = place.longitude,
                    address = place.address,
                    phoneNumber = place.phone,
                    website = place.website
                )
            )
        }
    }

    fun getAllFavoritePlaces(): Flow<List<FavoritePlaceEntity>> {
        return dao.getAllFavoritePlaces()
    }

    private fun calculateDistanceMeters(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Int =
        com.example.util.GeoDistance.distanceMeters(lat1, lon1, lat2, lon2) ?: Int.MAX_VALUE
}
