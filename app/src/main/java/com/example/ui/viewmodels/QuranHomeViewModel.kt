package com.example.ui.viewmodels

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.database.AppDatabase
import com.example.data.database.ReadingStatsEntity
import com.example.data.licensing.QuranContentPolicy
import com.example.data.models.AyahItem
import com.example.data.models.QuranReadingProgress
import com.example.data.models.QuranSearchTarget
import com.example.data.models.SearchResult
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

data class QuranHomeUiState(
    val isLoading: Boolean = true,
    val surahs: List<SurahMeta> = emptyList(),
    val filteredSurahs: List<SurahMeta> = emptyList(),
    val searchQuery: String = "",
    val searchTarget: QuranSearchTarget = QuranSearchTarget.ALL,
    val searchResults: List<SearchResult> = emptyList(),
    val readingProgress: QuranReadingProgress = QuranReadingProgress(),
    val favoriteSurahNumbers: Set<Int> = emptySet(),
    val recentlyReadSurahs: List<SurahMeta> = emptyList(),
    val dailyAyah: Pair<SurahMeta, AyahItem>? = null,
    val randomAyah: Pair<SurahMeta, AyahItem>? = null,
    val readingStats: ReadingStatsEntity = ReadingStatsEntity(),
    val selectedSortMode: String = "NUMBER", // "NUMBER", "NAME", "VERSES", "REVELATION"
    val isContentAvailable: Boolean = false,
    val unavailableMessage: String? = null
)

class QuranHomeViewModel(application: Application) : AndroidViewModel(application) {

    private val db = AppDatabase.getDatabase(application)
    private val appDao = db.appDao()
    private val locationRepo = com.example.di.AppDependencies.locationRepository(application)
    private val assetRepo = AssetRepository(application, locationRepo)

    val quranRepository = QuranRepositoryImpl(appDao, assetRepo, application)
    val quranReaderRepository = QuranReaderRepositoryImpl(application, appDao)

    private val _uiState = MutableStateFlow(QuranHomeUiState())
    val uiState: StateFlow<QuranHomeUiState> = _uiState.asStateFlow()

    init {
        loadQuranHomeData()
        observeProgressAndFavorites()
    }

    fun loadQuranHomeData() {
        viewModelScope.launch(Dispatchers.IO) {
            _uiState.value = _uiState.value.copy(isLoading = true)

            val surahList = quranRepository.getSurahMetaList()
            val randAyah = quranRepository.getRandomAyah()

            // Daily Ayah computation from available/cleared content only
            val dayAyahPair = if (surahList.isEmpty()) {
                null
            } else {
                val daySurah = surahList.firstOrNull { it.number == 1 } ?: surahList.first()
                val dayAyahs = quranRepository.getAyahItems(daySurah.number)
                dayAyahs.firstOrNull()?.let { Pair(daySurah, it) }
            }

            _uiState.value = _uiState.value.copy(
                isLoading = false,
                surahs = surahList,
                filteredSurahs = surahList,
                randomAyah = randAyah,
                dailyAyah = dayAyahPair,
                isContentAvailable = surahList.isNotEmpty() && dayAyahPair != null,
                unavailableMessage = if (surahList.isEmpty()) QuranContentPolicy.UNAVAILABLE_MESSAGE else null
            )
        }
    }

    private fun observeProgressAndFavorites() {
        viewModelScope.launch {
            quranReaderRepository.getReadingProgressFlow().collect { progress ->
                _uiState.value = _uiState.value.copy(readingProgress = progress)
            }
        }

        viewModelScope.launch {
            appDao.getAllFavorites().collect { favorites ->
                val favSurahNums = favorites.filter { it.type == "surah" }
                    .mapNotNull { it.id.removePrefix("surah_").toIntOrNull() }
                    .toSet()

                _uiState.value = _uiState.value.copy(favoriteSurahNumbers = favSurahNums)
            }
        }

        viewModelScope.launch {
            quranRepository.getReadingStatsFlow().collect { stats ->
                _uiState.value = _uiState.value.copy(readingStats = stats)
            }
        }
    }

    fun searchSurahs(query: String, target: QuranSearchTarget = QuranSearchTarget.ALL) {
        viewModelScope.launch(Dispatchers.IO) {
            val trimmed = query.trim()
            _uiState.value = _uiState.value.copy(searchQuery = trimmed, searchTarget = target)

            if (trimmed.isBlank()) {
                _uiState.value = _uiState.value.copy(
                    filteredSurahs = applySort(_uiState.value.surahs, _uiState.value.selectedSortMode),
                    searchResults = emptyList()
                )
            } else {
                val fullResults = quranRepository.searchQuranFull(trimmed, target)
                val matchingSurahNums = fullResults.map { it.surahNumber }.toSet()
                val filtered = _uiState.value.surahs.filter { s ->
                    s.name.contains(trimmed, ignoreCase = true) ||
                            s.albanianName.contains(trimmed, ignoreCase = true) ||
                            s.englishName.contains(trimmed, ignoreCase = true) ||
                            s.meaning.contains(trimmed, ignoreCase = true) ||
                            s.number.toString() == trimmed ||
                            matchingSurahNums.contains(s.number)
                }

                _uiState.value = _uiState.value.copy(
                    filteredSurahs = applySort(filtered, _uiState.value.selectedSortMode),
                    searchResults = fullResults
                )
            }
        }
    }

    fun setSortMode(mode: String) {
        val sorted = applySort(_uiState.value.filteredSurahs, mode)
        _uiState.value = _uiState.value.copy(selectedSortMode = mode, filteredSurahs = sorted)
    }

    private fun applySort(list: List<SurahMeta>, mode: String): List<SurahMeta> {
        return when (mode) {
            "NAME" -> list.sortedBy { it.albanianName }
            "VERSES" -> list.sortedByDescending { it.verses }
            "REVELATION" -> list.sortedBy { it.revelationOrder }
            else -> list.sortedBy { it.number }
        }
    }

    fun toggleFavoriteSurah(surah: SurahMeta) {
        viewModelScope.launch {
            quranReaderRepository.toggleFavoriteSurah(
                surahNumber = surah.number,
                title = surah.albanianName,
                subtitle = "${surah.meaning} • ${surah.verses} Ajete"
            )
        }
    }

    fun refreshRandomAyah() {
        viewModelScope.launch(Dispatchers.IO) {
            val newRandom = quranRepository.getRandomAyah()
            _uiState.value = _uiState.value.copy(randomAyah = newRandom)
        }
    }
}
