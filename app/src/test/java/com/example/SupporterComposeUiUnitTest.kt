package com.example

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.v2.createComposeRule
import com.albkestrel.takvimi_per_shqiptaret.SupporterOnboardingScreen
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
class SupporterComposeUiUnitTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    /**
     * Test: Screen renders all primary components (header, title, plans, actions).
     */
    @Test
    fun testScreenRenders() {
        composeTestRule.setContent {
            TakvimiTheme {
                SupporterOnboardingScreen(onContinueClicked = {})
            }
        }

        composeTestRule.onNodeWithTag("supporter_onboarding_screen").assertExists()
        composeTestRule.onNodeWithTag("supporter_screen_title").assertExists()
        composeTestRule.onNodeWithTag("supporter_screen_subtitle").assertExists()
        composeTestRule.onNodeWithTag("supporter_screen_description").assertExists()
        composeTestRule.onNodeWithTag("supporter_monthly_card").assertExists()
        composeTestRule.onNodeWithTag("supporter_yearly_card").assertExists()
        composeTestRule.onNodeWithTag("supporter_purchase_button").assertExists()
        composeTestRule.onNodeWithTag("supporter_restore_button").assertExists()
    }

    /**
     * Test: Monthly plan selectable.
     */
    @Test
    fun testMonthlyPlanSelectable() {
        composeTestRule.setContent {
            TakvimiTheme {
                SupporterOnboardingScreen(onContinueClicked = {})
            }
        }

        val monthlyCard = composeTestRule.onNodeWithTag("supporter_monthly_card")
        monthlyCard.assertExists()
        monthlyCard.performScrollTo()
        monthlyCard.performClick()
    }

    /**
     * Test: Yearly plan selectable.
     */
    @Test
    fun testYearlyPlanSelectable() {
        composeTestRule.setContent {
            TakvimiTheme {
                SupporterOnboardingScreen(onContinueClicked = {})
            }
        }

        val yearlyCard = composeTestRule.onNodeWithTag("supporter_yearly_card")
        yearlyCard.assertExists()
        yearlyCard.performScrollTo()
        yearlyCard.performClick()
    }

    /**
     * Test: Skip button navigates safely.
     */
    @Test
    fun testSkipButtonNavigatesSafely() {
        var navigated = false
        composeTestRule.setContent {
            TakvimiTheme {
                SupporterOnboardingScreen(onContinueClicked = { navigated = true })
            }
        }

        composeTestRule.onNodeWithTag("supporter_skip_button").performClick()
        composeTestRule.waitForIdle()
        assertTrue("Skip button must trigger continuation callback", navigated)
    }

    /**
     * Test: Close button navigates safely.
     */
    @Test
    fun testCloseButtonNavigatesSafely() {
        var navigated = false
        composeTestRule.setContent {
            TakvimiTheme {
                SupporterOnboardingScreen(onContinueClicked = { navigated = true })
            }
        }

        composeTestRule.onNodeWithTag("supporter_close_button").performClick()
        composeTestRule.waitForIdle()
        assertTrue("Close button must trigger continuation callback", navigated)
    }
}
