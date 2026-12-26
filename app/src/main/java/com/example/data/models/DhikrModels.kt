package com.example.data.models

import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class Dhikr(
    val id: String,
    val category: String,
    val title: String,
    val arabic: String,
    val transliteration: String,
    val translation: String,
    val count: Int,
    val source: String,
    val verificationStatus: String = "NOT_VERIFIED",
    val verificationScope: String? = null
)

@JsonClass(generateAdapter = true)
data class Dua(
    val id: String,
    val category: String,
    val title: String,
    val arabic: String,
    val transliteration: String,
    val translation: String,
    val source: String,
    val verificationStatus: String = "NOT_VERIFIED",
    val verificationScope: String? = null
)

@JsonClass(generateAdapter = true)
data class Hadith(
    val id: String,
    val category: String,
    val text: String,
    val translation: String,
    val narrator: String,
    val source: String,
    val reference: String,
    val verificationStatus: String = "NOT_VERIFIED",
    val verificationScope: String? = null
)

@JsonClass(generateAdapter = true)
data class DailyContentConfig(
    val dayIndex: Int,
    val dhikrId: String,
    val duaId: String,
    val hadithId: String
)
