package com.example.data.repository

import android.content.Context
import android.location.Geocoder
import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.Locale

data class ResolvedLocation(
    val countryCode: String,
    val cityCode: String,
    val originalCountry: String,
    val originalCity: String
) {
    /**
     * True only when the platform geocoder supplied both a country and a place name.
     * A placeholder city label or a missing country is not a resolved location and must
     * never be persisted as an automatic location snapshot.
     */
    val isResolved: Boolean
        get() = countryCode.isNotBlank() &&
            cityCode.isNotBlank() &&
            cityCode != ReverseGeocoder.LIVE_POSITION_LABEL
}

class ReverseGeocoder(private val context: Context) {

    companion object {
        /**
         * Honest label used when the geocoder cannot name the place. It is deliberately
         * not a city name: the real GPS coordinates remain the authoritative position.
         */
        const val LIVE_POSITION_LABEL = "Pozita Live (GPS)"
    }

    suspend fun reverseGeocode(latitude: Double, longitude: Double): ResolvedLocation = withContext(Dispatchers.IO) {
        val geocoder = Geocoder(context, Locale.ENGLISH)
        try {
            val addresses = geocoder.getFromLocation(latitude, longitude, 1)
            if (!addresses.isNullOrEmpty()) {
                val address = addresses[0]
                val country = address.countryName ?: ""
                val city = address.locality ?: address.subAdminArea ?: address.adminArea ?: ""

                // Prefer the ISO code the platform reports. Only fall back to the name
                // table when no ISO code is available, and never assume Kosovo.
                val isoCountry = address.countryCode?.trim()?.lowercase()
                    ?.takeIf { it.length == 2 }
                val normCountry = isoCountry
                    ?: CityAliasResolver.normalizeCountryOrNull(country)
                    ?: ""
                val normCity = CityAliasResolver.normalizeCity(city)

                if (normCountry.isBlank() || normCity.isBlank()) {
                    Log.w(
                        "ReverseGeocoder",
                        "Geocoder returned an incomplete address at $latitude,$longitude " +
                            "(countryCode=${address.countryCode}, countryName=$country, " +
                            "locality=${address.locality}, subAdminArea=${address.subAdminArea}, " +
                            "adminArea=${address.adminArea})"
                    )
                }

                ResolvedLocation(normCountry, normCity, country, city)
            } else {
                // The geocoder could not identify the place. Keep the real coordinates
                // (the caller already has them) and use an honest live-position label
                // instead of inventing a city.
                Log.w("ReverseGeocoder", "Geocoder returned no address for $latitude,$longitude")
                ResolvedLocation("", LIVE_POSITION_LABEL, "Unknown", "Unknown")
            }
        } catch (e: Exception) {
            Log.w("ReverseGeocoder", "Geocoder failed for $latitude,$longitude", e)
            ResolvedLocation("", LIVE_POSITION_LABEL, "Unknown", "Unknown")
        }
    }
}
