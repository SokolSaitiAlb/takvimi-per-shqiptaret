package com.example.ui.components

import android.content.Intent
import android.net.Uri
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
        val decodedUri = Uri.decode(data.toString())
        assertTrue(decodedUri.contains("subject=Raportim / korrigjim i vendit: Xhamia Shembull"))
        assertTrue(decodedUri.contains("body="))
        assertTrue(decodedUri.contains("42.6629, 21.1655"))
        assertTrue(decodedUri.contains("OpenStreetMap / Overpass live"))
        assertTrue(decodedUri.contains("Korrigjimi i propozuar:"))
    }
}
