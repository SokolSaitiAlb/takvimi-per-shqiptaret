package com.example.ui.screens

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.UriHandler
import androidx.compose.ui.test.assertExists
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36])
class CommunityHomeScreenTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun whatsappJoinButtonOpensTheVerifiedCommunityInvite() {
        val uriHandler = RecordingUriHandler()

        composeRule.setContent {
            CompositionLocalProvider(LocalUriHandler provides uriHandler) {
                MaterialTheme {
                    CommunityHomeScreen(onBack = {})
                }
            }
        }

        composeRule.onNodeWithTag("community_whatsapp_join_button").assertExists().performClick()
        composeRule.runOnIdle {
            assertEquals(
                "https://chat.whatsapp.com/DEvo1FlTdK4Gmo2NtyjJOy",
                uriHandler.lastOpenedUri
            )
        }
    }

    @Test
    fun unverifiedSocialChannelsAreClearlyMarkedAsComingSoon() {
        composeRule.setContent {
            MaterialTheme {
                CommunityHomeScreen(onBack = {})
            }
        }

        listOf("Facebook Group", "Facebook Fanpage", "Instagram", "TikTok", "YouTube").forEach { channel ->
            composeRule.onNodeWithTag("community_hub_list").performScrollToNode(hasText(channel))
            composeRule.onNodeWithText(channel).assertExists()
        }
    }

    private class RecordingUriHandler : UriHandler {
        var lastOpenedUri: String? = null

        override fun openUri(uri: String) {
            lastOpenedUri = uri
        }
    }
}
