package com.example.ui.viewmodels

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.database.AppDatabase
import com.example.data.database.RootFavoriteEntity
import com.example.data.database.WordFavoriteEntity
import com.example.data.database.WordLearningStatsEntity
import com.example.data.models.AyahWordByWordData
import com.example.data.models.QuizQuestion
import com.example.data.models.QuizType
import com.example.data.models.QuranWordItem
import com.example.data.models.RootExplorerItem
import com.example.data.models.SurahMeta
import com.example.data.models.SurahVocabularyStats
import com.example.data.repository.AssetRepository
import com.example.data.repository.LearningRepository
import com.example.data.repository.LearningRepositoryImpl
import com.example.data.preferences.LocationPreferencesManager
import com.example.data.repository.QuranRepositoryImpl
import com.example.data.repository.VocabularyRepository
import com.example.data.repository.VocabularyRepositoryImpl
import com.example.data.repository.WordByWordRepository
import com.example.data.repository.WordByWordRepositoryImpl
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class WordLearningUiState(
    val isLoading: Boolean = true,
    val activeTab: Int = 0, // 0: Word-by-Word, 1: Flashcards, 2: Practice Quizzes, 3: Roots & Vocabulary, 4: Statistics
    val surahNumber: Int = 1,
    val verseNumber: Int = 1,
    val surahMeta: SurahMeta? = null,
    val totalVersesInSurah: Int = 7,
    
    // Word-by-Word State
    val currentAyahData: AyahWordByWordData = AyahWordByWordData(),
    val selectedWord: QuranWordItem? = null,
    val isWordDetailBottomSheetOpen: Boolean = false,
    val hideTranslationMode: Boolean = false,
    val hideMeaningsMode: Boolean = false,
    val revealedWordPositions: Set<Int> = emptySet(),

    // Flashcards State
    val flashcardsList: List<QuranWordItem> = emptyList(),
    val currentFlashcardIndex: Int = 0,
    val isFlashcardFlipped: Boolean = false,
    val knownFlashcardIds: Set<String> = emptySet(),

    // Quiz State
    val selectedQuizType: QuizType? = null,
    val quizQuestions: List<QuizQuestion> = emptyList(),
    val currentQuizIndex: Int = 0,
    val quizScore: Int = 0,
    val selectedOptionIndex: Int? = null,
    val isQuizAnswerSubmitted: Boolean = false,
    val isQuizCompleted: Boolean = false,

    // Vocabulary & Roots State
    val vocabularyStats: SurahVocabularyStats? = null,
    val popularRoots: List<RootExplorerItem> = emptyList(),
    val selectedRootItem: RootExplorerItem? = null,

    // Statistics & Favorites
    val learningStats: WordLearningStatsEntity = WordLearningStatsEntity(),
    val wordFavorites: List<WordFavoriteEntity> = emptyList(),
    val rootFavorites: List<RootFavoriteEntity> = emptyList()
)

class WordLearningViewModel(application: Application) : AndroidViewModel(application) {

    private val appDao = AppDatabase.getDatabase(application).appDao()
    private val locationRepo = com.example.di.AppDependencies.locationRepository(application)
    private val assetRepository = AssetRepository(application, locationRepo)
    private val quranRepository = QuranRepositoryImpl(appDao, assetRepository, application)
    private val wordByWordRepo: WordByWordRepository = WordByWordRepositoryImpl(application, quranRepository)
    private val vocabularyRepo: VocabularyRepository = VocabularyRepositoryImpl(appDao, wordByWordRepo, quranRepository)
    private val learningRepo: LearningRepository = LearningRepositoryImpl(appDao, wordByWordRepo)

    private val _uiState = MutableStateFlow(WordLearningUiState())
    val uiState: StateFlow<WordLearningUiState> = _uiState.asStateFlow()

    init {
        observeFavoritesAndStats()
    }

