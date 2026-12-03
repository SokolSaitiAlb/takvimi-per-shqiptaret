package com.example.data.models

import kotlinx.serialization.Serializable

@Serializable
data class HistoryArticleContent(
    val id: String = "",
    val title: String = "",
    val category: String = "history",
    val description: String = "",
    val readingTime: Int = 0,
    val heroImage: String = "",
    val timeline: List<HistoryTimelineItem> = emptyList(),
    val sections: List<HistorySection> = emptyList(),
    val historicalFigures: List<HistoricalFigure> = emptyList(),
    val quran: List<HistoryQuranVerse> = emptyList(),
    val hadith: List<HistoryHadithItem> = emptyList(),
    val lessons: List<String> = emptyList(),
    val relatedArticles: List<String> = emptyList(),
    val relatedProphets: List<String> = emptyList(),
    val relatedCompanions: List<String> = emptyList(),
    val summary: String = "",
    val references: List<String> = emptyList()
)

@Serializable
data class HistoryTimelineItem(
    val event: String = "",
    val description: String = ""
)

@Serializable
data class HistorySection(
    val title: String = "",
    val content: String = ""
)

@Serializable
data class HistoricalFigure(
    val name: String = "",
    val role: String = "",
    val description: String = ""
)

@Serializable
data class HistoryQuranVerse(
    val arabic: String = "",
    val translation: String = "",
    val surah: String = "",
    val ayah: Int = 0,
    val explanation: String = ""
)

@Serializable
data class HistoryHadithItem(
    val collection: String = "",
    val book: String = "",
    val number: String = "",
    val text: String = "",
    val explanation: String = ""
)
