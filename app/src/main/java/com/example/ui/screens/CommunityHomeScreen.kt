package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.Alignment
import androidx.compose.ui.res.stringResource
import com.example.R
import com.example.ui.components.CommunityChannelRow
import com.example.ui.components.defaultCommunityChannels
import com.example.ui.components.openCommunityUrl

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CommunityHomeScreen(
    onBack: () -> Unit,
    onNavigateToQuran: () -> Unit,
    onNavigateToHadith: () -> Unit,
    onNavigateToChallenges: () -> Unit,
    onOpenCommunityUrl: ((String) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val openUrl: (String) -> Unit = onOpenCommunityUrl ?: { url -> openCommunityUrl(context, url) }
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
    val whatsappUrl = channels.first { it.id == "whatsapp" }.url.orEmpty()
    val tabs = remember { listOf("Për ty", "Kurani", "Hadithet", "Sfida") }
    var selectedTab by remember { mutableIntStateOf(0) }

    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = { Text("Komuniteti", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("community_back_button")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Mbrapa")
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            ScrollableTabRow(
                selectedTabIndex = selectedTab,
                modifier = Modifier.testTag("community_tabs")
            ) {
                tabs.forEachIndexed { index, title ->
                    Tab(
                        selected = selectedTab == index,
                        onClick = { selectedTab = index },
                        text = { Text(title) },
                        modifier = Modifier.testTag("community_tab_$index")
                    )
                }
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize().testTag("community_tab_content"),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            androidx.compose.foundation.layout.Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.Groups, contentDescription = null)
                                Spacer(Modifier.width(8.dp))
                                Text("Takvimi për Shqiptarët", fontWeight = FontWeight.Bold)
                            }
                            when (selectedTab) {
                                0 -> {
                                    Text("Mirë se erdhe në komunitet. Zgjidh një seksion për të lexuar, mësuar dhe marrë pjesë në aktivitete.")
                                    Button(
                                        onClick = { openUrl(whatsappUrl) },
                                        modifier = Modifier.fillMaxWidth().testTag("community_whatsapp_join")
                                    ) {
                                        Text("Bashkohu në WhatsApp")
                                    }
                                }
                                1 -> {
                                    Text("Leximi dhe studimi i Kuranit.")
                                    Button(onClick = onNavigateToQuran, modifier = Modifier.fillMaxWidth().testTag("community_open_quran")) {
                                        Text("Hap Kuranin")
                                    }
                                }
                                2 -> {
                                    Text("Lexo dhe studio koleksionet e haditheve.")
                                    Button(onClick = onNavigateToHadith, modifier = Modifier.fillMaxWidth().testTag("community_open_hadith")) {
                                        Text("Hap Hadithet")
                                    }
                                }
                                else -> {
                                    Text("Vazhdo me dhikrin dhe sfidat e përkujtimit.")
                                    Button(onClick = onNavigateToChallenges, modifier = Modifier.fillMaxWidth().testTag("community_open_challenges")) {
                                        Text("Hap Sfida")
                                    }
                                }
                            }
                        }
                    }
                }
                if (selectedTab == 0) {
                    item {
                        Column(
                            Modifier.padding(horizontal = 16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text("Kanalet tona", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text(
                                "WhatsApp dhe Facebook Fanpage janë kanalet aktive. Facebook Group, Instagram, TikTok dhe YouTube do të aktivizohen pasi të verifikohen lidhjet zyrtare.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            channels.forEach { channel ->
                                CommunityChannelRow(
                                    channel = channel,
                                    onClick = {
                                        if (channel.enabled) channel.url?.let(openUrl)
                                    }
                                )
                            }
                        }
                    }
                }
                item { Spacer(Modifier.height(12.dp)) }
            }
        }
    }
}
