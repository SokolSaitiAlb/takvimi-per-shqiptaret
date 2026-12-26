package com.example.ui.viewmodels

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.database.AppDatabase
import com.example.data.database.FavoriteEntity
import com.example.data.models.HadithCollectionMeta
import com.example.data.models.HadithItem
import com.example.data.models.HadithTopic
import com.example.data.preferences.HadithPreferencesManager
import com.example.data.repository.HadithRepository
import com.example.data.repository.ReadingProgressRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class HadithUiState(
    val isLoading: Boolean = true,
    val selectedTab: Int = 0,
    val dailyHadith: HadithItem? = null,
    val randomHadith: HadithItem? = null,
    val nawawi40Meta: HadithCollectionMeta? = null,
    val nawawi40List: List<HadithItem> = emptyList(),
    val bukhariList: List<HadithItem> = emptyList(),
    val muslimList: List<HadithItem> = emptyList(),
    val riyadList: List<HadithItem> = emptyList(),
    val topics: List<HadithTopic> = emptyList(),
    val selectedTopicHadiths: List<HadithItem> = emptyList(),
    val favoriteHadiths: List<HadithItem> = emptyList(),
    val recentlyReadHadiths: List<HadithItem> = emptyList(),
    val recommendations: List<HadithItem> = emptyList(),
    val searchQuery: String = "",
    val searchResults: List<HadithItem> = emptyList(),
    val dailyStreak: Int = 1
)

class HadithViewModel(application: Application) : AndroidViewModel(application) {
    private val prefsManager = HadithPreferencesManager(application)
    private val repository = HadithRepository(application, prefsManager)
    private val readingProgressRepo = ReadingProgressRepository(application)
    private val appDatabase = AppDatabase.getDatabase(application)
    private val appDao = appDatabase.appDao()
    private val verificationRepository: com.example.data.repository.VerificationRepository = com.example.data.repository.VerificationRepositoryImpl(
        appDatabase.verificationHistoryDao(),
        appDatabase.verificationStateDao(),
        appDatabase
    )

    private val _uiState = MutableStateFlow(HadithUiState())
    val uiState: StateFlow<HadithUiState> = _uiState.asStateFlow()

    private val _currentHadith = MutableStateFlow<HadithItem?>(null)
    val currentHadith: StateFlow<HadithItem?> = _currentHadith.asStateFlow()

    private val _isFavorite = MutableStateFlow(false)
    val isFavorite: StateFlow<Boolean> = _isFavorite.asStateFlow()

    private val _isRead = MutableStateFlow(false)
    val isRead: StateFlow<Boolean> = _isRead.asStateFlow()

    private val _userNote = MutableStateFlow("")
    val userNote: StateFlow<String> = _userNote.asStateFlow()

    private val _verificationStatus = MutableStateFlow("NOT_VERIFIED")
    val verificationStatus: StateFlow<String> = _verificationStatus.asStateFlow()

    init {
        loadOverview()
    }

    fun loadOverview() {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true)

            val daily = repository.getDailyHadith()
            val random = repository.getRandomHadith()
            val nawawiMeta = repository.getNawawi40Meta()
            val nawawiList = repository.getNawawi40()
            val bukhariList = repository.getBukhariHadiths()
            val muslimList = repository.getMuslimHadiths()
            val riyadList = repository.getRiyadHadiths()
            val topicsMeta = repository.getTopicsMeta()
            val topicsList = topicsMeta?.topics ?: emptyList()
            val recommendations = repository.getContextualRecommendations()

            val favIds = prefsManager.getFavoriteHadithIds()
            val favList = repository.getAllHadiths().filter { favIds.contains(it.id) }

            val recentIds = prefsManager.getRecentlyReadHadithIds()
            val recentList = recentIds.mapNotNull { repository.getHadithById(it) }

            _uiState.value = _uiState.value.copy(
                isLoading = false,
                dailyHadith = daily,
                randomHadith = random,
                nawawi40Meta = nawawiMeta,
                nawawi40List = nawawiList,
                bukhariList = bukhariList,
                muslimList = muslimList,
                riyadList = riyadList,
                topics = topicsList,
                favoriteHadiths = favList,
                recentlyReadHadiths = recentList,
                recommendations = recommendations,
                dailyStreak = prefsManager.dailyStreak
            )
        }
    }

    fun setSelectedTab(tabIndex: Int) {
        _uiState.value = _uiState.value.copy(selectedTab = tabIndex)
    }

    fun selectTopic(topicId: String) {
        viewModelScope.launch {
            val list = repository.getTopicHadiths(topicId)
            _uiState.value = _uiState.value.copy(selectedTopicHadiths = list)
        }
    }

    fun loadHadithDetail(id: String) {
        viewModelScope.launch {
            val item = repository.getHadithById(id) ?: repository.getDailyHadith()
            _currentHadith.value = item

            val isFav = prefsManager.isHadithFavorite(item.id)
            _isFavorite.value = isFav

            val isR = prefsManager.isHadithRead(item.id)
            _isRead.value = isR

            val note = prefsManager.getNote(item.id)
            _userNote.value = note

            // Observe persisted verification status from Room (authoritative source)
            viewModelScope.launch {
                try {
                    verificationRepository.getVerificationStatusFlow(item.id, "hadith").collect { status ->
                        _verificationStatus.value = status
                    }
                } catch (e: Exception) {
                    _verificationStatus.value = "NOT_VERIFIED"
                }
            }

            // Mark as read in preferences & reading progress
            prefsManager.markAsRead(item.id)
            readingProgressRepo.markArticleAsRead("hadith", item.title)

            // Update recent list in overview
            val recentIds = prefsManager.getRecentlyReadHadithIds()
            val recentList = recentIds.mapNotNull { repository.getHadithById(it) }
            _uiState.value = _uiState.value.copy(recentlyReadHadiths = recentList)
        }
    }

    fun toggleFavorite(hadithId: String) {
        viewModelScope.launch {
            val isNowFav = prefsManager.toggleFavoriteHadith(hadithId)
            _isFavorite.value = isNowFav

            val favId = "hadith_$hadithId"
            if (isNowFav) {
                val item = repository.getHadithById(hadithId)
                if (item != null) {
                    appDao.insertFavorite(
                        FavoriteEntity(
                            id = favId,
                            type = "hadith",
                            title = item.title,
                            subtitle = item.collection
                        )
                    )
                }
            } else {
                appDao.deleteFavoriteById(favId)
            }

            val favIds = prefsManager.getFavoriteHadithIds()
            val favList = repository.getAllHadiths().filter { favIds.contains(it.id) }
            _uiState.value = _uiState.value.copy(favoriteHadiths = favList)
        }
    }

    fun saveNote(hadithId: String, noteText: String) {
        prefsManager.saveNote(hadithId, noteText)
        _userNote.value = noteText
    }

    fun search(query: String) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(searchQuery = query)
            if (query.isBlank()) {
                _uiState.value = _uiState.value.copy(searchResults = emptyList())
            } else {
                val results = repository.searchHadiths(query)
                _uiState.value = _uiState.value.copy(searchResults = results)
            }
        }
    }

    fun refreshRandomHadith() {
        val rand = repository.getRandomHadith()
        _uiState.value = _uiState.value.copy(randomHadith = rand)
    }
}
