package com.example.ui.viewmodels

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.database.AppDatabase
import com.example.data.licensing.QuranContentPolicy
import com.example.data.models.AyahItem
import com.example.data.models.QuranNote
import com.example.data.models.SurahMeta
import com.example.data.repository.AssetRepository
import com.example.data.repository.LocationRepository
import com.example.data.repository.QuranReaderRepositoryImpl
import com.example.data.repository.QuranRepositoryImpl
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class QuranReaderUiState(
    val isLoading: Boolean = true,
    val surahNumber: Int = 1,
    val surahMeta: SurahMeta? = null,
    val ayahs: List<AyahItem> = emptyList(),
    val currentVerseNumber: Int = 1,
    val isFavoriteSurah: Boolean = false,
    val bookmarkedVerseNumbers: Set<Int> = emptySet(),
    val favoriteVerseNumbers: Set<Int> = emptySet(),
    val ayahNotes: Map<Int, String> = emptyMap(),
    val arabicFontSize: Float = 26f,
    val albanianFontSize: Float = 16f,
    val isAmoledMode: Boolean = false,
    val readingMode: String = "default",
    val isTranslationEnabled: Boolean = true,
    val noteEditorAyah: AyahItem? = null,
    val noteInputText: String = "",
    val activeFootnoteText: Pair<Int, String>? = null,
    val totalSurahsCount: Int = 114,
    val availableTranslations: List<Pair<String, String>> = emptyList(),
    val selectedTranslationId: String = "",
    val wordByWordEnabled: Boolean = false,
    val wordByWord: Map<Int, List<com.example.data.models.QulWord>> = emptyMap(),
    val selectedWord: com.example.data.models.QulWord? = null,
    val tafsirAyah: Int? = null,
    val tafsirText: String? = null,
    val isContentAvailable: Boolean = false,
    val unavailableMessage: String? = null,
    val isWordByWordAvailable: Boolean = false,
    val isTafsirAvailable: Boolean = false
)

class QuranReaderViewModel(application: Application) : AndroidViewModel(application) {

    private val db = AppDatabase.getDatabase(application)
    private val appDao = db.appDao()
    private val locationRepo = com.example.di.AppDependencies.locationRepository(application)
    private val assetRepo = AssetRepository(application, locationRepo)

    val quranRepository = QuranRepositoryImpl(appDao, assetRepo, application)
    val readerRepository = QuranReaderRepositoryImpl(application, appDao)
    val qulRepository = com.example.data.repository.QulContentRepository(application)
    private val readerPrefs = application.getSharedPreferences("qul_reader_prefs", android.content.Context.MODE_PRIVATE)

    private val _uiState = MutableStateFlow(QuranReaderUiState())
    val uiState: StateFlow<QuranReaderUiState> = _uiState.asStateFlow()

    private var sessionStartTime: Long = System.currentTimeMillis()

    fun loadSurah(surahNumber: Int, startVerse: Int = 1) {
        sessionStartTime = System.currentTimeMillis()
        viewModelScope.launch(Dispatchers.IO) {
            _uiState.value = _uiState.value.copy(isLoading = true, surahNumber = surahNumber, currentVerseNumber = startVerse)

            val meta = quranRepository.getSurahMeta(surahNumber)
            val baseAyahs = quranRepository.getAyahItems(surahNumber)
            val availableTranslations = qulRepository.getAvailableTranslations()
            val requested = _uiState.value.selectedTranslationId.ifBlank {
                readerPrefs.getString("selected_translation", "") ?: ""
            }
            val selected = availableTranslations.firstOrNull { it.first == requested }?.first ?: ""
            val ayahs = applyTranslation(baseAyahs, surahNumber, selected)
            val isFavSurah = readerRepository.isFavoriteSurah(surahNumber)
            val wordByWordAvailable = qulRepository.isUthmaniWordByWordAvailable()
            val tafsirAvailable = qulRepository.isTafsirAvailable()

            _uiState.value = _uiState.value.copy(
                isLoading = false,
                surahMeta = meta,
                ayahs = ayahs,
                isFavoriteSurah = isFavSurah,
                availableTranslations = availableTranslations,
                selectedTranslationId = selected,
                wordByWordEnabled = wordByWordAvailable && _uiState.value.wordByWordEnabled,
                wordByWord = if (wordByWordAvailable && _uiState.value.wordByWordEnabled) {
                    loadWordByWordMap(surahNumber, baseAyahs)
                } else {
                    emptyMap()
                },
                isContentAvailable = baseAyahs.isNotEmpty(),
                unavailableMessage = if (baseAyahs.isEmpty()) QuranContentPolicy.UNAVAILABLE_MESSAGE else null,
                isWordByWordAvailable = wordByWordAvailable,
                isTafsirAvailable = tafsirAvailable
            )

            loadAyahUserStates(surahNumber, ayahs)
            readerRepository.saveReadingProgress(surahNumber, startVerse)
        }
    }

