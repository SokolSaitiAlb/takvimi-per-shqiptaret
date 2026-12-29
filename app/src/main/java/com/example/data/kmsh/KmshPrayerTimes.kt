package com.example.data.kmsh

import kotlinx.serialization.Serializable

/**
 * Prayer times returned by the KMSH API (via Supabase Edge Function).
 *
 * All time values are "HH:mm" local time-of-day strings for the selected city's timezone.
 * They are authoritative API values: no regional angles, Hanafi adjustments or Temkin offsets
 * are applied on top.
 */
@Serializable
data class KmshPrayerTimes(
    val date: String,
    val countryCode: String,
    val cityKey: String,
    val cityName: String,
    val timezone: String,
    val fajr: String,
    val sunrise: String,
    val dhuhr: String,
    val asr: String,
    val maghrib: String,
    val isha: String,
    val syncedAt: Long = System.currentTimeMillis()
) {
    /**
     * Ordered list of (name, time) for display. Sunrise is included as informational only.
     */
    val displayPairs: List<Pair<String, String>>
        get() = listOf(
            "Fajri" to fajr,
            "Lindja" to sunrise,
            "Dreka" to dhuhr,
            "Ikindia" to asr,
            "Akshami" to maghrib,
            "Jacia" to isha
        )
}