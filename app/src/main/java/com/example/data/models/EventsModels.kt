package com.example.data.models

import kotlinx.serialization.Serializable

@Serializable
data class EventsArticleContent(
    val id: String = "",
    val title: String = "",
    val category: String = "events",
    val description: String = "",
    val readingTime: Int = 0,
    val eventMonth: String = "",
    val heroImage: String = "",
    val introduction: String = "",
    val timeline: List<EventsTimeline> = emptyList(),
    val sections: List<EventsSection> = emptyList(),
    val quran: List<EventsQuran> = emptyList(),
    val hadith: List<EventsHadith> = emptyList(),
    val sunnah: List<String> = emptyList(),
    val recommendedActs: List<String> = emptyList(),
    val mistakes: List<String> = emptyList(),
    val summary: String = "",
    val references: List<String> = emptyList()
)

@Serializable
data class EventsTimeline(
    val event: String,
    val description: String
)

@Serializable
data class EventsSection(
    val title: String,
    val content: String
)

@Serializable
data class EventsQuran(
    val arabic: String,
    val translation: String,
    val surah: String,
    val ayah: Int
)

@Serializable
data class EventsHadith(
    val collection: String,
    val book: String,
    val number: String,
    val text: String,
    val explanation: String
)
