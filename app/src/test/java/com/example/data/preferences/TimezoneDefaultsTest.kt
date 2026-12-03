package com.example.data.preferences

import com.example.engine.CanonicalPrayerContextResolver
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.ZoneId

/**
 * P3.6C — timezone default integrity.
 *
 * Every configured timezone default must be a valid IANA zone id, and the invalid
 * "Europe/Pristina" identifier must not survive anywhere in the production defaults.
 */
class TimezoneDefaultsTest {

    @Test
    fun everyConfiguredCountryDefaultIsAValidIanaZone() {
        DEFAULT_TIMEZONE_BY_COUNTRY.forEach { (country, zone) ->
            assertTrue(
                "Default zone '$zone' for country '$country' must be a valid IANA zone id",
                isValidTimezoneId(zone)
            )
            assertEquals(ZoneId.of(zone), ZoneId.of(zone))
        }
    }

    @Test
    fun noConfiguredDefaultUsesTheInvalidPristinaIdentifier() {
        assertFalse(
            "Europe/Pristina is not a valid IANA zone id and must not be configured",
            isValidTimezoneId("Europe/Pristina")
        )

        DEFAULT_TIMEZONE_BY_COUNTRY.forEach { (country, zone) ->
            assertFalse(
                "Default zone for '$country' must not be Europe/Pristina",
                zone == "Europe/Pristina"
            )
        }

        assertFalse(
            "The fallback timezone must not be Europe/Pristina",
            FALLBACK_TIMEZONE == "Europe/Pristina"
        )
    }

    @Test
    fun validCountryZonesRemainUnchanged() {
        // Existing valid country identifiers must not change.
        assertEquals("Europe/Belgrade", defaultTimezoneFor("xk"))
        assertEquals("Europe/Belgrade", defaultTimezoneFor("rs"))
        assertEquals("Europe/Tirane", defaultTimezoneFor("al"))
        assertEquals("Europe/Skopje", defaultTimezoneFor("mk"))
        assertEquals("Europe/Podgorica", defaultTimezoneFor("me"))
        assertEquals("Europe/Berlin", defaultTimezoneFor("de"))
    }

    @Test
    fun countryLookupIsCaseAndWhitespaceTolerant() {
        assertEquals("Europe/Tirane", defaultTimezoneFor("AL"))
        assertEquals("Europe/Tirane", defaultTimezoneFor(" al "))
        assertEquals("Europe/Skopje", defaultTimezoneFor("MK"))
    }

    @Test
    fun unknownOrBlankCountriesUseTheCanonicalFallback() {
        assertEquals("Europe/Belgrade", defaultTimezoneFor("us"))
        assertEquals("Europe/Belgrade", defaultTimezoneFor(""))
        assertEquals("Europe/Belgrade", defaultTimezoneFor(null))
        assertEquals("Europe/Belgrade", defaultTimezoneFor("  "))
        assertEquals("Europe/Belgrade", FALLBACK_TIMEZONE)
    }

    @Test
    fun invalidAndBlankIdentifiersAreRejected() {
        listOf(null, "", "   ", "Europe/Pristina", "Not/AZone", "GMT+25").forEach { invalid ->
            assertFalse(
                "Identifier '$invalid' must not be accepted as a valid zone",
                isValidTimezoneId(invalid)
            )
        }
    }

    @Test
    fun validIdentifiersAreAccepted() {
        listOf(
            "Europe/Belgrade",
            "Europe/Tirane",
            "Europe/Skopje",
            "Europe/Podgorica",
            "Europe/Berlin",
            "Europe/London",
            "America/New_York"
        ).forEach { valid ->
            assertTrue(
                "Identifier '$valid' must be accepted as a valid zone",
                isValidTimezoneId(valid)
            )
        }
    }

    @Test
    fun defaultsAgreeWithTheCanonicalContextResolution() {
        // The persisted default and the canonical context must resolve to the same zone,
        // so setup defaults, saved preferences and canonical resolution never disagree.
        DEFAULT_TIMEZONE_BY_COUNTRY.forEach { (country, zone) ->
            val settings = LocationSettings(
                locationMode = "MANUAL",
                country = country,
                city = "probe",
                latitude = 42.0,
                longitude = 21.0,
                timezone = zone
            )

            val context = CanonicalPrayerContextResolver.fromSettings(settings)

            assertEquals(
                "Canonical resolution for '$country' must match the configured default",
                ZoneId.of(zone),
                context.timezone
            )
        }
    }

    @Test
    fun anInvalidPersistedValueFallsBackToTheCountryDefault() {
        // A legacy persisted "Europe/Pristina" must never reach the canonical context.
        val settings = LocationSettings(
            locationMode = "MANUAL",
            country = "xk",
            city = "prishtine",
            latitude = 42.6629,
            longitude = 21.1655,
            timezone = "Europe/Pristina"
        )

        val context = CanonicalPrayerContextResolver.fromSettings(settings)

        assertEquals(ZoneId.of("Europe/Belgrade"), context.timezone)
    }
}
