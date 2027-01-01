package com.example.ui.components

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class CommunityHubTest {

    private val channels = defaultCommunityChannels(
        whatsappTitle = "WhatsApp",
        whatsappDescription = "Grupi ynë i komunitetit",
        facebookGroupTitle = "Grupi në Facebook",
        facebookGroupDescription = "Diskutime dhe bashkëbisedime",
        facebookPageTitle = "Faqja jonë në Facebook",
        facebookPageDescription = "Lajme dhe njoftime",
        instagramTitle = "Instagram",
        instagramDescription = "Përmbajtje dhe njoftime",
        tiktokTitle = "TikTok",
        tiktokDescription = "Video dhe përmbajtje të shkurtra",
        youtubeTitle = "YouTube",
        youtubeDescription = "Video, udhëzime dhe përmbajtje edukative",
        comingSoon = "Së shpejti",
        active = "Aktiv"
    )

    @Test
    fun whatsappIsActiveWithExactUrl() {
        val whatsapp = channels.first { it.id == "whatsapp" }
        assertTrue(whatsapp.enabled)
        assertEquals("https://chat.whatsapp.com/DEvo1FlTdK4Gmo2NtyjJOy", whatsapp.url)
        assertEquals("Aktiv", whatsapp.status)
    }

    @Test
    fun facebookPageIsActiveWithExactUrl() {
        val facebookPage = channels.first { it.id == "facebook_page" }
        assertTrue(facebookPage.enabled)
        assertEquals("https://www.facebook.com/profile.php?id=61597982642594", facebookPage.url)
        assertEquals("Aktiv", facebookPage.status)
    }

    @Test
    fun otherFourChannelsDisabledWithNullUrls() {
        val others = channels.filter { it.id != "whatsapp" && it.id != "facebook_page" }
        assertEquals(4, others.size)
        others.forEach { ch ->
            assertFalse(ch.enabled)
            assertNull(ch.url)
            assertEquals("Së shpejti", ch.status)
        }
    }

    @Test
    fun exactlySixChannels() {
        assertEquals(6, channels.size)
    }

    @Test
    fun openCommunityUrlDoesNotCrash() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        openCommunityUrl(context, "https://chat.whatsapp.com/DEvo1FlTdK4Gmo2NtyjJOy")
        // No exception expected.
    }
}
