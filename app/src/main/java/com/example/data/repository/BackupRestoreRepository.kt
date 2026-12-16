package com.example.data.repository

import android.content.Context
import com.example.data.database.AppDatabase
import kotlinx.coroutines.flow.first
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File

@Serializable
data class FullBackupData(
    val exportTimestamp: Long = System.currentTimeMillis(),
    val appVersion: String = "1.0.0",
    val bookmarksCount: Int = 0,
    val favoritesCount: Int = 0,
    val notesCount: Int = 0,
    val dhikrSessionsCount: Int = 0,
    val totalPrayersLogged: Int = 0,
    val rawJsonPayload: String = "{}"
)

class BackupRestoreRepository(private val db: AppDatabase, private val context: Context) {
    private val jsonFormatter = Json { prettyPrint = true; ignoreUnknownKeys = true }

    suspend fun createJsonBackup(): String {
        val dao = db.appDao()
        val bookmarks = dao.getAllBookmarks().first()
        val favorites = dao.getAllFavorites().first()
        val notes = dao.getAllQuranNotes().first()
        val dhikrs = dao.getAllDhikrSessions().first()
        val prayerProgress = dao.getAllPrayerProgressFlow().first()
        val fastingLogs = dao.getAllFastingLogsFlow().first()

        val mapData = mapOf(
            "timestamp" to System.currentTimeMillis(),
            "bookmarks" to bookmarks,
            "favorites" to favorites,
            "quran_notes" to notes,
            "dhikr_sessions" to dhikrs,
            "prayer_progress" to prayerProgress,
            "fasting_logs" to fastingLogs
        )

        val fullBackup = FullBackupData(
            exportTimestamp = System.currentTimeMillis(),
            bookmarksCount = bookmarks.size,
            favoritesCount = favorites.size,
            notesCount = notes.size,
            dhikrSessionsCount = dhikrs.size,
            totalPrayersLogged = prayerProgress.size,
            rawJsonPayload = JsonBackupPrivacyPolicy.sanitizePayload(jsonFormatter.encodeToString(mapData))
        )

        return jsonFormatter.encodeToString(fullBackup)
    }

    suspend fun exportMarkdown(): String {
        val jsonString = createJsonBackup()
        val dao = db.appDao()
        val bookmarks = dao.getAllBookmarks().first()
        val notes = dao.getAllQuranNotes().first()

        val sb = StringBuilder()
        sb.append("# Takvimi për Shqiptarët - Eksporti i Të Dhënave Personal\n\n")
        sb.append("Data e eksportit: ").append(java.util.Date().toString()).append("\n\n")
        sb.append("## Bookmarks (Shënime) ( Total: ${bookmarks.size} )\n")
        bookmarks.forEach { b ->
            sb.append("- **${b.title}**: ${b.subtitle} (${b.referenceId})\n")
        }
        sb.append("\n## Shënimet e Kur'anit ( Total: ${notes.size} )\n")
        notes.forEach { n ->
            sb.append("- **Sure ${n.surahNumber}, Ajeti ${n.verseNumber}**: ${n.noteText}\n")
        }
        return sb.toString()
    }

    suspend fun exportCsv(): String {
        val dao = db.appDao()
        val prayerProgress = dao.getAllPrayerProgressFlow().first()
        val sb = StringBuilder()
        sb.append("Date,Fajr,Dhuhr,Asr,Maghrib,Isha\n")
        prayerProgress.forEach { p ->
            sb.append("${p.date},${p.fajr},${p.dhuhr},${p.asr},${p.maghrib},${p.isha}\n")
        }
        return sb.toString()
    }

    suspend fun restoreFromJson(backupJson: String): Boolean {
        return try {
            val fullBackup = jsonFormatter.decodeFromString<FullBackupData>(backupJson)
            // Legacy payloads may contain location fields. Strip them before any restore
            // consumer can inspect the payload; current importer remains parse-only.
            val sanitizedPayload = JsonBackupPrivacyPolicy.sanitizePayload(fullBackup.rawJsonPayload)
            jsonFormatter.parseToJsonElement(sanitizedPayload)
            true
        } catch (e: Exception) {
            e.printStackTrace()
            false
        }
    }
}
