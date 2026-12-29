package com.example

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.v2.createComposeRule
import com.example.data.preferences.LocationSettings
import com.example.ui.components.PrayerMethodologyTransparencySection
import com.example.ui.theme.TakvimiTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "sq")
class PrayerMethodologyTransparencyUiSqTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private val location = LocationSettings(
        locationMode = "MANUAL", country = "xk", city = "prishtine",
        latitude = 42.6629, longitude = 21.1655, timezone = "Europe/Belgrade",
        selectedProfileId = "prishtina"
    )

    @Test
    fun rendersAlbanianStrings() {
        composeTestRule.setContent {
            TakvimiTheme {
                PrayerMethodologyTransparencySection(
                    method = "Regional Reference (Kosova)", asrMadhab = "Hanafi",
                    highLatitudeRule = "Middle of the night", locationSettings = location
                )
            }
        }
        composeTestRule.onNodeWithText("Metodologjia e llogaritjes së namazit").assertExists()
        composeTestRule.onNodeWithText("Metoda aktuale").assertExists()
        composeTestRule.onNodeWithText("APROKSIMIM (JO ZYRTARE)").assertExists()
        composeTestRule.onNodeWithText("Burimet dhe provenienca").assertExists()
        composeTestRule.onNodeWithText("Burimet dhe metodologjia e orareve të namazit").assertExists()
        composeTestRule.onNodeWithText("Llogaritja astronomike").assertExists()
        composeTestRule.onNodeWithText("Orari zyrtar KMSH").assertExists()
        composeTestRule.onNodeWithText("Integrimi teknik në përgatitje").assertExists()
        composeTestRule.onNodeWithText("Nuk ka sinkronizim aktiv").assertExists()
    }
}