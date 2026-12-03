package com.takvimi.shqiptaret.util

import com.takvimi.shqiptaret.model.*
import java.time.LocalDate
import java.time.Year
import java.time.format.DateTimeParseException
import java.util.TimeZone

object DatasetValidator {

    private val TIME_FORMAT_REGEX = Regex("^(0[0-9]|1[0-9]|2[0-3]):[0-5][0-9]$")
    private val VALID_SOURCE_CLASSIFICATIONS = setOf(
        "ASTRONOMICAL_MWL",
        "ASTRONOMICAL_CALCULATION",
        "PARSED_PUBLISHED_TABLE",
        "OFFICIAL_DIANET",
        "OFFICIAL_BFI",
        "OFFICIAL_KMSH"
    )

    fun validateIndex(index: DatasetIndex) {
        if (index.schemaVersion < 1) {
            throw IllegalArgumentException("Invalid index schemaVersion: ${index.schemaVersion}")
        }
        if (index.cities.isEmpty()) {
            throw IllegalArgumentException("Dataset index contains no cities")
        }
        val ids = mutableSetOf<String>()
        val paths = mutableSetOf<String>()
        for (city in index.cities) {
            validateCityDataset(city)
            if (!ids.add(city.id.lowercase())) {
                throw IllegalArgumentException("Duplicate city id '${city.id}' found in dataset index")
            }
            if (!paths.add(city.datasetPath.lowercase())) {
                throw IllegalArgumentException("Duplicate datasetPath '${city.datasetPath}' found in dataset index")
            }
        }
    }

    fun validateCityDataset(city: CityDataset) {
        if (city.id.isBlank()) {
            throw IllegalArgumentException("City dataset id cannot be blank")
        }
        if (city.countryCode.isBlank()) {
            throw IllegalArgumentException("City '${city.id}' has blank countryCode")
        }
        if (city.country.isBlank()) {
            throw IllegalArgumentException("City '${city.id}' has blank country name")
        }
        if (city.name.isBlank()) {
            throw IllegalArgumentException("City '${city.id}' has blank name")
        }
        if (city.timezone.isBlank() || !isValidTimezone(city.timezone)) {
            throw IllegalArgumentException("City '${city.id}' has invalid timezone: '${city.timezone}'")
        }
        if (city.datasetPath.isBlank()) {
            throw IllegalArgumentException("City '${city.id}' has blank datasetPath")
        }
    }

    fun validateMetadata(metadata: CityMetadata) {
        if (metadata.cityId.isBlank()) {
            throw IllegalArgumentException("CityMetadata cityId cannot be blank")
        }
        if (metadata.latitude !in -90.0..90.0) {
            throw IllegalArgumentException("Invalid latitude for city '${metadata.cityId}': ${metadata.latitude}")
        }
        if (metadata.longitude !in -180.0..180.0) {
            throw IllegalArgumentException("Invalid longitude for city '${metadata.cityId}': ${metadata.longitude}")
        }
        if (metadata.timezone.isBlank() || !isValidTimezone(metadata.timezone)) {
            throw IllegalArgumentException("Invalid timezone for city '${metadata.cityId}': '${metadata.timezone}'")
        }
        validateSourceClassification(metadata.sourceClassification)
    }

    fun validateQibla(qibla: QiblaData) {
        if (qibla.azimuth !in 0.0f..360.0f) {
            throw IllegalArgumentException("Qibla azimuth must be between 0 and 360 degrees: ${qibla.azimuth}")
        }
        qibla.compassAzimuth?.let {
            if (it !in 0.0f..360.0f) {
                throw IllegalArgumentException("Qibla compassAzimuth must be between 0 and 360 degrees: $it")
            }
        }
        qibla.magneticDeclination?.let {
            if (it !in -180.0f..180.0f) {
                throw IllegalArgumentException("Qibla magneticDeclination out of physical range: $it")
            }
        }
    }

    fun validateManifest(manifest: DatasetManifest) {
        if (manifest.schemaVersion < 1) {
            throw IllegalArgumentException("Unsupported manifest schemaVersion: ${manifest.schemaVersion}")
        }
        if (manifest.cityId.isBlank()) {
            throw IllegalArgumentException("Manifest cityId cannot be blank")
        }
        val expectedDays = if (Year.of(manifest.year).isLeap) 366 else 365
        if (manifest.calendarDays != expectedDays) {
            throw IllegalArgumentException("Manifest calendarDays ${manifest.calendarDays} does not match expected $expectedDays for year ${manifest.year}")
        }
        if (manifest.timezone.isBlank() || !isValidTimezone(manifest.timezone)) {
            throw IllegalArgumentException("Manifest invalid timezone: '${manifest.timezone}'")
        }
        validateSourceClassification(manifest.sourceClassification)
    }

