package com.example

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.v2.createComposeRule
import com.example.data.preferences.LocationSettings
import com.example.engine.PrayerCalculationProfile
import com.example.ui.components.PrayerMethodologyTransparencySection
import com.example.ui.theme.TakvimiTheme
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34])
class PrayerMethodologyTransparencyUiTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private val location = LocationSettings(
        locationMode = "MANUAL", country = "xk", city = "prishtine",
        latitude = 42.6629, longitude = 21.1655, timezone = "Europe/Belgrade",
        selectedProfileId = "prishtina"
    )

    private fun render(method: String = "Regional Reference (Kosova)", asr: String = "Hanafi", highLat: String = "Middle of the night", loc: LocationSettings = location) {
        composeTestRule.setContent {
            TakvimiTheme {
                PrayerMethodologyTransparencySection(
                    method = method, asrMadhab = asr, highLatitudeRule = highLat, locationSettings = loc
                )
            }
        }
    }

    @Test
    fun rendersActiveMethod() {
        render()
        composeTestRule.onNodeWithTag("methodology_active_method_value").assertTextEquals("Regional Reference (Kosova)")
    }

    @Test
    fun showsApproximationStatus() {
        render()
        composeTestRule.onNodeWithTag("methodology_verification_status_value").assertTextEquals("APPROXIMATION (NOT OFFICIAL)")
        composeTestRule.onNodeWithTag("methodology_approximation_disclaimer").assertExists()
    }

    @Test
    fun showsDynamicFajrAndIsha() {
        render()
        composeTestRule.onNodeWithTag("methodology_param_fajr_value").assertTextEquals("18.0°")
        composeTestRule.onNodeWithTag("methodology_param_isha_value").assertTextEquals("16.5°")
    }

    @Test
    fun showsDynamicFajrIshaForMwl() {
        render(method = "Muslim World League (MWL)")
        composeTestRule.onNodeWithTag("methodology_param_fajr_value").assertTextEquals("18.0°")
        composeTestRule.onNodeWithTag("methodology_param_isha_value").assertTextEquals("17.0°")
    }

    @Test
    fun showsDynamicAsr() {
        render(asr = "Standard (Shafi, Maliki, Hanbali)")
        composeTestRule.onNodeWithTag("methodology_param_asr_value").assertTextEquals("Standard (Shafi, Maliki, Hanbali)")
    }

    @Test
    fun showsDynamicImsakOffset() {
        render()
        composeTestRule.onNodeWithTag("methodology_param_imsak_value").assertTextEquals("10 minutes (app convention; BIK documents 20 minutes)")
    }

    @Test
    fun showsHighLatitudeRule() {
        render(highLat = "Seventh of the night")
        composeTestRule.onNodeWithTag("methodology_param_highlat_value").assertTextEquals("Seventh of the night")
    }

    @Test
    fun showsLocationAndTimezone() {
        render()
        composeTestRule.onNodeWithTag("methodology_location_mode_value").assertTextEquals("Manual")
        composeTestRule.onNodeWithTag("methodology_location_place_value").assertTextEquals("XK • Prishtine")
        composeTestRule.onNodeWithTag("methodology_location_coords_value").assertTextEquals("42.6629, 21.1655")
        composeTestRule.onNodeWithTag("methodology_location_timezone_value").assertTextEquals("Europe/Belgrade")
    }

    @Test
    fun rendersWithUnavailableLocationWithoutCrash() {
        render(loc = LocationSettings(locationMode = "MANUAL", country = "", city = "", latitude = Double.NaN, longitude = Double.NaN, timezone = "Europe/Belgrade"))
        composeTestRule.onNodeWithTag("methodology_location_card").assertExists()
    }

    @Test
    fun rendersPrayerExplanations() {
        render()
        composeTestRule.onNodeWithTag("methodology_prayers_card").assertExists()
        composeTestRule.onNodeWithText("Imsak").assertExists()
        composeTestRule.onNodeWithText("Fajr (Dawn)").assertExists()
    }

    @Test
    fun rendersSourcesCard() {
        render()
        composeTestRule.onNodeWithTag("methodology_sources_card").assertExists()
        composeTestRule.onNodeWithTag("methodology_source_adhan").assertExists()
        composeTestRule.onNodeWithTag("methodology_source_bik").assertExists()
    }

    @Test
    fun doesNotContainAcceptAction() {
        render()
        // The section is read-only: no accept/reject/defer buttons.
        composeTestRule.onAllNodesWithTag("regional_proposal_accept").assertCountEquals(0)
        composeTestRule.onAllNodesWithTag("regional_proposal_reject").assertCountEquals(0)
    }

    @Test
    fun showsKmsHSourceAndHonestPendingSyncState() {
        render()
        composeTestRule.onNodeWithTag("methodology_kmsh_card").assertExists()
        composeTestRule.onNodeWithText("Official KMSH timetable").assertExists()
        composeTestRule.onNodeWithTag("methodology_kmsh_status").assertTextEquals("Technical integration in preparation")
        composeTestRule.onNodeWithText("No active synchronization").assertExists()
    }

    @Test
    fun profileFactoryMatchesMethod() {
        val p = PrayerCalculationProfile.fromSettingsName("Regional Reference (Kosova)")
        assertTrue(p.fajrAngle == 18.0 && p.ishaAngle == 16.5)
    }
}
