package com.example.data.repository

import android.content.Context
import com.example.data.models.AdhkarArticleContent
import com.example.data.models.AdhkarCategoryInfo
import com.example.data.models.LibraryArticleMetadata
import kotlinx.serialization.json.Json
import java.io.InputStream
import java.nio.charset.Charset
import java.util.Calendar

class AdhkarRepository(private val context: Context) {
    private val json = Json { ignoreUnknownKeys = true }
    private val cache = mutableMapOf<String, AdhkarArticleContent>()

    private val categoryList = listOf(
        AdhkarCategoryInfo("morning", "Dhikri i Mëngjesit", "WbSunny", "Adhkare autentike të agimit", 6),
        AdhkarCategoryInfo("evening", "Dhikri i Mbrëmjes", "NightsStay", "Lutje dhe adhkarë të mbrëmjes", 3),
        AdhkarCategoryInfo("after_prayer", "Dhikri pas Namazit", "Mosque", "Tasbihat pas namazeve farz", 4),
        AdhkarCategoryInfo("sleep", "Lutjet para Gjumit", "Bedtime", "Sunnetet dhe lutjet para gjumit", 3),
        AdhkarCategoryInfo("travel", "Lutjet e Udhëtimit", "DirectionsCar", "Mjetet, rruga dhe kthimi shëndosh", 2),
        AdhkarCategoryInfo("food", "Lutjet e Ushqimit", "Restaurant", "Etiketa e sofrës para e pas ngrënies", 2),
        AdhkarCategoryInfo("illness", "Lutjet gjatë Sëmundjes", "Healing", "Shërimi, rrukja dhe vizita e të sëmurit", 2),
        AdhkarCategoryInfo("rain", "Lutjet për Shi", "WaterDrop", "Reshjet, rrufeja, era dhe bereqeti", 2),
        AdhkarCategoryInfo("quran_duas", "Lutje nga Kurani", "MenuBook", "Lutjet e profetëve në Librin e Allahut", 4),
        AdhkarCategoryInfo("sunnah_duas", "Lutje nga Sunneti", "AutoAwesome", "Lutje profetike për çdo nevojë të jetës", 3)
    )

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

    fun getCategories(): List<AdhkarCategoryInfo> {
        return categoryList
    }

    fun getArticle(articleId: String): AdhkarArticleContent? {
        if (cache.containsKey(articleId)) {
            return cache[articleId]
        }
        val path = "library/adhkar/$articleId/article.json"
        val contentJson = loadJSONFromAsset(path) ?: return null
        return try {
            val content = json.decodeFromString<AdhkarArticleContent>(contentJson)
            cache[articleId] = content
            content
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    fun getAllArticles(): List<AdhkarArticleContent> {
        val list = mutableListOf<AdhkarArticleContent>()
        for (cat in categoryList) {
            val article = getArticle(cat.id)
            if (article != null) {
                list.add(article)
            }
        }
        return list
    }

    fun getRecommendedAdhkar(): List<AdhkarArticleContent> {
        val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        val dayOfWeek = Calendar.getInstance().get(Calendar.DAY_OF_WEEK)
        val recommendedIds = mutableListOf<String>()

        if (hour in 5..11) {
            recommendedIds.add("morning")
            recommendedIds.add("after_prayer")
        } else if (hour in 16..21) {
            recommendedIds.add("evening")
            recommendedIds.add("after_prayer")
        } else if (hour >= 22 || hour < 5) {
            recommendedIds.add("sleep")
            recommendedIds.add("sunnah_duas")
        } else {
            recommendedIds.add("sunnah_duas")
            recommendedIds.add("quran_duas")
        }

        if (dayOfWeek == Calendar.FRIDAY && !recommendedIds.contains("quran_duas")) {
            recommendedIds.add("quran_duas")
        }

        return recommendedIds.mapNotNull { getArticle(it) }
    }

    fun getRandomDua(): Pair<String, AdhkarArticleContent>? {
        val all = getAllArticles()
        if (all.isEmpty()) return null
        val article = all.random()
        return Pair(article.title, article)
    }

    fun getLibraryMetadataList(): List<LibraryArticleMetadata> {
        return categoryList.map {
            LibraryArticleMetadata(
                id = it.id,
                title = it.title,
                category = "adhkar",
                description = it.description,
                version = 1
            )
        }
    }
}
