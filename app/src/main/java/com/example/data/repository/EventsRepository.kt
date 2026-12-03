package com.example.data.repository

import android.content.Context
import com.example.data.models.EventsArticleContent
import kotlinx.serialization.json.Json
import java.io.InputStream
import java.nio.charset.Charset

class EventsRepository(private val context: Context) {
    private val json = Json { ignoreUnknownKeys = true }

    private fun loadJSONFromAsset(fileName: String): String? {
        return try {
            val inputStream: InputStream = context.assets.open(fileName)
            val size: Int = inputStream.available()
            val buffer = ByteArray(size)
            inputStream.read(buffer)
            inputStream.close()
            String(buffer, Charset.forName("UTF-8"))
        } catch (ex: Exception) {
            ex.printStackTrace()
            null
        }
    }

    fun getArticle(articleId: String): EventsArticleContent? {
        val path = "library/events/$articleId/article.json"
        val contentJson = loadJSONFromAsset(path) ?: return null
        return try {
            json.decodeFromString<EventsArticleContent>(contentJson)
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }
    
    fun getAllArticles(): List<EventsArticleContent> {
        val path = "library/events"
        val articles = mutableListOf<EventsArticleContent>()
        try {
            val list = context.assets.list(path)
            if (list != null) {
                for (dir in list) {
                    val contentJson = loadJSONFromAsset("$path/$dir/article.json")
                    if (contentJson != null) {
                        try {
                            val article = json.decodeFromString<EventsArticleContent>(contentJson)
                            articles.add(article)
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
}
