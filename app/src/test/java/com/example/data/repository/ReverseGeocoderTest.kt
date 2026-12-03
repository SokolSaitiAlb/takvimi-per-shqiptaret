package com.example.data.repository

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class ReverseGeocoderTest {

    private lateinit var context: Context
    private lateinit var reverseGeocoder: ReverseGeocoder

    @Before
    fun setup() {
        context = ApplicationProvider.getApplicationContext()
        reverseGeocoder = ReverseGeocoder(context)
    }

    @Test
    fun `a geocoder failure never invents a country or city`() = runBlocking {
        // Robolectric's Geocoder throws an exception or returns empty by default.
        // P3.6D: the caller keeps the real GPS coordinates, so the geocoder must not
        // fabricate Kosovo/Prishtina for a position it could not identify.
        val resolved = reverseGeocoder.reverseGeocode(0.0, 0.0)

        assertEquals("", resolved.countryCode)
        assertEquals(ReverseGeocoder.LIVE_POSITION_LABEL, resolved.cityCode)
        assertFalse("An incomplete address must be reported as unresolved", resolved.isResolved)
    }
}
