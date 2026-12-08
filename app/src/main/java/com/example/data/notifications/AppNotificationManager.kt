package com.example.data.notifications

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.media.RingtoneManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.example.MainActivity
import com.example.R
import com.example.data.database.AppDatabase
import com.example.data.database.NotificationHistoryEntity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class AppNotificationManager(private val context: Context) {

    private val db = AppDatabase.getDatabase(context)
    private val dao = db.appDao()
    private val settings = NotificationSettingsManager(context)
    private val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

    companion object {
        const val CHANNEL_PRAYER = "prayer_times"
        const val CHANNEL_QURAN = "daily_quran"
        const val CHANNEL_HADITH = "daily_hadith"
        const val CHANNEL_DHIKR = "daily_dhiker"
        const val CHANNEL_RAMADAN = "ramadan"
        const val CHANNEL_EVENTS = "events"
        const val CHANNEL_SYSTEM = "system"

        // Analytics events names
        const val ACTION_OPEN = "com.example.NOTIFICATION_OPENED"
        const val ACTION_DISMISS = "com.example.NOTIFICATION_DISMISSED"
        const val EXTRA_NOTIF_ID = "notif_id"
        const val EXTRA_NOTIF_TYPE = "notif_type"
    }

    init {
        createNotificationChannels()
    }

    private fun createNotificationChannels() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val list = listOf(
                NotificationChannel(
                    CHANNEL_PRAYER, 
                    "Koha e Namazit", 
                    NotificationManager.IMPORTANCE_HIGH
                ).apply {
                    description = "Njoftimet për kohët e namazeve ditore"
                    enableVibration(true)
                },
                NotificationChannel(
                    CHANNEL_QURAN, 
                    "Ajeti i Ditës", 
                    NotificationManager.IMPORTANCE_DEFAULT
                ).apply {
                    description = "Njoftime ditore me ajet të përzgjedhur nga Kurani"
                },
                NotificationChannel(
                    CHANNEL_HADITH, 
                    "Hadithi i Ditës", 
                    NotificationManager.IMPORTANCE_DEFAULT
                ).apply {
                    description = "Këshilla ditore nga hadithet e Profetit a.s."
                },
                NotificationChannel(
                    CHANNEL_DHIKR, 
                    "Dhikri i Ditës", 
                    NotificationManager.IMPORTANCE_DEFAULT
                ).apply {
                    description = "Njoftime dhe sugjerime ditore për dhikër"
                },
                NotificationChannel(
                    CHANNEL_RAMADAN, 
                    "Sihiri & Iftari", 
                    NotificationManager.IMPORTANCE_DEFAULT
                ).apply {
                    description = "Përkujtime për sihirin, iftarin dhe agjërimin"
                },
                NotificationChannel(
                    CHANNEL_EVENTS, 
                    "Ngjarjet Islame", 
                    NotificationManager.IMPORTANCE_DEFAULT
                ).apply {
                    description = "Përkujtimet për festat dhe datat me rëndësi"
                },
                NotificationChannel(
                    CHANNEL_SYSTEM, 
                    "Sistemi", 
                    NotificationManager.IMPORTANCE_LOW
                ).apply {
                    description = "Njoftimet e sistemit dhe sinkronizimet"
                }
            )

            list.forEach { channel ->
                notificationManager.createNotificationChannel(channel)
            }
        }
    }

    fun sendNotification(
        id: Int,
        type: String, // "prayer", "ayah", "hadith", "dhikr", "ramadan", "event", "friday"
        title: String,
        message: String,
        destination: String, // e.g. "HomeRoute", "QuranReaderRoute.Surah?surahNumber=36", "DhikrRoute", etc
        extraParams: Map<String, String> = emptyMap()
    ) {
        // Evaluate configured settings
        val configType = when (type) {
            "prayer" -> NotificationSettingsManager.TYPE_PRAYER
            "ayah" -> NotificationSettingsManager.TYPE_AYAH
            "hadith" -> NotificationSettingsManager.TYPE_HADITH
            "dhikr" -> NotificationSettingsManager.TYPE_DHIKR
            "ramadan" -> NotificationSettingsManager.TYPE_RAMADAN
            "event" -> NotificationSettingsManager.TYPE_EVENTS
            "friday" -> NotificationSettingsManager.TYPE_FRIDAY
            else -> "system"
        }

        val config = settings.getConfig(configType)
        if (!config.enabled) return // Suppressed by user

        val channelId = when (type) {
            "prayer" -> CHANNEL_PRAYER
            "ayah" -> CHANNEL_QURAN
            "hadith" -> CHANNEL_HADITH
            "dhikr" -> CHANNEL_DHIKR
            "ramadan" -> CHANNEL_RAMADAN
            "event" -> CHANNEL_EVENTS
            else -> CHANNEL_SYSTEM
        }

        // Construct unique PendingIntent with Deep Link routing extras
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            putExtra("destination", destination)
            extraParams.forEach { (k, v) -> putExtra(k, v) }
            putExtra(EXTRA_NOTIF_ID, id)
            putExtra(EXTRA_NOTIF_TYPE, type)
        }

        val pendingIntent = PendingIntent.getActivity(
            context,
            id,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        // Builders
        val builder = NotificationCompat.Builder(context, channelId)
            .setContentTitle(title)
            .setContentText(message)
            .setStyle(NotificationCompat.BigTextStyle().bigText(message))
            .setSmallIcon(com.example.R.drawable.ic_notification) // Use flat transparent icon
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .setPriority(
                when (config.priority) {
                    NotificationPriority.HIGH -> NotificationCompat.PRIORITY_HIGH
                    NotificationPriority.LOW -> NotificationCompat.PRIORITY_LOW
                    else -> NotificationCompat.PRIORITY_DEFAULT
                }
            )

        // Sound & Vibration based on local notification configurations
        if (config.sound) {
            val defaultSoundUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
            builder.setSound(defaultSoundUri)
        } else {
            builder.setSound(null)
        }

        if (config.vibration) {
            builder.setVibrate(longArrayOf(0, 300, 150, 300))
        } else {
            builder.setVibrate(null)
        }

        // Send
        try {
            notificationManager.notify(id, builder.build())
            // Track analytics metric locally
            trackNotificationSent(type, id, title)

            // Persist notification log history asynchronously
            CoroutineScope(Dispatchers.IO).launch {
                dao.insertNotification(
                    NotificationHistoryEntity(
                        title = title,
                        message = message,
                        type = type,
                        deepLinkDestination = destination,
                        isRead = false
                    )
                )
            }
        } catch (e: SecurityException) {
            e.printStackTrace()
        }
    }

    private fun trackNotificationSent(type: String, id: Int, title: String) {
        // Local simple analytic debugger or metric collector
        android.util.Log.d("NotificationAnalytics", "Njoftimi u Dërgua - Moduli: $type, ID: $id, Titulli: $title")
    }

    fun playSystemNotificationSound(context: Context) {
        try {
            val defaultSoundUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
            val ringtone = RingtoneManager.getRingtone(context, defaultSoundUri)
            ringtone?.play()
        } catch (e: Exception) {
            android.util.Log.e("NotificationSound", "Gabim gjatë luajtjes së tingullit: ${e.message}")
        }
    }

    fun recordOpenAnalytics(intent: Intent) {
        val type = intent.getStringExtra(EXTRA_NOTIF_TYPE) ?: "none"
        val id = intent.getIntExtra(EXTRA_NOTIF_ID, -1)
        if (id != -1) {
            android.util.Log.d("NotificationAnalytics", "Njoftimi u Hap nga përdoruesi - Moduli: $type, ID: $id")
        }
    }
}
