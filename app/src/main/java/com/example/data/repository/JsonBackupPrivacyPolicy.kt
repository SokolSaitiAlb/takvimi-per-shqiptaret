package com.example.data.repository

import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject

/**
 * Privacy boundary for user-generated JSON backups.
 *
 * Location data is device-local configuration and must never travel in a JSON backup.
 * This recursively removes location-bearing fields from legacy payloads before any
 * future restore path can consume them. New exports use an explicit record allowlist.
 */
internal object JsonBackupPrivacyPolicy {
    private val forbiddenKeys = setOf(
        "latitude", "longitude", "lat", "lng",
        "gps_lat", "gps_lng", "gpslatitude", "gpslongitude",
        "coordinates", "gps_coordinates", "coordinate",
        "location", "location_mode", "location_settings", "location_preferences",
        "location_coordinates", "city", "country", "timezone", "time_zone",
        "municipality", "locality", "region", "region_name",
        "selected_region_name", "selected_profile_id", "selectedprofileid"
    )

    private val parser = Json { ignoreUnknownKeys = true }

    fun sanitizePayload(rawJson: String): String {
        val root = parser.parseToJsonElement(rawJson)
        return parser.encodeToString(JsonElement.serializer(), strip(root))
    }

    private fun strip(element: JsonElement): JsonElement = when (element) {
        is JsonObject -> buildJsonObject {
            element.forEach { (key, value) ->
                if (key.lowercase() !in forbiddenKeys) put(key, strip(value))
            }
        }
        is JsonArray -> buildJsonArray { element.forEach { add(strip(it)) } }
        else -> element
    }
}
