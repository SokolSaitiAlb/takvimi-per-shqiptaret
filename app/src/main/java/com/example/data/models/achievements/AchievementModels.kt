package com.example.data.models.achievements

import com.example.data.models.cosmetics.CosmeticCatalog
import com.example.data.models.cosmetics.CosmeticItem
import com.example.data.models.cosmetics.UnlockSource
import kotlinx.serialization.Serializable

/**
 * Categorization of user achievements.
 */
@Serializable
enum class AchievementCategory {
    PRAYER,
    QURAN,
    DHIKR,
    COMMUNITY,
    TRIVIA,
    FASTING,
    GENERAL
}

/**
 * Definition of an achievement in the Takvimi ecosystem.
 * Defines criteria, thresholds, and any linked cosmetic reward.
 */
@Serializable
data class AchievementDefinition(
    val id: String,
    val title: String,
    val description: String,
    val category: AchievementCategory,
    val threshold: Int,
    val rewardCosmeticId: String? = null,
    val rewardDescription: String? = null
)

/**
 * Runtime snapshot of a user's progress towards a specific achievement.
 */
@Serializable
data class UserAchievementProgress(
    val definition: AchievementDefinition,
    val currentProgress: Int,
    val isUnlocked: Boolean,
    val unlockedAt: Long? = null,
    val rewardCosmetic: CosmeticItem? = null
) {
    val progressPercentage: Float
        get() = if (definition.threshold <= 0) 1f else (currentProgress.toFloat() / definition.threshold).coerceIn(0f, 1f)
}

/**
 * Encapsulates the user's aggregate activities from local Room databases and repositories.
 */
data class AchievementMetrics(
    val totalPrayers: Int = 0,
    val prayerStreak: Int = 0,
    val totalDhikr: Int = 0,
    val dhikrStreak: Int = 0,
    val communityPostsCount: Int = 0,
    val hasJoinedChallenge: Boolean = false,
    val totalQuizzes: Int = 0,
    val hasPerfectScore: Boolean = false,
    val fastingDaysCount: Int = 0,
    val totalReadingSessions: Int = 0,
    val juzCompleted: Int = 0
)

/**
 * Canonical catalog of achievements with deterministic reward mappings.
 */
object AchievementCatalog {

    val FIRST_PRAYER = AchievementDefinition(
        id = "first_prayer",
        title = "Namazi i Parë",
        description = "Keni regjistruar namazin tuaj të parë në aplikacion.",
        category = AchievementCategory.PRAYER,
        threshold = 1,
        rewardCosmeticId = "frame_crescent_gold",
        rewardDescription = "Korniza e Artë me Gjysmëhënë"
    )

    val PRAYER_STREAK_7 = AchievementDefinition(
        id = "prayer_streak_7",
        title = "7 Ditë Namaz Rresht",
        description = "Keni falur namazin 7 ditë rresht pa ndërprerje.",
        category = AchievementCategory.PRAYER,
        threshold = 7,
        rewardCosmeticId = "bg_mosque_silhouette",
        rewardDescription = "Sfondi me Siluetën e Xhamisë në Muzg"
    )

    val PRAYER_STREAK_30 = AchievementDefinition(
        id = "prayer_streak_30",
        title = "30 Ditë Namaz Rresht",
        description = "Respektim dhe përkushtim i shkëlqyer i namazit për 30 ditë rresht.",
        category = AchievementCategory.PRAYER,
        threshold = 30,
        rewardCosmeticId = "frame_emerald_crescent",
        rewardDescription = "Korniza e Smeraldit me Gjysmëhënë"
    )

    val FIRST_QURAN = AchievementDefinition(
        id = "first_quran",
        title = "Lexues i Kur'anit",
        description = "Keni kryer seancën tuaj të parë të leximit të Kur'anit.",
        category = AchievementCategory.QURAN,
        threshold = 1
    )

    val QURAN_JUZ_1 = AchievementDefinition(
        id = "quran_juz_1",
        title = "Përfundimi i Xhuzit të Parë",
        description = "Keni përfunduar leximin e një Xhuzi të plotë nga Kur'ani Famëlartë.",
        category = AchievementCategory.QURAN,
        threshold = 1
    )

    val DHIKR_100 = AchievementDefinition(
        id = "dhikr_100",
        title = "Përmendësi Fillestar (100 Dhikr)",
        description = "Keni përfunduar 100 përmendje të Allahut në tesbih.",
        category = AchievementCategory.DHIKR,
        threshold = 100,
        rewardCosmeticId = "badge_dhikr_bronze",
        rewardDescription = "Medalja e Dhikrit (100)"
    )

    val DHIKR_1000 = AchievementDefinition(
        id = "dhikr_1000",
        title = "Përkushtim në Dhikr (1,000 Dhikr)",
        description = "Keni përfunduar 1,000 përmendje të Allahut në tesbih.",
        category = AchievementCategory.DHIKR,
        threshold = 1000,
        rewardCosmeticId = "bg_dhikr_serenity",
        rewardDescription = "Sfondi Qetësia e Dhikrit"
    )

