package com.example.data.models

import kotlinx.serialization.Serializable

@Serializable
data class QuranRef(
    val surah: String = "",
    val verse: String = ""
)

@Serializable
data class HadithRef(
    val collection: String = "",
    val hadithNumber: String = ""
)

@Serializable
data class HadithItem(
    val id: String = "",
    val title: String = "",
    val collection: String = "",
    val book: String = "",
    val chapter: String = "",
    val hadithNumber: String = "",
    val arabic: String = "",
    val transliteration: String = "",
    val translation: String = "",
    val narrator: String = "",
    val authenticity: String = "",
    val authenticityTechnicalOrigin: String? = null,
    val verificationStatus: String = "NOT_VERIFIED",
    val verificationScope: String? = null,
    val explanation: String = "",
    val benefits: List<String> = emptyList(),
    val lessons: List<String> = emptyList(),
    val relatedQuran: List<QuranRef> = emptyList(),
    val relatedHadith: List<HadithRef> = emptyList(),
    val keywords: List<String> = emptyList(),
    val readingTime: Int = 0,
    val references: List<String> = emptyList()
)

@Serializable
data class HadithBook(
    val id: String = "",
    val title: String = "",
    val count: Int = 0
)

@Serializable
data class HadithCollectionMeta(
    val id: String = "",
    val title: String = "",
    val author: String = "",
    val description: String = "",
    val totalCount: Int = 0,
    val books: List<HadithBook> = emptyList(),
    val chapters: List<HadithBook> = emptyList()
)

@Serializable
data class HadithTopic(
    val id: String = "",
    val title: String = "",
    val count: Int = 0
)

@Serializable
data class HadithTopicsMeta(
    val id: String = "",
    val title: String = "",
    val description: String = "",
    val topics: List<HadithTopic> = emptyList()
)

@Serializable
data class HadithUserNote(
    val hadithId: String,
    val noteText: String,
    val timestamp: Long = System.currentTimeMillis()
)
