package com.example.data.repository

import android.content.Context
import com.example.data.licensing.QuranAssetClearanceRegistry
import com.example.data.models.*
import kotlinx.coroutines.flow.first
import org.json.JSONArray
import org.json.JSONObject
import java.io.InputStream
import java.nio.charset.Charset

class AssetRepository(private val context: android.content.Context, private val locationRepository: com.example.data.repository.LocationRepository) {

    private val clearanceRegistry = QuranAssetClearanceRegistry.load(context)

    private fun loadJSONFromAsset(fileName: String): String? {
        return try {
            context.assets.open(fileName).bufferedReader(Charsets.UTF_8).use { it.readText() }
        } catch (ex: Exception) {
            ex.printStackTrace()
            null
        }
    }

    private fun loadQuranAsset(fileName: String): String? {
        if (!clearanceRegistry.isDistributable(fileName)) return null
        return clearanceRegistry.readAllowedText(context, fileName)
    }

    fun isQuranContentAvailable(): Boolean =
        clearanceRegistry.isDistributable("Quran/surahs.json")

    fun getSurahs(): List<Surah> {
        val jsonString = loadQuranAsset("Quran/surahs.json") ?: return emptyList()
        val list = mutableListOf<Surah>()
        try {
            val jsonArray = JSONArray(jsonString)
            for (i in 0 until jsonArray.length()) {
                val obj = jsonArray.getJSONObject(i)
                list.add(
                    Surah(
                        number = obj.getInt("number"),
                        name = obj.getString("name"),
                        meaning = obj.getString("meaning"),
                        arabic = obj.getString("arabic"),
                        verses = obj.getInt("verses"),
                        revelation = obj.getString("revelation")
                    )
                )
            }
        } catch (ex: Exception) {
            ex.printStackTrace()
        }
        return list
    }

    private var quranJsonObject: JSONObject? = null
    private var detailsJsonObject: JSONObject? = null

    @Synchronized
    private fun getQuranJSON(): JSONObject? {
        if (quranJsonObject == null) {
            val jsonString = loadQuranAsset("Quran/al-hasan-efendi-inline-footnotes Kurani.json")
            if (jsonString != null) {
                try {
                    quranJsonObject = JSONObject(jsonString)
                } catch (e: Exception) {
                    e.printStackTrace()
                }
            }
        }
        return quranJsonObject
    }

    @Synchronized
    private fun getDetailsJSON(): JSONObject? {
        if (detailsJsonObject == null) {
            val jsonString = loadQuranAsset("Quran/details.json")
            if (jsonString != null) {
                try {
                    detailsJsonObject = JSONObject(jsonString)
                } catch (e: Exception) {
                    e.printStackTrace()
                }
            }
        }
        return detailsJsonObject
    }

    private fun parseVerseTextAndFootnotes(rawText: String): Pair<String, List<String>> {
        val footnotes = mutableListOf<String>()
        val cleanTextBuilder = StringBuilder()
        var currentIndex = 0
        var footnoteIndex = 1

        while (currentIndex < rawText.length) {
            val openIndex = rawText.indexOf("[[", currentIndex)
            if (openIndex == -1) {
                cleanTextBuilder.append(rawText.substring(currentIndex))
                break
            }
            cleanTextBuilder.append(rawText.substring(currentIndex, openIndex))
            val closeIndex = rawText.indexOf("]]", openIndex + 2)
            if (closeIndex == -1) {
                cleanTextBuilder.append(rawText.substring(openIndex))
                break
            }
            val footnoteContent = rawText.substring(openIndex + 2, closeIndex).trim()
            if (footnoteContent.isNotEmpty()) {
                footnotes.add(footnoteContent)
                cleanTextBuilder.append(" [${footnoteIndex}]")
                footnoteIndex++
            }
            currentIndex = closeIndex + 2
        }
        return Pair(cleanTextBuilder.toString().trim(), footnotes)
    }

