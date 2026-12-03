package com.example.engine

import com.example.data.preferences.LocationSettings
import com.takvimi.shqiptaret.model.CityMetadata
import org.junit.Assert.*
import org.junit.Test
import java.time.ZoneId

class CanonicalPrayerContextTest {

    private val prishtinaMetadata = CityMetadata(
        cityId = "prishtina",
        countryCode = "XK",
        country = "Kosovo",
        name = "Prishtina",
        nativeName = "Prishtinë (Prishtina)",
        latitude = 42.6631,
        longitude = 21.1656,
        timezone = "Europe/Belgrade"
    )

    private val hamburgMetadata = CityMetadata(
        cityId = "hamburg",
        countryCode = "DE",
        country = "Germany",
        name = "Hamburg",
        nativeName = "Hamburg",
        latitude = 53.551,
        longitude = 9.9941,
        timezone = "Europe/Berlin"
    )

    @Test
    fun liveLocationUsesActualCoordinatesAndIgnoresStaleProfile() {
        val settings = LocationSettings(
            locationMode = "AUTO",
            country = "xk",
            city = "prishtine",
            latitude = 42.7210,
            longitude = 21.1430,
            timezone = "Europe/Belgrade",
            municipality = "Prishtinë",
            locality = "Nëntë Jugoviqë",
            selectedProfileId = "sharri"
        )

        val context = CanonicalPrayerContextResolver.fromSettings(settings, prishtinaMetadata)

        assertEquals(42.7210, context.latitude, 0.0)
        assertEquals(21.1430, context.longitude, 0.0)
        assertEquals(ZoneId.of("Europe/Belgrade"), context.timezone)
        assertEquals(CanonicalLocationSource.LIVE_LOCATION, context.locationSource)
        assertNull("A stale explicit profile must not be used for live location", context.selectedProfileId)
        assertEquals(
            "Profile must be derived from the live locality/municipality",
            KosovoRegionalPrayerProfileExpectations.PRISHTINA,
            context.resolvedProfileId
        )
    }

    @Test
    fun automaticModeIsTreatedAsLiveLocation() {
        val settings = LocationSettings(
            locationMode = "AUTOMATIC",
            country = "xk",
            city = "prishtine",
            latitude = 42.6629,
            longitude = 21.1655,
            timezone = "Europe/Belgrade"
        )

        val context = CanonicalPrayerContextResolver.fromSettings(settings)

        assertEquals(CanonicalLocationSource.LIVE_LOCATION, context.locationSource)
        assertEquals(42.6629, context.latitude, 0.0)
        assertEquals(21.1655, context.longitude, 0.0)
    }

    @Test
    fun manualProfileUsesMatchingManualCoordinatesTimezoneAndProfile() {
        val settings = LocationSettings(
            locationMode = "MANUAL",
            country = "xk",
            city = "Dragash",
            latitude = 42.0622,
            longitude = 20.6547,
            timezone = "Europe/Pristina",
            municipality = "Sharr",
            locality = "Dragash",
            selectedProfileId = "sharri"
        )

        // Stale dataset metadata from another city must not take over.
        val context = CanonicalPrayerContextResolver.fromSettings(settings, prishtinaMetadata)

        assertEquals(42.0622, context.latitude, 0.0)
        assertEquals(20.6547, context.longitude, 0.0)
        assertEquals(ZoneId.of("Europe/Belgrade"), context.timezone)
        assertEquals(CanonicalLocationSource.MANUAL_PROFILE, context.locationSource)
        assertEquals("sharri", context.selectedProfileId)
        assertEquals("sharri", context.resolvedProfileId)
        assertEquals("Sharr", context.municipality)
    }

    @Test
    fun staleForeignProfileIsRejectedInFavorOfDatasetMetadata() {
        val settings = LocationSettings(
            locationMode = "MANUAL",
            country = "de",
            city = "hamburg",
            latitude = 42.6629,
            longitude = 21.1655,
            timezone = "Europe/Pristina",
            selectedProfileId = "sharri"
        )

        val context = CanonicalPrayerContextResolver.fromSettings(settings, hamburgMetadata)

        assertEquals(CanonicalLocationSource.DATASET_CITY, context.locationSource)
        assertEquals(53.551, context.latitude, 0.0)
        assertEquals(9.9941, context.longitude, 0.0)
        assertEquals(ZoneId.of("Europe/Berlin"), context.timezone)
        assertEquals("de", context.countryCode)
        assertNull(context.selectedProfileId)
        assertNull("Hamburg must not receive a Kosovo regional profile", context.regionalProfile)
        assertEquals("Hamburg", context.municipality)
    }

