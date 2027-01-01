package com.example.ui.components

import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.SmartDisplay
import androidx.compose.material.icons.filled.Tag
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetState
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R

data class CommunityChannel(
    val id: String,
    val title: String,
    val description: String,
    val icon: ImageVector,
    val url: String? = null,
    val enabled: Boolean = false,
    val status: String = ""
)

fun defaultCommunityChannels(
    whatsappTitle: String,
    whatsappDescription: String,
    facebookGroupTitle: String,
    facebookGroupDescription: String,
    facebookPageTitle: String,
    facebookPageDescription: String,
    instagramTitle: String,
    instagramDescription: String,
    tiktokTitle: String,
    tiktokDescription: String,
    youtubeTitle: String,
    youtubeDescription: String,
    comingSoon: String,
    active: String
): List<CommunityChannel> = listOf(
    CommunityChannel(
        id = "whatsapp",
        title = whatsappTitle,
        description = whatsappDescription,
        icon = Icons.Default.Chat,
        url = "https://chat.whatsapp.com/DEvo1FlTdK4Gmo2NtyjJOy",
        enabled = true,
        status = active
    ),
    CommunityChannel(
        id = "facebook_group",
        title = facebookGroupTitle,
        description = facebookGroupDescription,
        icon = Icons.Default.Groups,
        url = null,
        enabled = false,
        status = comingSoon
    ),
    CommunityChannel(
        id = "facebook_page",
        title = facebookPageTitle,
        description = facebookPageDescription,
        icon = Icons.Default.Tag,
        url = "https://www.facebook.com/profile.php?id=61597982642594",
        enabled = true,
        status = active
    ),
    CommunityChannel(
        id = "instagram",
        title = instagramTitle,
        description = instagramDescription,
        icon = Icons.Default.SmartDisplay,
        url = null,
        enabled = false,
        status = comingSoon
    ),
    CommunityChannel(
        id = "tiktok",
        title = tiktokTitle,
        description = tiktokDescription,
        icon = Icons.Default.VideoLibrary,
        url = null,
        enabled = false,
        status = comingSoon
    ),
    CommunityChannel(
        id = "youtube",
        title = youtubeTitle,
        description = youtubeDescription,
        icon = Icons.Default.PlayCircle,
        url = null,
        enabled = false,
        status = comingSoon
    )
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CommunityHub(
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    sheetState: SheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
) {
    val channels = defaultCommunityChannels(
        whatsappTitle = stringResource(R.string.community_channel_whatsapp_title),
        whatsappDescription = stringResource(R.string.community_channel_whatsapp_description),
        facebookGroupTitle = stringResource(R.string.community_channel_facebook_group_title),
        facebookGroupDescription = stringResource(R.string.community_channel_facebook_group_description),
        facebookPageTitle = stringResource(R.string.community_channel_facebook_page_title),
        facebookPageDescription = stringResource(R.string.community_channel_facebook_page_description),
        instagramTitle = stringResource(R.string.community_channel_instagram_title),
        instagramDescription = stringResource(R.string.community_channel_instagram_description),
        tiktokTitle = stringResource(R.string.community_channel_tiktok_title),
        tiktokDescription = stringResource(R.string.community_channel_tiktok_description),
        youtubeTitle = stringResource(R.string.community_channel_youtube_title),
        youtubeDescription = stringResource(R.string.community_channel_youtube_description),
        comingSoon = stringResource(R.string.community_channel_coming_soon),
        active = stringResource(R.string.community_channel_active)
    )

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 12.dp)
        ) {
            Text(
                text = stringResource(R.string.community_hub_title),
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = stringResource(R.string.community_hub_subtitle),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(16.dp))
            val context = LocalContext.current
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.verticalScroll(rememberScrollState())
            ) {
                channels.forEach { channel ->
                    CommunityChannelRow(
                        channel = channel,
                        onClick = {
                            val url = channel.url
                            if (channel.enabled && url != null) {
                                openCommunityUrl(context, url)
                            }
                        }
                    )
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = stringResource(R.string.community_hub_footer),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
private fun CommunityChannelRow(channel: CommunityChannel, onClick: () -> Unit) {
    val rowDescription = "${channel.title}: ${channel.description}. ${channel.status}"
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(if (channel.enabled) Modifier.clickable { onClick() } else Modifier)
            .semantics { contentDescription = rowDescription },
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = channel.icon,
            contentDescription = null,
            modifier = Modifier.size(32.dp),
            tint = MaterialTheme.colorScheme.primary
        )
        Spacer(modifier = Modifier.size(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = channel.title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = channel.description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Text(
            text = channel.status,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.primary
        )
    }
}fun openCommunityUrl(context: android.content.Context, url: String) {
    val parsedUri = Uri.parse(url)
    val isWhatsApp = url.contains("whatsapp", ignoreCase = true)
    if (isWhatsApp) {
        val whatsappIntent = Intent(Intent.ACTION_VIEW, parsedUri).apply {
            setPackage("com.whatsapp")
        }
        try {
            context.startActivity(whatsappIntent)
        } catch (e: ActivityNotFoundException) {
            try {
                context.startActivity(Intent(Intent.ACTION_VIEW, parsedUri))
            } catch (ignored: Exception) {
                // No compatible handler; ignore safely.
            }
        } catch (e: Exception) {
            try {
                context.startActivity(Intent(Intent.ACTION_VIEW, parsedUri))
            } catch (ignored: Exception) {
                // No compatible handler; ignore safely.
            }
        }
    } else {
        try {
            context.startActivity(Intent(Intent.ACTION_VIEW, parsedUri))
        } catch (ignored: Exception) {
            // No compatible handler; ignore safely.
        }
    }
}