    fun validateReferentialIntegrity(city: CityDataset, manifest: DatasetManifest, metadata: CityMetadata) {
        if (city.id != manifest.cityId) {
            throw IllegalArgumentException("Index city id '${city.id}' does not match manifest cityId '${manifest.cityId}'")
        }
        if (manifest.cityId != metadata.cityId) {
            throw IllegalArgumentException("Manifest cityId '${manifest.cityId}' does not match metadata cityId '${metadata.cityId}'")
        }
        if (manifest.timezone != metadata.timezone) {
            throw IllegalArgumentException("Manifest timezone '${manifest.timezone}' does not match metadata timezone '${metadata.timezone}'")
        }
        if (city.timezone != metadata.timezone) {
            throw IllegalArgumentException("Index timezone '${city.timezone}' does not match metadata timezone '${metadata.timezone}'")
        }
    }

    fun validateSourceClassification(classification: String) {
        if (classification !in VALID_SOURCE_CLASSIFICATIONS) {
            throw IllegalArgumentException("Unsupported source classification: '$classification'")
        }
    }

    fun validatePrayerMap(cityId: String, prayers: Map<String, PrayerTime>, expectedYear: Int = 2026) {
        if (prayers.isEmpty()) {
            throw IllegalArgumentException("Prayer times map for city '$cityId' is empty")
        }
        val expectedDays = if (Year.of(expectedYear).isLeap) 366 else 365
        if (prayers.size != expectedDays) {
            throw IllegalArgumentException("Prayer timetable for '$cityId' has ${prayers.size} days, expected $expectedDays for year $expectedYear")
        }
        for ((dateStr, prayerTime) in prayers) {
            try {
                val parsedDate = LocalDate.parse(dateStr)
                if (parsedDate.year != expectedYear) {
                    throw IllegalArgumentException("Prayer date '$dateStr' does not match expected year $expectedYear")
                }
            } catch (e: DateTimeParseException) {
                throw IllegalArgumentException("Invalid date key in prayers for city '$cityId': '$dateStr'")
            }
            validatePrayerTimeString("fajr", prayerTime.fajr, cityId, dateStr)
            validatePrayerTimeString("shuruq", prayerTime.shuruq, cityId, dateStr)
            validatePrayerTimeString("dhuhr", prayerTime.dhuhr, cityId, dateStr)
            validatePrayerTimeString("asr", prayerTime.asr, cityId, dateStr)
            validatePrayerTimeString("maghrib", prayerTime.maghrib, cityId, dateStr)
            validatePrayerTimeString("isha", prayerTime.isha, cityId, dateStr)

            validatePrayerChronology(cityId, dateStr, prayerTime)
        }
    }

    fun validatePrayerChronology(cityId: String, dateStr: String, prayer: PrayerTime) {
        fun toMinutes(t: String): Int {
            val parts = t.split(":")
            return parts[0].toInt() * 60 + parts[1].toInt()
        }
        val f = toMinutes(prayer.fajr)
        val s = toMinutes(prayer.shuruq)
        val d = toMinutes(prayer.dhuhr)
        val a = toMinutes(prayer.asr)
        val m = toMinutes(prayer.maghrib)
        val i = toMinutes(prayer.isha)
        val iEff = if (i < m) i + 1440 else i

        if (!(f < s && s <= d && d <= a && a <= m && m < iEff)) {
            throw IllegalArgumentException("Prayer chronology violation on $dateStr in city '$cityId': Fajr(${prayer.fajr}) < Shuruq(${prayer.shuruq}) <= Dhuhr(${prayer.dhuhr}) <= Asr(${prayer.asr}) <= Maghrib(${prayer.maghrib}) < Isha(${prayer.isha})")
        }
    }

    fun validatePrayerTimeString(fieldName: String, timeStr: String, cityId: String, dateStr: String) {
        if (!TIME_FORMAT_REGEX.matches(timeStr)) {
            throw IllegalArgumentException("Invalid time format for $fieldName on $dateStr in city '$cityId': '$timeStr'. Expected HH:mm.")
        }
    }

    fun isValidTimezone(timezoneId: String): Boolean {
        return TimeZone.getAvailableIDs().contains(timezoneId) || timezoneId.startsWith("GMT") || timezoneId.startsWith("UTC")
    }
}
