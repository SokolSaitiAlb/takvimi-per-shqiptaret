package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

private const val WHATSAPP_COMMUNITY_URL = "https://chat.whatsapp.com/DEvo1FlTdK4Gmo2NtyjJOy"
private const val COMMUNITY_EMAIL = "takvimipershqiptaret@gmail.com"

private data class CommunitySpace(
    val title: String,
    val description: String
)

private val communitySpaces = listOf(
    CommunitySpace("Announcements", "Njoftimet kryesore të komunitetit."),
    CommunitySpace("Njoftime zyrtare", "Njoftime dhe informacione të rëndësishme."),
    CommunitySpace("Diskutime të përgjithshme", "Biseda dhe shkëmbim përvojash."),
    CommunitySpace("Pyetje rreth Islamit", "Pyetje dhe diskutime edukative."),
    CommunitySpace("Sfidat dhe aktivitete", "Aktivitete dhe sfida të komunitetit."),
    CommunitySpace("General", "Hapësirë e përgjithshme për anëtarët.")
)

private val upcomingChannels = listOf(
    "Facebook Group",
    "Facebook Fanpage",
    "Instagram",
    "TikTok",
    "YouTube"
)

@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
fun CommunityHomeScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val uriHandler = LocalUriHandler.current

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Komuniteti ynë", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("community_back_button")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Mbrapa")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                    titleContentColor = MaterialTheme.colorScheme.onSurface
                )
            )
        },
        modifier = modifier
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .testTag("community_hub_list"),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer
                    )
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Icons.Default.Groups,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                "Takvimi për Shqiptarët",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Text(
                            "Bashkohu me komunitetin për njoftime, diskutime, pyetje dhe aktivitete. Komunikimi zhvillohet në grupet tona të WhatsApp; aplikacioni nuk krijon një chat të veçantë.",
                            style = MaterialTheme.typography.bodyMedium
                        )
                        Button(
                            onClick = { uriHandler.openUri(WHATSAPP_COMMUNITY_URL) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("community_whatsapp_join_button")
                        ) {
                            Icon(Icons.Default.Chat, contentDescription = null)
                            Spacer(modifier = Modifier.padding(start = 8.dp))
                            Text("Bashkohu në WhatsApp")
                        }
                    }
                }
            }

            item {
                Text(
                    "Hapësirat brenda komunitetit",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }

            items(communitySpaces) { space ->
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                    )
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text(space.title, fontWeight = FontWeight.SemiBold)
                        Spacer(modifier = Modifier.height(3.dp))
                        Text(
                            space.description,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            item {
                HorizontalDivider()
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    "Kanalet e tjera",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    "Lidhjet aktivizohen vetëm pasi të verifikohen adresat zyrtare.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            items(upcomingChannels) { channel ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 5.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(channel, style = MaterialTheme.typography.bodyMedium)
                    Text(
                        "Së shpejti",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            item {
                TextButton(
                    onClick = { uriHandler.openUri("mailto:$COMMUNITY_EMAIL") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("community_contact_email")
                ) {
                    Icon(Icons.Default.Email, contentDescription = null)
                    Spacer(modifier = Modifier.padding(start = 8.dp))
                    Text("Kontakto ekipin e komunitetit")
                }
            }
        }
    }
}
