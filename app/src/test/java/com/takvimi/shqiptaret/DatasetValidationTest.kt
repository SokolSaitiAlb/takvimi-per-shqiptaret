package com.takvimi.shqiptaret

import com.takvimi.shqiptaret.model.*
import com.takvimi.shqiptaret.util.DatasetValidator
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

class DatasetValidationTest {

    private fun validPrayerSample(): PrayerTime = PrayerTime(
        fajr = "05:00",
        shuruq = "06:30",
        dhuhr = "12:30",
        asr = "15:45",
        maghrib = "18:15",
        isha = "19:45"
    )

    @Test
    fun testValidDatasetComponentsPass() {
        val city = CityDataset(
            id = "prishtina",
            countryCode = "XK",
            country = "Kosovo",
            name = "Prishtina",
            timezone = "Europe/Belgrade",
            datasetPath = "prishtina"
        )
        DatasetValidator.validateCityDataset(city)

        val metadata = CityMetadata(
            cityId = "prishtina",
            countryCode = "XK",
            country = "Kosovo",
            name = "Prishtina",
            latitude = 42.6631,
            longitude = 21.1656,
            timezone = "Europe/Belgrade",
            sourceClassification = "ASTRONOMICAL_MWL"
        )
        DatasetValidator.validateMetadata(metadata)

        val manifest = DatasetManifest(
            schemaVersion = 1,
            cityId = "prishtina",
            year = 2026,
            source = "NamazVakti.com",
            sourceClassification = "ASTRONOMICAL_MWL",
            timezone = "Europe/Belgrade",
            calendarDays = 365
        )
        DatasetValidator.validateManifest(manifest)

        val qibla = QiblaData(azimuth = 138.0f, magneticDeclination = 5.2f, compassAzimuth = 133.0f)
        DatasetValidator.validateQibla(qibla)

        DatasetValidator.validateReferentialIntegrity(city, manifest, metadata)
    }

    @Test
    fun testInvalidHhMmFormatIsRejected() {
        val invalidPrayers = mutableMapOf<String, PrayerTime>()
        for (i in 1..365) {
            val dStr = java.time.LocalDate.ofYearDay(2026, i).toString()
            invalidPrayers[dStr] = validPrayerSample()
        }
        invalidPrayers["2026-01-01"] = validPrayerSample().copy(fajr = "25:70")

        try {
            DatasetValidator.validatePrayerMap("test_city", invalidPrayers)
            fail("Expected IllegalArgumentException for invalid prayer time 25:70")
        } catch (e: IllegalArgumentException) {
            assertTrue(e.message?.contains("Expected HH:mm") == true)
        }
    }

    @Test
    fun testInvalidCoordinatesAreRejected() {
        val invalidLatitude = CityMetadata(
            cityId = "invalid_lat",
            countryCode = "XK",
            country = "Kosovo",
            name = "Test",
            latitude = 95.0,
            longitude = 21.0,
            timezone = "Europe/Belgrade"
        )
        try {
            DatasetValidator.validateMetadata(invalidLatitude)
            fail("Expected IllegalArgumentException for latitude > 90")
        } catch (e: IllegalArgumentException) {
            assertTrue(e.message?.contains("Invalid latitude") == true)
        }

        val invalidLongitude = CityMetadata(
            cityId = "invalid_lng",
            countryCode = "XK",
            country = "Kosovo",
            name = "Test",
            latitude = 42.0,
            longitude = -195.0,
            timezone = "Europe/Belgrade"
        )
        try {
            DatasetValidator.validateMetadata(invalidLongitude)
            fail("Expected IllegalArgumentException for longitude < -180")
        } catch (e: IllegalArgumentException) {
            assertTrue(e.message?.contains("Invalid longitude") == true)
        }
    }

    @Test
    fun testInvalidQiblaAzimuthIsRejected() {
        val invalidQibla = QiblaData(azimuth = 380.0f)
        try {
            DatasetValidator.validateQibla(invalidQibla)
            fail("Expected IllegalArgumentException for Qibla azimuth > 360")
        } catch (e: IllegalArgumentException) {
            assertTrue(e.message?.contains("between 0 and 360") == true)
        }
    }

    @Test
    fun testInvalidTimezoneIsRejected() {
        val invalidTzCity = CityDataset(
            id = "test",
            countryCode = "XK",
            country = "Kosovo",
            name = "Test",
            timezone = "Invalid/Fake_Zone_X",
            datasetPath = "test"
        )
        try {
            DatasetValidator.validateCityDataset(invalidTzCity)
            fail("Expected IllegalArgumentException for invalid timezone")
        } catch (e: IllegalArgumentException) {
            assertTrue(e.message?.contains("invalid timezone") == true)
        }
    }

