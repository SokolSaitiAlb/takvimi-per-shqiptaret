package com.example.ui.components

import android.content.Intent
import com.example.data.repositories.OsmPlace
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class PlaceReportIntentTest {
    @Test
    fun createsUserInitiatedEmailWithPlaceDetailsAndNoAutomaticSubmission() {
        val place = OsmPlace(
            id = "node/123",
            name = "Xhamia Shembull",
            city = "Prishtinë",
            municipality = "Prishtinë",
            latitude = 42.6629,
            longitude = 21.1655,
            address = "Rruga Shembull",
            category = "Halal Restaurant",
            isOffline = false
        )

        val intent = createPlaceReportIntent(place)
        val data = intent.data

        assertEquals(Intent.ACTION_SENDTO, intent.action)
        assertNotNull(data)
        assertEquals("mailto", data!!.scheme)
        assertEquals(
            "takvimipershqiptaret@gmail.com",
            data.schemeSpecificPart.substringBefore("?")
        )
        assertEquals(
            "Raportim / korrigjim i vendit: Xhamia Shembull",
            data.getQueryParameter("subject")
        )
        val body = data.getQueryParameter("body").orEmpty()
        assertTrue(body.contains("42.6629, 21.1655"))
        assertTrue(body.contains("OpenStreetMap / Overpass live"))
        assertTrue(body.contains("Korrigjimi i propozuar:"))
    }
}
