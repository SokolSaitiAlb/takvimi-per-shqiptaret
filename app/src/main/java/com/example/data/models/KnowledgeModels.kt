package com.example.data.models

import kotlinx.serialization.Serializable

@Serializable
data class KnowledgeMetadata(
    val id: String,
    val title: String,
    val description: String,
    val version: Int
)

@Serializable
data class ArticleItem(
    val id: String,
    val title: String,
    val content: String
)

@Serializable
data class FaqItem(
    val id: String,
    val question: String,
    val answer: String
)

@Serializable
data class KnowledgeHadith(
    val id: String,
    val arabic: String? = null,
    val translation: String,
    val narrator: String? = null,
    val reference: String? = null,
    val authenticity: String? = null,
    val authenticityTechnicalOrigin: String? = null,
    val verificationStatus: String = "NOT_VERIFIED",
    val verificationScope: String? = null
)

@Serializable
data class KnowledgeAyah(
    val id: String,
    val arabic: String? = null,
    val albanian: String,
    val reference: String? = null,
    val tafsir: String? = null
)

@Serializable
data class KnowledgeDhikr(
    val id: String,
    val time: String? = null,
    val arabic: String,
    val translation: String
)

@Serializable
data class TimelineItem(
    val id: String,
    val period: String,
    val title: String,
    val description: String
)

@Serializable
data class CustomSection(
    val title: String,
    val content: String,
    val rules: List<String> = emptyList(),
    val sections: List<SectionItem> = emptyList(),
    val signs: List<String> = emptyList(),
    val dua: String? = null
)

@Serializable
data class SectionItem(
    val title: String,
    val content: String
)
