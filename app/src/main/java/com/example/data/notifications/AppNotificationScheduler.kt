package com.example.data.notifications

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import android.util.Log
import com.example.data.models.DayPrayerTimes
import com.example.data.hijri.HijriConverter
import com.example.di.AppDependencies
import com.example.engine.EngineLocator
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoField
import java.util.*

class AppNotificationScheduler(private val context: Context) {

    private val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
    private val settings = NotificationSettingsManager(context)

    companion object {
        const val ALARM_REQUEST_BASE = 8000
        const val ALARM_PRAYER_OFFSET = 10
        const val ALARM_CONTENT_OFFSET = 100
        const val ALARM_EVENT_OFFSET = 300

        private const val TAG = "AppNotificationScheduler"

        /**
         * Serializes scheduling runs. Fire-and-forget callers (UI toggles, receivers)
         * can start a run while another is still in flight; the mutex guarantees that
         * one complete cancel/schedule pass wins instead of interleaving two of them.
         */
        private val schedulingMutex = Mutex()
    }

    /**
     * Fire-and-forget entry point kept for existing UI call sites. The work runs on the
     * application-owned scope, never on the caller's thread (which is often the main
     * thread), and never creates a repository or a settings collector of its own.
     */
    fun scheduleTodayAlarms() {
        val appContext = context.applicationContext
        AppDependencies.graph(appContext).applicationScope.launch {
            try {
                scheduleTodayAlarmsSuspending()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Unable to schedule today's notifications", e)
            }
        }
    }

    /**
     * Suspending entry point for receivers, tests and other one-shot callers. Uses the
     * shared application-level repository and waits (bounded) for its settings before
     * reading the canonical zone, so no fallback location is fabricated.
     */
    suspend fun scheduleTodayAlarmsSuspending() {
        schedulingMutex.withLock {
            withContext(Dispatchers.IO) {
                cancelAllAlarms() // Clear past pending intents

                val locationRepository = AppDependencies.locationRepository(context)
                locationRepository.awaitInitialized()
                if (!locationRepository.isReady) {
                    Log.w(TAG, "Location not ready; skipping scheduling")
                    return@withContext
                }

                // Batch 6: durable registration intent (write-ahead).
                val journalRepo = com.example.data.repository.SchedulerJournalRepository(context)
                val occurrenceKey = "schedule:today:${java.time.LocalDate.now(locationRepository.locationSettings.value.let { java.time.ZoneId.of(it.timezone) })}"
                val now = System.currentTimeMillis()
                journalRepo.recordJournalEntry(
                    com.example.data.database.SchedulerJournalEntry(
                        eventId = "daily-schedule",
                        occurrenceKey = occurrenceKey,
                        registrationState = "INTENT_WRITTEN",
                        deliveryOutcome = "NEVER_ATTEMPTED",
                        deliveryEligibility = "ELIGIBLE",
                        fireObservation = "NOT_OBSERVED",
                        retryStatus = "NONE",
                        idempotencyKey = "intent:$occurrenceKey",
                        createdAt = now,
                        updatedAt = now
                    )
                )
                // Persist SET_CALL_MAY_HAVE_STARTED before invoking set*.
                journalRepo.getJournalEntry(occurrenceKey)?.let { existing ->
                    journalRepo.updateJournalEntry(existing.copy(registrationState = "SET_CALL_MAY_HAVE_STARTED", updatedAt = System.currentTimeMillis()))
                }

                // 1. Fetch today's authoritative prayer times from PrayerEngine using location timezone
                val prayerEngine = EngineLocator.getPrayerEngine(context)
                val zoneId = prayerEngine.getEffectiveZoneId()
                val todayLocalDate = LocalDate.now(zoneId)
                val todayStr = todayLocalDate.format(DateTimeFormatter.ofPattern("yyyy-MM-dd"))

                val todayPrayer = try {
                    prayerEngine.getPrayerTimesForDate(todayLocalDate)
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    Log.e(TAG, "Unable to load prayer times for $todayStr", e)
                    null
                }

                if (todayPrayer != null) {
                    schedulePrayerAlarms(todayPrayer)
                    scheduleRamadanAlarmsIfApplicable(todayLocalDate, todayPrayer)
                }

                // 2. Schedule Daily Content alarms (Ayah, Hadith, Dhikr)
                scheduleDailyContentAlarms()

                // 3. Schedule Friday experienced reminders
                scheduleFridayAlarms(zoneId)

                // 4. Schedule upcoming Islamic events reminders (Mawlid, Eid, Ashura, Ramadan, etc.)
                scheduleIslamicEventsAlarms(locationRepository)

                // 5. Schedule next day's reload alarm (exactly at 01:00 AM in location timezone)
                scheduleMidnightReload()

                // Batch 6: durable registration confirmation (best-effort).
                journalRepo.getJournalEntry(occurrenceKey)?.let { existing ->
                    journalRepo.updateJournalEntry(existing.copy(registrationState = "REGISTRATION_RECORDED", updatedAt = System.currentTimeMillis()))
                }
            }
        }
    }

