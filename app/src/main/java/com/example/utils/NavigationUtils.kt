package com.example.utils

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast

object NavigationUtils {

    /**
     * Launches Android Intent Chooser for turn-by-turn navigation without hardcoding proprietary SDKs.
     * Uses standard Geo URI intent `geo:lat,lng?q=lat,lng(Title)` supporting open-source navigation apps
     * (Organic Maps, OsmAnd, Magic Earth, Waze, Maps.me, Google Maps, etc.).
     */
    fun launchNavigationChooser(context: Context, lat: Double, lng: Double, title: String) {
        try {
            val encodedTitle = Uri.encode(title)
            val uriStr = "geo:$lat,$lng?q=$lat,$lng($encodedTitle)"
            val mapIntent = Intent(Intent.ACTION_VIEW, Uri.parse(uriStr))

            val chooserIntent = Intent.createChooser(mapIntent, "Zgjidh aplikacionin e navigimit:")
            chooserIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)

            context.startActivity(chooserIntent)
        } catch (e: Exception) {
            try {
                // Browser fallback to OpenStreetMap
                val webUri = Uri.parse("https://www.openstreetmap.org/?mlat=$lat&mlon=$lng#map=17/$lat/$lng")
                val webIntent = Intent(Intent.ACTION_VIEW, webUri).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(webIntent)
            } catch (ex: Exception) {
                Toast.makeText(context, "Nuk u mundësua hapja e navigimit", Toast.LENGTH_SHORT).show()
            }
        }
    }
}
