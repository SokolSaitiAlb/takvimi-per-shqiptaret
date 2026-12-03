package com.example.data.models.community

import kotlinx.serialization.Serializable

/**
 * Supported aggregation timeframes for community rankings.
 */
@Serializable
enum class LeaderboardPeriod(val displayNameSq: String) {
    WEEKLY("Javore"),
    MONTHLY("Mujore"),
    ALL_TIME("Gjithë kohës")
}

/**
 * Supported categories for community worship contributions.
 */
@Serializable
enum class LeaderboardCategory(val displayNameSq: String) {
    OVERALL_KHAIR("Gjithsej"),
    DHIKR("Dhikër"),
    QURAN("Kuran"),
    FASTING("Agjërim"),
    PRAYER("Namaz")
}

/**
 * Domain model representing a single entry in the community leaderboard.
 */
@Serializable
data class CommunityLeaderboardEntry(
    val userId: String = "",
    val displayName: String = "",
    val avatarFrameId: String? = null,
    val profileBackgroundId: String? = null,
    val activeBadgeId: String? = null,
    val contributionScore: Long = 0L,
    val rank: Int = 0,
    val period: LeaderboardPeriod = LeaderboardPeriod.ALL_TIME,
    val category: LeaderboardCategory = LeaderboardCategory.OVERALL_KHAIR,
    val isCurrentUser: Boolean = false,
    val updatedAt: Long = System.currentTimeMillis()
)

/**
 * Category types for global community milestones.
 */
@Serializable
enum class MilestoneCategory(val displayNameSq: String) {
    OVERALL("Të Gjitha"),
    DHIKR("Dhikër"),
    QURAN("Kuran"),
    FASTING("Agjërim"),
    PRAYER("Namaz")
}

/**
 * Domain model representing a global community-wide collective milestone.
 */
@Serializable
data class CommunityMilestone(
    val id: String = "",
    val title: String = "",
    val description: String = "",
    val category: MilestoneCategory = MilestoneCategory.OVERALL,
    val targetValue: Long = 0L,
    val currentValue: Long = 0L,
    val participantCount: Int = 0,
    val rewardCosmeticId: String? = null,
    val isCompleted: Boolean = false,
    val startDate: Long = System.currentTimeMillis(),
    val endDate: Long? = null,
    val celebrationMessage: String = "",
    val iconName: String = "ic_milestone"
) {
    val progressPercentage: Float
        get() = if (targetValue <= 0L) 0f else ((currentValue.toFloat() / targetValue.toFloat()) * 100f).coerceIn(0f, 100f)

    val remainingValue: Long
        get() = (targetValue - currentValue).coerceAtLeast(0L)
}

/**
 * User privacy settings controlling leaderboard participation and visibility.
 */
@Serializable
data class CommunityPrivacySettings(
    val optInLeaderboard: Boolean = false, // Default is strictly OFF
    val showCosmeticsInLeaderboard: Boolean = true,
    val showBadgesInLeaderboard: Boolean = true
)
