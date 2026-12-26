package com.example.data.models

import kotlinx.serialization.Serializable

@Serializable
data class AqidahSection(
    val title: String = "",
    val content: String = ""
)

@Serializable
data class AqidahQuranVerse(
    val arabic: String = "",
    val translation: String = "",
    val surah: String = "",
    val ayah: QuranAyahReference = QuranAyahReference(),
    val explanation: String = "",
    val verificationStatus: String = "NOT_VERIFIED",
    val verificationScope: String? = null
)

@Serializable
data class AqidahHadithItem(
    val collection: String = "",
    val book: String = "",
    val number: String = "",
    val text: String = "",
    val explanation: String = ""
)

@Serializable
data class AqidahFaqItem(
    val question: String = "",
    val answer: String = ""
)

@Serializable
data class AqidahMisunderstanding(
    val misunderstanding: String = "",
    val clarification: String = ""
)

@Serializable
data class AqidahArticleContent(
    val id: String,
    val title: String,
    val category: String = "aqidah",
    val description: String = "",
    val readingTime: Int = 0,
    val heroImage: String = "",
    val sections: List<AqidahSection> = emptyList(),
    val faq: List<AqidahFaqItem> = emptyList(),
    val examples: List<String> = emptyList(),
    val quran: List<AqidahQuranVerse> = emptyList(),
    val hadith: List<AqidahHadithItem> = emptyList(),
    val warnings: List<String> = emptyList(),
    val commonMisunderstandings: List<AqidahMisunderstanding> = emptyList(),
    val lessons: List<String> = emptyList(),
    val summary: String = "",
    val references: List<String> = emptyList()
)
