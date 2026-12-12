package com.example.ui.screens

import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34])
class CommunityHomeScreenTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun allCommunityTabsRespondToTap() {
        composeRule.setContent {
            MaterialTheme {
                CommunityHomeScreen(
                    onBack = {},
                    onNavigateToQuran = {},
                    onNavigateToHadith = {},
                    onNavigateToChallenges = {}
                )
            }
        }

        (0..3).forEach { index ->
            composeRule.onNodeWithTag("community_tab_$index").performClick()
            composeRule.onNodeWithTag("community_tab_content").assertIsDisplayed()
        }
    }

    @Test
    fun contentActionsNavigateToExistingDestinations() {
        var quranCalls = 0
        var hadithCalls = 0
        var challengeCalls = 0

        composeRule.setContent {
            MaterialTheme {
                CommunityHomeScreen(
                    onBack = {},
                    onNavigateToQuran = { quranCalls++ },
                    onNavigateToHadith = { hadithCalls++ },
                    onNavigateToChallenges = { challengeCalls++ }
                )
            }
        }

        composeRule.onNodeWithTag("community_tab_1").performClick()
        composeRule.onNodeWithTag("community_open_quran").performClick()
        composeRule.onNodeWithTag("community_tab_2").performClick()
        composeRule.onNodeWithTag("community_open_hadith").performClick()
        composeRule.onNodeWithTag("community_tab_3").performClick()
        composeRule.onNodeWithTag("community_open_challenges").performClick()

        composeRule.runOnIdle {
            assertEquals(1, quranCalls)
            assertEquals(1, hadithCalls)
            assertEquals(1, challengeCalls)
        }
    }
}
