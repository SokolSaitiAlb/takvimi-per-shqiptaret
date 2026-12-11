package com.example.shortcuts

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class AppShortcutManagerTest {
    @Test
    fun shortcutsTargetExistingNavigationDestinations() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val shortcuts = AppShortcutManager.buildShortcuts(context)

        assertEquals(
            listOf("prayer_times", "quran", "qibla", "dhikr"),
            shortcuts.map { it.id }
        )
        assertEquals(
            listOf("HomeRoute", "QuranRoute", "BusullaRoute", "DhikrRoute"),
            shortcuts.map { it.intent.getStringExtra("destination") }
        )
        assertTrue(shortcuts.all { it.intent.component?.className == "com.example.MainActivity" })
    }
}
