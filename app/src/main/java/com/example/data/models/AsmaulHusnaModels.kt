package com.example.data.models

import kotlinx.serialization.Serializable

@Serializable
data class AsmaulHusnaQuranVerse(
    val arabic: String = "",
    val translation: String = "",
    val surah: String = "",
    val ayah: Int = 0,
    val explanation: String = ""
)

@Serializable
data class AsmaulHusnaHadithItem(
    val collection: String = "",
    val book: String = "",
    val number: String = "",
    val text: String = "",
    val explanation: String = "",
    val authenticity: String = "",
    val authenticityTechnicalOrigin: String? = "model_default",
    val verificationStatus: String = "NOT_VERIFIED",
    val verificationScope: String? = null
)

@Serializable
data class AsmaulHusnaArticleContent(
    val id: String,
    val arabic: String = "",
    val transliteration: String = "",
    val title: String = "",
    val meaning: String = "",
    val description: String = "",
    val readingTime: Int = 3,
    val rootWord: String = "",
    val benefits: List<String> = emptyList(),
    val reflection: List<String> = emptyList(),
    val dailyDhikr: List<String> = emptyList(),
    val quran: List<AsmaulHusnaQuranVerse> = emptyList(),
    val hadith: List<AsmaulHusnaHadithItem> = emptyList(),
    val mistakes: List<String> = emptyList(),
    val summary: String = "",
    val references: List<String> = emptyList()
)
