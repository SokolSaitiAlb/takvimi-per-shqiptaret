package com.example.data.models

import kotlinx.serialization.Serializable

@Serializable
data class AdhkarHadithRef(
    val source: String = "",
    val authenticity: String = "",
    val reference: String = ""
)

@Serializable
data class AdhkarQuranRef(
    val surah: String = "",
    val verse: String = ""
)

@Serializable
data class AdhkarSection(
    val id: String = "",
    val title: String = "",
    val arabic: String = "",
    val transliteration: String = "",
    val translation: String = "",
    val meaning: String = "",
    val benefits: List<String> = emptyList(),
    val repetitions: Int = 1,
    val hadith: List<AdhkarHadithRef> = emptyList(),
    val quran: List<AdhkarQuranRef> = emptyList(),
    val references: List<String> = emptyList(),
    val tags: List<String> = emptyList(),
    val difficulty: String = "E lehtë",
    val audio: String = "",
    val notes: String = ""
)

@Serializable
data class AdhkarArticleContent(
    val id: String,
    val title: String,
    val category: String = "adhkar",
    val description: String = "",
    val readingTime: Int = 5,
    val sections: List<AdhkarSection> = emptyList(),
    val arabic: String = "",
    val transliteration: String = "",
    val translation: String = "",
    val meaning: String = "",
    val benefits: List<String> = emptyList(),
    val repetitions: Int = 1,
    val hadith: List<AdhkarHadithRef> = emptyList(),
    val quran: List<AdhkarQuranRef> = emptyList(),
    val references: List<String> = emptyList(),
    val tags: List<String> = emptyList(),
    val difficulty: String = "E lehtë",
    val audio: String = "",
    val notes: String = "",
    val favorite: Boolean = false
)

@Serializable
data class AdhkarCategoryInfo(
    val id: String,
    val title: String,
    val iconName: String,
    val description: String,
    val itemCount: Int
)