    @Test
    fun datasetMetadataSuppliesCompleteCityIdentityRegardlessOfSavedCoordinates() {
        val settings = LocationSettings(
            locationMode = "MANUAL",
            country = "de",
            city = "hamburg",
            latitude = 0.0,
            longitude = 0.0,
            timezone = "Europe/Pristina"
        )

        val context = CanonicalPrayerContextResolver.fromSettings(settings, hamburgMetadata)

        assertEquals(CanonicalLocationSource.DATASET_CITY, context.locationSource)
        assertEquals(53.551, context.latitude, 0.0)
        assertEquals(9.9941, context.longitude, 0.0)
        assertEquals(ZoneId.of("Europe/Berlin"), context.timezone)
        assertEquals("Hamburg", context.locality)
        assertEquals("Hamburg", context.municipality)
    }

    @Test
    fun explicitCityUsesOnlyThatCityMetadata() {
        val context = CanonicalPrayerContextResolver.fromExplicitCity(prishtinaMetadata)

        assertEquals(CanonicalLocationSource.EXPLICIT_CITY, context.locationSource)
        assertEquals(42.6631, context.latitude, 0.0)
        assertEquals(21.1656, context.longitude, 0.0)
        assertEquals(ZoneId.of("Europe/Belgrade"), context.timezone)
        assertEquals("xk", context.countryCode)
        assertEquals("prishtina", context.resolvedProfileId)
        assertNull(context.selectedProfileId)

        val hamburg = CanonicalPrayerContextResolver.fromExplicitCity(hamburgMetadata)
        assertEquals("de", hamburg.countryCode)
        assertNull(hamburg.regionalProfile)
    }

    @Test
    fun manualCoordinatesAreUsedWhenNoDatasetOrProfileApplies() {
        val settings = LocationSettings(
            locationMode = "MANUAL",
            country = "al",
            city = "Custom",
            latitude = 41.3275,
            longitude = 19.8187,
            timezone = "Europe/Tirane"
        )

        val context = CanonicalPrayerContextResolver.fromSettings(settings)

        assertEquals(CanonicalLocationSource.MANUAL_COORDINATES, context.locationSource)
        assertEquals(41.3275, context.latitude, 0.0)
        assertEquals(19.8187, context.longitude, 0.0)
        assertEquals(ZoneId.of("Europe/Tirane"), context.timezone)
        assertNull(context.regionalProfile)
    }

    @Test
    fun staleProfileFromAnotherCityIsNeverCombinedWithDatasetCoordinates() {
        val settings = LocationSettings(
            locationMode = "MANUAL",
            country = "xk",
            city = "Prishtinë",
            latitude = 42.6629,
            longitude = 21.1655,
            timezone = "Europe/Pristina",
            selectedProfileId = "sharri"
        )

        val context = CanonicalPrayerContextResolver.fromSettings(settings, prishtinaMetadata)

        assertEquals(CanonicalLocationSource.DATASET_CITY, context.locationSource)
        assertEquals(42.6631, context.latitude, 0.0)
        assertEquals(21.1656, context.longitude, 0.0)
        assertEquals("prishtina", context.resolvedProfileId)
        assertNotEquals("sharri", context.resolvedProfileId)
    }

    @Test
    fun kosovoDefaultIsNotAssignedToOutOfBoundsCoordinates() {
        val settings = LocationSettings(
            locationMode = "AUTO",
            country = "xk",
            city = "prishtine",
            latitude = 53.551,
            longitude = 9.9941,
            timezone = "Europe/Berlin",
            municipality = "Hamburg",
            locality = "Hamburg"
        )

        val context = CanonicalPrayerContextResolver.fromSettings(settings)

        assertEquals(CanonicalLocationSource.LIVE_LOCATION, context.locationSource)
        assertNull("Out-of-Kosovo coordinates must not receive KosovoDefault", context.regionalProfile)
    }

    @Test
    fun derivedProfileMustBeGeographicallyCoherent() {
        val settings = LocationSettings(
            locationMode = "MANUAL",
            country = "xk",
            city = "Prishtine",
            latitude = 43.0,
            longitude = 20.0,
            timezone = "Europe/Belgrade",
            locality = "Prishtinë"
        )

        val context = CanonicalPrayerContextResolver.fromSettings(settings)

        assertEquals(CanonicalLocationSource.MANUAL_COORDINATES, context.locationSource)
        assertNull("A Prishtina profile cannot be attached to far-away coordinates", context.regionalProfile)
    }

    private object KosovoRegionalPrayerProfileExpectations {
        const val PRISHTINA = "prishtina"
    }
}
