package com.example.data.models

import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class SurahMeta(
    val number: Int,
    val name: String,
    val albanianName: String,
    val englishName: String,
    val meaning: String,
    val arabic: String,
    val verses: Int,
    val revelation: String, // "Meke" or "Medine"
    val revelationOrder: Int = 1,
    val juzStart: Int = 1,
    val hizbStart: Int = 1,
    val hasSajdah: Boolean = false,
    val estimatedReadingTimeMinutes: Int = 5
)

@JsonClass(generateAdapter = true)
data class AyahItem(
    val surahNumber: Int,
    val verseNumber: Int,
    val arabic: String,
    val translationSq: String,
    val page: Int = 1,
    val juz: Int = 1,
    val hizb: Int = 1,
    val sajdah: Boolean = false,
    val footnotes: List<String> = emptyList(),
    val isHighlighted: Boolean = false
)

data class QuranNote(
    val id: String, // "note_1_1"
    val surahNumber: Int,
    val verseNumber: Int,
    val noteText: String,
    val timestamp: Long = System.currentTimeMillis()
)

data class QuranBookmarkItem(
    val id: Int = 0,
    val type: String, // "last_read", "manual_bookmark"
    val surahNumber: Int,
    val verseNumber: Int,
    val title: String,
    val subtitle: String,
    val note: String = "",
    val timestamp: Long = System.currentTimeMillis()
)

data class QuranReadingProgress(
    val lastSurahNumber: Int = 1,
    val lastVerseNumber: Int = 1,
    val scrollPosition: Int = 0,
    val completionPercentage: Float = 0f,
    val lastReadTimestamp: Long = 0L
)

enum class QuranSearchTarget {
    ALL, SURAH_NAMES, TRANSLATION, ARABIC
}

data class SearchResult(
    val surahNumber: Int,
    val surahName: String,
    val verseNumber: Int,
    val arabicText: String,
    val albanianText: String,
    val matchedField: MatchedField
) {
    enum class MatchedField {
        SURAH_NAME, ARABIC, ALBANIAN
    }
}



