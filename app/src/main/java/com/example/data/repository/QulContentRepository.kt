package com.example.data.repository

import android.content.Context
import com.example.data.licensing.QuranAssetClearanceRegistry
import com.example.data.models.QulRecitationVerse
import com.example.data.models.QulTafsirEntry
import com.example.data.models.QulWord
import org.json.JSONArray
import org.json.JSONObject

class QulContentRepository(private val context: Context) {

    val clearanceRegistry: QuranAssetClearanceRegistry = QuranAssetClearanceRegistry.load(context)

    private fun isAllowed(relPath: String): Boolean =
        clearanceRegistry.isDistributable("qul/${relPath.replace('\\', '/')}")

    private fun loadJson(relPath: String): JSONObject? {
        val normalized = relPath.replace('\\', '/')
        val assetPath = "qul/$normalized"
        if (!clearanceRegistry.isDistributable(assetPath)) return null
        return try {
            val text = clearanceRegistry.readAllowedText(context, assetPath) ?: return null
            JSONObject(text)
        } catch (e: Exception) {
            null
        }
    }

    private fun loadArray(relPath: String): JSONArray? {
        val normalized = relPath.replace('\\', '/')
        val assetPath = "qul/$normalized"
        if (!clearanceRegistry.isDistributable(assetPath)) return null
        return try {
            val text = clearanceRegistry.readAllowedText(context, assetPath) ?: return null
            JSONArray(text)
        } catch (e: Exception) {
            null
        }
    }

    fun isUthmaniWordByWordAvailable(): Boolean =
        isAllowed("quran-script/uthmani-word-by-word/uthmani.json")

    fun isTafsirAvailable(): Boolean =
        isAllowed("tafsir/tafsir-as-saadi-albanian/sq-saadi.json")

    fun isTranslationAvailable(translationId: String): Boolean {
        val rel = translationPath(translationId) ?: return false
        return isAllowed(rel)
    }

    fun isRecitationAvailable(reciterId: String): Boolean {
        val rel = recitationPath(reciterId) ?: return false
        return isAllowed(rel)
    }

    fun getUthmaniAyahText(surahNumber: Int): Map<Int, String> {
        val obj = loadJson("quran-script/uthmani-word-by-word/uthmani.json") ?: return emptyMap()
        // rebuild ordered by word number
        val wordsByAyah = mutableMapOf<Int, MutableList<Pair<Int, String>>>()
        obj.keys().forEach { key ->
            val parts = key.split(":")
            if (parts.size != 3) return@forEach
            val s = parts[0].toIntOrNull() ?: return@forEach
            val a = parts[1].toIntOrNull() ?: return@forEach
            val w = parts[2].toIntOrNull() ?: return@forEach
            if (s != surahNumber) return@forEach
            val o = obj.getJSONObject(key)
            val text = o.optString("text", "")
            if (text.isBlank()) return@forEach
            wordsByAyah.getOrPut(a) { mutableListOf() }.add(Pair(w, text))
        }
        val map = mutableMapOf<Int, String>()
        wordsByAyah.forEach { (ayah, words) ->
            map[ayah] = words.sortedBy { it.first }.joinToString(" ") { it.second }
        }
        return map
    }

    fun getWordByWord(surahNumber: Int, ayahNumber: Int): List<QulWord> {
        val obj = loadJson("quran-script/uthmani-word-by-word/uthmani.json") ?: return emptyList()
        val prefix = "$surahNumber:$ayahNumber:"
        val words = mutableListOf<QulWord>()
        obj.keys().forEach { key ->
            if (!key.startsWith(prefix)) return@forEach
            val parts = key.split(":")
            if (parts.size != 3) return@forEach
            val o = obj.getJSONObject(key)
            words.add(
                QulWord(
                    id = o.optInt("id", 0),
                    location = o.optString("location", key),
                    surah = o.optInt("surah", surahNumber),
                    ayah = o.optInt("ayah", ayahNumber),
                    word = o.optInt("word", 0),
                    text = o.optString("text", "")
                )
            )
        }
        return words.sortedBy { it.word }
    }

