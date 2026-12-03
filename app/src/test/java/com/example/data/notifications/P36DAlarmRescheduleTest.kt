package com.example.data.notifications

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.test.core.app.ApplicationProvider
import com.example.data.models.DayPrayerTimes
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import java.time.LocalDate
import java.time.ZoneId

/**
 * P3.6D — location-transition alarm safety.
 *
 * A location change may only recreate the alarms whose trigger depends on the canonical
 * location/timezone. Daily-content and Islamic-event alarms must keep their existing
 * PendingIntents, and no duplicate request codes may be produced.
 */
@RunWith(RobolectricTestRunner::class)
class P36DAlarmRescheduleTest {

    private lateinit var context: Context
    private lateinit var alarmManager: AlarmManager
    private lateinit var scheduler: AppNotificationScheduler

    @Before
    fun setup() {
        context = ApplicationProvider.getApplicationContext()
        alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        shadowOf(alarmManager).scheduledAlarms.clear()
        scheduler = AppNotificationScheduler(context)
    }

    private fun scheduleUnrelatedContentAlarm() {
        val requestCode = AppNotificationScheduler.ALARM_REQUEST_BASE +
            AppNotificationScheduler.ALARM_CONTENT_OFFSET
        val intent = Intent(context, NotificationPublisherReceiver::class.java).apply {
            action = "com.example.ACTION_NOTIF_${NotificationPublisherReceiver.TYPE_DAILY_AYAH}_$requestCode"
        }
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        alarmManager.set(
            AlarmManager.RTC_WAKEUP,
            System.currentTimeMillis() + 3_600_000,
            pendingIntent
        )
    }

    private fun scheduledActions(): List<String> =
        shadowOf(alarmManager).scheduledAlarms.mapNotNull { alarm ->
            shadowOf(alarm.operation).savedIntent?.action
        }

    @Test
    fun `rescheduling recreates the prayer alarms for the new zone`() {
        val zone = ZoneId.of("Europe/London")
        val tomorrow = LocalDate.now(zone).plusDays(1).toString()
        val prayer = DayPrayerTimes(
            date = tomorrow,
            imsak = "04:00",
            fajr = "04:30",
            sunrise = "06:00",
            dhuhr = "13:00",
            asr = "16:30",
            maghrib = "20:00",
            isha = "21:30"
        )

        scheduler.rescheduleLocationDependentAlarms(zone, prayer)

        val actions = scheduledActions()

        (0..4).forEach { index ->
            val requestCode = AppNotificationScheduler.ALARM_REQUEST_BASE + index
            assertEquals(
                "Prayer alarm $requestCode must exist exactly once",
                1,
                actions.count { it.contains("_$requestCode") }
            )
        }
        assertTrue(
            "The daily reload alarm must be recreated in the new zone",
            actions.any { it.contains("_${AppNotificationScheduler.ALARM_REQUEST_BASE + 999}") }
        )
    }

    @Test
    fun `unrelated alarms keep their pending intents and request codes`() {
        scheduleUnrelatedContentAlarm()
        val before = scheduledActions()
        val contentAction = before.single {
            it.contains("_${AppNotificationScheduler.ALARM_REQUEST_BASE + AppNotificationScheduler.ALARM_CONTENT_OFFSET}")
        }

        val zone = ZoneId.of("Europe/London")
        val tomorrow = LocalDate.now(zone).plusDays(1).toString()
        scheduler.rescheduleLocationDependentAlarms(
            zone,
            DayPrayerTimes(date = tomorrow, fajr = "04:30", dhuhr = "13:00", asr = "16:30", maghrib = "20:00", isha = "21:30")
        )

        val after = scheduledActions()
        assertTrue(
            "A daily-content alarm must survive a location transition",
            after.contains(contentAction)
        )
        assertEquals(
            "No duplicate request codes may be created",
            after.size,
            after.distinct().size
        )
    }

    @Test
    fun `rescheduling twice does not duplicate alarms`() {
        val zone = ZoneId.of("Europe/London")
        val tomorrow = LocalDate.now(zone).plusDays(1).toString()
        val prayer = DayPrayerTimes(
            date = tomorrow,
            fajr = "04:30",
            dhuhr = "13:00",
            asr = "16:30",
            maghrib = "20:00",
            isha = "21:30"
        )

        scheduler.rescheduleLocationDependentAlarms(zone, prayer)
        val first = scheduledActions()
        scheduler.rescheduleLocationDependentAlarms(zone, prayer)
        val second = scheduledActions()

        assertEquals(first.sorted(), second.sorted())
        assertEquals(second.size, second.distinct().size)
    }
}
