package com.example.data.kmsh

import kotlinx.serialization.Serializable

/**
 * Persisted KMSH city configuration.
 *
 * Stored independently of GPS location, manual application location, regional reference coordinates,
 * regional calculation profile and Temkin metadata. Changing this never overwrites regional config.
 */
@Serializable
data class KmshCitySelection(
    val countryCode: String,
    val cityKey: String,
    val cityName: String,
    val latitude: Double? = null,
    val longitude: Double? = null,
    val timezone: String,
    val resolvedAutomatically: Boolean = false,
    val lastSyncedAt: Long? = null
) {
    companion object {
        val TIMEZONE_BY_COUNTRY: Map<String, String> = mapOf(
            "al" to "Europe/Tirane",
            "xk" to "Europe/Belgrade",
            "mk" to "Europe/Skopje"
        )

        fun defaultTimezone(countryCode: String): String =
            TIMEZONE_BY_COUNTRY[countryCode.lowercase()] ?: "Europe/Tirane"
    }
}