package com.example.data.kmsh

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * Entry from the KMSH `/cities` endpoint `cityList` field (authoritative).
 */
@Serializable
data class KmshCity(
    val name: String = "",
    val country: String? = null,
    val key: String = "",
    @SerialName("countryCode") val countryCode: String? = null,
    val lat: Double? = null,
    val lng: Double? = null
) {
    fun resolvedCountryCode(): String =
        (countryCode ?: country?.take(2))?.lowercase() ?: "al"

    fun resolvedTimezone(): String =
        KmshCitySelection.defaultTimezone(resolvedCountryCode())
}