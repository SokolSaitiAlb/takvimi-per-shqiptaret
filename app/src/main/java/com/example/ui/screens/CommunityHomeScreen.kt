package com.example.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Chat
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.components.openCommunityUrl

private const val WHATSAPP_COMMUNITY_URL = "https://chat.whatsapp.com/DEvo1FlTdK4Gmo2NtyjJOy"
private const val FACEBOOK_FANPAGE_URL = "https://www.facebook.com/profile.php?id=61597982642594"

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CommunityHomeScreen(
    onBack: () -> Unit,
    onNavigateToQuran: () -> Unit,
    onNavigateToHadith: () -> Unit,
    onNavigateToChallenges: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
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
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.Groups, contentDescription = null)
                                Spacer(Modifier.width(8.dp))
                                Text("Takvimi për Shqiptarët", fontWeight = FontWeight.Bold)
                            }
                            when (selectedTab) {
                                0 -> {
                                    Text("Mirë se erdhe në komunitet. Zgjidh një seksion për të lexuar, mësuar dhe marrë pjesë në aktivitete.")
                                    Button(
                                        onClick = {
                                            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(WHATSAPP_COMMUNITY_URL)).apply {
                                                setPackage("com.whatsapp")
                                            }
                                            try {
                                                context.startActivity(intent)
                                            } catch (e: ActivityNotFoundException) {
                                                try {
                                                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(WHATSAPP_COMMUNITY_URL)))
                                                } catch (ignored: Exception) {
                                                }
                                            } catch (e: Exception) {
                                                try {
                                                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(WHATSAPP_COMMUNITY_URL)))
                                                } catch (ignored: Exception) {
                                                }
                                            }
                                        },
                                        modifier = Modifier.fillMaxWidth().testTag("community_whatsapp_join")
                                    ) {
                                        Icon(Icons.Default.Chat, contentDescription = null)
                                        Spacer(Modifier.width(8.dp))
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
                        Column(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Kanalet tona", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text("WhatsApp dhe Facebook Fanpage janë kanalet aktive. Facebook Group, Instagram, TikTok dhe YouTube do të aktivizohen vetëm pasi të verifikohen lidhjet zyrtare.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 5.dp)
                                    .clickable { openCommunityUrl(context, FACEBOOK_FANPAGE_URL) }
                                    .testTag("community_channel_facebook_page"),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Facebook Fanpage")
                                Text("Aktiv", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                            }
                            listOf("Facebook Group", "Instagram", "TikTok", "YouTube").forEach { channel ->
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(vertical = 5.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(channel)
                                    Text("Së shpejti", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }
                }
                item { Spacer(Modifier.height(12.dp)) }
            }
        }
    }
}
