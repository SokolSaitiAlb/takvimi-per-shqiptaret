package com.example.data.repository

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import java.io.File

class MushafRepository(private val context: Context) {

    private val layoutDb: SQLiteDatabase by lazy {
        val outFile = File(context.filesDir, "qpc-v4-layout.db")
        if (!outFile.exists()) {
            context.assets.open("qul/mushaf-layout/kfgqpc-v4-layout-1441h-print/qpc-v4-tajweed-15-lines.db").use { input ->
                outFile.outputStream().use { output -> input.copyTo(output) }
            }
        }
        SQLiteDatabase.openDatabase(outFile.absolutePath, null, SQLiteDatabase.OPEN_READONLY)
    }

    private val uthmaniDb: SQLiteDatabase by lazy {
        val outFile = File(context.filesDir, "uthmani-wbw.db")
        if (!outFile.exists()) {
            context.assets.open("qul/quran-script/uthmani-word-by-word/uthmani.db").use { input ->
                outFile.outputStream().use { output -> input.copyTo(output) }
            }
        }
        SQLiteDatabase.openDatabase(outFile.absolutePath, null, SQLiteDatabase.OPEN_READONLY)
    }

    fun getPageInfo(): Pair<Int, Int> {
        var pages = 604
        var lines = 15
        layoutDb.rawQuery("SELECT number_of_pages, lines_per_page FROM info", null).use { c ->
            if (c.moveToFirst()) {
                pages = c.getInt(0)
                lines = c.getInt(1)
            }
        }
        return Pair(pages, lines)
    }

    fun getPageLines(pageNumber: Int): List<Pair<Int, Pair<Int, Int>>> {
        val list = mutableListOf<Pair<Int, Pair<Int, Int>>>()
        layoutDb.rawQuery(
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
        return list
    }

    fun getWordsText(firstId: Int, lastId: Int): List<String> {
        if (firstId <= 0 || lastId < firstId) return emptyList()
        val ids = (firstId..lastId).toList()
        val placeholders = ids.joinToString(",") { "?" }
        val args = ids.map { it.toString() }.toTypedArray()
        val map = mutableMapOf<Int, String>()
        uthmaniDb.rawQuery("SELECT id, text FROM words WHERE id IN ($placeholders)", args).use { c ->
            while (c.moveToNext()) {
                map[c.getInt(0)] = c.getString(1)
            }
        }
        return ids.mapNotNull { map[it] }
    }

    fun getPageContent(pageNumber: Int): List<List<String>> {
        return getPageLines(pageNumber).map { (_, range) ->
            getWordsText(range.first, range.second)
        }
    }

    fun getSurahStartPage(surahNumber: Int): Int? {
        var page: Int? = null
        layoutDb.rawQuery("SELECT MIN(page_number) FROM pages WHERE surah_number=?", arrayOf(surahNumber.toString())).use { c ->
            if (c.moveToFirst() && !c.isNull(0)) page = c.getInt(0)
        }
        return page
    }

    fun getWordAyah(wordId: Int): Pair<Int, Int>? {
        var result: Pair<Int, Int>? = null
        uthmaniDb.rawQuery("SELECT surah, ayah FROM words WHERE id=?", arrayOf(wordId.toString())).use { c ->
            if (c.moveToFirst()) result = Pair(c.getInt(0), c.getInt(1))
        }
        return result
    }

    fun getJuzStartPage(juzNumber: Int): Int? {
        val assetPath = "qul/quran-metadata/juz/quran-metadata-juz.json"
        val json = try { context.assets.open(assetPath).bufferedReader().use { it.readText() } } catch (e: Exception) { return null }
        val obj = org.json.JSONObject(json)
        val juzObj = obj.optJSONObject(juzNumber.toString()) ?: return null
        val firstKey = juzObj.optString("first_verse_key", "")
        val parts = firstKey.split(":")
        if (parts.size != 2) return null
        val surah = parts[0].toIntOrNull() ?: return null
        val ayah = parts[1].toIntOrNull() ?: return null
        // find first word id for that ayah
        var firstWordId: Int? = null
        uthmaniDb.rawQuery("SELECT MIN(id) FROM words WHERE surah=? AND ayah=?", arrayOf(surah.toString(), ayah.toString())).use { c ->
            if (c.moveToFirst() && !c.isNull(0)) firstWordId = c.getInt(0)
        }
        val id = firstWordId ?: return null
        // find page containing this word id
        var page: Int? = null
        layoutDb.rawQuery("SELECT page_number FROM pages WHERE first_word_id<=? AND last_word_id>=? LIMIT 1", arrayOf(id.toString(), id.toString())).use { c ->
            if (c.moveToFirst()) page = c.getInt(0)
        }
        return page
    }
}
