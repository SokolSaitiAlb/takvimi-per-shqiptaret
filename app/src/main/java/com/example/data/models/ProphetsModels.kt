package com.example.data.models

import kotlinx.serialization.Serializable

@Serializable
data class ProphetArticleContent(
    val id: String = "",
    val name: String = "",
    val arabicName: String = "",
    val transliteration: String = "",
    val category: String = "prophets",
    val description: String = "",
    val readingTime: Int = 0,
    val recommendationTags: List<String> = emptyList(),
    val timeline: List<ProphetTimelineItem> = emptyList(),
    val biography: List<ProphetContentSection> = emptyList(),
    val historicalContext: List<ProphetContentSection> = emptyList(),
    val miracles: List<ProphetMiracleItem> = emptyList(),
    val characterTraits: List<String> = emptyList(),
    val familyTree: List<ProphetFamilyMember> = emptyList(),
    val locations: List<ProphetLocationItem> = emptyList(),
    val quran: List<ProphetQuranVerse> = emptyList(),
    val hadith: List<ProphetHadithItem> = emptyList(),
    val lessons: List<String> = emptyList(),
    val faq: List<ProphetFaqItem> = emptyList(),
    val relatedProphets: List<String> = emptyList(),
    val summary: String = "",
    val references: List<String> = emptyList()
)

@Serializable
data class ProphetTimelineItem(
    val event: String,
    val description: String
)

@Serializable
data class ProphetContentSection(
    val title: String,
    val content: String
)

@Serializable
data class ProphetMiracleItem(
    val title: String,
    val description: String
)

@Serializable
data class ProphetFamilyMember(
    val name: String,
    val relation: String
)

@Serializable
data class ProphetLocationItem(
    val name: String,
    val description: String
)

@Serializable
data class ProphetQuranVerse(
    val arabic: String,
    val translation: String,
    val surah: String,
    val ayah: Int
)

@Serializable
data class ProphetHadithItem(
    val collection: String,
    val book: String,
    val number: String,
    val text: String,
    val explanation: String
)

@Serializable
data class ProphetFaqItem(
    val question: String,
    val answer: String
)
