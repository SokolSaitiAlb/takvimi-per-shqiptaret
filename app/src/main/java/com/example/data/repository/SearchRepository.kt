package com.example.data.repository

import android.content.Context
import com.example.data.models.SearchResult
import com.example.data.models.Surah
import com.example.data.models.Verse
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

interface SearchRepository {

    suspend fun searchQuran(query: String): List<SearchResult>
    suspend fun searchFullStudy(query: String, tafsirRepository: TafsirRepository? = null): List<SearchResult>
    suspend fun searchWordByWord(query: String, wordRepository: WordByWordRepository): List<SearchResult>
}

class SearchRepositoryImpl(
    private val assetRepository: AssetRepository
) : SearchRepository {

    // In-memory cache of the complete Quran to ensure sub-millisecond search performance
    private var cachedQuran: List<Pair<Surah, List<Verse>>>? = null

    private suspend fun getQuranData(): List<Pair<Surah, List<Verse>>> = withContext(Dispatchers.IO) {
        cachedQuran ?: run {
            val surahs = assetRepository.getSurahs()
            val fullData = surahs.map { surah ->
                val verses = assetRepository.getSurahVerses(surah.number)
                Pair(surah, verses)
            }
            cachedQuran = fullData
            fullData
        }
    }

    override suspend fun searchQuran(query: String): List<SearchResult> = withContext(Dispatchers.IO) {
        if (query.isBlank()) return@withContext emptyList()
        val normalizedQuery = query.trim()
        val results = mutableListOf<SearchResult>()
        
        val quranData = getQuranData()

        for ((surah, verses) in quranData) {
            // 1. Search in Surah Names (Albanian or Arabic) or numbers
            val matchedInSurahHeader = surah.name.contains(normalizedQuery, ignoreCase = true) ||
                    surah.meaning.contains(normalizedQuery, ignoreCase = true) ||
                    surah.arabic.contains(normalizedQuery) ||
                    surah.number.toString() == normalizedQuery

            if (matchedInSurahHeader) {
                // If the surah header itself matched, return a result indicating match at Verse 1 
                val firstVerse = verses.firstOrNull()
                results.add(
                    SearchResult(
                        surahNumber = surah.number,
                        surahName = surah.name,
                        verseNumber = firstVerse?.verse ?: 1,
                        arabicText = firstVerse?.arabic ?: "",
                        albanianText = firstVerse?.albanian ?: "",
                        matchedField = SearchResult.MatchedField.SURAH_NAME
                    )
                )
            }

            // 2. Search inside verses
            for (verse in verses) {
                val matchInAlbanian = verse.albanian.contains(normalizedQuery, ignoreCase = true)
                val matchInArabic = verse.arabic.contains(normalizedQuery)

                if (matchInAlbanian) {
                    results.add(
                        SearchResult(
                            surahNumber = surah.number,
                            surahName = surah.name,
                            verseNumber = verse.verse,
                            arabicText = verse.arabic,
                            albanianText = verse.albanian,
                            matchedField = SearchResult.MatchedField.ALBANIAN
                        )
                    )
                } else if (matchInArabic) {
                    results.add(
                        SearchResult(
                            surahNumber = surah.number,
                            surahName = surah.name,
                            verseNumber = verse.verse,
                            arabicText = verse.arabic,
                            albanianText = verse.albanian,
                            matchedField = SearchResult.MatchedField.ARABIC
                        )
                    )
                }
            }
        }
        
        results
    }

    override suspend fun searchFullStudy(query: String, tafsirRepository: TafsirRepository?): List<SearchResult> = withContext(Dispatchers.IO) {
        val baseResults = searchQuran(query).toMutableList()
        val q = query.trim().lowercase()
        if (q.isBlank() || tafsirRepository == null) return@withContext baseResults

        val quranData = getQuranData()
        for ((surah, verses) in quranData.take(20)) { // Search in top surahs for responsiveness
            for (verse in verses.take(15)) {
                val tafsir = tafsirRepository.getTafsirSync(surah.number, verse.verse)
                val matchTafsir = tafsir.tafsirShort.lowercase().contains(q) || tafsir.tafsirDetailed.lowercase().contains(q)
                val matchAsbab = tafsir.asbabAlNuzul.narration.lowercase().contains(q) || tafsir.asbabAlNuzul.source.lowercase().contains(q)
                val matchHadith = tafsir.relatedHadith.any { it.translation.lowercase().contains(q) || it.explanation.lowercase().contains(q) }
                val matchLessons = tafsir.lessons.any { it.lowercase().contains(q) } || tafsir.moralLessons.any { it.lowercase().contains(q) }

                if (matchTafsir || matchAsbab || matchHadith || matchLessons) {
                    val alreadyAdded = baseResults.any { it.surahNumber == surah.number && it.verseNumber == verse.verse }
                    if (!alreadyAdded) {
                        baseResults.add(
                            SearchResult(
                                surahNumber = surah.number,
                                surahName = surah.name,
                                verseNumber = verse.verse,
                                arabicText = verse.arabic,
                                albanianText = verse.albanian,
                                matchedField = SearchResult.MatchedField.ALBANIAN
                            )
                        )
                    }
                }
            }
        }
        baseResults
    }

    override suspend fun searchWordByWord(query: String, wordRepository: WordByWordRepository): List<SearchResult> = withContext(Dispatchers.IO) {
        if (query.isBlank()) return@withContext emptyList()
        val results = mutableListOf<SearchResult>()
        val quranData = getQuranData()

        for ((surah, verses) in quranData) {
            for (verse in verses) {
                val wData = wordRepository.getWordByWordSync(surah.number, verse.verse)
                val matchedWord = wData.words.firstOrNull { word ->
                    word.arabic.contains(query, ignoreCase = true) ||
                    word.transliteration.contains(query, ignoreCase = true) ||
                    word.meaningSq.contains(query, ignoreCase = true) ||
                    word.root.contains(query, ignoreCase = true) ||
                    word.rootArabic.contains(query, ignoreCase = true) ||
                    word.grammar.contains(query, ignoreCase = true)
                }

                if (matchedWord != null) {
                    results.add(
                        SearchResult(
                            surahNumber = surah.number,
                            surahName = surah.name,
                            verseNumber = verse.verse,
                            arabicText = verse.arabic,
                            albanianText = verse.albanian,
                            matchedField = SearchResult.MatchedField.ALBANIAN
                        )
                    )
                }
            }
        }
        return@withContext results
    }
}

