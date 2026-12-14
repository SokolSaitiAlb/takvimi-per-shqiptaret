package com.example.ui.screens

import android.content.Context
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ApplicationProvider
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
class AboutUsScreenTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun officialEmailDisplayedAndCopyWorks() {
        composeRule.setContent {
            MaterialTheme {
                AboutUsScreen(onBack = {})
            }
        }

        composeRule.onNodeWithText("takvimipershqiptaret@gmail.com").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Kopjo emailin").performScrollTo().performClick()
        composeRule.runOnIdle {
            val context = ApplicationProvider.getApplicationContext<Context>()
            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
            assertEquals("takvimipershqiptaret@gmail.com", clipboard.primaryClip?.getItemAt(0)?.text.toString())
        }
    }
}
