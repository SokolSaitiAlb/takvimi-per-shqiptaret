package com.example.data.models

import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class LinguisticNote(
    val word: String = "",
    val meaning: String = "",
    val grammar: String = ""
)

@JsonClass(generateAdapter = true)
data class AsbabAlNuzul(
    val exists: Boolean = false,
    val narration: String = "",
    val source: String = "",
    val authenticity: String = "Sahih",
    val companions: String = "",
    val place: String = "",
    val time: String = ""
)

@JsonClass(generateAdapter = true)
data class RelatedHadith(
    val arabic: String = "",
    val translation: String = "",
    val collection: String = "",
    val book: String = "",
    val reference: String = "",
    val explanation: String = "",
    val authenticity: String = "Sahih"
)

@JsonClass(generateAdapter = true)
data class RelatedVerse(
    val surah: Int = 1,
    val ayah: Int = 1,
    val theme: String = "",
    val arabic: String = "",
    val translation: String = ""
)

@JsonClass(generateAdapter = true)
data class AyahTafsirDetail(
    val surah: Int = 1,
    val ayah: Int = 1,
    val summary: String = "",
    val tafsirShort: String = "",
    val tafsirDetailed: String = "",
    val transliteration: String = "",
    val linguisticNotes: List<LinguisticNote> = emptyList(),
    val historicalContext: String = "",
    val asbabAlNuzul: AsbabAlNuzul = AsbabAlNuzul(),
    val relatedHadith: List<RelatedHadith> = emptyList(),
    val relatedVerses: List<RelatedVerse> = emptyList(),
    val lessons: List<String> = emptyList(),
    val reflection: List<String> = emptyList(),
    val references: List<String> = emptyList(),
    val mainTheme: String = "",
    val keywords: List<String> = emptyList(),
    val topics: List<String> = emptyList(),
    val moralLessons: List<String> = emptyList(),
    val practicalImplementation: List<String> = emptyList()
)

@JsonClass(generateAdapter = true)
data class SurahHistoricalContext(
    val surahNumber: Int = 1,
    val surahName: String = "",
    val placeOfRevelation: String = "Mekë",
    val revelationOrder: Int = 1,
    val historicalBackground: String = "",
    val mainAudience: String = "",
    val keyEvents: List<String> = emptyList(),
    val centralThemes: List<String> = emptyList()
)