    fun getSurahVerses(surahNumber: Int): List<Verse> {
        if (!isQuranContentAvailable()) return emptyList()
        val surah = getSurahs().find { it.number == surahNumber } ?: return emptyList()

        val quranJsonText = loadQuranAsset("Quran/al-hasan-efendi-inline-footnotes Kurani.json")
            ?: return emptyList()
        val detailsJsonText = loadQuranAsset("Quran/details.json") ?: return emptyList()

        val quranJson = try {
            JSONObject(quranJsonText)
        } catch (_: Exception) {
            return emptyList()
        }
        val detailsJson = try {
            JSONObject(detailsJsonText)
        } catch (_: Exception) {
            return emptyList()
        }

        val detailsByVerse = mutableMapOf<Int, JSONObject>()
        if (detailsJson.has(surahNumber.toString())) {
            try {
                val array = detailsJson.getJSONArray(surahNumber.toString())
                for (i in 0 until array.length()) {
                    val obj = array.optJSONObject(i) ?: continue
                    val verseNumber = obj.optInt("verse", -1)
                    if (verseNumber > 0) detailsByVerse[verseNumber] = obj
                }
            } catch (_: Exception) {
                return emptyList()
            }
        }

        val list = mutableListOf<Verse>()
        for (v in 1..surah.verses) {
            val key = "$surahNumber:$v"
            val vObj = quranJson.optJSONObject(key) ?: continue
            val albanianRaw = vObj.optString("t", "")
            if (albanianRaw.isBlank()) continue
            val detailsObj = detailsByVerse[v] ?: continue
            val arabicText = detailsObj.optString("arabic", "")
            if (arabicText.isBlank()) continue
            val parsed = parseVerseTextAndFootnotes(albanianRaw)
            if (parsed.first.isBlank()) continue
            list.add(
                Verse(
                    verse = v,
                    arabic = arabicText,
                    albanian = parsed.first,
                    footnotes = parsed.second
                )
            )
        }
        return list
    }




    fun getEventsForYear(): List<HolidayEvent> {
        val basePath = locationRepository.resolveCurrentDatasetPath()
        
        var jsonString: String? = null
        if (basePath.isNotEmpty()) {
            try {
                val manifestStr = loadJSONFromAsset("${basePath}manifest.json")
                if (manifestStr != null) {
                    val manifest = org.json.JSONObject(manifestStr)
                    val fileName = manifest.getString("yearData")
                    jsonString = loadJSONFromAsset("$basePath$fileName")
                }
            } catch (e: Exception) { e.printStackTrace() }
        }

        if (jsonString == null) {
            jsonString = loadJSONFromAsset("2026_partial.json")
            if (jsonString == null) {
                 jsonString = loadJSONFromAsset("2026.json")
            }
        }
        if (jsonString == null) return emptyList()

        val list = mutableListOf<HolidayEvent>()
        try {
            val obj = JSONObject(jsonString)
            val array = obj.getJSONArray("days")
            for (i in 0 until array.length()) {
                val dayObj = array.getJSONObject(i)
                val date = dayObj.getString("date")
                val eventsArray = dayObj.optJSONArray("events")
                if (eventsArray != null) {
                    for (j in 0 until eventsArray.length()) {
                        list.add(
                            HolidayEvent(
                                date = date,
                                eventId = eventsArray.getString(j),
                                label = ""
                            )
                        )
                    }
                }
            }
        } catch (ex: Exception) {
            ex.printStackTrace()
        }
        return list
    }

