package com.example.data.repository

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import com.example.data.licensing.QuranAssetClearanceRegistry
import java.io.File

class MushafRepository(private val context: Context) {

    private val clearanceRegistry = QuranAssetClearanceRegistry.load(context)

    private val layoutDbAsset = "qul/mushaf-layout/kfgqpc-v4-layout-1441h-print/qpc-v4-tajweed-15-lines.db"
    private val uthmaniDbAsset = "qul/quran-script/uthmani-word-by-word/uthmani.db"
    private val juzMetadataAsset = "qul/quran-metadata/juz/quran-metadata-juz.json"

    private val layoutDb: SQLiteDatabase? by lazy {
        if (!clearanceRegistry.isDistributable(layoutDbAsset)) return@lazy null
        try {
            val outFile = File(context.filesDir, "qpc-v4-layout.db")
            val bytes = clearanceRegistry.readAllowedBytes(context, layoutDbAsset) ?: return@lazy null
            outFile.writeBytes(bytes)
            SQLiteDatabase.openDatabase(outFile.absolutePath, null, SQLiteDatabase.OPEN_READONLY)
        } catch (_: Exception) {
            null
        }
    }

    private val uthmaniDb: SQLiteDatabase? by lazy {
        if (!clearanceRegistry.isDistributable(uthmaniDbAsset)) return@lazy null
        try {
            val outFile = File(context.filesDir, "uthmani-wbw.db")
            val bytes = clearanceRegistry.readAllowedBytes(context, uthmaniDbAsset) ?: return@lazy null
            outFile.writeBytes(bytes)
            SQLiteDatabase.openDatabase(outFile.absolutePath, null, SQLiteDatabase.OPEN_READONLY)
        } catch (_: Exception) {
            null
        }
    }

    fun isAvailable(): Boolean =
        clearanceRegistry.isDistributable(layoutDbAsset) &&
            clearanceRegistry.isDistributable(uthmaniDbAsset) &&
            clearanceRegistry.isDistributable(juzMetadataAsset)

    fun getPageInfo(): Pair<Int, Int> {
        if (!isAvailable()) return Pair(0, 0)
        val db = layoutDb ?: return Pair(0, 0)
        var pages = 0
        var lines = 0
        try {
            db.rawQuery("SELECT number_of_pages, lines_per_page FROM info", null).use { c ->
                if (c.moveToFirst()) {
                    pages = c.getInt(0)
                    lines = c.getInt(1)
                }
            }
        } catch (_: Exception) {
            return Pair(0, 0)
        }
        return Pair(pages, lines)
    }

    fun getPageLines(pageNumber: Int): List<Pair<Int, Pair<Int, Int>>> {
        if (!isAvailable()) return emptyList()
        val db = layoutDb ?: return emptyList()
        val list = mutableListOf<Pair<Int, Pair<Int, Int>>>()
        try {
            db.rawQuery(
                "SELECT line_number, first_word_id, last_word_id FROM pages WHERE page_number=? ORDER BY line_number",
                arrayOf(pageNumber.toString())
            ).use { c ->
                while (c.moveToNext()) {
                    val line = c.getInt(0)
                    val firstId = c.getString(1).toIntOrNull() ?: 0
                    val lastId = c.getString(2).toIntOrNull() ?: 0
                    list.add(Pair(line, Pair(firstId, lastId)))
                }
            }
        } catch (_: Exception) {
            return emptyList()
        }
        return list
    }

    fun getWordsText(firstId: Int, lastId: Int): List<String> {
        if (!isAvailable()) return emptyList()
        val db = uthmaniDb ?: return emptyList()
        if (firstId <= 0 || lastId < firstId) return emptyList()
        val ids = (firstId..lastId).toList()
        val placeholders = ids.joinToString(",") { "?" }
        val args = ids.map { it.toString() }.toTypedArray()
        val map = mutableMapOf<Int, String>()
        try {
            db.rawQuery("SELECT id, text FROM words WHERE id IN ($placeholders)", args).use { c ->
                while (c.moveToNext()) {
                    map[c.getInt(0)] = c.getString(1)
                }
            }
        } catch (_: Exception) {
            return emptyList()
        }
        return ids.mapNotNull { map[it] }
    }

    fun getPageContent(pageNumber: Int): List<List<String>> {
        if (!isAvailable()) return emptyList()
        return getPageLines(pageNumber).map { (_, range) ->
            getWordsText(range.first, range.second)
        }
    }

    fun getSurahStartPage(surahNumber: Int): Int? {
        if (!isAvailable()) return null
        val db = layoutDb ?: return null
        var page: Int? = null
        try {
            db.rawQuery(
                "SELECT MIN(page_number) FROM pages WHERE surah_number=?",
                arrayOf(surahNumber.toString())
            ).use { c ->
                if (c.moveToFirst() && !c.isNull(0)) page = c.getInt(0)
            }
        } catch (_: Exception) {
            return null
        }
        return page
    }

    fun getWordAyah(wordId: Int): Pair<Int, Int>? {
        if (!isAvailable()) return null
        val db = uthmaniDb ?: return null
        var result: Pair<Int, Int>? = null
        try {
            db.rawQuery("SELECT surah, ayah FROM words WHERE id=?", arrayOf(wordId.toString())).use { c ->
                if (c.moveToFirst()) result = Pair(c.getInt(0), c.getInt(1))
            }
        } catch (_: Exception) {
            return null
        }
        return result
    }

    fun getJuzStartPage(juzNumber: Int): Int? {
        if (!isAvailable()) return null
        val json = clearanceRegistry.readAllowedText(context, juzMetadataAsset) ?: return null
        val db = uthmaniDb ?: return null
        val layout = layoutDb ?: return null
        try {
            val obj = org.json.JSONObject(json)
            val juzObj = obj.optJSONObject(juzNumber.toString()) ?: return null
            val firstKey = juzObj.optString("first_verse_key", "")
            val parts = firstKey.split(":")
            if (parts.size != 2) return null
            val surah = parts[0].toIntOrNull() ?: return null
            val ayah = parts[1].toIntOrNull() ?: return null
            var firstWordId: Int? = null
            db.rawQuery(
                "SELECT MIN(id) FROM words WHERE surah=? AND ayah=?",
                arrayOf(surah.toString(), ayah.toString())
            ).use { c ->
                if (c.moveToFirst() && !c.isNull(0)) firstWordId = c.getInt(0)
            }
            val id = firstWordId ?: return null
            var page: Int? = null
            layout.rawQuery(
                "SELECT page_number FROM pages WHERE first_word_id<=? AND last_word_id>=? LIMIT 1",
                arrayOf(id.toString(), id.toString())
            ).use { c ->
                if (c.moveToFirst()) page = c.getInt(0)
            }
            return page
        } catch (_: Exception) {
            return null
        }
    }
}
