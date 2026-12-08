package com.example.data.repository

import android.content.Context
import com.example.data.models.TawhidArticleContent
import kotlinx.serialization.json.Json
import java.io.InputStream
import java.nio.charset.Charset

class TawhidRepository(private val context: Context) {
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

    fun getArticle(articleId: String): TawhidArticleContent? {
        val path = "library/tawhid/$articleId/article.json"
        val contentJson = loadJSONFromAsset(path) ?: return null
        return try {
            json.decodeFromString<TawhidArticleContent>(contentJson)
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    fun getAllArticles(): List<TawhidArticleContent> {
        val list = mutableListOf<TawhidArticleContent>()
        val articleIds = listOf(
            "introduction",
            "rububiyyah",
            "uluhiyyah",
            "names_attributes",
            "shirk",
            "bidah",
            "kufr"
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