    /**
     * Recreates only the alarms whose trigger depends on the canonical location and
     * timezone: prayer alerts, Ramadan suhoor/iftar, the Friday reminder and the daily
     * reload. Daily-content and Islamic-event alarms keep their existing PendingIntents
     * and request codes.
     */
    fun rescheduleLocationDependentAlarms(zoneId: ZoneId, todayPrayer: DayPrayerTimes?) {
        cancelLocationDependentAlarms()
        if (todayPrayer != null) {
            schedulePrayerAlarms(todayPrayer, zoneId)
            scheduleRamadanAlarmsIfApplicable(LocalDate.now(zoneId), todayPrayer, zoneId)
        }
        scheduleFridayAlarms(zoneId)
        scheduleMidnightReload(zoneId)
    }

    private fun cancelLocationDependentAlarms() {
        for (index in 0..4) {
            cancelAlarm(ALARM_REQUEST_BASE + index, NotificationPublisherReceiver.TYPE_PRAYER_ALERT)
        }
        cancelAlarm(ALARM_REQUEST_BASE + 20, NotificationPublisherReceiver.TYPE_RAMADAN_SUHOOR)
        cancelAlarm(ALARM_REQUEST_BASE + 21, NotificationPublisherReceiver.TYPE_RAMADAN_IFTAR)
        cancelAlarm(ALARM_REQUEST_BASE + 80, NotificationPublisherReceiver.TYPE_FRIDAY)
        cancelAlarm(ALARM_REQUEST_BASE + 999, NotificationPublisherReceiver.TYPE_RELOAD_DAILY_ALARM)
    }

