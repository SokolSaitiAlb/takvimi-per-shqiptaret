package com.example.data.kmsh

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class KmshTimesObject(
    val fajr: String,
    val sunrise: String,
    val dhuhr: String,
    val asr: String,
    val maghrib: String,
    val isha: String
)

@Serializable
data class KmshTodayResponse(
    val city: String,
    val country: String? = null,
    val date: String,
    val timezone: String,
    val times: KmshTimesObject,
    val attribution: String? = null
) {
    fun toPrayerTimes(countryCode: String, cityKey: String): KmshPrayerTimes =
        KmshPrayerTimes(
            date = date.take(10),
            countryCode = countryCode,
            cityKey = cityKey,
            cityName = city,
            timezone = timezone,
            fajr = times.fajr,
            sunrise = times.sunrise,
            dhuhr = times.dhuhr,
            asr = times.asr,
            maghrib = times.maghrib,
            isha = times.isha
        )
}

@Serializable
data class KmshDayEntry(
    @SerialName("prayerDate") val prayerDate: String,
    val fajr: String,
    val sunrise: String,
    val dhuhr: String,
    val asr: String,
    val maghrib: String,
    val isha: String
) {
    /**
     * Time fields are "1970-01-01T05:26:00Z" time-of-day strings, not UTC instants.
     * Extract the HH:mm portion.
     */
    fun timeOf(field: String): String {
        val raw = when (field) {
            "fajr" -> fajr; "sunrise" -> sunrise; "dhuhr" -> dhuhr
            "asr" -> asr; "maghrib" -> maghrib; "isha" -> isha
            else -> ""
        }
        return extractHhMm(raw)
    }

    private fun extractHhMm(raw: String): String {
        // If already HH:mm
        if (raw.matches(Regex("^\\d{2}:\\d{2}$"))) return raw
        // "1970-01-01T05:26:00.000Z" or "1970-01-01T05:26:00Z"
        val idx = raw.indexOf('T')
        if (idx >= 0) {
            val t = raw.substring(idx + 1)
            return t.take(5)
        }
        return raw.take(5)
    }

    fun toDateKey(): String = prayerDate.take(10)
}

@Serializable
data class KmshTimesResponse(
    val country: String? = null,
    val city: String? = null,
    val date: String? = null,
    val day: KmshDayEntry
) {
    fun toPrayerTimes(countryCode: String, cityKey: String, cityName: String, timezone: String, dateKey: String): KmshPrayerTimes =
        KmshPrayerTimes(
            date = dateKey,
            countryCode = countryCode,
            cityKey = cityKey,
            cityName = cityName,
            timezone = timezone,
            fajr = day.timeOf("fajr"),
            sunrise = day.timeOf("sunrise"),
            dhuhr = day.timeOf("dhuhr"),
            asr = day.timeOf("asr"),
            maghrib = day.timeOf("maghrib"),
            isha = day.timeOf("isha")
        )
}

@Serializable
data class KmshMonthlyResponse(
    val country: String? = null,
    val city: String? = null,
    val month: String? = null,
    val count: Int = 0,
    val days: List<KmshDayEntry> = emptyList()
)

@Serializable
data class KmshMonthlyEntry(
    val date: String,
    val fajr: String,
    val sunrise: String,
    val dhuhr: String,
    val asr: String,
    val maghrib: String,
    val isha: String
)

@Serializable
data class KmshTodayAllEntry(
    val key: String,
    @SerialName("countryCode") val countryCode: String? = null,
    val country: String? = null,
    val name: String,
    val lat: Double? = null,
    val lng: Double? = null,
    val timezone: String,
    val date: String,
    val times: KmshTimesObject
)

@Serializable
data class KmshTodayAllResponse(
    val count: Int = 0,
    val cities: List<KmshTodayAllEntry> = emptyList()
)

@Serializable
data class KmshCitiesResponse(
    val count: Int = 0,
    val cities: List<KmshCity> = emptyList(),
    @SerialName("cityList") val cityList: List<KmshCity> = emptyList()
) {
    fun authoritativeCities(): List<KmshCity> =
        if (cityList.isNotEmpty()) cityList else cities
}