package com.example.ui.components

import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import com.example.data.cache.NearestMosqueSnapshot
import com.example.data.models.DailyPrayerState
import com.example.ui.viewmodels.AkshamiQuickUiState
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import androidx.test.ext.junit.runners.AndroidJUnit4

@RunWith(AndroidJUnit4::class)
class AkshamiQuickSheetTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun cachedMosqueAndPersonalTrackerAreVisibleOnSheetOpen() {
        val now = System.currentTimeMillis()
        val cachedMosque = NearestMosqueSnapshot(
            mosqueId = "ks_test_01",
            mosqueName = "Xhamia Test",
            mosqueLatitude = 42.66,
            mosqueLongitude = 21.16,
            userLatitude = 42.661,
            userLongitude = 21.161,
            distanceMeters = 140,
            locationAccuracyMeters = 18f,
            locationTimestampMillis = now,
            calculatedAtMillis = now
        )

        composeRule.setContent {
            MaterialTheme {
                AkshamiQuickSheet(
                    uiState = AkshamiQuickUiState(nearestMosque = cachedMosque),
                    countdownText = "12 min",
                    personalTrackerState = DailyPrayerState(),
                    onPrayerNodeClick = {},
                    onViewTrackerClick = {},
                    onRefreshLocation = {},
                    onNavigate = {},
                    onDismiss = {}
                )
            }
        }

        composeRule.onNodeWithText("KOHA PËR AKSHAMI").assertIsDisplayed()
        composeRule.onNodeWithText("12 min").assertIsDisplayed()
        composeRule.onNodeWithText("Xhamia Test").assertIsDisplayed()
        composeRule.onNodeWithText("Navigo në këmbë").assertIsDisplayed()
        composeRule.onNodeWithText("Personal Tracker").assertIsDisplayed()
    }
}
