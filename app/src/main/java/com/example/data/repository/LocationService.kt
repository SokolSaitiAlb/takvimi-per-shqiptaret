package com.example.data.repository

import android.annotation.SuppressLint
import android.content.Context
import android.location.Geocoder
import android.location.Location
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import kotlinx.coroutines.suspendCancellableCoroutine
import java.util.Locale
import kotlin.coroutines.resume

data class GeoLocation(val countryCode: String, val city: String, val latitude: Double, val longitude: Double)

class LocationService(private val context: Context) {
    private val fusedLocationClient: FusedLocationProviderClient = LocationServices.getFusedLocationProviderClient(context)
    private val geocoder = Geocoder(context, Locale.ENGLISH)

    @SuppressLint("MissingPermission")
    suspend fun getCurrentLocation(): GeoLocation? {
        return try {
            val location: Location? = suspendCancellableCoroutine { continuation ->
                val cts = CancellationTokenSource()
                fusedLocationClient.getCurrentLocation(
                    Priority.PRIORITY_HIGH_ACCURACY,
                    cts.token
                ).addOnSuccessListener { loc ->
                    if (continuation.isActive) continuation.resume(loc)
                }.addOnFailureListener { e ->
                    if (continuation.isActive) continuation.resume(null)
                }.addOnCanceledListener {
                    if (continuation.isActive) continuation.resume(null)
                }
                continuation.invokeOnCancellation { cts.cancel() }
            }

            if (location != null) {
                reverseGeocode(location.latitude, location.longitude)
            } else {
                null
            }
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    private fun reverseGeocode(lat: Double, lng: Double): GeoLocation {
        return try {
            val addresses = geocoder.getFromLocation(lat, lng, 1)
            if (!addresses.isNullOrEmpty()) {
                val address = addresses[0]
                // The ISO country code is authoritative. A missing code is never replaced
                // with a guessed country.
                val countryCode = address.countryCode?.trim()?.lowercase()
                    ?.takeIf { it.length == 2 }
                    ?: CityAliasResolver.normalizeCountryOrNull(address.countryName ?: "")
                    ?: ""
                val rawCity = address.locality ?: address.subAdminArea ?: address.adminArea ?: ""
                val city = if (rawCity.isBlank()) {
                    ReverseGeocoder.LIVE_POSITION_LABEL
                } else {
                    CityAliasResolver.normalizeCity(rawCity)
                }
                GeoLocation(countryCode, city, lat, lng)
            } else {
                // No address available: keep the real coordinates and use an honest
                // live-position label instead of inventing a country or city.
                GeoLocation("", ReverseGeocoder.LIVE_POSITION_LABEL, lat, lng)
            }
        } catch (e: Exception) {
            e.printStackTrace()
            GeoLocation("", ReverseGeocoder.LIVE_POSITION_LABEL, lat, lng)
        }
    }
}
