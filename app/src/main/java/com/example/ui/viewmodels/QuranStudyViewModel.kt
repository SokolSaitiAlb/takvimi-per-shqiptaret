package com.example.ui.viewmodels

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.database.AppDatabase
import com.example.data.database.QuranHighlightEntity
import com.example.data.database.QuranNoteEntity
import com.example.data.database.QuranStudyProgressEntity
import com.example.data.models.AyahItem
import com.example.data.models.AyahTafsirDetail
import com.example.data.models.SurahHistoricalContext
import com.example.data.models.SurahMeta
import com.example.data.repository.AsbabRepositoryImpl
import com.example.data.repository.AssetRepository
import com.example.data.repository.QuranRepositoryImpl
import com.example.data.repository.QuranStudyRepository
import com.example.data.repository.QuranStudyRepositoryImpl
import com.example.data.repository.TafsirRepository
import com.example.data.repository.TafsirRepositoryImpl
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class QuranStudyUiState(
    val isLoading: Boolean = true,
    val surahNumber: Int = 1,
    val verseNumber: Int = 1,
    val surahMeta: SurahMeta? = null,
    val totalVersesInSurah: Int = 7,
    val currentAyah: AyahItem? = null,
    val tafsirDetail: AyahTafsirDetail? = null,
    val historicalContext: SurahHistoricalContext? = null,
    val userNote: QuranNoteEntity? = null,
    val highlightColor: String? = null,
    val isBookmarked: Boolean = false,
    val studyProgress: QuranStudyProgressEntity = QuranStudyProgressEntity(),
    
    // Collapsible card states (remembered per session)
    val expandedCards: Map<String, Boolean> = mapOf(
        "tafsir" to true,
        "asbab" to true,
        "hadith" to true,
        "context" to false,
        "lessons" to true,
        "reflection" to false,
        "insights" to false,
        "related_verses" to false,
        "references" to false
    )
)

class QuranStudyViewModel(application: Application) : AndroidViewModel(application) {

    private val appDao = AppDatabase.getDatabase(application).appDao()
    private val locationRepo = com.example.di.AppDependencies.locationRepository(application)
    private val assetRepository = AssetRepository(application, locationRepo)
    private val quranRepository = QuranRepositoryImpl(appDao, assetRepository, application)
    private val tafsirRepository: TafsirRepository = TafsirRepositoryImpl(application, quranRepository)
    private val studyRepository: QuranStudyRepository = QuranStudyRepositoryImpl(appDao, tafsirRepository, quranRepository)

    private val _uiState = MutableStateFlow(QuranStudyUiState())
    val uiState: StateFlow<QuranStudyUiState> = _uiState.asStateFlow()

    private var sessionStartTime = System.currentTimeMillis()

    fun loadStudySession(surahNumber: Int, verseNumber: Int) {
        viewModelScope.launch(Dispatchers.IO) {
            _uiState.update { it.copy(isLoading = true, surahNumber = surahNumber, verseNumber = verseNumber) }
            sessionStartTime = System.currentTimeMillis()

            val surahMeta = quranRepository.getSurahMeta(surahNumber)
            val ayahs = quranRepository.getAyahItems(surahNumber)
            val ayahItem = ayahs.firstOrNull { it.verseNumber == verseNumber } ?: ayahs.firstOrNull()

            val tafsirDetail = tafsirRepository.getTafsirSync(surahNumber, verseNumber)
            val userNote = appDao.getQuranNoteForAyah(surahNumber, verseNumber)
            val highlight = appDao.getQuranHighlightForAyah(surahNumber, verseNumber)
            val isBookmarked = appDao.isBookmarkExists("study", "$surahNumber:$verseNumber")

            studyRepository.getSurahHistoricalContext(surahNumber).collect { context ->
                _uiState.update { state ->
                    state.copy(
                        isLoading = false,
                        surahMeta = surahMeta,
                        totalVersesInSurah = surahMeta?.verses ?: ayahs.size,
                        currentAyah = ayahItem,
                        tafsirDetail = tafsirDetail,
                        historicalContext = context,
                        userNote = userNote,
                        highlightColor = highlight?.colorHex,
                        isBookmarked = isBookmarked
                    )
                }
            }

            // Update study progress silently
            studyRepository.updateStudyProgress(surahNumber, verseNumber, 0L)
        }
    }

    fun selectVerse(verseNumber: Int) {
        val currentSurah = _uiState.value.surahNumber
        loadStudySession(currentSurah, verseNumber)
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

    fun toggleCardExpanded(cardKey: String) {
        _uiState.update { state ->
            val updatedMap = state.expandedCards.toMutableMap()
            val currentVal = updatedMap[cardKey] ?: false
            updatedMap[cardKey] = !currentVal
            state.copy(expandedCards = updatedMap)
        }
    }

    fun saveUserNote(noteText: String) {
        viewModelScope.launch(Dispatchers.IO) {
            val surah = _uiState.value.surahNumber
            val ayah = _uiState.value.verseNumber
            if (noteText.isBlank()) {
                studyRepository.deleteUserNote(surah, ayah)
                _uiState.update { it.copy(userNote = null) }
            } else {
                studyRepository.saveUserNote(surah, ayah, noteText)
                val updatedNote = appDao.getQuranNoteForAyah(surah, ayah)
                _uiState.update { it.copy(userNote = updatedNote) }
            }
        }
    }

    fun setHighlightColor(colorHex: String?) {
        viewModelScope.launch(Dispatchers.IO) {
            val surah = _uiState.value.surahNumber
            val ayah = _uiState.value.verseNumber
            studyRepository.setHighlightColor(surah, ayah, colorHex)
            _uiState.update { it.copy(highlightColor = colorHex) }
        }
    }

    fun toggleBookmark() {
        viewModelScope.launch(Dispatchers.IO) {
            val surah = _uiState.value.surahNumber
            val ayah = _uiState.value.verseNumber
            val surahName = _uiState.value.surahMeta?.albanianName ?: "Sure $surah"
            val refId = "$surah:$ayah"
            val exists = appDao.isBookmarkExists("study", refId)

            if (exists) {
                appDao.deleteBookmarkByRef("study", refId)
                _uiState.update { it.copy(isBookmarked = false) }
            } else {
                val bookmark = com.example.data.database.BookmarkEntity(
                    type = "study",
                    referenceId = refId,
                    surahNumber = surah,
                    verseNumber = ayah,
                    title = "Studim: $surahName, Ajeti $ayah",
                    subtitle = "Tefsir & Asbabu'n-Nuzul"
                )
                appDao.insertBookmark(bookmark)
                _uiState.update { it.copy(isBookmarked = true) }
            }
        }
    }

    fun recordStudyTime() {
        viewModelScope.launch(Dispatchers.IO) {
            val elapsed = System.currentTimeMillis() - sessionStartTime
            if (elapsed > 2000) {
                studyRepository.updateStudyProgress(
                    surah = _uiState.value.surahNumber,
                    ayah = _uiState.value.verseNumber,
                    additionalStudyTimeMs = elapsed
                )
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        recordStudyTime()
    }
}
