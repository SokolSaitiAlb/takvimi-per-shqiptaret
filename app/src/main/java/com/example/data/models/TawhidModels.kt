package com.example.data.models

import kotlinx.serialization.Serializable

@Serializable
data class TawhidSection(
    val title: String = "",
    val content: String = ""
)

@Serializable
data class TawhidQuranVerse(
    val arabic: String = "",
    val translation: String = "",
    val surah: String = "",
    val ayah: QuranAyahReference = QuranAyahReference(),
    val explanation: String = "",
    val verificationStatus: String = "NOT_VERIFIED",
    val verificationScope: String? = null
)

@Serializable
data class TawhidHadithItem(
    val collection: String = "",
    val book: String = "",
    val number: String = "",
    val text: String = "",
    val explanation: String = ""
)

@Serializable
data class TawhidMisunderstanding(
    val misunderstanding: String = "",
    val clarification: String = ""
)

@Serializable
data class TawhidArticleContent(
    val id: String,
    val title: String,
    val category: String = "tawhid",
    val description: String = "",
    val readingTime: Int = 0,
    val heroImage: String = "",
    val sections: List<TawhidSection> = emptyList(),
    val examples: List<String> = emptyList(),
    val quran: List<TawhidQuranVerse> = emptyList(),
    val hadith: List<TawhidHadithItem> = emptyList(),
    val warnings: List<String> = emptyList(),
    val commonMisunderstandings: List<TawhidMisunderstanding> = emptyList(),
    val lessons: List<String> = emptyList(),
    val summary: String = "",
    val references: List<String> = emptyList()
)
