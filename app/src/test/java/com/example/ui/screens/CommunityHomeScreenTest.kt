package com.example.ui.screens

import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertExists
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.performScrollToNode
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
    @Test
    fun facebookFanpageIsDisplayedAndOpensTheVerifiedUrl() {
        var openedUrl: String? = null
        composeRule.setContent {
            MaterialTheme {
                CommunityHomeScreen(
                    onBack = {},
                    onNavigateToQuran = {},
                    onNavigateToHadith = {},
                    onNavigateToChallenges = {},
                    onOpenCommunityUrl = { openedUrl = it }
                )
            }
        }

        composeRule.onNodeWithTag("community_tab_content").performScrollToNode(hasTestTag("community_channel_facebook_page"))
        composeRule.onNodeWithTag("community_channel_facebook_page").assertIsDisplayed().performClick()
        composeRule.runOnIdle {
            assertEquals("https://www.facebook.com/profile.php?id=61597982642594", openedUrl)
        }
    }

    @Test
    fun disabledSocialChannelsDoNotOpenExternalUrls() {
        var openCount = 0
        composeRule.setContent {
            MaterialTheme {
                CommunityHomeScreen(
                    onBack = {},
                    onNavigateToQuran = {},
                    onNavigateToHadith = {},
                    onNavigateToChallenges = {},
                    onOpenCommunityUrl = { openCount++ }
                )
            }
        }

        composeRule.onNodeWithTag("community_channel_facebook_group").assertExists()
        composeRule.onNodeWithTag("community_channel_instagram").assertExists()
        composeRule.onNodeWithTag("community_channel_tiktok").assertExists()
        composeRule.onNodeWithTag("community_channel_youtube").assertExists()
        composeRule.runOnIdle { assertEquals(0, openCount) }
    }

}