    private suspend fun loadAyahUserStates(surahNumber: Int, ayahs: List<AyahItem>) {
        val bookmarks = mutableSetOf<Int>()
        val favorites = mutableSetOf<Int>()
        val notes = mutableMapOf<Int, String>()

        for (a in ayahs) {
            if (readerRepository.isBookmarked(surahNumber, a.verseNumber)) {
                bookmarks.add(a.verseNumber)
            }
            if (readerRepository.isFavoriteAyah(surahNumber, a.verseNumber)) {
                favorites.add(a.verseNumber)
            }
            val note = readerRepository.getNoteForAyah(surahNumber, a.verseNumber)
            if (note != null && note.noteText.isNotBlank()) {
                notes[a.verseNumber] = note.noteText
            }
        }

        _uiState.value = _uiState.value.copy(
            bookmarkedVerseNumbers = bookmarks,
            favoriteVerseNumbers = favorites,
            ayahNotes = notes
        )
    }

    fun onVerseScrolled(verseNumber: Int, scrollPos: Int = 0) {
        if (_uiState.value.currentVerseNumber != verseNumber) {
            _uiState.value = _uiState.value.copy(currentVerseNumber = verseNumber)
            viewModelScope.launch(Dispatchers.IO) {
                readerRepository.saveReadingProgress(_uiState.value.surahNumber, verseNumber, scrollPos)
            }
        }
    }

    fun toggleFavoriteSurah() {
        val meta = _uiState.value.surahMeta ?: return
        viewModelScope.launch {
            val isNowFav = readerRepository.toggleFavoriteSurah(
                surahNumber = meta.number,
                title = meta.albanianName,
                subtitle = "${meta.meaning} • ${meta.verses} Ajete"
            )
            _uiState.value = _uiState.value.copy(isFavoriteSurah = isNowFav)
        }
    }

    fun toggleBookmarkAyah(ayah: AyahItem) {
        viewModelScope.launch {
            val surahNum = _uiState.value.surahNumber
            val isBookmarked = _uiState.value.bookmarkedVerseNumbers.contains(ayah.verseNumber)
            if (isBookmarked) {
                readerRepository.removeBookmark(surahNum, ayah.verseNumber)
                val updated = _uiState.value.bookmarkedVerseNumbers - ayah.verseNumber
                _uiState.value = _uiState.value.copy(bookmarkedVerseNumbers = updated)
            } else {
                val surahName = _uiState.value.surahMeta?.albanianName ?: "Sure $surahNum"
                readerRepository.addBookmark(
                    surahNumber = surahNum,
                    verseNumber = ayah.verseNumber,
                    title = "$surahName, Ajeti ${ayah.verseNumber}",
                    subtitle = ayah.translationSq
                )
                val updated = _uiState.value.bookmarkedVerseNumbers + ayah.verseNumber
                _uiState.value = _uiState.value.copy(bookmarkedVerseNumbers = updated)
            }
        }
    }

    fun toggleFavoriteAyah(ayah: AyahItem) {
        viewModelScope.launch {
            val surahNum = _uiState.value.surahNumber
            val surahName = _uiState.value.surahMeta?.albanianName ?: "Sure $surahNum"
            val isFav = readerRepository.toggleFavoriteAyah(
                surahNumber = surahNum,
                verseNumber = ayah.verseNumber,
                title = "$surahName, Ajeti ${ayah.verseNumber}",
                subtitle = ayah.translationSq
            )
            val updated = if (isFav) {
                _uiState.value.favoriteVerseNumbers + ayah.verseNumber
            } else {
                _uiState.value.favoriteVerseNumbers - ayah.verseNumber
            }
            _uiState.value = _uiState.value.copy(favoriteVerseNumbers = updated)
        }
    }

    fun openNoteEditor(ayah: AyahItem) {
        val currentNote = _uiState.value.ayahNotes[ayah.verseNumber] ?: ""
        _uiState.value = _uiState.value.copy(
            noteEditorAyah = ayah,
            noteInputText = currentNote
        )
    }

    fun updateNoteInputText(text: String) {
        _uiState.value = _uiState.value.copy(noteInputText = text)
    }

    fun saveNote() {
        val ayah = _uiState.value.noteEditorAyah ?: return
        val text = _uiState.value.noteInputText.trim()
        val surahNum = _uiState.value.surahNumber

        viewModelScope.launch {
            readerRepository.saveNoteForAyah(surahNum, ayah.verseNumber, text)
            val updatedNotes = _uiState.value.ayahNotes.toMutableMap()
            if (text.isBlank()) {
                updatedNotes.remove(ayah.verseNumber)
            } else {
                updatedNotes[ayah.verseNumber] = text
            }
            _uiState.value = _uiState.value.copy(
                ayahNotes = updatedNotes,
                noteEditorAyah = null,
                noteInputText = ""
            )
        }
    }

    fun cancelNoteEditor() {
        _uiState.value = _uiState.value.copy(
            noteEditorAyah = null,
            noteInputText = ""
        )
    }

    fun showFootnote(verseNumber: Int, text: String) {
        _uiState.value = _uiState.value.copy(activeFootnoteText = Pair(verseNumber, text))
    }

