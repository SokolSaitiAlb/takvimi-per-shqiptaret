package com.example.data.models

import kotlinx.serialization.Serializable

@Serializable
data class WorshipArticleContent(
    val id: String = "",
    val title: String = "",
    val category: String = "",
    val description: String = "",
    val readingTime: Int = 0,
    val difficulty: String = "",
    val heroImage: String = "",
    val introduction: String = "",
    val sections: List<WorshipSection> = emptyList(),
    val quran: List<WorshipQuran> = emptyList(),
    val hadith: List<WorshipHadith> = emptyList(),
    val sunnah: List<String> = emptyList(),
    val mistakes: List<String> = emptyList(),
    val summary: String = "",
    val references: List<String> = emptyList()
)

@Serializable
data class WorshipSection(
    val title: String,
    val content: String
)

@Serializable
data class WorshipQuran(
    val arabic: String,
    val translation: String,
    val surah: String,
    val ayah: Int
)

@Serializable
data class WorshipHadith(
    val collection: String,
    val book: String,
    val number: String,
    val text: String,
    val explanation: String
)
