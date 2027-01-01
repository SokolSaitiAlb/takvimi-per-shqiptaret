package com.example.data.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.data.database.AppDatabase
import com.example.data.models.Dhikr
import com.example.data.models.Dua
import com.example.data.models.Hadith
import com.example.data.models.Surah
import com.example.data.models.Verse
import com.example.data.repository.*
import com.example.di.AppDependencies
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import android.util.Log
import com.example.data.preferences.FALLBACK_TIMEZONE
import com.example.engine.EngineLocator
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.*
import java.util.concurrent.atomic.AtomicInteger

class NotificationPublisherReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action
        if (action == Intent.ACTION_BOOT_COMPLETED || action == "android.intent.action.QUICKBOOT_POWERON") {
            val pendingResult = goAsync()
            runInBoundedScope(context, pendingResult) {
                AppNotificationScheduler(context).scheduleTodayAlarmsSuspending()
                // Batch 6: best-effort reconciliation of unresolved journal entries.
                try {
                    com.example.data.repository.NotificationReconciliationService(context).reconcileAll()
                } catch (e: Exception) {
                    Log.e(TAG, "Reconciliation failed", e)
                }
            }
            return
        }

        val type = intent.getStringExtra(EXTRA_TYPE) ?: return

        val pendingResult = goAsync()
        runInBoundedScope(context, pendingResult) {
            handleAlarmTrigger(context, type, intent)
        }
    }

    /**
     * Runs one receiver operation in a scope whose lifetime is exactly this broadcast.
     * The scope is cancelled in `finally`, so a receiver never leaves a permanent
     * collector or a leaked coroutine behind, and `goAsync` is always finished.
     */
    private fun runInBoundedScope(
        context: Context,
        pendingResult: PendingResult?,
        block: suspend () -> Unit
    ) {
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        activeReceiverScopes.incrementAndGet()
        scope.launch {
            try {
                block()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Notification receiver work failed", e)
            } finally {
                pendingResult?.finish()
                scope.cancel()
                activeReceiverScopes.decrementAndGet()
            }
        }
    }

    private suspend fun handleAlarmTrigger(context: Context, type: String, intent: Intent) {
        // One-shot access through the shared application repository: no private
        // repository and therefore no extra DataStore collector. It is lazy so a
        // prayer/Friday/Ramadan alert that needs no dataset does not start the graph.
        val locationRepository by lazy { AppDependencies.locationRepository(context) }
        val assetRepo by lazy { com.example.data.repository.AssetRepository(context, locationRepository) }
        val notifManager = AppNotificationManager(context)

        locationRepository.awaitInitialized()
        if (type == TYPE_PRAYER_ALERT && !locationRepository.isReady) {
            Log.w("NotificationPublisherReceiver", "Location not ready; skipping prayer alert")
            return
        }
        // Batch 5: record fire observation independently of publication (best-effort,
        // must not block or alter notification delivery).
        if (type == TYPE_PRAYER_ALERT) {
            try {
                val prayerKey = intent.getStringExtra(EXTRA_PRAYER_NAME) ?: "Namazi"
                val date = resolveCanonicalNotificationDate(context, intent)
                val occurrenceKey = "prayer:$prayerKey:$date"
                kotlinx.coroutines.runBlocking {
                    NotificationReconciliationService(context).recordFireObservation(occurrenceKey, "prayer:$prayerKey")
                }
            } catch (e: Exception) {
                Log.e(TAG, "Fire observation recording failed", e)
            }
        }

        when (type) {
            TYPE_PRAYER_ALERT -> {
                val prayerKey = intent.getStringExtra(EXTRA_PRAYER_NAME) ?: "Namazi"
                val prayerTime = intent.getStringExtra(EXTRA_PRAYER_TIME) ?: ""
                notifManager.sendNotification(
                    id = prayerKey.hashCode(),
                    type = "prayer",
                    title = "Koha e Namazit: $prayerKey",
                    message = "Ka hyrë koha e namazit të $prayerKey në orën $prayerTime. Mos e vono faljen e tij.",
                    destination = "HomeRoute"
                )
            }
            TYPE_DAILY_AYAH -> {
                val engine = DailyAyahEngine(context, assetRepo)
                val pair = engine.getDailyAyah()
                if (pair == null) {
                    Log.w(TAG, "Daily ayah unavailable (Quran content not licensed/cleared); skipping notification")
                    return
                }
                val surah = pair.first
                val verse = pair.second

                notifManager.sendNotification(
                    id = 1001,
                    type = "ayah",
                    title = "Ajeti i Ditës: Sura ${surah.name} (${verse.verse})",
                    message = verse.albanian,
                    destination = "QuranReaderRoute.Surah?surahNumber=${surah.number}&startingVerse=${verse.verse}",
                    extraParams = mapOf(
                        "surahNumber" to surah.number.toString(),
                        "startingVerse" to verse.verse.toString()
                    )
                )
            }
            TYPE_DAILY_HADITH -> {
                val engine = DailyHadithEngine(context, assetRepo)
                val hadith = engine.getDailyHadith()

                notifManager.sendNotification(
                    id = 1002,
                    type = "hadith",
                    title = "Hadithi i Ditës",
                    message = "${hadith.translation} - [${hadith.source}]",
                    destination = "MoreRoute" // Redirects user to Hadith screen within MoreScreen state
                )
            }
            TYPE_DAILY_DHIKR -> {
                val engine = DailyDhikrEngine(context, assetRepo)
                val dhikr = engine.getDailyDhikr()

                notifManager.sendNotification(
                    id = 1003,
                    type = "dhikr",
                    title = "Dhikri i Ditës: ${dhikr.title}",
                    message = "${dhikr.translation}\n(Përsërite ${dhikr.count} herë)",
                    destination = "DhikrRoute"
                )
            }
            TYPE_FRIDAY -> {
                notifManager.sendNotification(
                    id = 1004,
                    type = "friday",
                    title = "E Premte (Xhumaja)",
                    message = "Sot është e premte. Lexoni Surën Al-Kahf dhe shtoni salavatet për Profetin a.s.",
                    destination = "QuranReaderRoute.Surah?surahNumber=18&startingVerse=1",
                    extraParams = mapOf(
                        "surahNumber" to "18",
                        "startingVerse" to "1"
                    )
                )
            }
            TYPE_RAMADAN_SUHOOR -> {
                val imsakTime = intent.getStringExtra(EXTRA_PRAYER_TIME) ?: ""
                notifManager.sendNotification(
                    id = 1005,
                    type = "ramadan",
                    title = "Kohë Syfyri",
                    message = "Mbeten edhe rreth 45 minuta deri në Imsak ($imsakTime). Përgatisni syfyrin për agjërim të mbarë.",
                    destination = "HomeRoute"
                )
            }
            TYPE_RAMADAN_IFTAR -> {
                val maghribTime = intent.getStringExtra(EXTRA_PRAYER_TIME) ?: ""
                notifManager.sendNotification(
                    id = 1006,
                    type = "ramadan",
                    title = "Kohë Iftari - All-llahu ta pranoftë agjërimin!",
                    message = "Ka hyrë koha e Iftarit në orën $maghribTime. Shpejtoni në çeljen e agjërimit.",
                    destination = "HomeRoute"
                )
            }

            TYPE_END_OF_DAY_SUMMARY -> {
                // Check if they completed all 5
                val todayStr = resolveCanonicalNotificationDate(context, intent)
                val appDao = AppDatabase.getDatabase(context).appDao()
                val progress = appDao.getPrayerProgress(todayStr)
                
                val completed = listOf(progress?.fajr, progress?.dhuhr, progress?.asr, progress?.maghrib, progress?.isha).count { it == true }
                
                if (completed < 5) {
                    notifManager.sendNotification(
                        id = 1007,
                        type = "prayer",
                        title = "Përkujtim Namazi",
                        message = "Mos harro namazin e fundit të ditës. Keni falur $completed nga 5 namaze.",
                        destination = "HomeRoute"
                    )
                } else {
                    notifManager.sendNotification(
                        id = 1007,
                        type = "prayer",
                        title = "🎉 Urime!",
                        message = "Allahu ta pranoftë. I ke falur të pesë namazet sot.",
                        destination = "TrackingStatisticsRoute"
                    )
                }
            }

            TYPE_RELOAD_DAILY_ALARM -> {
                // Midnight reload: Recomputes and schedules all events for today
                AppNotificationScheduler(context).scheduleTodayAlarmsSuspending()
            }
        }
    }

    companion object {
        private const val TAG = "NotificationReceiver"

        /** Test instrumentation: receiver scopes that have not finished yet. */
        internal val activeReceiverScopes = AtomicInteger(0)

        const val EXTRA_TYPE = "notif_type_extra"
        const val EXTRA_PRAYER_NAME = "prayer_name_extra"
        const val EXTRA_PRAYER_TIME = "prayer_time_extra"
        const val EXTRA_DATE = "notif_date_extra"

        const val TYPE_PRAYER_ALERT = "prayer_alert"
        const val TYPE_DAILY_AYAH = "daily_ayah"
        const val TYPE_DAILY_HADITH = "daily_hadith"
        const val TYPE_DAILY_DHIKR = "daily_dhikr"
        const val TYPE_FRIDAY = "friday_reminder"
        const val TYPE_RAMADAN_SUHOOR = "ramadan_suhoor"
        const val TYPE_RAMADAN_IFTAR = "ramadan_iftar"
        const val TYPE_RELOAD_DAILY_ALARM = "reload_daily_alarms"
        const val TYPE_END_OF_DAY_SUMMARY = "end_of_day_summary"
    }

    /**
     * Resolves the canonical date used for end-of-day prayer progress. An explicit,
     * validated date extra wins (as passed by the scheduling context); missing or invalid
     * extras safely fall back to the canonical-zone today. The device-local date is never used.
     */
    private suspend fun resolveCanonicalNotificationDate(context: Context, intent: Intent): String {
        // P3.6E: the canonical zone comes from the shared repository's persisted
        // settings. Wait (bounded) for its first snapshot instead of reading the
        // uninitialized placeholder.
        AppDependencies.locationRepository(context).awaitInitialized()
        val explicitDate = intent.getStringExtra(EXTRA_DATE)
        return resolveCanonicalNotificationDateString(explicitDate, resolveCanonicalZone(context))
    }

    /**
     * The canonical prayer zone of the active location. A failure to resolve it must never
     * change the notification into a device-local decision, so the canonical fallback zone
     * is used instead of the device zone.
     */
    private fun resolveCanonicalZone(context: Context): ZoneId {
        return try {
            EngineLocator.getPrayerEngine(context).getEffectiveZoneId()
        } catch (e: Exception) {
            e.printStackTrace()
            ZoneId.of(FALLBACK_TIMEZONE)
        }
    }
}

/**
 * Resolves the canonical date used for notification prayer-progress context.
 * An explicit, validated date wins; missing or invalid values safely fall back to
 * the canonical-zone today. The device-local date is never used.
 */
internal fun resolveCanonicalNotificationDateString(explicitDate: String?, canonicalZone: ZoneId): String {
    val parsed = runCatching { explicitDate?.let { value -> LocalDate.parse(value) } }.getOrNull()
    val date = parsed ?: LocalDate.now(canonicalZone)
    return date.format(DateTimeFormatter.ISO_LOCAL_DATE)
}
