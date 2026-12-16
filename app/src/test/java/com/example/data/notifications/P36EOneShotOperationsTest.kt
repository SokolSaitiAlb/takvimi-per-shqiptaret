package com.example.data.notifications

import android.app.Application
import android.content.Context
import android.content.Intent
import androidx.datastore.preferences.core.edit
import androidx.test.core.app.ApplicationProvider
import com.example.data.preferences.dataStore
import com.example.data.preferences.locationCoordinatesDataStore
import com.example.data.repository.LocationRepository
import com.example.di.AppDependencies
import com.example.engine.EngineLocator
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * P3.6E — one-shot notification access.
 *
 * The scheduler and the broadcast receiver must never own a permanent repository or a
 * permanent collector. They use the application graph and bounded scopes.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class P36EOneShotOperationsTest {

    private lateinit var application: Application
    private lateinit var context: Context

    @Before
    fun setUp() {
        application = ApplicationProvider.getApplicationContext()
        context = application
        runBlocking {
            context.dataStore.edit { it.clear() }
        context.locationCoordinatesDataStore.edit { it.clear() }
            EngineLocator.resetForTests()
            AppDependencies.resetForTests()
            awaitCollectorCount(0)
        }
    }

    @After
    fun tearDown() {
        runBlocking {
            EngineLocator.resetForTests()
            AppDependencies.resetForTests()
            awaitCollectorCount(0)
        }
    }

    private suspend fun awaitCollectorCount(expected: Int) {
        withTimeout(10_000) {
            while (LocationRepository.activeSettingsCollectors.get() != expected) {
                delay(10)
            }
        }
    }

    @Test
    fun `repeated scheduling keeps one shared repository collector`() = runBlocking {
        val repository = AppDependencies.locationRepository(context)
        awaitCollectorCount(1)
        val startsBefore = LocationRepository.settingsCollectorStarts.get()

        val scheduler = AppNotificationScheduler(context)
        withTimeout(60_000) {
            repeat(2) {
                scheduler.scheduleTodayAlarmsSuspending()
            }
        }

        assertSame(repository, AppDependencies.locationRepository(context))
        assertEquals(startsBefore, LocationRepository.settingsCollectorStarts.get())
        assertEquals(1, LocationRepository.activeSettingsCollectors.get())
    }

    @Test
    fun `receiver scope terminates after handling an alarm`() = runBlocking {
        val repository = AppDependencies.locationRepository(context)
        awaitCollectorCount(1)

        repeat(3) {
            val receiver = NotificationPublisherReceiver()
            val intent = Intent(context, NotificationPublisherReceiver::class.java).apply {
                putExtra(
                    NotificationPublisherReceiver.EXTRA_TYPE,
                    NotificationPublisherReceiver.TYPE_PRAYER_ALERT
                )
                putExtra(NotificationPublisherReceiver.EXTRA_PRAYER_NAME, "Fajr")
                putExtra(NotificationPublisherReceiver.EXTRA_PRAYER_TIME, "05:00")
            }
            receiver.onReceive(context, intent)
        }

        withTimeout(10_000) {
            while (NotificationPublisherReceiver.activeReceiverScopes.get() != 0) {
                delay(10)
            }
        }

        assertSame(repository, AppDependencies.locationRepository(context))
        assertEquals(1, LocationRepository.activeSettingsCollectors.get())
    }
}