    @Test
    fun testIndexManifestMismatchFails() {
        val city = CityDataset(
            id = "prishtina",
            countryCode = "XK",
            country = "Kosovo",
            name = "Prishtina",
            timezone = "Europe/Belgrade",
            datasetPath = "prishtina"
        )
        val mismatchedManifest = DatasetManifest(
            schemaVersion = 1,
            cityId = "tirane", // Mismatched ID
            year = 2026,
            timezone = "Europe/Belgrade",
            calendarDays = 365
        )
        val metadata = CityMetadata(
            cityId = "prishtina",
            countryCode = "XK",
            country = "Kosovo",
            name = "Prishtina",
            latitude = 42.6631,
            longitude = 21.1656,
            timezone = "Europe/Belgrade"
        )
        try {
            DatasetValidator.validateReferentialIntegrity(city, mismatchedManifest, metadata)
            fail("Expected IllegalArgumentException on index/manifest cityId mismatch")
        } catch (e: IllegalArgumentException) {
            assertTrue(e.message?.contains("does not match manifest") == true)
        }
    }

    @Test
    fun testManifestMetadataMismatchFails() {
        val city = CityDataset(
            id = "prishtina",
            countryCode = "XK",
            country = "Kosovo",
            name = "Prishtina",
            timezone = "Europe/Belgrade",
            datasetPath = "prishtina"
        )
        val manifest = DatasetManifest(
            cityId = "prishtina",
            year = 2026,
            timezone = "Europe/Tirane", // Mismatched timezone
            calendarDays = 365
        )
        val metadata = CityMetadata(
            cityId = "prishtina",
            countryCode = "XK",
            country = "Kosovo",
            name = "Prishtina",
            latitude = 42.6631,
            longitude = 21.1656,
            timezone = "Europe/Belgrade"
        )
        try {
            DatasetValidator.validateReferentialIntegrity(city, manifest, metadata)
            fail("Expected IllegalArgumentException on manifest/metadata timezone mismatch")
        } catch (e: IllegalArgumentException) {
            assertTrue(e.message?.contains("timezone") == true)
        }
    }

    @Test
    fun testWrongCalendarDayCountFails() {
        val manifest = DatasetManifest(
            cityId = "prishtina",
            year = 2026,
            timezone = "Europe/Belgrade",
            calendarDays = 300 // Invalid day count for 2026 (expected 365)
        )
        try {
            DatasetValidator.validateManifest(manifest)
            fail("Expected IllegalArgumentException for wrong calendarDays count")
        } catch (e: IllegalArgumentException) {
            assertTrue(e.message?.contains("calendarDays") == true)
        }
    }

    @Test
    fun testChronologicalPrayerViolationFails() {
        val badPrayer = PrayerTime(
            fajr = "06:00",
            shuruq = "05:30", // Shuruq earlier than Fajr!
            dhuhr = "12:00",
            asr = "15:00",
            maghrib = "18:00",
            isha = "19:30"
        )
        try {
            DatasetValidator.validatePrayerChronology("test", "2026-05-01", badPrayer)
            fail("Expected IllegalArgumentException for chronological violation")
        } catch (e: IllegalArgumentException) {
            assertTrue(e.message?.contains("chronology violation") == true)
        }
    }

    @Test
    fun testUnsupportedSourceClassificationFails() {
        try {
            DatasetValidator.validateSourceClassification("UNKNOWN_UNOFFICIAL_SOURCE")
            fail("Expected IllegalArgumentException for unknown sourceClassification")
        } catch (e: IllegalArgumentException) {
            assertTrue(e.message?.contains("Unsupported source classification") == true)
        }
    }

    @Test
    fun testDuplicateCityIdInIndexFails() {
        val duplicateIndex = DatasetIndex(
            schemaVersion = 1,
            cities = listOf(
                CityDataset("prishtina", "XK", "Kosovo", "Prishtina", "Europe/Belgrade", "prishtina"),
                CityDataset("prishtina", "XK", "Kosovo", "Prishtina", "Europe/Belgrade", "prishtina_2")
            )
        )
        try {
            DatasetValidator.validateIndex(duplicateIndex)
            fail("Expected IllegalArgumentException for duplicate city ID in index")
        } catch (e: IllegalArgumentException) {
            assertTrue(e.message?.contains("Duplicate city id") == true)
        }
    }

    @Test
    fun testInvalidDateKeyFails() {
        val invalidPrayers = mutableMapOf<String, PrayerTime>()
        for (i in 1..364) {
            val dStr = java.time.LocalDate.ofYearDay(2026, i).toString()
            invalidPrayers[dStr] = validPrayerSample()
        }
        invalidPrayers["2026-02-31"] = validPrayerSample() // Non-existent date

        try {
            DatasetValidator.validatePrayerMap("test", invalidPrayers)
            fail("Expected IllegalArgumentException for invalid date key")
        } catch (e: IllegalArgumentException) {
            assertTrue(e.message?.contains("Invalid date key") == true || e.message?.contains("Prayer timetable") == true)
        }
    }
}
