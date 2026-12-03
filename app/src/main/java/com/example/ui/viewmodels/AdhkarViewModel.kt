package com.example.ui.viewmodels

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.models.AdhkarArticleContent
import com.example.data.models.AdhkarCategoryInfo
import com.example.data.models.AdhkarSection
import com.example.data.notifications.AppNotificationManager
import com.example.data.preferences.AdhkarPreferencesManager
import com.example.data.repository.AdhkarRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class AdhkarUiState(
    val categories: List<AdhkarCategoryInfo> = emptyList(),
    val selectedCategory: AdhkarCategoryInfo? = null,
    val currentArticle: AdhkarArticleContent? = null,
    val recommendedAdhkar: List<AdhkarArticleContent> = emptyList(),
    val completedSectionCounts: Map<String, Int> = emptyMap(), // sectionId -> current count
    val favorites: Set<String> = emptySet(),
    val notes: Map<String, String> = emptyMap(),
    val dailyStreak: Int = 1,
    val completionPercentage: Float = 0f,
    val searchQuery: String = "",
    val randomDua: Pair<String, AdhkarArticleContent>? = null,
    val morningReminderEnabled: Boolean = true,
    val eveningReminderEnabled: Boolean = true,
    val fridayReminderEnabled: Boolean = true,
    val sleepReminderEnabled: Boolean = true
)

class AdhkarViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = AdhkarRepository(application)
    private val prefs = AdhkarPreferencesManager(application)
    private val notificationManager = AppNotificationManager(application)

    private val _uiState = MutableStateFlow(AdhkarUiState())
    val uiState: StateFlow<AdhkarUiState> = _uiState.asStateFlow()

    init {
        loadInitialData()
    }

    private fun loadInitialData() {
        val categories = repository.getCategories()
        val recommended = repository.getRecommendedAdhkar()
        val streak = prefs.dailyStreak
        val defaultArticle = repository.getArticle("morning")
        val randomDua = repository.getRandomDua()
        val favs = prefs.getFavoriteSections()

        val morningRem = prefs.morningReminder
        val eveningRem = prefs.eveningReminder
        val fridayRem = prefs.fridayReminder
        val sleepRem = prefs.sleepReminder

        val initialCounts = mutableMapOf<String, Int>()
        defaultArticle?.sections?.forEach { section ->
            initialCounts[section.id] = 0
        }

        val initialNotes = mutableMapOf<String, String>()
        defaultArticle?.sections?.forEach { section ->
            val note = prefs.getNotes(section.id)
            if (note.isNotEmpty()) {
                initialNotes[section.id] = note
            }
        }

        _uiState.value = AdhkarUiState(
            categories = categories,
            selectedCategory = categories.firstOrNull(),
            currentArticle = defaultArticle,
            recommendedAdhkar = recommended,
            completedSectionCounts = initialCounts,
            favorites = favs,
            notes = initialNotes,
            dailyStreak = streak,
            randomDua = randomDua,
            morningReminderEnabled = morningRem,
            eveningReminderEnabled = eveningRem,
            fridayReminderEnabled = fridayRem,
            sleepReminderEnabled = sleepRem
        )
        recalculateCompletion()
    }

    fun selectCategory(categoryId: String) {
        val cat = _uiState.value.categories.find { it.id == categoryId }
        val article = repository.getArticle(categoryId)
        val initialCounts = mutableMapOf<String, Int>()
        val initialNotes = mutableMapOf<String, String>()

        article?.sections?.forEach { sec ->
            initialCounts[sec.id] = 0
            val note = prefs.getNotes(sec.id)
            if (note.isNotEmpty()) {
                initialNotes[sec.id] = note
            }
        }

        _uiState.value = _uiState.value.copy(
            selectedCategory = cat,
            currentArticle = article,
            completedSectionCounts = initialCounts,
            notes = initialNotes
        )
        recalculateCompletion()
    }

    fun incrementCounter(sectionId: String, targetRepetitions: Int) {
        val currentMap = _uiState.value.completedSectionCounts.toMutableMap()
        val currentVal = currentMap[sectionId] ?: 0
        if (currentVal < targetRepetitions) {
            val newVal = currentVal + 1
            currentMap[sectionId] = newVal
            _uiState.value = _uiState.value.copy(completedSectionCounts = currentMap)
            prefs.recordDailyActivity()
            recalculateCompletion()
        }
    }

    fun decrementCounter(sectionId: String) {
        val currentMap = _uiState.value.completedSectionCounts.toMutableMap()
        val currentVal = currentMap[sectionId] ?: 0
        if (currentVal > 0) {
            val newVal = currentVal - 1
            currentMap[sectionId] = newVal
            _uiState.value = _uiState.value.copy(completedSectionCounts = currentMap)
            recalculateCompletion()
        }
    }

    fun resetCounter(sectionId: String) {
        val currentMap = _uiState.value.completedSectionCounts.toMutableMap()
        currentMap[sectionId] = 0
        _uiState.value = _uiState.value.copy(completedSectionCounts = currentMap)
        recalculateCompletion()
    }

    fun resetAllCounters() {
        val currentMap = mutableMapOf<String, Int>()
        _uiState.value.currentArticle?.sections?.forEach { sec ->
            currentMap[sec.id] = 0
        }
        _uiState.value = _uiState.value.copy(completedSectionCounts = currentMap)
        recalculateCompletion()
    }

    fun toggleFavorite(sectionId: String) {
        val updatedIsFav = prefs.toggleFavoriteSection(sectionId)
        val currentFavs = prefs.getFavoriteSections()
        _uiState.value = _uiState.value.copy(favorites = currentFavs)
    }

    fun saveNote(sectionId: String, noteText: String) {
        prefs.saveNotes(sectionId, noteText)
        val currentNotes = _uiState.value.notes.toMutableMap()
        if (noteText.isBlank()) {
            currentNotes.remove(sectionId)
        } else {
            currentNotes[sectionId] = noteText
        }
        _uiState.value = _uiState.value.copy(notes = currentNotes)
    }

    fun setSearchQuery(query: String) {
        _uiState.value = _uiState.value.copy(searchQuery = query)
    }

    fun getRandomDua() {
        val random = repository.getRandomDua()
        _uiState.value = _uiState.value.copy(randomDua = random)
    }

    fun toggleMorningReminder(enabled: Boolean) {
        prefs.morningReminder = enabled
        _uiState.value = _uiState.value.copy(morningReminderEnabled = enabled)
        if (enabled) {
            notificationManager.sendNotification(
                id = 1001,
                type = "dhikr",
                title = "🌅 Dhikri i Mëngjesit",
                message = "Koha për leximin e adhkarit autentik të mëngjesit.",
                destination = "DuaRoute"
            )
        }
    }

    fun toggleEveningReminder(enabled: Boolean) {
        prefs.eveningReminder = enabled
        _uiState.value = _uiState.value.copy(eveningReminderEnabled = enabled)
        if (enabled) {
            notificationManager.sendNotification(
                id = 1002,
                type = "dhikr",
                title = "🌙 Dhikri i Mbrëmjes",
                message = "Koha për leximin e adhkarit autentik të mbrëmjes.",
                destination = "DuaRoute"
            )
        }
    }

    fun toggleSleepReminder(enabled: Boolean) {
        prefs.sleepReminder = enabled
        _uiState.value = _uiState.value.copy(sleepReminderEnabled = enabled)
        if (enabled) {
            notificationManager.sendNotification(
                id = 1003,
                type = "dhikr",
                title = "😴 Lutjet para Gjumit",
                message = "Niseni natën nën mbrojtjen e Allahut me lutjet e gjumit.",
                destination = "DuaRoute"
            )
        }
    }

    private fun recalculateCompletion() {
        val article = _uiState.value.currentArticle ?: return
        val sections = article.sections
        if (sections.isEmpty()) return

        var totalTarget = 0
        var totalDone = 0

        sections.forEach { sec ->
            totalTarget += sec.repetitions
            val done = (_uiState.value.completedSectionCounts[sec.id] ?: 0).coerceAtMost(sec.repetitions)
            totalDone += done
        }

        val percentage = if (totalTarget > 0) (totalDone.toFloat() / totalTarget.toFloat()) else 0f
        val streak = prefs.dailyStreak
        _uiState.value = _uiState.value.copy(
            completionPercentage = percentage,
            dailyStreak = streak
        )
    }
}
