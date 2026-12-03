package com.takvimi.shqiptaret.data

import android.content.Context
import com.takvimi.shqiptaret.model.*
import com.takvimi.shqiptaret.util.DatasetLoadException
import com.takvimi.shqiptaret.util.DatasetValidator
import kotlinx.serialization.json.Json
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.concurrent.ConcurrentHashMap

class PrayerRepository(
    private val context: Context,
    private val json: Json = Json {
        ignoreUnknownKeys = true
        isLenient = true
        coerceInputValues = true
    }
) {
    private var cachedIndex: DatasetIndex? = null
    private val cachedPrayers = ConcurrentHashMap<String, Map<String, PrayerTime>>()
    private val cachedMetadata = ConcurrentHashMap<String, CityMetadata>()
    private val cachedQibla = ConcurrentHashMap<String, QiblaData>()
    private val cachedManifests = ConcurrentHashMap<String, DatasetManifest>()

    @Synchronized
    fun loadDatasetIndex(): DatasetIndex {
        cachedIndex?.let { return it }
        return try {
            val assetPath = "datasets/index.json"
            val text = context.assets.open(assetPath).bufferedReader().use { it.readText() }
            val index = json.decodeFromString<DatasetIndex>(text)
            DatasetValidator.validateIndex(index)
            cachedIndex = index
            index
        } catch (e: Exception) {
            throw DatasetLoadException(
                cityId = "global_index",
                file = "index.json",
                reason = e.message ?: "Could not load or parse dataset index",
                cause = e
            )
        }
    }

    fun getAvailableCities(): List<CityDataset> {
        return loadDatasetIndex().cities
    }

    fun findCityById(cityId: String): CityDataset? {
        return getAvailableCities().firstOrNull { it.id.equals(cityId.trim(), ignoreCase = true) }
    }

    fun loadCityManifest(cityId: String): DatasetManifest {
        cachedManifests[cityId]?.let { return it }
        val city = findCityById(cityId)
            ?: throw DatasetLoadException(cityId, "manifest.json", "City '$cityId' not found in dataset index")
        val path = "datasets/${city.datasetPath}/manifest.json"
        return try {
            val text = context.assets.open(path).bufferedReader().use { it.readText() }
            val manifest = json.decodeFromString<DatasetManifest>(text)
            DatasetValidator.validateManifest(manifest)
            cachedManifests[cityId] = manifest
            manifest
        } catch (e: Exception) {
            throw DatasetLoadException(cityId, "manifest.json", e.message ?: "Manifest error", e)
        }
    }

    fun loadCityMetadata(cityId: String): CityMetadata {
        cachedMetadata[cityId]?.let { return it }
        val city = findCityById(cityId)
            ?: throw DatasetLoadException(cityId, "metadata.json", "City '$cityId' not found in dataset index")
        val path = "datasets/${city.datasetPath}/metadata.json"
        return try {
            val text = context.assets.open(path).bufferedReader().use { it.readText() }
            val metadata = json.decodeFromString<CityMetadata>(text)
            DatasetValidator.validateMetadata(metadata)
            cachedMetadata[cityId] = metadata
            metadata
        } catch (e: Exception) {
            throw DatasetLoadException(cityId, "metadata.json", e.message ?: "Metadata error", e)
        }
    }

    fun loadQibla(cityId: String): QiblaData {
        cachedQibla[cityId]?.let { return it }
        val city = findCityById(cityId)
            ?: throw DatasetLoadException(cityId, "qibla.json", "City '$cityId' not found in dataset index")
        val path = "datasets/${city.datasetPath}/qibla.json"
        return try {
            val text = context.assets.open(path).bufferedReader().use { it.readText() }
            val qibla = json.decodeFromString<QiblaData>(text)
            DatasetValidator.validateQibla(qibla)
            cachedQibla[cityId] = qibla
            qibla
        } catch (e: Exception) {
            throw DatasetLoadException(cityId, "qibla.json", e.message ?: "Qibla error", e)
        }
    }

    fun loadPrayerTimes(cityId: String): Map<String, PrayerTime> {
        cachedPrayers[cityId]?.let { return it }
        val city = findCityById(cityId)
            ?: throw DatasetLoadException(cityId, "prayers_2026.json", "City '$cityId' not found in dataset index")
        val path = "datasets/${city.datasetPath}/prayers_2026.json"
        return try {
            val text = context.assets.open(path).bufferedReader().use { it.readText() }
            val map = json.decodeFromString<Map<String, PrayerTime>>(text)
            DatasetValidator.validatePrayerMap(cityId, map)
            cachedPrayers[cityId] = map
            map
        } catch (e: Exception) {
            throw DatasetLoadException(cityId, "prayers_2026.json", e.message ?: "Prayer times error", e)
        }
    }

    fun getPrayerTimesForDate(cityId: String, date: LocalDate): PrayerTime? {
        val prayers = loadPrayerTimes(cityId)
        val dateKey = date.format(DateTimeFormatter.ISO_LOCAL_DATE)
        return prayers[dateKey]
    }

    fun getEffectiveZoneId(cityId: String): java.time.ZoneId {
        val city = findCityById(cityId)
        val tzString = city?.timezone ?: try {
            loadCityMetadata(cityId).timezone
        } catch (e: Exception) {
            "Europe/Belgrade"
        }
        return try {
            java.time.ZoneId.of(tzString)
        } catch (e: Exception) {
            java.time.ZoneId.of("Europe/Belgrade")
        }
    }

    fun getTodayLocalDate(cityId: String): LocalDate {
        return LocalDate.now(getEffectiveZoneId(cityId))
    }

    fun getTodayPrayerTimes(cityId: String): PrayerTime? {
        return getPrayerTimesForDate(cityId, getTodayLocalDate(cityId))
    }

    private fun calculateDefaultImsak(fajrStr: String): String {
        return try {
            val parts = fajrStr.split(":")
            if (parts.size == 2) {
                val hour = parts[0].toInt()
                val min = parts[1].toInt()
                val totalMins = (hour * 60 + min - 10 + 1440) % 1440
                String.format(java.util.Locale.US, "%02d:%02d", totalMins / 60, totalMins % 60)
            } else {
                fajrStr
            }
        } catch (e: Exception) {
            fajrStr
        }
    }

    fun getDayPrayerTimesForDate(cityId: String, date: LocalDate): com.example.data.models.DayPrayerTimes? {
        val pt = getPrayerTimesForDate(cityId, date) ?: return null
        val resolvedImsak = pt.imsak ?: calculateDefaultImsak(pt.fajr)
        return com.example.data.models.DayPrayerTimes(
            date = date.format(DateTimeFormatter.ISO_LOCAL_DATE),
            imsak = resolvedImsak,
            fajr = pt.fajr,
            sunrise = pt.shuruq,
            dhuhr = pt.dhuhr,
            asr = pt.asr,
            maghrib = pt.maghrib,
            isha = pt.isha
        )
    }

    fun getDayPrayerTimesForMonth(cityId: String, year: Int, month: Int): List<com.example.data.models.DayPrayerTimes> {
        val daysInMonth = java.time.YearMonth.of(year, month).lengthOfMonth()
        val list = ArrayList<com.example.data.models.DayPrayerTimes>(daysInMonth)
        for (day in 1..daysInMonth) {
            val date = LocalDate.of(year, month, day)
            val dpt = getDayPrayerTimesForDate(cityId, date)
            if (dpt != null) {
                list.add(dpt)
            }
        }
        return list
    }
}
