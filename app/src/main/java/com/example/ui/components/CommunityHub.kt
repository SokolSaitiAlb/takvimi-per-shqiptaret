package com.example.ui.components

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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CommunityHub(
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    sheetState: SheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
) {
    val channels = listOf(
        CommunityChannel(
            id = "whatsapp",
            title = stringResource(R.string.community_channel_whatsapp_title),
            description = stringResource(R.string.community_channel_whatsapp_description),
            icon = Icons.Default.Chat,
            url = null,
            enabled = false,
            status = stringResource(R.string.community_channel_coming_soon)
        ),
        CommunityChannel(
            id = "facebook_group",
            title = stringResource(R.string.community_channel_facebook_group_title),
            description = stringResource(R.string.community_channel_facebook_group_description),
            icon = Icons.Default.Groups,
            url = null,
            enabled = false,
            status = stringResource(R.string.community_channel_coming_soon)
        ),
        CommunityChannel(
            id = "facebook_page",
            title = stringResource(R.string.community_channel_facebook_page_title),
            description = stringResource(R.string.community_channel_facebook_page_description),
            icon = Icons.Default.Tag,
            url = null,
            enabled = false,
            status = stringResource(R.string.community_channel_coming_soon)
        ),
        CommunityChannel(
            id = "instagram",
            title = stringResource(R.string.community_channel_instagram_title),
            description = stringResource(R.string.community_channel_instagram_description),
            icon = Icons.Default.SmartDisplay,
            url = null,
            enabled = false,
            status = stringResource(R.string.community_channel_coming_soon)
        ),
        CommunityChannel(
            id = "tiktok",
            title = stringResource(R.string.community_channel_tiktok_title),
            description = stringResource(R.string.community_channel_tiktok_description),
            icon = Icons.Default.VideoLibrary,
            url = null,
            enabled = false,
            status = stringResource(R.string.community_channel_coming_soon)
        ),
        CommunityChannel(
            id = "youtube",
            title = stringResource(R.string.community_channel_youtube_title),
            description = stringResource(R.string.community_channel_youtube_description),
            icon = Icons.Default.PlayCircle,
            url = null,
            enabled = false,
            status = stringResource(R.string.community_channel_coming_soon)
        )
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
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.verticalScroll(rememberScrollState())
            ) {
                channels.forEach { channel ->
                    CommunityChannelRow(channel = channel)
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
private fun CommunityChannelRow(channel: CommunityChannel) {
    val rowDescription = "${channel.title}: ${channel.description}. ${channel.status}"
    Row(
        modifier = Modifier
            .fillMaxWidth()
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
}