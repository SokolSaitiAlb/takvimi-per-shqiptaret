package com.example.data.models

import kotlinx.serialization.Serializable

@Serializable
data class CompanionArticleContent(
    val id: String = "",
    val title: String = "",
    val arabicName: String = "",
    val category: String = "companions",
    val subtitle: String = "",
    val readingTime: Int = 0,
    val heroImage: String = "",
    val timeline: List<CompanionTimelineItem> = emptyList(),
    val biography: CompanionBiography = CompanionBiography(),
    val family: CompanionFamily = CompanionFamily(),
    val characteristics: List<String> = emptyList(),
    val contributions: List<CompanionContributionItem> = emptyList(),
    val majorEvents: List<CompanionEventItem> = emptyList(),
    val battles: List<CompanionBattleItem> = emptyList(),
    val quran: List<CompanionQuranVerse> = emptyList(),
    val hadith: List<CompanionHadithItem> = emptyList(),
    val lessons: List<String> = emptyList(),
    val relatedCompanions: List<String> = emptyList(),
    val relatedProphets: List<String> = emptyList(),
    val summary: String = "",
    val references: List<String> = emptyList()
)

@Serializable
data class CompanionTimelineItem(
    val event: String = "",
    val description: String = ""
)

@Serializable
data class CompanionBiography(
    val birth: String = "",
    val tribe: String = "",
    val family: String = "",
    val islamAcceptance: String = "",
    val migration: String = "",
    val majorEvents: String = "",
    val death: String = ""
)

@Serializable
data class CompanionFamily(
    val father: String = "",
    val mother: String = "",
    val spouses: List<String> = emptyList(),
    val children: List<String> = emptyList()
)

@Serializable
data class CompanionContributionItem(
    val title: String = "",
    val description: String = ""
)

@Serializable
data class CompanionEventItem(
    val title: String = "",
    val description: String = ""
)

@Serializable
data class CompanionBattleItem(
    val name: String = "",
    val role: String = "",
    val description: String = ""
)

@Serializable
data class CompanionQuranVerse(
    val arabic: String = "",
    val translation: String = "",
    val surah: String = "",
    val ayah: Int = 0,
    val explanation: String = ""
)

@Serializable
data class CompanionHadithItem(
    val collection: String = "",
    val book: String = "",
    val number: String = "",
    val text: String = "",
    val explanation: String = ""
)