    fun getTranslationText(translationId: String, surahNumber: Int, ayahNumber: Int): String? {
        val rel = translationPath(translationId) ?: return null
        val obj = loadJson(rel) ?: return null
        val key = "$surahNumber:$ayahNumber"
        return if (obj.has(key)) obj.optString(key) else null
    }

    fun getAvailableTranslations(): List<Pair<String, String>> {
        return ALL_TRANSLATIONS.filter { (id, _) -> isTranslationAvailable(id) }
    }

    private fun translationPath(id: String): String? = when (id) {
        "hasan_efendi" -> "translation/hasan-efendi-nahi/al-hasan-efendi-simple.json"
        "ahmeti" -> "translation/albanian-translation/quran-al-ahmeti-simple.json"
        "albanian" -> "translation/albanian/sq-unknown-simple.json"
        "ruwwad" -> "translation/ruwwad-center-albanian/translation-pioneers-center-simple.json"
        "saheeh" -> "translation/saheeh-international/en-sahih-international-simple.json"
        else -> null
    }

    fun getTafsirText(surahNumber: Int, ayahNumber: Int): String? {
        val obj = loadJson("tafsir/tafsir-as-saadi-albanian/sq-saadi.json") ?: return null
        val key = "$surahNumber:$ayahNumber"
        val o = obj.optJSONObject(key) ?: return null
        return if (o.has("text")) o.optString("text") else null
    }

    fun getRecitationUrl(reciterId: String, surahNumber: Int, ayahNumber: Int): String? {
        val rel = recitationPath(reciterId) ?: return null
        val obj = loadJson(rel) ?: return null
        val key = "$surahNumber:$ayahNumber"
        val o = obj.optJSONObject(key) ?: return null
        return if (o.has("audio_url")) o.optString("audio_url") else null
    }

    fun getRecitationSegments(reciterId: String, surahNumber: Int, ayahNumber: Int): List<List<Int>> {
        val rel = recitationPath(reciterId) ?: return emptyList()
        val obj = loadJson(rel) ?: return emptyList()
        val key = "$surahNumber:$ayahNumber"
        val o = obj.optJSONObject(key) ?: return emptyList()
        val arr = o.optJSONArray("segments") ?: return emptyList()
        val result = mutableListOf<List<Int>>()
        for (i in 0 until arr.length()) {
            val seg = arr.optJSONArray(i) ?: continue
            val ints = mutableListOf<Int>()
            for (j in 0 until seg.length()) ints.add(seg.optInt(j))
            result.add(ints)
        }
        return result
    }

    private fun recitationPath(id: String): String? = when (id) {
        "mishari" -> "recitation/mishari-rashid-al-afasy-ayah-by-ayah/ayah-recitation-mishari-rashid-al-afasy-murattal-hafs-953.json"
        "husary" -> "recitation/mahmoud-khalil-al-husary-murattal/ayah-recitation-mahmoud-khalil-al-husary-murattal-hafs-957.json"
        "sudais" -> "recitation/abdur-rahman-as-sudais-recitation/ayah-recitation-abdur-rahman-as-sudais-recitation.json"
        else -> null
    }

    fun getAvailableReciters(): List<Pair<String, String>> {
        return ALL_RECITERS.filter { (id, _) -> isRecitationAvailable(id) }
    }

    companion object {
        private val ALL_TRANSLATIONS = listOf(
            "hasan_efendi" to "Hasan Efendi Nahi",
            "ahmeti" to "Sherif Ahmeti",
            "albanian" to "Përkthim Shqip (QUL)",
            "ruwwad" to "Ruwwad Center (Shqip)",
            "saheeh" to "Saheeh International (EN)"
        )

        private val ALL_RECITERS = listOf(
            "mishari" to "Mishari Rashid al-Afasy",
            "husary" to "Mahmoud Khalil Al-Husary",
            "sudais" to "Abdur-Rahman as-Sudais"
        )
    }
}
