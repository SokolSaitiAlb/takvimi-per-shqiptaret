package com.example.ui.navigation

import kotlinx.serialization.Serializable

// Bottom Navigation Roots
@Serializable object HomeRoute
@Serializable object TakvimiRoute
@Serializable object QuranRoute
@Serializable object BusullaRoute
@Serializable object MoreRoute

// Nested Quran Routes
@Serializable object QuranReaderRoute {
    @Serializable data class Surah(val surahNumber: Int, val startingVerse: Int = 1)
}

@Serializable data class QuranStudyRoute(val surahNumber: Int, val verseNumber: Int = 1)
@Serializable data class WordLearningRoute(val surahNumber: Int, val verseNumber: Int = 1)
@Serializable object QuranAnalyticsRoute
@Serializable object HifdhRoute
@Serializable object QuranReflectionRoute
@Serializable object QuranCollectionsRoute
@Serializable object QuranStudyPlansRoute
@Serializable object QuranExportRoute

// Inner Tab More Routes
@Serializable object DhikrRoute
@Serializable object DuaRoute
@Serializable object HadithRoute
@Serializable data class HadithDetailRoute(val hadithId: String)
@Serializable object EventsRoute
@Serializable object StatisticsRoute
@Serializable object SettingsRoute
@Serializable object ThemeCustomizationRoute
@Serializable object NavigationStyleRoute
@Serializable object UserProfileRoute
@Serializable object CosmeticCatalogRoute
@Serializable object RamadanKnowledgeRoute
@Serializable object LibraryRoute
@Serializable data class LibraryCategoryRoute(val categoryId: String)
@Serializable data class LibraryArticleRoute(val categoryId: String, val articleId: String)

@Serializable object PrayerCompletionRoute
@Serializable object TrackingStatisticsRoute

// Hijri & Islamic Events Routes
@Serializable object HijriCalendarRoute
@Serializable data class IslamicEventDetailRoute(val eventId: String)
@Serializable object BirthdateConverterRoute

// Mosques & OpenStreetMap Places Route
@Serializable object NearbyMasjidsRoute

// Community Routes
@Serializable object CommunityHomeRoute
@Serializable data class CommunityPostDetailRoute(val postId: String)
@Serializable data class CommunityChallengeDetailRoute(val challengeId: String)
@Serializable object CreateDhikrChallengeRoute
@Serializable data class DhikrCounterRoute(val challengeId: String)
@Serializable data class CommunityEventDiscussionRoute(val eventId: String)

// Tracking, Trivia, Genealogy, Khair Partners & Backup Routes
@Serializable object WorshipTrackingDashboardRoute
@Serializable object TriviaQuizRoute
@Serializable object ProphetFamilyTreeRoute
@Serializable data class ProphetDetailRoute(val prophetId: String)
@Serializable object BackupRestoreRoute
@Serializable object AchievementsRoute

// Offline Dataset Routes (Dynamic discovery from index.json)
@Serializable object OfflineCitySelectionRoute
@Serializable object OfflinePrayerRoute

// Supporter & Billing Routes
@Serializable object SupporterOnboardingRoute