    private fun cancelAlarm(requestCode: Int, type: String) {
        val intent = Intent(context, NotificationPublisherReceiver::class.java).apply {
            action = "com.example.ACTION_NOTIF_${type}_$requestCode"
        }
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        ) ?: return
        alarmManager.cancel(pendingIntent)
        pendingIntent.cancel()
    }

    private fun schedulePrayerAlarms(prayerTimes: DayPrayerTimes, zoneId: ZoneId? = null) {
        val prayerConfig = settings.getConfig(NotificationSettingsManager.TYPE_PRAYER)
        if (!prayerConfig.enabled) return

        val prayers = listOf(
            "Fajr" to prayerTimes.fajr,
            "Dhuhr" to prayerTimes.dhuhr,
            "Asr" to prayerTimes.asr,
            "Maghrib" to prayerTimes.maghrib,
            "Isha" to prayerTimes.isha
        )

        prayers.forEachIndexed { index, (name, time) ->
            if (settings.isPrayerEnabled(name)) {
                val epoch = getTargetEpochTime(prayerTimes.date, time, zoneId) ?: return@forEachIndexed
                if (epoch > System.currentTimeMillis()) {
                    setAlarm(
                        triggerAtMs = epoch,
                        requestCode = ALARM_REQUEST_BASE + index,
                        type = NotificationPublisherReceiver.TYPE_PRAYER_ALERT,
                        extras = mapOf(
                            NotificationPublisherReceiver.EXTRA_PRAYER_NAME to name,
                            NotificationPublisherReceiver.EXTRA_PRAYER_TIME to time.orEmpty()
                        )
                    )
                }
            }
        }
    }

    private fun scheduleRamadanAlarmsIfApplicable(
        todayDate: LocalDate,
        prayerTimes: DayPrayerTimes,
        zoneId: ZoneId? = null
    ) {
        val ramConfig = settings.getConfig(NotificationSettingsManager.TYPE_RAMADAN)
        if (!ramConfig.enabled) return

        val hijri = HijriConverter.toHijri(todayDate)
        val isRamadan = hijri.get(ChronoField.MONTH_OF_YEAR) == 9

        if (isRamadan) {
            val dateStr = todayDate.format(DateTimeFormatter.ofPattern("yyyy-MM-dd"))
            // Suhoor depends on a valid Imsak. Missing Imsak means no Suhoor alarm.
            val suhoorEpoch = getSuhoorEpochTime(dateStr, prayerTimes.imsak, zoneId)
            if (suhoorEpoch != null && suhoorEpoch > System.currentTimeMillis()) {
                setAlarm(
                    triggerAtMs = suhoorEpoch,
                    requestCode = ALARM_REQUEST_BASE + 20,
                    type = NotificationPublisherReceiver.TYPE_RAMADAN_SUHOOR,
                    extras = mapOf(NotificationPublisherReceiver.EXTRA_PRAYER_TIME to prayerTimes.imsak.orEmpty())
                )
            }

            // Iftar depends on a valid Maghrib.
            val iftarEpoch = getTargetEpochTime(dateStr, prayerTimes.maghrib, zoneId)
            if (iftarEpoch != null && iftarEpoch > System.currentTimeMillis()) {
                setAlarm(
                    triggerAtMs = iftarEpoch,
                    requestCode = ALARM_REQUEST_BASE + 21,
                    type = NotificationPublisherReceiver.TYPE_RAMADAN_IFTAR,
                    extras = mapOf(NotificationPublisherReceiver.EXTRA_PRAYER_TIME to prayerTimes.maghrib.orEmpty())
                )
            }
        }
    }

    private fun scheduleDailyContentAlarms() {
        val now = System.currentTimeMillis()

        // Daily Ayah
        val ayahConfig = settings.getConfig(NotificationSettingsManager.TYPE_AYAH)
        if (ayahConfig.enabled) {
            val epoch = getExecutionEpochToday(ayahConfig.time)
            if (epoch > now) {
                setAlarm(epoch, ALARM_REQUEST_BASE + ALARM_CONTENT_OFFSET, NotificationPublisherReceiver.TYPE_DAILY_AYAH)
            }
        }

        // Daily Hadith
        val hadithConfig = settings.getConfig(NotificationSettingsManager.TYPE_HADITH)
        if (hadithConfig.enabled) {
            val epoch = getExecutionEpochToday(hadithConfig.time)
            if (epoch > now) {
                setAlarm(epoch, ALARM_REQUEST_BASE + ALARM_CONTENT_OFFSET + 1, NotificationPublisherReceiver.TYPE_DAILY_HADITH)
            }
        }

        // Daily Dhikr
        val dhikrConfig = settings.getConfig(NotificationSettingsManager.TYPE_DHIKR)
        if (dhikrConfig.enabled) {
            val epoch = getExecutionEpochToday(dhikrConfig.time)
            if (epoch > now) {
                setAlarm(epoch, ALARM_REQUEST_BASE + ALARM_CONTENT_OFFSET + 2, NotificationPublisherReceiver.TYPE_DAILY_DHIKR)
            }
        }
    }

    private fun scheduleFridayAlarms(zoneId: ZoneId) {
        val config = settings.getConfig(NotificationSettingsManager.TYPE_FRIDAY)
        if (!config.enabled) return

        // The canonical-zone date decides whether a Friday reminder is in scope. The
        // device-local calendar must never decide this.
        val canonicalToday = LocalDate.now(zoneId)
        if (!shouldScheduleFridayReminder(canonicalToday)) return

        // The execution epoch uses the same canonical date and zone, so the decision and
        // the alarm belong to one coherent time context.
        val epoch = getExecutionEpochToday(config.time, canonicalToday, zoneId)
        if (epoch > System.currentTimeMillis()) {
            setAlarm(epoch, ALARM_REQUEST_BASE + 80, NotificationPublisherReceiver.TYPE_FRIDAY)
        }
    }

    private suspend fun scheduleIslamicEventsAlarms(locationRepository: com.example.data.repository.LocationRepository) {
        val eventConfig = settings.getConfig(NotificationSettingsManager.TYPE_EVENTS)
        if (!eventConfig.enabled) return

        // One-shot read through the shared repository: no collector, no permanent graph.
        val assetRepository = com.example.data.repository.AssetRepository(context, locationRepository)

        val events = assetRepository.getEventsForYear()
        val eventDefs = assetRepository.getEventDefinitions()
        val now = System.currentTimeMillis()

        events.forEachIndexed { i, event ->
            val def = eventDefs[event.eventId]
            val label = def?.title ?: event.label.ifEmpty { event.eventId }

            val eventTime = getTargetEpochTime(event.date, "10:00") // 10:00 AM selection
                ?: return@forEachIndexed
            if (eventTime > now) {
                val intervals = listOf(30, 7, 1, 0)
                intervals.forEach { daysBefore ->
                    val targetTime = eventTime - (daysBefore * 24L * 3600 * 1000)
                    if (targetTime > now && targetTime < (now + 31 * 24L * 3600 * 1000)) { // schedule within the coming month
                        setAlarm(
                            triggerAtMs = targetTime,
                            requestCode = ALARM_REQUEST_BASE + ALARM_EVENT_OFFSET + i * 4 + daysBefore,
                            type = NotificationPublisherReceiver.TYPE_DAILY_HADITH,
                            extras = mapOf(
                                "event_title" to label,
                                "days_before" to daysBefore.toString()
                            )
                        )
                    }
                }
            }
        }
    }

    private fun scheduleMidnightReload(zoneIdOverride: ZoneId? = null) {
        val zoneId = zoneIdOverride ?: EngineLocator.getPrayerEngine(context).getEffectiveZoneId()
        val tomorrowOneAm = LocalDate.now(zoneId).plusDays(1).atTime(1, 0, 0)
        val triggerMs = tomorrowOneAm.atZone(zoneId).toInstant().toEpochMilli()
        setAlarm(
            triggerAtMs = triggerMs,
            requestCode = ALARM_REQUEST_BASE + 999,
            type = NotificationPublisherReceiver.TYPE_RELOAD_DAILY_ALARM
        )
    }

    private fun setAlarm(
        triggerAtMs: Long,
        requestCode: Int,
        type: String,
        extras: Map<String, String> = emptyMap()
    ) {
        if (triggerAtMs <= 0L) {
            Log.w("AppNotificationScheduler", "Refusing invalid alarm trigger time: $triggerAtMs")
            return
        }

        val intent = Intent(context, NotificationPublisherReceiver::class.java).apply {
            action = "com.example.ACTION_NOTIF_${type}_$requestCode"
            putExtra(NotificationPublisherReceiver.EXTRA_TYPE, type)
            extras.forEach { (k, v) -> putExtra(k, v) }
        }

        val pendingIntent = PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            val canScheduleExact = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                alarmManager.canScheduleExactAlarms()
            } else {
                true
            }
            if (canScheduleExact) {
                alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMs, pendingIntent)
            } else {
                alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMs, pendingIntent)
            }
        } else {
            alarmManager.set(AlarmManager.RTC_WAKEUP, triggerAtMs, pendingIntent)
        }
    }

    fun cancelAllAlarms() {
        // Broadly cancel all registered code intents to save battery when toggled off
        for (i in 0..1500) {
            val intent = Intent(context, NotificationPublisherReceiver::class.java)
            val pendingIntent = PendingIntent.getBroadcast(
                context,
                ALARM_REQUEST_BASE + i,
                intent,
                PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
            )
            if (pendingIntent != null) {
                alarmManager.cancel(pendingIntent)
                pendingIntent.cancel()
            }
        }
        Log.d("AppNotificationScheduler", "Do fiken të gjitha alarmet për kursim baterie.")
    }

    // Date calculations helpers using location timezone
    private fun getTargetEpochTime(
        dateStr: String,
        timeStr: String?,
        zoneIdOverride: ZoneId? = null
    ): Long? {
        return try {
            val zoneId = zoneIdOverride ?: EngineLocator.getPrayerEngine(context).getEffectiveZoneId()
            prayerAlarmEpochMillis(dateStr, timeStr, zoneId)
        } catch (ex: Exception) {
            null
        }
    }

    private fun getSuhoorEpochTime(
        dateStr: String,
        imsakTime: String?,
        zoneIdOverride: ZoneId? = null
    ): Long? {
        return try {
            val zoneId = zoneIdOverride ?: EngineLocator.getPrayerEngine(context).getEffectiveZoneId()
            suhoorAlarmEpochMillis(dateStr, imsakTime, zoneId)
        } catch (ex: Exception) {
            null
        }
    }

    private fun getExecutionEpochToday(timeStr: String): Long {
        return try {
            val prayerEngine = EngineLocator.getPrayerEngine(context)
            val zoneId = prayerEngine.getEffectiveZoneId()
            getExecutionEpochToday(timeStr, LocalDate.now(zoneId), zoneId)
        } catch (ex: Exception) {
            System.currentTimeMillis()
        }
    }

    /**
     * Resolves the execution epoch for a reminder in the canonical zone on the given
     * canonical date. The date and the zone always come from the same context.
     */
    private fun getExecutionEpochToday(timeStr: String, canonicalDate: LocalDate, zoneId: ZoneId): Long {
        return try {
            val parts = timeStr.split(":")
            val hrs = parts.getOrNull(0)?.toIntOrNull() ?: 9
            val mins = parts.getOrNull(1)?.toIntOrNull() ?: 0
            val ldt = canonicalDate.atTime(hrs, mins, 0)
            ldt.atZone(zoneId).toInstant().toEpochMilli()
        } catch (ex: Exception) {
            System.currentTimeMillis()
        }
    }
}
