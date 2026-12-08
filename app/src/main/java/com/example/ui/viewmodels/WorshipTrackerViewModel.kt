package com.example.ui.viewmodels

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.database.AppDatabase
import com.example.data.models.achievements.AchievementCatalog
import com.example.data.models.achievements.AchievementCategory
import com.example.data.models.achievements.AchievementDefinition
import com.example.data.models.achievements.AchievementMetrics
import com.example.data.models.achievements.UserAchievementProgress
import com.example.data.repository.WorshipTrackerRepository
import com.example.data.repository.community.AuthRepository
import com.example.data.repository.community.CommunityRepository
import com.example.data.repository.community.FirebaseAuthRepositoryImpl
import com.example.data.repository.community.FirebaseCommunityRepositoryImpl
import com.example.data.repository.cosmetics.CosmeticRepository
import com.example.data.repository.cosmetics.FirebaseCosmeticRepositoryImpl
import com.example.data.repository.achievements.AchievementEvaluator
import com.example.engine.EngineLocator
import com.example.engine.PrayerEngine
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.format.DateTimeFormatter

class WorshipTrackerViewModel @JvmOverloads constructor(
    application: Application,
    private val cosmeticRepository: CosmeticRepository = FirebaseCosmeticRepositoryImpl(application),
    private val authRepository: AuthRepository = FirebaseAuthRepositoryImpl(application),
    private val communityRepository: CommunityRepository = FirebaseCommunityRepositoryImpl(application, authRepository),
    private val prayerEngine: PrayerEngine = EngineLocator.getPrayerEngine(application)
) : AndroidViewModel(application) {

    private val repository = WorshipTrackerRepository(
        db = AppDatabase.getDatabase(application),
        cosmeticRepository = cosmeticRepository,
        communityRepository = communityRepository
    )

    val prayerProgress = repository.allPrayerProgress.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val appStats = repository.appStats.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = null
    )

    val fastingLogs = repository.allFastingLogs.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val achievements = repository.allAchievements.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val metrics: StateFlow<AchievementMetrics> = combine(
        combine(repository.appStats, repository.allFastingLogs, repository.allDhikrSessions) { stats, fasting, dhikr ->
            Triple(stats, fasting, dhikr)
        },
        repository.triviaStats,
        repository.readingSessions,
        authRepository.currentUser
    ) { (stats, fasting, dhikrSessions), trivia, readingSessionsList, user ->
        val totalDhikrCount = dhikrSessions.sumOf { it.count }
        val fastingCount = fasting.count { it.isCompleted }
        val uid = user?.uid ?: "local_user"
        val participant = repository.getParticipantByUid(uid)
        val hasChallenge = participant != null
        val authoredPosts = communityRepository.getAuthoredPostsCount(uid)
        val totalQuizzes = trivia?.totalQuizzes ?: 0
        val hasPerfectScore = (trivia?.perfectScores ?: 0) > 0
        val streak = stats?.currentStreak ?: 0
        val dhikrStreak = if (totalDhikrCount >= 100) streak else 0

        AchievementMetrics(
            totalPrayers = stats?.totalPrayers ?: 0,
            prayerStreak = streak,
            totalDhikr = totalDhikrCount,
            dhikrStreak = dhikrStreak,
            communityPostsCount = authoredPosts,
            hasJoinedChallenge = hasChallenge,
            totalQuizzes = totalQuizzes,
            hasPerfectScore = hasPerfectScore,
            fastingDaysCount = fastingCount,
            totalReadingSessions = readingSessionsList.size,
            juzCompleted = 0
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = AchievementMetrics()
    )

    val evaluatedAchievements: StateFlow<List<UserAchievementProgress>> = combine(
        metrics,
        achievements
    ) { currentMetrics, unlockedEntities ->
        val unlockedIds = unlockedEntities.map { it.badgeId }.toSet()
        val unlockedTimestamps = unlockedEntities.associate { it.badgeId to it.unlockedAt }
        AchievementEvaluator.evaluateAll(
            metrics = currentMetrics,
            unlockedAchievementIds = unlockedIds,
            unlockedTimestamps = unlockedTimestamps
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = AchievementEvaluator.evaluateAll(AchievementMetrics(), emptySet(), emptyMap())
    )

    private val _newlyUnlockedAlert = MutableStateFlow<AchievementDefinition?>(null)
    val newlyUnlockedAlert: StateFlow<AchievementDefinition?> = _newlyUnlockedAlert.asStateFlow()

    private val dismissedAlertIds = mutableSetOf<String>()

    init {
        checkAndEvaluateAchievements()
        viewModelScope.launch {
            metrics.collect {
                checkAndEvaluateAchievements()
            }
        }
    }

    fun checkAndEvaluateAchievements() {
        viewModelScope.launch {
            val user = authRepository.currentUser.value
            val uid = user?.uid ?: "local_user"
            val newlyUnlocked = repository.checkAndUnlockAchievements(uid)
            if (newlyUnlocked.isNotEmpty()) {
                val unalerted = newlyUnlocked.firstOrNull { !dismissedAlertIds.contains(it.id) }
                if (unalerted != null) {
                    _newlyUnlockedAlert.value = unalerted
                }
            }
        }
    }

    fun dismissAchievementAlert() {
        _newlyUnlockedAlert.value?.let { dismissedAlertIds.add(it.id) }
        _newlyUnlockedAlert.value = null
    }

    fun toggleFastingForDate(date: String, type: String, note: String = "") {
        viewModelScope.launch {
            val current = fastingLogs.value.find { it.date == date }
            if (current != null) {
                repository.deleteFasting(date)
            } else {
                repository.logFasting(date, type, true, note)
            }
            checkAndEvaluateAchievements()
        }
    }

    fun getTodayDateString(): String {
        val zoneId = prayerEngine.getEffectiveZoneId()
        return LocalDate.now(zoneId).format(DateTimeFormatter.ISO_LOCAL_DATE)
    }
}