    fun getEventDefinitions(): Map<String, EventDefinition> {
        val basePath = locationRepository.resolveCurrentDatasetPath()
        
        var jsonString: String? = null
        if (basePath.isNotEmpty()) {
            try {
                val manifestStr = loadJSONFromAsset("${basePath}manifest.json")
                if (manifestStr != null) {
                    val manifest = org.json.JSONObject(manifestStr)
                    val fileName = manifest.getString("eventsDefinitions")
                    jsonString = loadJSONFromAsset("$basePath$fileName")
                }
            } catch (e: Exception) { e.printStackTrace() }
        }

        if (jsonString == null) {
            jsonString = loadJSONFromAsset("events_definitions.json")
            if (jsonString == null) {
                 jsonString = loadJSONFromAsset("Events/definitions.json")
            }
        }
        if (jsonString == null) return emptyMap()

        val map = mutableMapOf<String, EventDefinition>()
        try {
            val array = JSONArray(jsonString)
            for (i in 0 until array.length()) {
                val obj = array.getJSONObject(i)
                val id = obj.getString("id")
                map[id] = EventDefinition(
                    id = id,
                    title = obj.getString("title"),
                    type = obj.getString("type")
                )
            }
        } catch (ex: Exception) {
            ex.printStackTrace()
        }
        return map
    }

    fun getDhikrs(): List<Dhikr> {
        val jsonString = loadJSONFromAsset("dhikr.json") ?: return emptyList()
        val list = mutableListOf<Dhikr>()
        try {
            val jsonArray = JSONArray(jsonString)
            for (i in 0 until jsonArray.length()) {
                val obj = jsonArray.getJSONObject(i)
                list.add(
                    Dhikr(
                        id = obj.getString("id"),
                        category = obj.getString("category"),
                        title = obj.getString("title"),
                        arabic = obj.optString("arabic", ""),
                        transliteration = obj.optString("transliteration", ""),
                        translation = obj.optString("translation", ""),
                        count = obj.optInt("count", 33),
                        source = obj.optString("source", "")
                    )
                )
            }
        } catch (ex: Exception) {
            ex.printStackTrace()
        }
        return list
    }

    fun getDuas(): List<Dua> {
        val jsonString = loadJSONFromAsset("duas.json") ?: return emptyList()
        val list = mutableListOf<Dua>()
        try {
            val jsonArray = JSONArray(jsonString)
            for (i in 0 until jsonArray.length()) {
                val obj = jsonArray.getJSONObject(i)
                list.add(
                    Dua(
                        id = obj.getString("id"),
                        category = obj.getString("category"),
                        title = obj.getString("title"),
                        arabic = obj.optString("arabic", ""),
                        transliteration = obj.optString("transliteration", ""),
                        translation = obj.optString("translation", ""),
                        source = obj.optString("source", "")
                    )
                )
            }
        } catch (ex: Exception) {
            ex.printStackTrace()
        }
        return list
    }

    fun getHadithe(): List<Hadith> {
        val jsonString = loadJSONFromAsset("hadithe.json") ?: return emptyList()
        val list = mutableListOf<Hadith>()
        try {
            val jsonArray = JSONArray(jsonString)
            for (i in 0 until jsonArray.length()) {
                val obj = jsonArray.getJSONObject(i)
                list.add(
                    Hadith(
                        id = obj.getString("id"),
                        category = obj.getString("category"),
                        text = obj.optString("text", ""),
                        translation = obj.optString("translation", ""),
                        narrator = obj.optString("narrator", ""),
                        source = obj.optString("source", ""),
                        reference = obj.optString("reference", "")
                    )
                )
            }
        } catch (ex: Exception) {
            ex.printStackTrace()
        }
        return list
    }

    fun getDailyContentConfigs(): List<DailyContentConfig> {
        val jsonString = loadJSONFromAsset("daily_content.json") ?: return emptyList()
        val list = mutableListOf<DailyContentConfig>()
        try {
            val parent = JSONObject(jsonString)
            val jsonArray = parent.getJSONArray("featured_days")
            for (i in 0 until jsonArray.length()) {
                val obj = jsonArray.getJSONObject(i)
                list.add(
                    DailyContentConfig(
                        dayIndex = obj.getInt("day_index"),
                        dhikrId = obj.getString("dhikr_id"),
                        duaId = obj.getString("dua_id"),
                        hadithId = obj.getString("hadith_id")
                    )
                )
            }
        } catch (ex: Exception) {
            ex.printStackTrace()
        }
        return list
    }




}
