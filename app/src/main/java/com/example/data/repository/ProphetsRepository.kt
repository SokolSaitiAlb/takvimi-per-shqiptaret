package com.example.data.repository

import android.content.Context
import com.example.data.models.ProphetArticleContent
import kotlinx.serialization.json.Json
import java.io.InputStream
import java.nio.charset.Charset

class ProphetsRepository(private val context: Context) {
    private val json = Json { ignoreUnknownKeys = true }

    fun getArticle(articleId: String): ProphetArticleContent? {
        val path = "library/prophets/$articleId/article.json"
        return try {
            val inputStream: InputStream = context.assets.open(path)
            val size: Int = inputStream.available()
            val buffer = ByteArray(size)
            inputStream.read(buffer)
            inputStream.close()
            val jsonString = String(buffer, Charset.forName("UTF-8"))
            json.decodeFromString<ProphetArticleContent>(jsonString)
        } catch (ex: Exception) {
            ex.printStackTrace()
            null
        }
    }

    fun getAllArticles(): List<ProphetArticleContent> {
        val articles = mutableListOf<ProphetArticleContent>()
        val path = "library/prophets"
        try {
            val list = context.assets.list(path) ?: emptyArray()
            for (dir in list) {
                if (dir == "metadata.json") continue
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