    fun dismissFootnote() {
        _uiState.value = _uiState.value.copy(activeFootnoteText = null)
    }

    fun setArabicFontSize(size: Float) {
        _uiState.value = _uiState.value.copy(arabicFontSize = size.coerceIn(18f, 38f))
    }

    fun setAlbanianFontSize(size: Float) {
        _uiState.value = _uiState.value.copy(albanianFontSize = size.coerceIn(12f, 26f))
    }

    fun toggleAmoledMode() {
        _uiState.value = _uiState.value.copy(isAmoledMode = !_uiState.value.isAmoledMode)
    }

    fun setReadingMode(mode: String) {
        _uiState.value = _uiState.value.copy(readingMode = mode)
    }

    fun toggleTranslation() {
        _uiState.value = _uiState.value.copy(isTranslationEnabled = !_uiState.value.isTranslationEnabled)
    }

    fun navigateNextSurah() {
        val current = _uiState.value.surahNumber
        if (current < 114) {
            recordReadingSession()
            loadSurah(current + 1, 1)
        }
    }

    fun navigatePreviousSurah() {
        val current = _uiState.value.surahNumber
        if (current > 1) {
            recordReadingSession()
            loadSurah(current - 1, 1)
        }
    }

    fun recordReadingSession() {
        val durationMs = System.currentTimeMillis() - sessionStartTime
        if (durationMs > 2000L) {
            viewModelScope.launch {
                quranRepository.recordReadingSession(
                    surahNumber = _uiState.value.surahNumber,
                    ayahsRead = _uiState.value.currentVerseNumber,
                    durationMs = durationMs
                )
            }
        }
    }

    private fun applyTranslation(baseAyahs: List<AyahItem>, surahNumber: Int, translationId: String): List<AyahItem> {
        if (translationId.isBlank()) return baseAyahs
        if (!qulRepository.isTranslationAvailable(translationId)) return baseAyahs
        return baseAyahs.map { a ->
            val text = qulRepository.getTranslationText(translationId, surahNumber, a.verseNumber)
            a.copy(translationSq = text ?: "")
        }
    }

    private fun loadWordByWordMap(surahNumber: Int, ayahs: List<AyahItem>): Map<Int, List<com.example.data.models.QulWord>> {
        val map = mutableMapOf<Int, List<com.example.data.models.QulWord>>()
        for (a in ayahs) {
            map[a.verseNumber] = qulRepository.getWordByWord(surahNumber, a.verseNumber)
        }
        return map
    }

    fun setTranslation(translationId: String) {
        val available = _uiState.value.availableTranslations
        if (translationId.isNotBlank() && available.none { it.first == translationId }) return
        val surah = _uiState.value.surahNumber
        readerPrefs.edit().putString("selected_translation", translationId).apply()
        _uiState.value = _uiState.value.copy(selectedTranslationId = translationId)
        viewModelScope.launch(Dispatchers.IO) {
            val meta = quranRepository.getSurahMeta(surah)
            val baseAyahs = quranRepository.getAyahItems(surah)
            val ayahs = applyTranslation(baseAyahs, surah, translationId)
            _uiState.value = _uiState.value.copy(surahMeta = meta, ayahs = ayahs)
        }
    }

    fun toggleWordByWord() {
        if (!qulRepository.isUthmaniWordByWordAvailable()) {
            _uiState.value = _uiState.value.copy(
                wordByWordEnabled = false,
                wordByWord = emptyMap(),
                selectedWord = null
            )
            return
        }
        val enabled = !_uiState.value.wordByWordEnabled
        val surah = _uiState.value.surahNumber
        viewModelScope.launch(Dispatchers.IO) {
            val map = if (enabled) {
                val baseAyahs = quranRepository.getAyahItems(surah)
                loadWordByWordMap(surah, baseAyahs)
            } else emptyMap()
            _uiState.value = _uiState.value.copy(wordByWordEnabled = enabled, wordByWord = map)
        }
    }

    fun selectWord(word: com.example.data.models.QulWord?) {
        _uiState.value = _uiState.value.copy(selectedWord = word)
    }

    fun clearTafsir() {
        _uiState.value = _uiState.value.copy(tafsirAyah = null, tafsirText = null)
    }

    fun loadTafsir(ayahNumber: Int) {
        val surah = _uiState.value.surahNumber
        viewModelScope.launch(Dispatchers.IO) {
            val raw = qulRepository.getTafsirText(surah, ayahNumber)
            val text = if (raw.isNullOrBlank()) {
                QuranContentPolicy.TAFSIR_UNAVAILABLE_MESSAGE
            } else {
                raw.replace(Regex("<[^>]*>"), "")
            }
            _uiState.value = _uiState.value.copy(
                tafsirAyah = ayahNumber,
                tafsirText = text,
                isTafsirAvailable = qulRepository.isTafsirAvailable()
            )
        }
    }

    override fun onCleared() {
        super.onCleared()
        recordReadingSession()
    }
}
