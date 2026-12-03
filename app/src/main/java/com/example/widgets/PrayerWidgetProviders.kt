package com.example.widgets

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.example.R
import com.example.data.hijri.HijriConverter
import com.example.engine.EngineLocator
import com.example.util.displayPrayerTime
import kotlinx.coroutines.*
import java.time.format.DateTimeFormatter
import java.util.*

open class BasePrayerWidgetProvider(
    private val layoutId: Int,
    private val is4x1: Boolean
) : AppWidgetProvider() {

    companion object {
        fun updateAllWidgets(context: Context) {
            val classes = listOf(
                PrayerWidget3x1Dark::class.java,
                PrayerWidget3x1White::class.java,
                PrayerWidget3x1Transparent::class.java,
                PrayerWidget4x1Dark::class.java,
                PrayerWidget4x1White::class.java,
                PrayerWidget4x1Transparent::class.java
            )
            val appWidgetManager = AppWidgetManager.getInstance(context)
            for (clazz in classes) {
                try {
                    val intent = Intent(context, clazz).apply {
                        action = AppWidgetManager.ACTION_APPWIDGET_UPDATE
                        val ids = appWidgetManager.getAppWidgetIds(ComponentName(context, clazz))
                        putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS, ids)
                    }
                    context.sendBroadcast(intent)
                } catch (e: Exception) {
                    e.printStackTrace()
                }
            }
        }
    }

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        for (appWidgetId in appWidgetIds) {
            updateWidget(context, appWidgetManager, appWidgetId)
        }
    }

    private fun updateWidget(context: Context, appWidgetManager: AppWidgetManager, appWidgetId: Int) {
        val views = RemoteViews(context.packageName, layoutId)

        CoroutineScope(Dispatchers.IO).launch {
            try {
                val locationRepository = EngineLocator.getLocationRepository(context)
                if (!locationRepository.isReady) {
                    renderUnavailable(views, appWidgetManager, appWidgetId)
                    return@launch
                }
                val engine = EngineLocator.getPrayerEngine(context)
                val snapshot = engine.getWidgetSnapshot()
                if (snapshot == null) {
                    renderUnavailable(views, appWidgetManager, appWidgetId)
                    return@launch
                }

                views.setTextViewText(R.id.widget_title, snapshot.locationName)

                val dateFormatter = DateTimeFormatter.ofPattern("d MMMM", Locale("sq"))
                views.setTextViewText(R.id.widget_date, snapshot.date.format(dateFormatter))

                if (is4x1) {
                    val hijrahDate = HijriConverter.toHijri(snapshot.date)
                    val hijriDay = hijrahDate.get(java.time.temporal.ChronoField.DAY_OF_MONTH)
                    val hijriMonth = HijriConverter.getHijriMonthName(
                        hijrahDate.get(java.time.temporal.ChronoField.MONTH_OF_YEAR)
                    )
                    views.setTextViewText(R.id.widget_hijri, "$hijriDay $hijriMonth")
                }

                views.setTextViewText(R.id.prayer1_time, displayPrayerTime(snapshot.prayerTimes.fajr))
                views.setTextViewText(R.id.prayer2_time, displayPrayerTime(snapshot.prayerTimes.dhuhr))
                views.setTextViewText(R.id.prayer3_time, displayPrayerTime(snapshot.prayerTimes.asr))
                views.setTextViewText(R.id.prayer4_time, displayPrayerTime(snapshot.prayerTimes.maghrib))
                views.setTextViewText(R.id.prayer5_time, displayPrayerTime(snapshot.prayerTimes.isha))

                appWidgetManager.updateAppWidget(appWidgetId, views)
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    private fun renderUnavailable(views: RemoteViews, appWidgetManager: AppWidgetManager, appWidgetId: Int) {
        // Neutral widget content while location is unavailable.
        views.setTextViewText(R.id.widget_title, "Lokacioni nuk është gati")
        views.setTextViewText(R.id.widget_date, "—")
        if (is4x1) {
            views.setTextViewText(R.id.widget_hijri, "—")
        }
        views.setTextViewText(R.id.prayer1_time, "--:--")
        views.setTextViewText(R.id.prayer2_time, "--:--")
        views.setTextViewText(R.id.prayer3_time, "--:--")
        views.setTextViewText(R.id.prayer4_time, "--:--")
        views.setTextViewText(R.id.prayer5_time, "--:--")
        appWidgetManager.updateAppWidget(appWidgetId, views)
    }
}

class PrayerWidget3x1Dark : BasePrayerWidgetProvider(R.layout.widget_prayer_3x1_dark, false)
class PrayerWidget3x1White : BasePrayerWidgetProvider(R.layout.widget_prayer_3x1_white, false)
class PrayerWidget3x1Transparent : BasePrayerWidgetProvider(R.layout.widget_prayer_3x1_transparent, false)

class PrayerWidget4x1Dark : BasePrayerWidgetProvider(R.layout.widget_prayer_4x1_dark, true)
class PrayerWidget4x1White : BasePrayerWidgetProvider(R.layout.widget_prayer_4x1_white, true)
class PrayerWidget4x1Transparent : BasePrayerWidgetProvider(R.layout.widget_prayer_4x1_transparent, true)
