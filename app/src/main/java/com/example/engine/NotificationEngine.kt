package com.example.engine

import android.content.Context
import com.example.data.models.DayPrayerTimes
import com.example.data.notifications.AppNotificationScheduler
import java.time.ZoneId

class NotificationEngine(private val context: Context) {

    private val appScheduler = AppNotificationScheduler(context)

    suspend fun scheduleAllNotifications() {
        // Delegates to existing logic that schedules Adhan, Reminders, etc.
        appScheduler.scheduleTodayAlarmsSuspending()
    }

    /**
     * Recreates only the alarms that depend on the canonical location/timezone after a
     * location transition. Unrelated alarms (daily content, Islamic events) keep their
     * existing PendingIntents and request codes.
     */
    fun rescheduleLocationDependentAlarms(zoneId: ZoneId, todayPrayer: DayPrayerTimes?) {
        appScheduler.rescheduleLocationDependentAlarms(zoneId, todayPrayer)
    }

    fun cancelAllNotifications() {
        appScheduler.cancelAllAlarms()
    }
}
