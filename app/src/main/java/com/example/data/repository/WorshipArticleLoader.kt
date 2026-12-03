package com.example.data.repository

import android.content.Context
import com.example.data.models.WorshipArticleContent
import kotlinx.serialization.json.Json
import java.io.InputStream
import java.nio.charset.Charset

class WorshipArticleLoader(private val context: Context) {
    private val json = Json { ignoreUnknownKeys = true }

    fun loadArticle(articleId: String): WorshipArticleContent? {
        val path = "library/adhurimet/$articleId/article.json"
        return loadJSONFromAsset(path)?.let { contentJson ->
            try {
                json.decodeFromString<WorshipArticleContent>(contentJson)
            } catch (e: Exception) {
                e.printStackTrace()
                null
            }
        }
    }

    fun getAllArticleIds(): List<String> {
        val path = "library/adhurimet"
        return try {
            context.assets.list(path)?.toList() ?: emptyList()
        } catch (e: Exception) {
            e.printStackTrace()
            emptyList()
        }
    }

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
}
