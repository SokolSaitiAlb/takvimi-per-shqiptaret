package com.example.ui.screens.community

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.notifications.NotificationSettingsManager

@Composable
fun NotificationPreferencesDialog(
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val settingsManager = remember { NotificationSettingsManager(context) }

    var replyPosts by remember { mutableStateOf(settingsManager.isReplyToPostsEnabled) }
    var replyComments by remember { mutableStateOf(settingsManager.isReplyToCommentsEnabled) }
    var dhikrReminders by remember { mutableStateOf(settingsManager.isDhikrReminderEnabled) }
    var islamicEvents by remember { mutableStateOf(settingsManager.isIslamicEventsEnabled) }
    var communityAnnouncements by remember { mutableStateOf(settingsManager.isCommunityAnnouncementsEnabled) }

    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.testTag("notification_preferences_dialog"),
        icon = {
            Icon(
                imageVector = Icons.Default.Notifications,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )
        },
        title = {
            Text(
                text = "Preferencat e Njoftimeve",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Zgjidhni cilat njoftime dëshironi të merrni nga komuniteti dhe aplikacioni:",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                HorizontalDivider()

                // 1. Reply to Posts
                NotificationPreferenceRow(
                    title = "Përgjigje në postime",
                    description = "Njoftohu kur dikush i përgjigjet postimit tënd",
                    checked = replyPosts,
                    onCheckedChange = {
                        replyPosts = it
                        settingsManager.isReplyToPostsEnabled = it
                    },
                    testTag = "pref_switch_reply_posts"
                )

                // 2. Reply to Comments
                NotificationPreferenceRow(
                    title = "Përgjigje në komente",
                    description = "Njoftohu kur dikush i përgjigjet komentit tënd",
                    checked = replyComments,
                    onCheckedChange = {
                        replyComments = it
                        settingsManager.isReplyToCommentsEnabled = it
                    },
                    testTag = "pref_switch_reply_comments"
                )

                // 3. Dhikr Reminders
                NotificationPreferenceRow(
                    title = "Kujtesë për Dhikër",
                    description = "Njoftime ditore për progresin e sfidave të dhikrit",
                    checked = dhikrReminders,
                    onCheckedChange = {
                        dhikrReminders = it
                        settingsManager.isDhikrReminderEnabled = it
                    },
                    testTag = "pref_switch_dhikr_reminders"
                )

                // 4. Islamic Events
                NotificationPreferenceRow(
                    title = "Ngjarje Islame",
                    description = "Përkujtime për festat dhe datat me rëndësi",
                    checked = islamicEvents,
                    onCheckedChange = {
                        islamicEvents = it
                        settingsManager.isIslamicEventsEnabled = it
                    },
                    testTag = "pref_switch_islamic_events"
                )

                // 5. Community Announcements
                NotificationPreferenceRow(
                    title = "Njoftimet e Komunitetit",
                    description = "Anoncime zyrtare dhe aktivitete të komunitetit",
                    checked = communityAnnouncements,
                    onCheckedChange = {
                        communityAnnouncements = it
                        settingsManager.isCommunityAnnouncementsEnabled = it
                    },
                    testTag = "pref_switch_community_announcements"
                )
            }
        },
        confirmButton = {
            Button(
                onClick = onDismiss,
                modifier = Modifier.testTag("close_notification_prefs_button")
            ) {
                Text("Ruaj & Mbyll")
            }
        }
    )
}

@Composable
private fun NotificationPreferenceRow(
    title: String,
    description: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.testTag(testTag)
        )
    }
}