    val DHIKR_STREAK_7 = AchievementDefinition(
        id = "dhikr_streak_7",
        title = "7 Ditë Dhikr Rresht",
        description = "Keni mbajtur një seri dhikri për 7 ditë të njëpasnjëshme.",
        category = AchievementCategory.DHIKR,
        threshold = 7,
        rewardCosmeticId = "frame_dhikr_silver",
        rewardDescription = "Korniza e Argjendtë e Dhikrit"
    )

    val FIRST_FASTING = AchievementDefinition(
        id = "first_fasting",
        title = "Agjërimi i Parë",
        description = "Keni regjistruar ditën tuaj të parë të agjërimit.",
        category = AchievementCategory.FASTING,
        threshold = 1
    )

    val FASTING_7 = AchievementDefinition(
        id = "fasting_7",
        title = "7 Ditë Agjërim",
        description = "Keni regjistruar 7 ditë të agjërimit.",
        category = AchievementCategory.FASTING,
        threshold = 7
    )

    val FASTING_RAMADAN = AchievementDefinition(
        id = "fasting_ramadan",
        title = "Agjërues i Devotshëm",
        description = "Keni regjistruar ditët e agjërimit tuaj.",
        category = AchievementCategory.FASTING,
        threshold = 1
    )

    val FIRST_QUIZ = AchievementDefinition(
        id = "first_quiz",
        title = "Kuizi i Parë",
        description = "Përfunduat kuizin tuaj të parë islam.",
        category = AchievementCategory.TRIVIA,
        threshold = 1
    )

    val PERFECT_QUIZ = AchievementDefinition(
        id = "perfect_quiz",
        title = "Pikë të Plotë",
        description = "Arritët 100% pikë në një kuiz islam.",
        category = AchievementCategory.TRIVIA,
        threshold = 1
    )

    val COMMUNITY_FIRST_POST = AchievementDefinition(
        id = "community_first_post",
        title = "Zëri i Parë në Komunitet",
        description = "Keni publikuar postimin tuaj të parë me dobi në komunitet.",
        category = AchievementCategory.COMMUNITY,
        threshold = 1,
        rewardCosmeticId = "badge_community_pioneer",
        rewardDescription = "Medalja Pionier i Komunitetit"
    )

    val COMMUNITY_FIRST_CHALLENGE = AchievementDefinition(
        id = "community_first_challenge",
        title = "Pjesëmarrës në Sfidë",
        description = "Keni marrë pjesë në një sfidë komunitare të dhikrit.",
        category = AchievementCategory.COMMUNITY,
        threshold = 1,
        rewardCosmeticId = "frame_community_participant",
        rewardDescription = "Korniza e Bashkimit Komunitar"
    )

    val ALL_ACHIEVEMENTS: List<AchievementDefinition> = listOf(
        FIRST_PRAYER,
        PRAYER_STREAK_7,
        PRAYER_STREAK_30,
        FIRST_QURAN,
        QURAN_JUZ_1,
        DHIKR_100,
        DHIKR_1000,
        DHIKR_STREAK_7,
        FIRST_FASTING,
        FASTING_7,
        FASTING_RAMADAN,
        FIRST_QUIZ,
        PERFECT_QUIZ,
        COMMUNITY_FIRST_POST,
        COMMUNITY_FIRST_CHALLENGE
    )

    private val achievementMap: Map<String, AchievementDefinition> = ALL_ACHIEVEMENTS.associateBy { it.id }

    fun getAchievementById(id: String): AchievementDefinition? = achievementMap[id]

    fun getAchievementsByCategory(category: AchievementCategory): List<AchievementDefinition> {
        return ALL_ACHIEVEMENTS.filter { it.category == category }
    }
}

/**
 * Deterministic resolver connecting achievements to cosmetic rewards.
 */
object AchievementRewardResolver {

    /**
     * Resolves the cosmetic reward associated with a specific achievement ID.
     * Returns null if the achievement has no reward or does not exist in the cosmetic catalog.
     */
    fun resolveReward(achievementId: String): CosmeticItem? {
        val achievement = AchievementCatalog.getAchievementById(achievementId) ?: return null
        val rewardId = achievement.rewardCosmeticId ?: return null
        val cosmetic = CosmeticCatalog.getItemById(rewardId) ?: return null

        // Security assertion: Reward must be marked with UnlockSource.ACHIEVEMENT
        return if (cosmetic.unlockSource == UnlockSource.ACHIEVEMENT && cosmetic.enabled) {
            cosmetic
        } else {
            null
        }
    }

    /**
     * Finds the achievement definition that unlocks a specific cosmetic ID.
     */
    fun getAchievementForCosmetic(cosmeticId: String): AchievementDefinition? {
        return AchievementCatalog.ALL_ACHIEVEMENTS.firstOrNull { it.rewardCosmeticId == cosmeticId }
    }

    /**
     * Checks if a cosmetic ID is an achievement reward.
     */
    fun isAchievementReward(cosmeticId: String): Boolean {
        return AchievementCatalog.ALL_ACHIEVEMENTS.any { it.rewardCosmeticId == cosmeticId }
    }
}
