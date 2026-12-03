package com.example.data.models

import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class AyahWordByWordData(
    val surah: Int = 1,
    val ayah: Int = 1,
    val words: List<QuranWordItem> = emptyList()
)

@JsonClass(generateAdapter = true)
data class QuranWordItem(
    val position: Int = 1,
    val arabic: String = "",
    val transliteration: String = "",
    val meaningSq: String = "",
    val meaningEn: String = "",
    val root: String = "",
    val rootArabic: String = "",
    val rootMeaningSq: String = "",
    val grammar: String = "", // e.g., "Emër", "Folje", "Parafjalë", "Përemër"
    val grammarCode: String = "", // e.g., "N", "V", "P"
    val grammarExplanation: String = "",
    val occurrences: Int = 1,
    val examples: List<WordExampleVerse> = emptyList(),
    val relatedWords: List<String> = emptyList(),
    val simpleExplanation: String = ""
)

@JsonClass(generateAdapter = true)
data class WordExampleVerse(
    val surah: Int = 1,
    val ayah: Int = 1,
    val arabicSnippet: String = "",
    val translationSq: String = ""
)

data class RootExplorerItem(
    val root: String,
    val rootArabic: String,
    val meaningSq: String,
    val totalOccurrences: Int,
    val derivedWords: List<QuranWordItem>,
    val exampleVerses: List<WordExampleVerse>
)

data class SurahVocabularyStats(
    val surahNumber: Int,
    val surahName: String,
    val totalWords: Int,
    val uniqueWords: Int,
    val mostCommonWords: List<QuranWordItem>,
    val nounsCount: Int,
    val verbsCount: Int,
    val particlesCount: Int
)

enum class QuizType(val title: String, val description: String) {
    MEANING_TO_ARABIC("Kuptimi → Arabisht", "Zgjidh fjalën në arabisht bazuar në kuptimin shqip"),
    ARABIC_TO_MEANING("Arabisht → Kuptimi", "Zgjidh kuptimin shqip për fjalën në arabisht"),
    ROOT_MATCHING("Rrënja e Fjalës", "Gjej rrënjën e saktë për fjalën arabe"),
    GRAMMAR_MATCHING("Kategoria Gramatikore", "Identifiko klasën gramatikore të fjalës"),
    FILL_MISSING_WORD("Plotëso Fjalën", "Zgjidh fjalën që mungon në ajet"),
    WORD_ORDER("Renditja e Fjalëve", "Përcakto rendin e saktë të fjalës në ajet")
}

data class QuizQuestion(
    val id: String,
    val type: QuizType,
    val questionText: String,
    val contextArabic: String = "",
    val targetWord: QuranWordItem,
    val options: List<String>,
    val correctAnswerIndex: Int,
    val explanation: String = ""
)
