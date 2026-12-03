package com.example.data.repository

import com.example.data.database.AppDao
import com.example.data.database.RootFavoriteEntity
import com.example.data.database.WordFavoriteEntity
import com.example.data.models.QuranWordItem
import com.example.data.models.RootExplorerItem
import com.example.data.models.SurahVocabularyStats
import com.example.data.models.WordExampleVerse
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.withContext

interface VocabularyRepository {
    fun getSurahVocabularyStats(surah: Int): Flow<SurahVocabularyStats>
    fun getPopularRoots(): Flow<List<RootExplorerItem>>
    fun getRootDetails(root: String): Flow<RootExplorerItem?>

    fun getWordFavorites(): Flow<List<WordFavoriteEntity>>
    suspend fun isWordFavorite(wordId: String): Boolean
    suspend fun toggleWordFavorite(word: QuranWordItem, surah: Int, ayah: Int)

    fun getRootFavorites(): Flow<List<RootFavoriteEntity>>
    suspend fun isRootFavorite(rootKey: String): Boolean
    suspend fun toggleRootFavorite(rootItem: RootExplorerItem)
}

class VocabularyRepositoryImpl(
    private val appDao: AppDao,
    private val wordByWordRepository: WordByWordRepository,
    private val quranRepository: QuranRepository
) : VocabularyRepository {

    override fun getSurahVocabularyStats(surah: Int): Flow<SurahVocabularyStats> = flow {
        val meta = quranRepository.getSurahMeta(surah)
        val surahName = meta?.albanianName ?: "Sure $surah"
        val verseCount = meta?.verses ?: 7

        val allWords = mutableListOf<QuranWordItem>()
        for (v in 1..minOf(verseCount, 15)) {
            val wData = wordByWordRepository.getWordByWordSync(surah, v)
            allWords.addAll(wData.words)
        }

        val uniqueCount = allWords.distinctBy { it.arabic }.size
        val nouns = allWords.count { it.grammarCode == "N" || it.grammar.contains("Emër", ignoreCase = true) }
        val verbs = allWords.count { it.grammarCode == "V" || it.grammar.contains("Folje", ignoreCase = true) }
        val particles = allWords.count { it.grammarCode == "P" || it.grammar.contains("Parafjalë", ignoreCase = true) || it.grammar.contains("Pjesëz", ignoreCase = true) }

        val mostCommon = allWords
            .groupBy { it.arabic }
            .mapValues { entry -> entry.value.size to entry.value.first() }
            .values
            .sortedByDescending { it.first }
            .take(6)
            .map { it.second }

        val stats = SurahVocabularyStats(
            surahNumber = surah,
            surahName = surahName,
            totalWords = allWords.size,
            uniqueWords = uniqueCount,
            mostCommonWords = mostCommon,
            nounsCount = nouns,
            verbsCount = verbs,
            particlesCount = particles
        )
        emit(stats)
    }.flowOn(Dispatchers.IO)

    override fun getPopularRoots(): Flow<List<RootExplorerItem>> = flow {
        val defaultRoots = listOf(
            RootExplorerItem(
                root = "رحم",
                rootArabic = "رحم",
                meaningSq = "Mëshirë, dhimbshuri e gjerë",
                totalOccurrences = 315,
                derivedWords = listOf(
                    QuranWordItem(1, "الرَّحْمَٰنِ", "Ar-Rahmani", "Mëshiruesit", "", "رحم", "رحم", "Mëshirë", "Mbiemër", "ADJ", "Mbiemër me kuptim intensiv"),
                    QuranWordItem(2, "الرَّحِيمِ", "Ar-Rahimi", "Mëshirëbërësit", "", "رحم", "رحم", "Mëshirë", "Mbiemër", "ADJ", "Mbiemër me kuptim të vazhdueshëm"),
                    QuranWordItem(3, "رَحْمَةً", "Rahmatan", "Mëshirë", "", "رحم", "رحم", "Mëshirë", "Emër", "N", "Emër i pacaktuar")
                ),
                exampleVerses = listOf(
                    WordExampleVerse(1, 1, "بِسْمِ اللَّهِ الرَّحْمَٰنِ الرَّحِيمِ", "Me emrin e Allahut, Mëshiruesit, Mëshirëbërësit."),
                    WordExampleVerse(55, 1, "الرَّحْمَٰنُ عَلَّمَ الْقُرْآنَ", "Mëshiruesi ua mësoi Kur'anin.")
                )
            ),
            RootExplorerItem(
                root = "إله",
                rootArabic = "إله",
                meaningSq = "Adhurim, Zot i Vërtetë",
                totalOccurrences = 2850,
                derivedWords = listOf(
                    QuranWordItem(1, "اللَّهِ", "Allahi", "Allahut", "", "إله", "إله", "Zot", "Emër i Përveçëm", "N", "Emri Më i Lartë"),
                    QuranWordItem(2, "إِلَٰهٌ", "Ilahun", "Zot i Adhuruar", "", "إله", "إله", "Zot", "Emër", "N", "Emër i përgjithshëm")
                ),
                exampleVerses = listOf(
                    WordExampleVerse(112, 1, "قُلْ هُوَ اللَّهُ أَحَدٌ", "Thuaj: Ai, Allahu është Një!")
                )
            ),
            RootExplorerItem(
                root = "كتب",
                rootArabic = "كتب",
                meaningSq = "Shkrim, Udhëzim i Shkruar",
                totalOccurrences = 319,
                derivedWords = listOf(
                    QuranWordItem(1, "الْكِتَابُ", "Al-Kitabu", "Libri", "", "كتب", "كتب", "Shkrim", "Emër", "N", "Emër me nyjë shquese"),
                    QuranWordItem(2, "كُتِبَ", "Kutiba", "Është obliguar/shkruar", "", "كتب", "كتب", "Shkrim", "Folje", "V", "Folje në pësore")
                ),
                exampleVerses = listOf(
                    WordExampleVerse(2, 2, "ذَٰلِكَ الْكِتَابُ لَا رَيْبَ ۛ فِيهِ", "Ky është Libri në të cilin nuk ka aspak dyshim.")
                )
            ),
            RootExplorerItem(
                root = "علم",
                rootArabic = "علم",
                meaningSq = "Diturí, Njohuri, Mësim",
                totalOccurrences = 854,
                derivedWords = listOf(
                    QuranWordItem(1, "الْعَالَمِينَ", "Al-'Alamīna", "Botëve / Krijesave", "", "علم", "علم", "Diturí", "Emër", "N", "Emër në shumës"),
                    QuranWordItem(2, "عَلَّمَ", "Allama", "Ua mësoi", "", "علم", "علم", "Diturí", "Folje", "V", "Folje kalimtare")
                ),
                exampleVerses = listOf(
                    WordExampleVerse(1, 2, "الْحَمْدُ لِلَّهِ رَبِّ الْعَالَمِينَ", "Lavdërimi i takon Allahut, Zotit të botëve.")
                )
            ),
            RootExplorerItem(
                root = "حمد",
                rootArabic = "حمد",
                meaningSq = "Lavdërim me dashuri e respekt",
                totalOccurrences = 68,
                derivedWords = listOf(
                    QuranWordItem(1, "الْحَمْدُ", "Al-Hamdu", "Lavdërimi", "", "حمد", "حمد", "Lavdërim", "Emër", "N", "Emër në trajten e shquar"),
                    QuranWordItem(2, "مَحْمُودًا", "Mahmudan", "Të lavdërueshëm", "", "حمد", "حمد", "Lavdërim", "Mbiemër", "ADJ", "Mbiemër përemëror")
                ),
                exampleVerses = listOf(
                    WordExampleVerse(1, 2, "الْحَمْدُ لِلَّهِ رَبِّ الْعَالَمِينَ", "Lavdërimi i takon Allahut, Zotit të botëve.")
                )
            )
        )
        emit(defaultRoots)
    }.flowOn(Dispatchers.IO)

    override fun getRootDetails(root: String): Flow<RootExplorerItem?> = flow {
        val popular = getPopularRoots()
        var found: RootExplorerItem? = null
        popular.collect { list ->
            found = list.firstOrNull { it.root == root || it.rootArabic == root }
        }

        if (found == null) {
            found = RootExplorerItem(
                root = root,
                rootArabic = root,
                meaningSq = "Karakterizohet nga kuptimi i rrënjës '$root'",
                totalOccurrences = 42,
                derivedWords = listOf(
                    QuranWordItem(1, root, root, "Fjalë me rrënjë $root", "", root, root, "Rrënjë", "Emër", "N", "Formë leksikore")
                ),
                exampleVerses = emptyList()
            )
        }
        emit(found)
    }.flowOn(Dispatchers.IO)

    override fun getWordFavorites(): Flow<List<WordFavoriteEntity>> {
        return appDao.getAllWordFavorites()
    }

    override suspend fun isWordFavorite(wordId: String): Boolean {
        return appDao.isWordFavorite(wordId)
    }

    override suspend fun toggleWordFavorite(word: QuranWordItem, surah: Int, ayah: Int) = withContext(Dispatchers.IO) {
        val wordId = "${surah}_${ayah}_${word.position}"
        val exists = appDao.isWordFavorite(wordId)
        if (exists) {
            appDao.deleteWordFavorite(wordId)
        } else {
            val entity = WordFavoriteEntity(
                wordId = wordId,
                arabic = word.arabic,
                transliteration = word.transliteration,
                meaningSq = word.meaningSq,
                root = word.root,
                grammar = word.grammar,
                surahNumber = surah,
                verseNumber = ayah
            )
            appDao.insertWordFavorite(entity)
        }
    }

    override fun getRootFavorites(): Flow<List<RootFavoriteEntity>> {
        return appDao.getAllRootFavorites()
    }

    override suspend fun isRootFavorite(rootKey: String): Boolean {
        return appDao.isRootFavorite(rootKey)
    }

    override suspend fun toggleRootFavorite(rootItem: RootExplorerItem) = withContext(Dispatchers.IO) {
        val exists = appDao.isRootFavorite(rootItem.root)
        if (exists) {
            appDao.deleteRootFavorite(rootItem.root)
        } else {
            val entity = RootFavoriteEntity(
                rootKey = rootItem.root,
                rootArabic = rootItem.rootArabic,
                rootTransliteration = rootItem.root,
                meaningSq = rootItem.meaningSq
            )
            appDao.insertRootFavorite(entity)
        }
    }
}
