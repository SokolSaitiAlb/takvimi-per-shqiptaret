package com.example.shortcuts

import android.content.Context
import android.content.Intent
import androidx.core.content.pm.ShortcutInfoCompat
import androidx.core.content.pm.ShortcutManagerCompat
import androidx.core.graphics.drawable.IconCompat
import com.example.MainActivity
import com.example.R

object AppShortcutManager {
    internal fun buildShortcuts(context: Context): List<ShortcutInfoCompat> = listOf(
        shortcut(context, "prayer_times", "Namazet", "Hap oraret e namazit", "HomeRoute", 0),
        shortcut(context, "quran", "Kurani", "Hap leximin e Kuranit", "QuranRoute", 1),
        shortcut(context, "qibla", "Kibla", "Hap busullën e Kiblës", "BusullaRoute", 2),
        shortcut(context, "dhikr", "Dhikër", "Hap numëruesin e dhikrit", "DhikrRoute", 3)
    )

    fun install(context: Context) {
        ShortcutManagerCompat.setDynamicShortcuts(context, buildShortcuts(context))
    }

    private fun shortcut(
        context: Context,
        id: String,
        shortLabel: String,
        longLabel: String,
        destination: String,
        rank: Int
    ): ShortcutInfoCompat {
        val intent = Intent(context, MainActivity::class.java).apply {
            action = Intent.ACTION_VIEW
            addFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_CLEAR_TOP or
                    Intent.FLAG_ACTIVITY_SINGLE_TOP
            )
            putExtra("destination", destination)
        }

        return ShortcutInfoCompat.Builder(context, id)
            .setShortLabel(shortLabel)
            .setLongLabel(longLabel)
            .setIcon(IconCompat.createWithResource(context, R.mipmap.ic_launcher))
            .setIntent(intent)
            .setRank(rank)
            .build()
    }
}
