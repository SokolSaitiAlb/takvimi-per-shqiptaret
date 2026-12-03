package com.example.data.repository

import android.content.Context
import com.example.data.models.HadithCollectionMeta
import com.example.data.models.HadithItem
import com.example.data.models.HadithTopicsMeta
import com.example.data.preferences.HadithPreferencesManager
import kotlinx.serialization.json.Json
import java.io.InputStream
import java.nio.charset.Charset
import java.util.Calendar

class HadithRepository(
    private val context: Context,
    private val preferencesManager: HadithPreferencesManager = HadithPreferencesManager(context)
) {
    private val json = Json { ignoreUnknownKeys = true }

    // Memory cache for sub-millisecond response times
    private var cachedAllHadiths: List<HadithItem>? = null

    private fun loadJSONFromAsset(fileName: String): String? {
        return try {
            context.assets.open(fileName).bufferedReader(Charsets.UTF_8).use { it.readText() }
        } catch (ex: Exception) {
            null
        }
    }

    private fun listAssetFiles(path: String): List<String> {
        return try {
            context.assets.list(path)?.toList() ?: emptyList()
        } catch (e: Exception) {
            emptyList()
        }
    }

    fun getAllHadiths(): List<HadithItem> {
        cachedAllHadiths?.let { return it }

        val hadiths = mutableListOf<HadithItem>()

        // 1. Nawawi 40
        val nawawiFiles = listAssetFiles("library/hadith/nawawi40")
        for (f in nawawiFiles) {
            if (f.startsWith("hadith_") && f.endsWith(".json")) {
                loadJSONFromAsset("library/hadith/nawawi40/$f")?.let { raw ->
                    try {
                        hadiths.add(json.decodeFromString<HadithItem>(raw))
                    } catch (e: Exception) {
                        e.printStackTrace()
                    }
                }
            }
        }

        // 2. Buhari
        val bukhariFiles = listAssetFiles("library/hadith/bukhari/books")
        for (f in bukhariFiles) {
            if (f.endsWith(".json")) {
                loadJSONFromAsset("library/hadith/bukhari/books/$f")?.let { raw ->
                    try {
                        hadiths.add(json.decodeFromString<HadithItem>(raw))
                    } catch (e: Exception) {
                        e.printStackTrace()
                    }
                }
            }
        }

        // 3. Muslim
        val muslimFiles = listAssetFiles("library/hadith/muslim/books")
        for (f in muslimFiles) {
            if (f.endsWith(".json")) {
                loadJSONFromAsset("library/hadith/muslim/books/$f")?.let { raw ->
                    try {
                        hadiths.add(json.decodeFromString<HadithItem>(raw))
                    } catch (e: Exception) {
                        e.printStackTrace()
                    }
                }
            }
        }

        // 4. Rijadus Salihin
        val riyadFiles = listAssetFiles("library/hadith/riyadus_salihin/chapters")
        for (f in riyadFiles) {
            if (f.endsWith(".json")) {
                loadJSONFromAsset("library/hadith/riyadus_salihin/chapters/$f")?.let { raw ->
                    try {
                        hadiths.add(json.decodeFromString<HadithItem>(raw))
                    } catch (e: Exception) {
                        e.printStackTrace()
                    }
                }
            }
        }

        // 5. Topics
        val topicFiles = listAssetFiles("library/hadith/topics")
        for (f in topicFiles) {
            if (f.endsWith(".json") && f != "metadata.json") {
                loadJSONFromAsset("library/hadith/topics/$f")?.let { raw ->
                    try {
                        hadiths.add(json.decodeFromString<HadithItem>(raw))
                    } catch (e: Exception) {
                        e.printStackTrace()
                    }
                }
            }
        }

        cachedAllHadiths = hadiths
        return hadiths
    }

    fun getHadithById(id: String): HadithItem? {
        return getAllHadiths().find { it.id == id }
    }

    fun getNawawi40Meta(): HadithCollectionMeta? {
        val raw = loadJSONFromAsset("library/hadith/nawawi40/metadata.json") ?: return null
        return try {
            json.decodeFromString<HadithCollectionMeta>(raw)
        } catch (e: Exception) {
            null
        }
    }

    fun getNawawi40(): List<HadithItem> {
        return getAllHadiths().filter { it.collection.contains("Nevevi", ignoreCase = true) || it.id.startsWith("nawawi_") }
    }

    fun getBukhariMeta(): HadithCollectionMeta? {
        val raw = loadJSONFromAsset("library/hadith/bukhari/metadata.json") ?: return null
        return try {
            json.decodeFromString<HadithCollectionMeta>(raw)
        } catch (e: Exception) {
            null
        }
    }

    fun getBukhariHadiths(): List<HadithItem> {
        return getAllHadiths().filter { it.collection.contains("Buhari", ignoreCase = true) || it.id.startsWith("bukhari_") }
    }

    fun getMuslimMeta(): HadithCollectionMeta? {
        val raw = loadJSONFromAsset("library/hadith/muslim/metadata.json") ?: return null
        return try {
            json.decodeFromString<HadithCollectionMeta>(raw)
        } catch (e: Exception) {
            null
        }
    }

    fun getMuslimHadiths(): List<HadithItem> {
        return getAllHadiths().filter { it.collection.contains("Muslim", ignoreCase = true) || it.id.startsWith("muslim_") }
    }

    fun getRiyadMeta(): HadithCollectionMeta? {
        val raw = loadJSONFromAsset("library/hadith/riyadus_salihin/metadata.json") ?: return null
        return try {
            json.decodeFromString<HadithCollectionMeta>(raw)
        } catch (e: Exception) {
            null
        }
    }

    fun getRiyadHadiths(): List<HadithItem> {
        return getAllHadiths().filter { it.collection.contains("Rijad", ignoreCase = true) || it.id.startsWith("riyad_") }
    }

    fun getTopicsMeta(): HadithTopicsMeta? {
        val raw = loadJSONFromAsset("library/hadith/topics/metadata.json") ?: return null
        return try {
            json.decodeFromString<HadithTopicsMeta>(raw)
        } catch (e: Exception) {
            null
        }
    }

    fun getTopicHadiths(topicKey: String? = null): List<HadithItem> {
        val all = getAllHadiths()
        if (topicKey == null) return all.filter { it.collection.contains("Tema", ignoreCase = true) || it.id.startsWith("topic_") }
        return all.filter { item ->
            item.keywords.any { it.contains(topicKey, ignoreCase = true) } ||
            item.book.contains(topicKey, ignoreCase = true) ||
            item.chapter.contains(topicKey, ignoreCase = true) ||
            item.id.contains(topicKey, ignoreCase = true)
        }
    }

    fun getDailyHadith(): HadithItem {
        val savedDailyId = preferencesManager.getDailyHadithIdForToday()
        if (savedDailyId.isNotBlank()) {
            getHadithById(savedDailyId)?.let { return it }
        }

        val all = getAllHadiths()
        if (all.isEmpty()) {
            return HadithItem(
                id = "fallback",
                title = "Dhia e Veprave",
                collection = "40 Hadithet e Imam Neveviut",
                arabic = "إِنَّمَا الأَعْمَالُ بِالنِّيَّاتِ",
                translation = "Vërtet veprat vlerësohen sipas qëllimit.",
                narrator = "Omer ibn el-Hattab (r.a.)",
                authenticity = "Sahih"
            )
        }

        val calendar = Calendar.getInstance()
        val dayOfYear = calendar.get(Calendar.DAY_OF_YEAR)
        val selectedIndex = dayOfYear % all.size
        val selected = all[selectedIndex]
        preferencesManager.setDailyHadithIdForToday(selected.id)
        return selected
    }

    fun getRandomHadith(): HadithItem {
        val all = getAllHadiths()
        if (all.isEmpty()) return getDailyHadith()
        return all.shuffled().first()
    }

    fun searchHadiths(query: String): List<HadithItem> {
        if (query.isBlank()) return emptyList()
        val trimmed = query.trim()
        return getAllHadiths().filter { item ->
            item.title.contains(trimmed, ignoreCase = true) ||
            item.translation.contains(trimmed, ignoreCase = true) ||
            item.arabic.contains(trimmed) ||
            item.transliteration.contains(trimmed, ignoreCase = true) ||
            item.narrator.contains(trimmed, ignoreCase = true) ||
            item.collection.contains(trimmed, ignoreCase = true) ||
            item.book.contains(trimmed, ignoreCase = true) ||
            item.chapter.contains(trimmed, ignoreCase = true) ||
            item.explanation.contains(trimmed, ignoreCase = true) ||
            item.keywords.any { it.contains(trimmed, ignoreCase = true) } ||
            item.lessons.any { it.contains(trimmed, ignoreCase = true) } ||
            item.benefits.any { it.contains(trimmed, ignoreCase = true) }
        }
    }

    // Smart Recommendation Engine based on context
    fun getContextualRecommendations(): List<HadithItem> {
        val calendar = Calendar.getInstance()
        val dayOfWeek = calendar.get(Calendar.DAY_OF_WEEK) // Calendar.FRIDAY == 6
        val hourOfDay = calendar.get(Calendar.HOUR_OF_DAY)
        val all = getAllHadiths()

        val recommended = mutableListOf<HadithItem>()

        // Friday
        if (dayOfWeek == Calendar.FRIDAY) {
            val fridayHadiths = all.filter {
                it.keywords.contains("jumuah") || it.keywords.contains("namazi") || it.chapter.contains("Xhuma", ignoreCase = true)
            }
            if (fridayHadiths.isNotEmpty()) recommended.addAll(fridayHadiths.take(2))
        }

        // Time of day
        if (hourOfDay in 5..10) {
            // Morning -> Dhikr & Intentions
            val morningHadiths = all.filter {
                it.keywords.contains("dhikri") || it.keywords.contains("nijeti") || it.title.contains("mëngjes", ignoreCase = true)
            }
            recommended.addAll(morningHadiths.take(2))
        } else if (hourOfDay in 20..23 || hourOfDay in 0..4) {
            // Night -> Prayer & Forgiveness
            val nightHadiths = all.filter {
                it.keywords.contains("namazi") || it.keywords.contains("pendimi") || it.title.contains("gjum", ignoreCase = true)
            }
            recommended.addAll(nightHadiths.take(2))
        }

        // General recommendations if empty or small
        if (recommended.size < 3) {
            val nawawi = getNawawi40()
            if (nawawi.isNotEmpty()) recommended.add(nawawi.first())
            val riyad = getRiyadHadiths()
            if (riyad.isNotEmpty()) recommended.add(riyad.first())
        }

        return recommended.distinctBy { it.id }
    }
}
