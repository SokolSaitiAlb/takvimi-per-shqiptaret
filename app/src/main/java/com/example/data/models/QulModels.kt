package com.example.data.models

data class QulWord(
    val id: Int,
    val location: String,
    val surah: Int,
    val ayah: Int,
    val word: Int,
    val text: String
)

data class QulTranslationEntry(
    val translatorId: String,
    val translatorName: String,
    val ayahKey: String,
    val text: String
)

data class QulTafsirEntry(
    val ayahKey: String,
    val groupAyahKey: String,
    val fromAyah: String,
    val toAyah: String,
    val ayahKeys: String,
    val text: String
)

data class QulRecitationVerse(
    val surah: Int,
    val ayah: Int,
    val audioUrl: String,
    val segments: List<List<Int>>
)
