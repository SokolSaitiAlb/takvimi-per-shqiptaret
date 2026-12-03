package com.example.data.repository

import android.content.Context
import com.example.data.models.AqidahArticleContent
import kotlinx.serialization.json.Json
import java.io.InputStream
import java.nio.charset.Charset

class AqidahRepository(private val context: Context) {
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

    fun getArticle(articleId: String): AqidahArticleContent? {
        val path = "library/aqidah/$articleId/article.json"
        val contentJson = loadJSONFromAsset(path) ?: return null
        return try {
            json.decodeFromString<AqidahArticleContent>(contentJson)
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    fun getAllArticles(): List<AqidahArticleContent> {
        val list = mutableListOf<AqidahArticleContent>()
        val articleIds = listOf(
            "introduction",
            "six_pillars",
            "belief_allah",
            "belief_angels",
            "belief_books",
            "belief_prophets",
            "belief_last_day",
            "belief_qadr"
        )
        for (id in articleIds) {
            val article = getArticle(id)
            if (article != null) {
                list.add(article)
            }
        }
        return list
    }
}