    private fun observeFavoritesAndStats() {
        viewModelScope.launch(Dispatchers.IO) {
            learningRepo.getWordLearningStats().collect { stats ->
                _uiState.update { it.copy(learningStats = stats) }
            }
        }
        viewModelScope.launch(Dispatchers.IO) {
            vocabularyRepo.getWordFavorites().collect { favs ->
                _uiState.update { it.copy(wordFavorites = favs) }
            }
        }
        viewModelScope.launch(Dispatchers.IO) {
            vocabularyRepo.getRootFavorites().collect { rFavs ->
                _uiState.update { it.copy(rootFavorites = rFavs) }
            }
        }
        viewModelScope.launch(Dispatchers.IO) {
            vocabularyRepo.getPopularRoots().collect { roots ->
                _uiState.update { it.copy(popularRoots = roots) }
            }
        }
    }

    fun setTab(tabIndex: Int) {
        _uiState.update { it.copy(activeTab = tabIndex) }
        if (tabIndex == 1 && _uiState.value.flashcardsList.isEmpty()) {
            loadFlashcards()
        }
    }

    fun loadSession(surahNumber: Int, verseNumber: Int = 1) {
        viewModelScope.launch(Dispatchers.IO) {
            _uiState.update { it.copy(isLoading = true, surahNumber = surahNumber, verseNumber = verseNumber, revealedWordPositions = emptySet()) }

            val meta = quranRepository.getSurahMeta(surahNumber)
            val ayahs = quranRepository.getAyahItems(surahNumber)
            val totalVerses = meta?.verses ?: ayahs.size

            wordByWordRepo.getWordByWord(surahNumber, verseNumber).collect { ayahData ->
                _uiState.update { state ->
                    state.copy(
                        isLoading = false,
                        surahMeta = meta,
                        totalVersesInSurah = totalVerses,
                        currentAyahData = ayahData
                    )
                }
            }

            // Load vocabulary stats
            vocabularyRepo.getSurahVocabularyStats(surahNumber).collect { vStats ->
                _uiState.update { it.copy(vocabularyStats = vStats) }
            }
        }
    }

    fun selectVerse(verseNumber: Int) {
        val surah = _uiState.value.surahNumber
        loadSession(surah, verseNumber)
    }

    fun nextAyah() {
        val state = _uiState.value
        if (state.verseNumber < state.totalVersesInSurah) {
            selectVerse(state.verseNumber + 1)
        }
    }

    fun previousAyah() {
        val state = _uiState.value
        if (state.verseNumber > 1) {
            selectVerse(state.verseNumber - 1)
        }
    }

    fun openWordDetail(word: QuranWordItem) {
        _uiState.update { it.copy(selectedWord = word, isWordDetailBottomSheetOpen = true) }
    }

    fun closeWordDetail() {
        _uiState.update { it.copy(isWordDetailBottomSheetOpen = false) }
    }

    fun toggleHideTranslationMode() {
        _uiState.update { it.copy(hideTranslationMode = !it.hideTranslationMode) }
    }

    fun toggleHideMeaningsMode() {
        _uiState.update { it.copy(hideMeaningsMode = !it.hideMeaningsMode, revealedWordPositions = emptySet()) }
    }

    fun revealWordMeaning(position: Int) {
        _uiState.update { state ->
            val set = state.revealedWordPositions.toMutableSet()
            set.add(position)
            state.copy(revealedWordPositions = set)
        }
    }

    fun toggleWordFavorite(word: QuranWordItem) {
        viewModelScope.launch(Dispatchers.IO) {
            val surah = _uiState.value.surahNumber
            val ayah = _uiState.value.verseNumber
            vocabularyRepo.toggleWordFavorite(word, surah, ayah)
        }
    }

    fun toggleRootFavorite(rootItem: RootExplorerItem) {
        viewModelScope.launch(Dispatchers.IO) {
            vocabularyRepo.toggleRootFavorite(rootItem)
        }
    }

    fun markWordStatus(word: QuranWordItem, status: String) {
        viewModelScope.launch(Dispatchers.IO) {
            val surah = _uiState.value.surahNumber
            val ayah = _uiState.value.verseNumber
            val wordId = "${surah}_${ayah}_${word.position}"
            learningRepo.updateWordStatus(
                wordId = wordId,
                surahNumber = surah,
                verseNumber = ayah,
                wordPosition = word.position,
                arabic = word.arabic,
                meaningSq = word.meaningSq,
                root = word.root,
                status = status
            )
        }
    }

