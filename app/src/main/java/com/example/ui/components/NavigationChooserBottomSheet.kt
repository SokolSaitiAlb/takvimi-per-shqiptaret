package com.example.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Navigation
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

data class NavigationOption(
    val id: String,
    val title: String,
    val packageName: String?,
    val action: (Context, Double, Double, String) -> Unit
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NavigationChooserBottomSheet(
    latitude: Double,
    longitude: Double,
    placeName: String,
    onDismiss: () -> Unit,
    onShowSnackbar: (String) -> Unit
) {
    val context = LocalContext.current

    val allOptions = remember(context, latitude, longitude, placeName) {
        listOf(
            NavigationOption(
                id = "system_chooser",
                title = "🗺️ Pyet Sitemin / Aplikacionet e Navigimit",
                packageName = null,
                action = { ctx, lat, lng, name ->
                    com.example.utils.NavigationUtils.launchNavigationChooser(ctx, lat, lng, name)
                }
            ),
            NavigationOption(
                id = "organic_maps",
                title = "🧭 Organic Maps",
                packageName = "com.mapswithme.maps.pro",
                action = { ctx, lat, lng, name ->
                    val intent = Intent(Intent.ACTION_VIEW, Uri.parse("geo:$lat,$lng?q=$lat,$lng($name)")).apply {
                        setPackage("com.mapswithme.maps.pro")
                    }
                    ctx.startActivity(intent)
                }
            ),
            NavigationOption(
                id = "osmand",
                title = "🧭 OsmAnd",
                packageName = "net.osmand",
                action = { ctx, lat, lng, _ ->
                    val intent = Intent(Intent.ACTION_VIEW, Uri.parse("osmand.geo:$lat,$lng?z=17")).apply {
                        setPackage("net.osmand")
                    }
                    ctx.startActivity(intent)
                }
            ),
            NavigationOption(
                id = "magic_earth",
                title = "🧭 Magic Earth",
                packageName = "com.generalmagic.magicearth",
                action = { ctx, lat, lng, _ ->
                    val intent = Intent(Intent.ACTION_VIEW, Uri.parse("geo:$lat,$lng")).apply {
                        setPackage("com.generalmagic.magicearth")
                    }
                    ctx.startActivity(intent)
                }
            ),
            NavigationOption(
                id = "google_maps",
                title = "🧭 Google Maps",
                packageName = "com.google.android.apps.maps",
                action = { ctx, lat, lng, _ ->
                    val uri = Uri.parse("google.navigation:q=$lat,$lng")
                    val intent = Intent(Intent.ACTION_VIEW, uri).apply {
                        setPackage("com.google.android.apps.maps")
                    }
                    ctx.startActivity(intent)
                }
            ),
            NavigationOption(
                id = "waze",
                title = "🧭 Waze",
                packageName = "com.waze",
                action = { ctx, lat, lng, _ ->
                    val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://waze.com/ul?ll=$lat,$lng&navigate=yes")).apply {
                        setPackage("com.waze")
                    }
                    ctx.startActivity(intent)
                }
            ),
            NavigationOption(
                id = "copy_coords",
                title = "🧭 Kopjo Koordinatat ($latitude, $longitude)",
                packageName = null,
                action = { ctx, lat, lng, _ ->
                    val clipboard = ctx.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                    val clip = ClipData.newPlainText("Coordinates", "$lat, $lng")
                    clipboard.setPrimaryClip(clip)
                    onShowSnackbar("Koordinatat $lat, $lng u kopjuan në clipboard!")
                }
            ),
            NavigationOption(
                id = "share_location",
                title = "🧭 Shpërnda Lokacionin",
                packageName = null,
                action = { ctx, lat, lng, name ->
                    val shareText = "Lokacioni: $name\nKoordinatat: $lat, $lng\nOpenStreetMap: https://www.openstreetmap.org/?mlat=$lat&mlon=$lng#map=17/$lat/$lng"
                    val intent = Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_SUBJECT, name)
                        putExtra(Intent.EXTRA_TEXT, shareText)
                    }
                    ctx.startActivity(Intent.createChooser(intent, "Shpërnda Lokacionin"))
                }
            )
        )
    }

    // Filter available navigation apps based on package installation
    val availableOptions = remember(allOptions) {
        val pm = context.packageManager
        allOptions.filter { option ->
            if (option.packageName == null) {
                true
            } else {
                try {
                    pm.getLaunchIntentForPackage(option.packageName) != null
                } catch (e: Exception) {
                    false
                }
            }
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        modifier = Modifier.testTag("navigation_chooser_bottom_sheet")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(
                    imageVector = Icons.Default.Navigation,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(28.dp)
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(
                        text = "Zgjidh Aplikacionin e Navigimit",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = placeName,
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            if (availableOptions.isEmpty()) {
                Text(
                    text = "Nuk u gjet asnjë aplikacion navigimi i instaluar.",
                    fontSize = 14.sp,
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.padding(vertical = 12.dp)
                )
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    items(availableOptions) { option ->
                        Surface(
                            onClick = {
                                try {
                                    option.action(context, latitude, longitude, placeName)
                                } catch (e: Exception) {
                                    onShowSnackbar("Nuk mund të hapej aplikacioni: ${e.message}")
                                }
                                onDismiss()
                            },
                            shape = MaterialTheme.shapes.medium,
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("nav_option_${option.id}")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = option.title,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}
