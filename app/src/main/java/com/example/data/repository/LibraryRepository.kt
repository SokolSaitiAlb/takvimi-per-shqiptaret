package com.example.data.repository

import android.content.Context
import com.example.data.models.LibraryArticleContent
import com.example.data.models.LibraryArticleMetadata
import com.example.data.models.LibraryCategory
import kotlinx.serialization.json.Json
import java.io.InputStream
import java.nio.charset.Charset

class LibraryRepository(private val context: Context) {
    private val json = Json { ignoreUnknownKeys = true }

    fun getCategories(): List<LibraryCategory> {
        return listOf(
            LibraryCategory("tawhid", "Teuhidi", "AutoAwesome", "Monoteizmi Islam dhe Shtyllat e Besimit"),
            LibraryCategory("adhurimet", "Adhurimet", "Mosque", "Haxhi, Umre, Zekati etj."),
            LibraryCategory("events", "Ngjarjet Islame", "Event", "Muharremi, Ashura, Mevludi etj."),
            LibraryCategory("prophets", "Profetët", "Person", "Historia e Profetëve (A.S.)"),
            LibraryCategory("companions", "Sahabët", "People", "Shokët e Profetit ﷺ"),
            LibraryCategory("history", "Historia Islame", "History", "Nga fillimi i shpalljes deri më sot"),
            LibraryCategory("aqidah", "Akide", "MenuBook", "Gjashtë Shtyllat e Besimit"),
            LibraryCategory("fiqh", "Fikhu", "Gavel", "Rregullat Fetare, Adhurimet dhe Praktika"),
            LibraryCategory("allah_names", "99 Emrat e Allahut", "Star", "Kuptimet dhe shpjegimet"),
            LibraryCategory("adhkar", "Dhikri dhe Lutjet", "MenuBook", "Adhkare ditore, lutje nga Kurani dhe Sunneti"),
            LibraryCategory("hadith", "Hadithet", "MenuBook", "40 Hadithet, Buhari, Muslim, Rijadus Salihin dhe sipas Temave")
        )
    }

    private fun loadJSONFromAsset(fileName: String): String? {
        return try {
            context.assets.open(fileName).bufferedReader(Charsets.UTF_8).use { it.readText() }
        } catch (ex: Exception) {
            ex.printStackTrace()
            null
        }
    }

    fun getArticlesInCategory(categoryId: String): List<LibraryArticleMetadata> {
        val path = "library/$categoryId"
        val articles = mutableListOf<LibraryArticleMetadata>()
        try {
            val list = context.assets.list(path)
            if (list != null) {
                for (dir in list) {
                    val metadataJson = loadJSONFromAsset("$path/$dir/metadata.json")
                    if (metadataJson != null) {
                        try {
                            val metadata = json.decodeFromString<LibraryArticleMetadata>(metadataJson)
                            articles.add(metadata)
                        } catch (e: Exception) {
                            e.printStackTrace()
                        }
                    }
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
        return articles
    }

    fun getArticleContent(categoryId: String, articleId: String): LibraryArticleContent? {
        val path = "library/$categoryId/$articleId/content.json"
        val contentJson = loadJSONFromAsset(path) ?: return null
        return try {
            json.decodeFromString<LibraryArticleContent>(contentJson)
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }
}
