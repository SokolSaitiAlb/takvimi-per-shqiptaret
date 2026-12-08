package com.example.data.repository

import android.content.Context
import com.example.data.models.FiqhArticleContent
import kotlinx.serialization.json.Json
import java.io.InputStream
import java.nio.charset.Charset

class FiqhRepository(private val context: Context) {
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

    fun getArticle(articleId: String): FiqhArticleContent? {
        val path = "library/fiqh/$articleId/article.json"
        val contentJson = loadJSONFromAsset(path) ?: return null
        return try {
            json.decodeFromString<FiqhArticleContent>(contentJson)
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    fun getAllArticles(): List<FiqhArticleContent> {
        val list = mutableListOf<FiqhArticleContent>()
        val articleIds = listOf(
            "taharah",
            "wudu",
            "ghusl",
            "tayammum",
            "prayer",
            "fasting",
            "zakat",
            "hajj",
            "marriage",
            "inheritance",
            "trade",
            "halal_haram"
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
