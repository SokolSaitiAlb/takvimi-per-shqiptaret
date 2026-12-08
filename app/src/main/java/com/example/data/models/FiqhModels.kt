package com.example.data.models

import kotlinx.serialization.Serializable

@Serializable
data class FiqhSection(
    val title: String = "",
    val content: String = ""
)

@Serializable
data class FiqhQuranVerse(
    val arabic: String = "",
    val translation: String = "",
    val surah: String = "",
    val ayah: Int = 0,
    val explanation: String = ""
)

@Serializable
data class FiqhHadithItem(
    val collection: String = "",
    val book: String = "",
    val number: String = "",
    val text: String = "",
    val explanation: String = ""
)

@Serializable
data class FiqhFaqItem(
    val question: String = "",
    val answer: String = ""
)

@Serializable
data class FiqhArticleContent(
    val id: String,
    val title: String,
    val category: String = "fiqh",
    val description: String = "",
    val readingTime: Int = 0,
    val difficulty: String = "Mesatare",
    val sections: List<FiqhSection> = emptyList(),
    val quran: List<FiqhQuranVerse> = emptyList(),
    val hadith: List<FiqhHadithItem> = emptyList(),
    val examples: List<String> = emptyList(),
    val mistakes: List<String> = emptyList(),
    val faq: List<FiqhFaqItem> = emptyList(),
    val summary: String = "",
    val references: List<String> = emptyList()
)
