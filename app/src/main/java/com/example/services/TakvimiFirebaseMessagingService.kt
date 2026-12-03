package com.example.services

import android.content.Context
import android.util.Log
import com.example.data.notifications.AppNotificationManager
import com.example.data.notifications.NotificationSettingsManager
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage

class TakvimiFirebaseMessagingService : FirebaseMessagingService() {

    override fun onNewToken(token: String) {
        super.onNewToken(token)
        Log.d("TakvimiFCM", "New FCM Token received: $token")
        
        // Save token locally
        val prefs = getSharedPreferences("takvimi_fcm_prefs", Context.MODE_PRIVATE)
        prefs.edit().putString("fcm_token", token).apply()

        // Sync token to Firestore if user is authenticated
        val currentUid = FirebaseAuth.getInstance().currentUser?.uid
        if (!currentUid.isNullOrEmpty()) {
            try {
                val db = FirebaseFirestore.getInstance()
                val tokenData = hashMapOf(
                    "token" to token,
                    "updatedAt" to System.currentTimeMillis(),
                    "platform" to "android"
                )
                db.collection("users")
                    .document(currentUid)
                    .collection("fcmTokens")
                    .document(token)
                    .set(tokenData)
            } catch (e: Exception) {
                Log.e("TakvimiFCM", "Error saving FCM token to Firestore: ${e.message}")
            }
        }
    }

    override fun onMessageReceived(remoteMessage: RemoteMessage) {
        super.onMessageReceived(remoteMessage)
        Log.d("TakvimiFCM", "FCM Message received: ${remoteMessage.data}")

        val data = remoteMessage.data
        val title = data["title"] ?: remoteMessage.notification?.title ?: "Takvimi"
        val message = data["message"] ?: remoteMessage.notification?.body ?: ""
        val type = data["type"] ?: "system" // "reply_post", "reply_comment", "dhikr_reminder", "event_announcement"
        val destination = data["destination"] ?: "CommunityHomeRoute"

        val settingsManager = NotificationSettingsManager(this)

        // Respect user preferences before showing notification
        val isAllowed = when (type) {
            "reply_post" -> settingsManager.isReplyToPostsEnabled
            "reply_comment" -> settingsManager.isReplyToCommentsEnabled
            "dhikr_reminder" -> settingsManager.isDhikrReminderEnabled
            "event_announcement", "islamic_events" -> settingsManager.isIslamicEventsEnabled
            "community_announcement" -> settingsManager.isCommunityAnnouncementsEnabled
            else -> true
        }

        if (!isAllowed) {
            Log.d("TakvimiFCM", "Notification suppressed due to user preferences for type: $type")
            return
        }

        val appNotificationManager = AppNotificationManager(this)
        val notifId = (System.currentTimeMillis() % 100000).toInt()

        val extraParams = mutableMapOf<String, String>()
        data["postId"]?.let { extraParams["postId"] = it }
        data["eventId"]?.let { extraParams["eventId"] = it }
        data["challengeId"]?.let { extraParams["challengeId"] = it }

        appNotificationManager.sendNotification(
            id = notifId,
            type = type,
            title = title,
            message = message,
            destination = destination,
            extraParams = extraParams
        )
    }
}