data class ArticleSearchResult(
    val articleId: String,
    val categoryId: String,
    val title: String,
    val snippet: String
)

interface GlobalSearchRepository {
    suspend fun searchAll(query: String): SearchResults
}

data class SearchResults(
    val quran: List<SearchResult>,
    val articles: List<ArticleSearchResult>
)

class GlobalSearchRepositoryImpl(
    private val context: Context,
    private val quranSearch: SearchRepository = SearchRepositoryImpl(
        AssetRepository(
            context,
            com.example.di.AppDependencies.locationRepository(context)
        )
    ),
    private val librarySearch: LibraryRepository = LibraryRepository(context),
    private val worshipSearch: WorshipRepository = WorshipRepository(WorshipArticleLoader(context)),
    private val eventsSearch: EventsRepository = EventsRepository(context),
    private val prophetsSearch: ProphetsRepository = ProphetsRepository(context),
    private val companionsSearch: CompanionsRepository = CompanionsRepository(context),
    private val historySearch: IslamicHistoryRepository = IslamicHistoryRepository(context),
    private val tawhidSearch: TawhidRepository = TawhidRepository(context),
    private val aqidahSearch: AqidahRepository = AqidahRepository(context),
    private val fiqhSearch: FiqhRepository = FiqhRepository(context),
    private val asmaSearch: AsmaulHusnaRepository = AsmaulHusnaRepository(context),
    private val adhkarSearch: AdhkarRepository = AdhkarRepository(context),
    private val hadithSearch: HadithRepository = HadithRepository(context)
) : GlobalSearchRepository {
    override suspend fun searchAll(query: String): SearchResults {
        val quranResults = quranSearch.searchQuran(query)
        val articleResults = mutableListOf<ArticleSearchResult>()

        if (query.isNotBlank()) {
            val worships = worshipSearch.getAllArticles()
            for (article in worships) {
                if (article.title.contains(query, ignoreCase = true) || 
                    article.description.contains(query, ignoreCase = true) || 
                    article.introduction.contains(query, ignoreCase = true) ||
                    article.sections.any { it.content.contains(query, ignoreCase = true) }
                ) {
                    articleResults.add(
                        ArticleSearchResult(
                            articleId = article.id,
                            categoryId = "adhurimet",
                            title = article.title,
                            snippet = article.description
                        )
                    )
                }
            }
            
            val events = eventsSearch.getAllArticles()
            for (article in events) {
                if (article.title.contains(query, ignoreCase = true) || 
                    article.description.contains(query, ignoreCase = true) || 
                    article.introduction.contains(query, ignoreCase = true) ||
                    article.summary.contains(query, ignoreCase = true) ||
                    article.sections.any { it.content.contains(query, ignoreCase = true) } ||
                    article.timeline.any { it.description.contains(query, ignoreCase = true) }
                ) {
                    articleResults.add(
                        ArticleSearchResult(
                            articleId = article.id,
                            categoryId = "events",
                            title = article.title,
                            snippet = article.description
                        )
                    )
                }
            }

            val prophets = prophetsSearch.getAllArticles()
            for (article in prophets) {
                if (article.name.contains(query, ignoreCase = true) ||
                    article.arabicName.contains(query, ignoreCase = true) ||
                    article.description.contains(query, ignoreCase = true) ||
                    article.summary.contains(query, ignoreCase = true) ||
                    article.biography.any { it.content.contains(query, ignoreCase = true) } ||
                    article.lessons.any { it.contains(query, ignoreCase = true) }
                ) {
                    articleResults.add(
                        ArticleSearchResult(
                            articleId = article.id,
                            categoryId = "prophets",
                            title = article.name,
                            snippet = article.description
                        )
                    )
                }
            }

            val companions = companionsSearch.getAllArticles()
            for (article in companions) {
                if (article.title.contains(query, ignoreCase = true) ||
                    article.arabicName.contains(query, ignoreCase = true) ||
                    article.subtitle.contains(query, ignoreCase = true) ||
                    article.summary.contains(query, ignoreCase = true) ||
                    article.lessons.any { it.contains(query, ignoreCase = true) }
                ) {
                    articleResults.add(
                        ArticleSearchResult(
                            articleId = article.id,
                            categoryId = "companions",
                            title = article.title,
                            snippet = article.subtitle
                        )
                    )
                }
            }

            val history = historySearch.getAllArticles()
            for (article in history) {
                if (article.title.contains(query, ignoreCase = true) ||
                    article.description.contains(query, ignoreCase = true) ||
                    article.summary.contains(query, ignoreCase = true) ||
                    article.sections.any { it.title.contains(query, ignoreCase = true) || it.content.contains(query, ignoreCase = true) } ||
                    article.timeline.any { it.event.contains(query, ignoreCase = true) || it.description.contains(query, ignoreCase = true) } ||
                    article.historicalFigures.any { it.name.contains(query, ignoreCase = true) || it.description.contains(query, ignoreCase = true) } ||
                    article.lessons.any { it.contains(query, ignoreCase = true) }
                ) {
                    articleResults.add(
                        ArticleSearchResult(
                            articleId = article.id,
                            categoryId = "history",
                            title = article.title,
                            snippet = article.description
                        )
                    )
                }
            }

            val tawhid = tawhidSearch.getAllArticles()
            for (article in tawhid) {
                if (article.title.contains(query, ignoreCase = true) ||
                    article.description.contains(query, ignoreCase = true) ||
                    article.summary.contains(query, ignoreCase = true) ||
                    article.sections.any { it.title.contains(query, ignoreCase = true) || it.content.contains(query, ignoreCase = true) } ||
                    article.quran.any { it.translation.contains(query, ignoreCase = true) || it.explanation.contains(query, ignoreCase = true) } ||
                    article.hadith.any { it.text.contains(query, ignoreCase = true) || it.explanation.contains(query, ignoreCase = true) } ||
                    article.lessons.any { it.contains(query, ignoreCase = true) } ||
                    article.warnings.any { it.contains(query, ignoreCase = true) }
                ) {
                    articleResults.add(
                        ArticleSearchResult(
                            articleId = article.id,
                            categoryId = "tawhid",
                            title = article.title,
                            snippet = article.description
                        )
                    )
                }
            }

            val aqidah = aqidahSearch.getAllArticles()
            for (article in aqidah) {
                if (article.title.contains(query, ignoreCase = true) ||
                    article.description.contains(query, ignoreCase = true) ||
                    article.summary.contains(query, ignoreCase = true) ||
                    article.sections.any { it.title.contains(query, ignoreCase = true) || it.content.contains(query, ignoreCase = true) } ||
                    article.faq.any { it.question.contains(query, ignoreCase = true) || it.answer.contains(query, ignoreCase = true) } ||
                    article.quran.any { it.translation.contains(query, ignoreCase = true) || it.explanation.contains(query, ignoreCase = true) } ||
                    article.hadith.any { it.text.contains(query, ignoreCase = true) || it.explanation.contains(query, ignoreCase = true) } ||
                    article.lessons.any { it.contains(query, ignoreCase = true) } ||
                    article.warnings.any { it.contains(query, ignoreCase = true) }
                ) {
                    articleResults.add(
                        ArticleSearchResult(
                            articleId = article.id,
                            categoryId = "aqidah",
                            title = article.title,
                            snippet = article.description
                        )
                    )
                }
            }

            val fiqh = fiqhSearch.getAllArticles()
            for (article in fiqh) {
                if (article.title.contains(query, ignoreCase = true) ||
                    article.description.contains(query, ignoreCase = true) ||
                    article.summary.contains(query, ignoreCase = true) ||
                    article.sections.any { it.title.contains(query, ignoreCase = true) || it.content.contains(query, ignoreCase = true) } ||
                    article.faq.any { it.question.contains(query, ignoreCase = true) || it.answer.contains(query, ignoreCase = true) } ||
                    article.quran.any { it.translation.contains(query, ignoreCase = true) || it.explanation.contains(query, ignoreCase = true) } ||
                    article.hadith.any { it.text.contains(query, ignoreCase = true) || it.explanation.contains(query, ignoreCase = true) } ||
                    article.examples.any { it.contains(query, ignoreCase = true) } ||
                    article.mistakes.any { it.contains(query, ignoreCase = true) }
                ) {
                    articleResults.add(
                        ArticleSearchResult(
                            articleId = article.id,
                            categoryId = "fiqh",
                            title = article.title,
                            snippet = article.description
                        )
                    )
                }
            }

            val asma = asmaSearch.getAllArticles()
            for (article in asma) {
                if (article.transliteration.contains(query, ignoreCase = true) ||
                    article.meaning.contains(query, ignoreCase = true) ||
                    article.arabic.contains(query, ignoreCase = true) ||
                    article.description.contains(query, ignoreCase = true) ||
                    article.rootWord.contains(query, ignoreCase = true) ||
                    article.summary.contains(query, ignoreCase = true) ||
                    article.benefits.any { it.contains(query, ignoreCase = true) } ||
                    article.reflection.any { it.contains(query, ignoreCase = true) } ||
                    article.dailyDhikr.any { it.contains(query, ignoreCase = true) } ||
                    article.quran.any { it.translation.contains(query, ignoreCase = true) || it.explanation.contains(query, ignoreCase = true) } ||
                    article.hadith.any { it.text.contains(query, ignoreCase = true) || it.explanation.contains(query, ignoreCase = true) }
                ) {
                    articleResults.add(
                        ArticleSearchResult(
                            articleId = article.id,
                            categoryId = "allah_names",
                            title = "${article.arabic} ${article.transliteration} - ${article.meaning}",
                            snippet = article.description
                        )
                    )
                }
            }

            val adhkarList = adhkarSearch.getAllArticles()
            for (article in adhkarList) {
                if (article.title.contains(query, ignoreCase = true) ||
                    article.description.contains(query, ignoreCase = true) ||
                    article.arabic.contains(query, ignoreCase = true) ||
                    article.transliteration.contains(query, ignoreCase = true) ||
                    article.translation.contains(query, ignoreCase = true) ||
                    article.meaning.contains(query, ignoreCase = true) ||
                    article.tags.any { it.contains(query, ignoreCase = true) } ||
                    article.benefits.any { it.contains(query, ignoreCase = true) } ||
                    article.sections.any {
                        it.title.contains(query, ignoreCase = true) ||
                        it.arabic.contains(query, ignoreCase = true) ||
                        it.transliteration.contains(query, ignoreCase = true) ||
                        it.translation.contains(query, ignoreCase = true) ||
                        it.meaning.contains(query, ignoreCase = true) ||
                        it.tags.any { tag -> tag.contains(query, ignoreCase = true) }
                    }
                ) {
                    articleResults.add(
                        ArticleSearchResult(
                            articleId = article.id,
                            categoryId = "adhkar",
                            title = article.title,
                            snippet = article.description
                        )
                    )
                }
            }

            val hadithList = hadithSearch.searchHadiths(query)
            for (item in hadithList) {
                articleResults.add(
                    ArticleSearchResult(
                        articleId = item.id,
                        categoryId = "hadith",
                        title = "${item.collection}: ${item.title}",
                        snippet = item.translation
                    )
                )
            }
        }
        
        return SearchResults(quranResults, articleResults)
    }
}
