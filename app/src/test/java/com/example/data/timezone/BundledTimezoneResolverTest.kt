package com.example.data.timezone

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.time.ZoneId

/**
 * P3.6D — offline coordinate-to-IANA timezone resolver.
 *
 * The expected zones below are the values produced by the bundled timezone
 * boundary data itself, not invented constants.
 */
@RunWith(RobolectricTestRunner::class)
class BundledTimezoneResolverTest {

    private lateinit var context: Context
    private lateinit var resolver: BundledTimezoneResolver

    @Before
    fun setup() {
        context = ApplicationProvider.getApplicationContext()
        resolver = BundledTimezoneResolver(context)
    }

    private fun resolve(latitude: Double, longitude: Double): ZoneId? =
        resolver.resolve(latitude, longitude)

    // =======================================
    // Home region
    // =======================================

    @Test
    fun kosovoCoordinatesResolveToBelgrade() {
        assertEquals(ZoneId.of("Europe/Belgrade"), resolve(42.6629, 21.1655))
        assertEquals(ZoneId.of("Europe/Belgrade"), resolve(42.8913, 20.8707))
        assertEquals(ZoneId.of("Europe/Belgrade"), resolve(42.2139, 20.7397))
        assertEquals(ZoneId.of("Europe/Belgrade"), resolve(42.3803, 20.4308))
    }

    @Test
    fun albaniaCoordinatesResolveToTirane() {
        assertEquals(ZoneId.of("Europe/Tirane"), resolve(41.3275, 19.8189))
        assertEquals(ZoneId.of("Europe/Tirane"), resolve(40.4781, 19.4986))
    }

    @Test
    fun northMacedoniaCoordinatesResolveToSkopje() {
        assertEquals(ZoneId.of("Europe/Skopje"), resolve(41.9981, 21.4254))
        assertEquals(ZoneId.of("Europe/Skopje"), resolve(42.0106, 20.9714))
    }

    @Test
    fun montenegroCoordinatesResolveToPodgorica() {
        assertEquals(ZoneId.of("Europe/Podgorica"), resolve(42.4411, 19.2636))
    }

    @Test
    fun preshevaCoordinatesResolveToBelgrade() {
        // Presheva is in Serbia, which shares the Belgrade civil zone.
        assertEquals(ZoneId.of("Europe/Belgrade"), resolve(42.3067, 21.6500))
    }

    // =======================================
    // Diaspora
    // =======================================

    @Test
    fun germanDiasporaCoordinatesResolveToBerlin() {
        assertEquals(ZoneId.of("Europe/Berlin"), resolve(53.5511, 9.9937))
        assertEquals(ZoneId.of("Europe/Berlin"), resolve(52.5200, 13.4050))
        assertEquals(ZoneId.of("Europe/Berlin"), resolve(48.1351, 11.5820))
    }

    @Test
    fun britishDiasporaCoordinatesResolveToLondon() {
        assertEquals(ZoneId.of("Europe/London"), resolve(51.5074, -0.1278))
        assertEquals(ZoneId.of("Europe/London"), resolve(53.4808, -2.2426))
    }

    @Test
    fun furtherDiasporaCoordinatesResolveToTheirOwnZones() {
        assertEquals(ZoneId.of("America/New_York"), resolve(40.7128, -74.0060))
        assertEquals(ZoneId.of("America/Chicago"), resolve(41.8781, -87.6298))
        assertEquals(ZoneId.of("America/Los_Angeles"), resolve(34.0522, -118.2437))
        assertEquals(ZoneId.of("Europe/Zurich"), resolve(47.3769, 8.5417))
        assertEquals(ZoneId.of("Europe/Vienna"), resolve(48.2082, 16.3738))
        assertEquals(ZoneId.of("Europe/Athens"), resolve(37.9838, 23.7275))
    }

    // =======================================
    // Invalid input and unresolvable positions
    // =======================================

    @Test
    fun invalidCoordinatesReturnNull() {
        assertNull(resolve(Double.NaN, 21.1655))
        assertNull(resolve(42.6629, Double.NaN))
        assertNull(resolve(Double.POSITIVE_INFINITY, 21.1655))
        assertNull(resolve(42.6629, Double.NEGATIVE_INFINITY))
        assertNull(resolve(91.0, 21.1655))
        assertNull(resolve(-91.0, 21.1655))
        assertNull(resolve(42.6629, 181.0))
        assertNull(resolve(42.6629, -181.0))
    }

    @Test
    fun openSeaPositionIsUnresolvable() {
        // The bundled data contains land boundaries only, so an open sea position in
        // the middle of the Atlantic or the Pacific cannot be resolved and must not
        // be guessed.
        assertNull(resolve(30.0, -40.0))
        assertNull(resolve(0.0, -140.0))
        assertNull(resolve(-40.0, 60.0))
        assertNull(resolve(0.0, 0.0))
    }

    @Test
    fun coordinateExtremesFollowTheBundledData() {
        // The North Pole is Arctic Ocean and has no zone. The South Pole lies on the
        // Antarctic land polygon, so the bundled data assigns it a real IANA zone.
        assertNull(resolve(90.0, 180.0))
        assertNull(resolve(90.0, -180.0))

        // +180° and -180° are the same meridian and must resolve identically even
        // though the source polygons are split at the antimeridian.
        val southPoleEast = resolve(-90.0, 180.0)
        val southPoleWest = resolve(-90.0, -180.0)
        assertEquals(ZoneId.of("Antarctica/McMurdo"), southPoleWest)
        assertEquals(southPoleWest, southPoleEast)
    }

    @Test
    fun resolutionNeverFallsBackToACountryCode() {
        // Two positions in the same country can carry different zones; the resolver
        // must follow the coordinate, never the country.
        val newYork = resolve(40.7128, -74.0060)
        val losAngeles = resolve(34.0522, -118.2437)
        assertEquals(ZoneId.of("America/New_York"), newYork)
        assertEquals(ZoneId.of("America/Los_Angeles"), losAngeles)
        assertTrue(newYork != losAngeles)
    }

    @Test
    fun everyResolvedZoneIsAValidIanaIdentifier() {
        val samples = listOf(
            42.6629 to 21.1655,
            41.3275 to 19.8189,
            53.5511 to 9.9937,
            51.5074 to -0.1278,
            40.7128 to -74.0060,
            35.6762 to 139.6503,
            -33.8688 to 151.2093,
            19.0760 to 72.8777
        )
        samples.forEach { (latitude, longitude) ->
            val zone = resolve(latitude, longitude)
            assertNotNull("Expected a zone for $latitude,$longitude", zone)
            assertNotNull(ZoneId.of(zone!!.id))
        }
    }

    @Test
    fun theSameCoordinateAlwaysResolvesToTheSameZone() {
        val first = resolve(42.6629, 21.1655)
        val second = resolve(42.6629, 21.1655)
        assertEquals(first, second)
    }
}
