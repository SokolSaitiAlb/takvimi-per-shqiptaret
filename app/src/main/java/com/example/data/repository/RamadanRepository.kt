package com.example.data.repository

import android.content.Context
import com.example.data.models.*
import kotlinx.serialization.json.Json
import java.io.InputStream
import java.nio.charset.Charset

class RamadanRepository(private val context: Context) {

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

    fun getMetadata(): KnowledgeMetadata? {
        val str = loadJSONFromAsset("islamic_content/ramadan/metadata.json") ?: return null
        return try { json.decodeFromString(str) } catch (e: Exception) { null }
    }

    fun getHistory(): List<ArticleItem> {
        val str = loadJSONFromAsset("islamic_content/ramadan/history.json") ?: return emptyList()
        return try { json.decodeFromString(str) } catch (e: Exception) { emptyList() }
    }

    fun getSunnahs(): List<ArticleItem> {
        val str = loadJSONFromAsset("islamic_content/ramadan/sunnah.json") ?: return emptyList()
        return try { json.decodeFromString(str) } catch (e: Exception) { emptyList() }
    }

    fun getFaqs(): List<FaqItem> {
        val str = loadJSONFromAsset("islamic_content/ramadan/faq.json") ?: return emptyList()
        return try { json.decodeFromString(str) } catch (e: Exception) { emptyList() }
    }

    fun getHadiths(): List<KnowledgeHadith> {
        val str = loadJSONFromAsset("islamic_content/ramadan/hadiths.json") ?: return emptyList()
        return try { json.decodeFromString(str) } catch (e: Exception) { emptyList() }
    }

    fun getAyahs(): List<KnowledgeAyah> {
        val str = loadJSONFromAsset("islamic_content/ramadan/ayahs.json") ?: return emptyList()
        return try { json.decodeFromString(str) } catch (e: Exception) { emptyList() }
    }

    fun getDhikr(): List<KnowledgeDhikr> {
        val str = loadJSONFromAsset("islamic_content/ramadan/dhikr.json") ?: return emptyList()
        return try { json.decodeFromString(str) } catch (e: Exception) { emptyList() }
    }

    fun getDuas(): List<KnowledgeDhikr> {
        val str = loadJSONFromAsset("islamic_content/ramadan/duas.json") ?: return emptyList()
        return try { json.decodeFromString(str) } catch (e: Exception) { emptyList() }
    }

    fun getTimeline(): List<TimelineItem> {
        val str = loadJSONFromAsset("islamic_content/ramadan/timeline.json") ?: return emptyList()
        return try { json.decodeFromString(str) } catch (e: Exception) { emptyList() }
    }

    fun getItikaf(): CustomSection? {
        val str = loadJSONFromAsset("islamic_content/ramadan/itikaf.json") ?: return null
        return try { json.decodeFromString(str) } catch (e: Exception) { null }
    }

    fun getZakat(): CustomSection? {
        val str = loadJSONFromAsset("islamic_content/ramadan/zakat.json") ?: return null
        return try { json.decodeFromString(str) } catch (e: Exception) { null }
    }

    fun getLaylatulQadr(): CustomSection? {
        val str = loadJSONFromAsset("islamic_content/ramadan/laylatul_qadr.json") ?: return null
        return try { json.decodeFromString(str) } catch (e: Exception) { null }
    }
}
