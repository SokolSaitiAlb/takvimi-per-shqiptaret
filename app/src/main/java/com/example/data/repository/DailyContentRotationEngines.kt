package com.example.data.repository

import android.content.Context
import android.util.Log
import com.example.data.models.Dhikr
import com.example.data.models.Hadith
import com.example.data.models.Surah
import com.example.data.models.Verse
import java.util.Calendar

class DailyAyahEngine(
    private val context: Context,
    private val assetRepository: AssetRepository
) {
    private val prefs = context.getSharedPreferences("daily_ayah_prefs", Context.MODE_PRIVATE)

    fun getDailyAyah(): Pair<Surah, Verse> {
        val surahList = assetRepository.getSurahs()
        if (surahList.isEmpty()) {
            return Pair(
                Surah(1, "Fatiha", "Hapja", "الفاتحة", 7, "Meccan"),
                Verse(1, "بِسْمِ اللَّهِ الرَّحْمَٰنِ الرَّحِيمِ", "Me emrin e Allahut, Mëshiruesit, Mëshirëbërësit!", emptyList())
            )
        }

        val history = getHistory()
        var selectedSurah: Surah? = null
        var selectedVerse: Verse? = null

        // Try to find one not in the recent history
        for (surah in surahList.shuffled()) {
            val verses = assetRepository.getSurahVerses(surah.number)
            for (verse in verses.shuffled()) {
                val key = "${surah.number}:${verse.verse}"
                if (!history.contains(key)) {
                    selectedSurah = surah
                    selectedVerse = verse
                    break
                }
            }
            if (selectedSurah != null) break
        }

        // Fallback if all verses have been read/shown: reset history catalog and pick deterministically
        if (selectedSurah == null || selectedVerse == null) {
            clearHistory()
            val dayOfYear = Calendar.getInstance().get(Calendar.DAY_OF_YEAR)
            selectedSurah = surahList[dayOfYear % surahList.size]
            val verses = assetRepository.getSurahVerses(selectedSurah.number)
            selectedVerse = if (verses.isNotEmpty()) verses[dayOfYear % verses.size] else Verse(1, "اللَّهُ لَا إِلَٰهَ إِلَّا هُوَ", "Allahu është Një, s'ka zot tjetër përveç Tij", emptyList())
        }

        // Record to history
        val key = "${selectedSurah.number}:${selectedVerse.verse}"
        addToHistory(key)

        return Pair(selectedSurah, selectedVerse)
    }

    private fun getHistory(): Set<String> {
        return prefs.getStringSet("seen_ayahs", emptySet()) ?: emptySet()
    }

    private fun addToHistory(key: String) {
        val current = getHistory().toMutableSet()
        current.add(key)
        // Keep history size safe
        if (current.size > 140) {
            current.remove(current.firstOrNull())
        }
        prefs.edit().putStringSet("seen_ayahs", current).apply()
    }

    private fun clearHistory() {
        prefs.edit().remove("seen_ayahs").apply()
    }
}

class DailyHadithEngine(
    private val context: Context,
    private val assetRepository: AssetRepository
) {
    private val prefs = context.getSharedPreferences("daily_hadith_prefs", Context.MODE_PRIVATE)

    fun getDailyHadith(): Hadith {
        val pathList = assetRepository.getHadithe()
        if (pathList.isEmpty()) {
            return Hadith("fallback", "all", "Veprat vlerësohen sipas qëllimit.", "Veprat vlerësohen sipas qëllimit.", "Omer ibn el-Hattab", "Buhariu", "Hadithi 1")
        }

        val history = getHistory()
        val candidate = pathList.shuffled().find { !history.contains(it.id) }

        val selection = if (candidate != null) {
            addToHistory(candidate.id)
            candidate
        } else {
            clearHistory()
            val dayOfYear = Calendar.getInstance().get(Calendar.DAY_OF_YEAR)
            val item = pathList[dayOfYear % pathList.size]
            addToHistory(item.id)
            item
        }
        return selection
    }

    private fun getHistory(): Set<String> {
        return prefs.getStringSet("seen_hadiths", emptySet()) ?: emptySet()
    }

    private fun addToHistory(id: String) {
        val current = getHistory().toMutableSet()
        current.add(id)
        if (current.size > 50) {
            current.remove(current.firstOrNull())
        }
        prefs.edit().putStringSet("seen_hadiths", current).apply()
    }

    private fun clearHistory() {
        prefs.edit().remove("seen_hadiths").apply()
    }
}

class DailyDhikrEngine(
    private val context: Context,
    private val assetRepository: AssetRepository
) {
    private val prefs = context.getSharedPreferences("daily_dhikr_prefs", Context.MODE_PRIVATE)

    fun getDailyDhikr(): Dhikr {
        val list = assetRepository.getDhikrs()
        if (list.isEmpty()) {
            return Dhikr("fallback", "general", "Astagfirullah", "أَسْتَغْفِرُ اللَّهَ", "Astaghfirullāh", "Kërkoj falje nga Allahu", 33, "Muslimi")
        }

        // Category balancing: balancing selections by balancing day indexes or random categories
        val calendar = Calendar.getInstance()
        val dayOfWeek = calendar.get(Calendar.DAY_OF_WEEK)
        
        // Alternate categories by day of week
        val targetCategory = when (dayOfWeek) {
            Calendar.MONDAY, Calendar.THURSDAY -> "morning"
            Calendar.TUESDAY, Calendar.FRIDAY -> "evening"
            else -> "general"
        }

        val matching = list.filter { it.category.equals(targetCategory, ignoreCase = true) }
        val sourceList = if (matching.isNotEmpty()) matching else list

        val history = getHistory()
        val candidate = sourceList.shuffled().find { !history.contains(it.id) }

        val selection = if (candidate != null) {
            addToHistory(candidate.id)
            candidate
        } else {
            clearHistory()
            val dayOfYear = calendar.get(Calendar.DAY_OF_YEAR)
            val item = sourceList[dayOfYear % sourceList.size]
            addToHistory(item.id)
            item
        }
        return selection
    }

    private fun getHistory(): Set<String> {
        return prefs.getStringSet("seen_dhikrs", emptySet()) ?: emptySet()
    }

    private fun addToHistory(id: String) {
        val current = getHistory().toMutableSet()
        current.add(id)
        if (current.size > 30) {
            current.remove(current.firstOrNull())
        }
        prefs.edit().putStringSet("seen_dhikrs", current).apply()
    }

    private fun clearHistory() {
        prefs.edit().remove("seen_dhikrs").apply()
    }
}