    // Flashcards
    fun loadFlashcards() {
        viewModelScope.launch(Dispatchers.IO) {
            val surah = _uiState.value.surahNumber
            learningRepo.generateFlashcards(surah).collect { cards ->
                _uiState.update { it.copy(flashcardsList = cards, currentFlashcardIndex = 0, isFlashcardFlipped = false) }
            }
        }
    }

    fun flipFlashcard() {
        _uiState.update { it.copy(isFlashcardFlipped = !it.isFlashcardFlipped) }
    }

    fun nextFlashcard(status: String? = null) {
        val state = _uiState.value
        val currentCard = state.flashcardsList.getOrNull(state.currentFlashcardIndex)
        if (currentCard != null && status != null) {
            markWordStatus(currentCard, status)
        }

        if (state.currentFlashcardIndex < state.flashcardsList.size - 1) {
            _uiState.update { it.copy(currentFlashcardIndex = it.currentFlashcardIndex + 1, isFlashcardFlipped = false) }
        } else {
            // End of cards, shuffle & restart
            loadFlashcards()
        }
    }

    fun previousFlashcard() {
        val state = _uiState.value
        if (state.currentFlashcardIndex > 0) {
            _uiState.update { it.copy(currentFlashcardIndex = it.currentFlashcardIndex - 1, isFlashcardFlipped = false) }
        }
    }

    // Practice / Quizzes
    fun startQuiz(type: QuizType) {
        viewModelScope.launch(Dispatchers.IO) {
            val surah = _uiState.value.surahNumber
            learningRepo.generateQuizQuestions(surah, type, count = 5).collect { questions ->
                _uiState.update {
                    it.copy(
                        selectedQuizType = type,
                        quizQuestions = questions,
                        currentQuizIndex = 0,
                        quizScore = 0,
                        selectedOptionIndex = null,
                        isQuizAnswerSubmitted = false,
                        isQuizCompleted = false
                    )
                }
            }
        }
    }

    fun selectQuizOption(optionIdx: Int) {
        if (!_uiState.value.isQuizAnswerSubmitted) {
            _uiState.update { it.copy(selectedOptionIndex = optionIdx) }
        }
    }

    fun submitQuizAnswer() {
        val state = _uiState.value
        if (state.isQuizAnswerSubmitted || state.selectedOptionIndex == null) return

        val question = state.quizQuestions.getOrNull(state.currentQuizIndex) ?: return
        val isCorrect = state.selectedOptionIndex == question.correctAnswerIndex

        val newScore = if (isCorrect) state.quizScore + 1 else state.quizScore

        _uiState.update {
            it.copy(
                quizScore = newScore,
                isQuizAnswerSubmitted = true
            )
        }

        if (isCorrect) {
            markWordStatus(question.targetWord, "KNOWN")
        } else {
            markWordStatus(question.targetWord, "REVIEW")
        }
    }

    fun nextQuizQuestion() {
        val state = _uiState.value
        if (state.currentQuizIndex < state.quizQuestions.size - 1) {
            _uiState.update {
                it.copy(
                    currentQuizIndex = it.currentQuizIndex + 1,
                    selectedOptionIndex = null,
                    isQuizAnswerSubmitted = false
                )
            }
        } else {
            // Complete quiz
            _uiState.update { it.copy(isQuizCompleted = true) }
            val type = state.selectedQuizType ?: QuizType.ARABIC_TO_MEANING
            viewModelScope.launch(Dispatchers.IO) {
                learningRepo.recordQuizResult(type, state.quizScore, state.quizQuestions.size)
            }
        }
    }

    fun resetQuiz() {
        val type = _uiState.value.selectedQuizType ?: QuizType.ARABIC_TO_MEANING
        startQuiz(type)
    }

    fun selectRootForDetails(root: RootExplorerItem) {
        _uiState.update { it.copy(selectedRootItem = root) }
    }
}
