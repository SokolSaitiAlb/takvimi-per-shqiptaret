package com.example.data.repository

import android.content.Context
import com.example.data.models.HistoryArticleContent
import kotlinx.serialization.json.Json
import java.io.InputStream
import java.nio.charset.Charset

class IslamicHistoryRepository(private val context: Context) {
    private val json = Json { ignoreUnknownKeys = true }

    fun getArticle(articleId: String): HistoryArticleContent? {
        val paths = listOf(
            "library/history/$articleId/article.json",
            "library/history/$articleId/content.json"
        )
        for (path in paths) {
            try {
                val inputStream: InputStream = context.assets.open(path)
                val size: Int = inputStream.available()
                val buffer = ByteArray(size)
                inputStream.read(buffer)
                inputStream.close()
                val jsonString = String(buffer, Charset.forName("UTF-8"))
                return json.decodeFromString<HistoryArticleContent>(jsonString)
            } catch (ex: Exception) {
                // Try next path
            }
        }
        return null
    }

    fun getAllArticles(): List<HistoryArticleContent> {
        val articles = mutableListOf<HistoryArticleContent>()
        val path = "library/history"
        try {
            val list = context.assets.list(path) ?: emptyArray()
            for (dir in list) {
                if (dir.endsWith(".json")) continue
                val article = getArticle(dir)
                if (article != null) {
                    articles.add(article)
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
        return articles
    }
}
