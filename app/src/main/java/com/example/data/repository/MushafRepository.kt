package com.example.data.repository

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import java.io.File

class MushafRepository(private val context: Context) {

    private fun copyAssetDb(assetPath: String, outName: String): File {
        val outFile = File(context.filesDir, outName)
        if (!outFile.exists()) {
            context.assets.open(assetPath).use { input ->
                outFile.outputStream().use { output -> input.copyTo(output) }
            }
        }
        return outFile
    }

    fun openLayoutDb(): SQLiteDatabase {
        val f = copyAssetDb("qul/mushaf-layout/kfgqpc-v4-layout-1441h-print/qpc-v4-tajweed-15-lines.db", "qpc-v4-layout.db")
        return SQLiteDatabase.openDatabase(f.absolutePath, null, SQLiteDatabase.OPEN_READONLY)
    }

    fun openUthmaniDb(): SQLiteDatabase {
        val f = copyAssetDb("qul/quran-script/uthmani-word-by-word/uthmani.db", "uthmani-wbw.db")
        return SQLiteDatabase.openDatabase(f.absolutePath, null, SQLiteDatabase.OPEN_READONLY)
    }

    fun getPageLines(pageNumber: Int): List<Triple<Int, Int, Pair<Int, Int>>> {
        // returns list of (lineNumber, firstWordId, lastWordId)
        val db = openLayoutDb()
        val list = mutableListOf<Triple<Int, Int, Pair<Int, Int>>>()
        db.rawQuery(
            "SELECT line_number, first_word_id, last_word_id FROM pages WHERE page_number=? ORDER BY line_number",
            arrayOf(pageNumber.toString())
        ).use { c ->
            while (c.moveToNext()) {
                val line = c.getInt(0)
                val first = c.getString(1)
                val last = c.getString(2)
                val firstId = first.toIntOrNull() ?: 0
                val lastId = last.toIntOrNull() ?: 0
                list.add(Triple(line, firstId, Pair(firstId, lastId)))
            }
        }
        db.close()
        return list
    }

    fun getWordText(wordId: Int): String? {
        val db = openUthmaniDb()
        var text: String? = null
        db.rawQuery("SELECT text FROM words WHERE id=?", arrayOf(wordId.toString())).use { c ->
            if (c.moveToFirst()) text = c.getString(0)
        }
        db.close()
        return text
    }

    fun getPageInfo(): Pair<Int, Int> {
        val db = openLayoutDb()
        var pages = 604
        var lines = 15
        db.rawQuery("SELECT number_of_pages, lines_per_page FROM info", null).use { c ->
            if (c.moveToFirst()) {
                pages = c.getInt(0)
                lines = c.getInt(1)
            }
        }
        db.close()
        return Pair(pages, lines)
    }
}
