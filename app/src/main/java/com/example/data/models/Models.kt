package com.example.data.models

import com.squareup.moshi.JsonClass
import com.squareup.moshi.Json

@JsonClass(generateAdapter = true)
data class Surah(
    val number: Int,
    val name: String,
    val meaning: String,
    val arabic: String,
    val verses: Int,
    val revelation: String
)

@JsonClass(generateAdapter = true)
data class Verse(
    val verse: Int,
    val arabic: String,
    val albanian: String,
    val footnotes: List<String> = emptyList()
)

@JsonClass(generateAdapter = true)
data class QiblaConfig(
    val latitude: Double,
    val longitude: Double,
    val name: String,
    val degreesFromNorth: Double
)

@JsonClass(generateAdapter = true)
data class EventDefinition(
    val id: String,
    val title: String,
    val type: String
)

@JsonClass(generateAdapter = true)
data class HolidayEvent(
    val date: String,
    val eventId: String,
    val label: String = ""
)

@JsonClass(generateAdapter = true)
data class TakvimiMonthData(
    val name: String,
    val number: Int,
    val days: Int
)

@JsonClass(generateAdapter = true)
data class TakvimiDayData(
    val date: String,
    val weekday: Int,
    val hijriDay: Int,
    val events: List<String>
)

@JsonClass(generateAdapter = true)
data class TakvimiYearData(
    val year: Int,
    val months: List<TakvimiMonthData>,
    val days: List<TakvimiDayData>
)

@JsonClass(generateAdapter = true)
data class DayPrayerTimes(
    val date: String,
    val imsak: String? = null,
    val fajr: String? = null,
    val sunrise: String? = null,
    val dhuhr: String? = null,
    val asr: String? = null,
    val maghrib: String? = null,
    val isha: String? = null
)

@JsonClass(generateAdapter = true)
data class MonthPrayerTimes(
    val month: Int,
    val year: Int,
    val days: List<DayPrayerTimes>
)

@JsonClass(generateAdapter = true)
data class ApplicationMetadata(
    val app_name: String,
    val version: String,
    val author: String,
    val region: String,
    val supported_countries: List<String>
)

data class Reciter(
    val id: String,
    val name: String,
    val description: String
)

