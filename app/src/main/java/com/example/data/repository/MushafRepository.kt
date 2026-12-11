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
}
