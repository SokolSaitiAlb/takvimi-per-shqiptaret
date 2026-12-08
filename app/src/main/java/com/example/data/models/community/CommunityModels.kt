package com.example.data.models.community

import kotlinx.serialization.Serializable

/**
 * Community Post Types reflecting the canonical sources of religious content.
 */
@Serializable
enum class CommunityPostType {
    QURAN_VERSE,
    HADITH,
    ISLAMIC_EVENT,
    DHIKR_CHALLENGE
}

/**
 * Moderation statuses controlled by server/moderators.
 */
@Serializable
enum class ModerationStatus {
    PENDING,
    PUBLISHED,
    HIDDEN,
    REMOVED
}

/**
 * Domain model representing a Community Post.
 * Note: Religious text (e.g. Quran verse, verified Hadith) is referenced canonically
 * via [canonicalReferenceId] rather than storing arbitrary unverified copies.
 */
@Serializable
data class CommunityPost(
    val id: String = "",
    val authorId: String = "",
    val authorName: String = "",
    val authorAvatar: String = "",
    val postType: CommunityPostType = CommunityPostType.QURAN_VERSE,
    val canonicalReferenceId: String = "",
    val canonicalTitle: String = "",
    val canonicalSnippet: String = "",
    val userReflection: String = "",
    val likeCount: Int = 0,
    val commentCount: Int = 0,
    val reportCount: Int = 0,
    val moderationStatus: ModerationStatus = ModerationStatus.PUBLISHED,
    val createdAt: Long = System.currentTimeMillis(),
    val isLikedByCurrentUser: Boolean = false
)

/**
 * Domain model representing a comment on a community post.
 */
@Serializable
data class CommunityComment(
    val id: String = "",
    val postId: String = "",
    val authorId: String = "",
    val authorName: String = "",
    val authorAvatar: String = "",
    val text: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val moderationStatus: ModerationStatus = ModerationStatus.PUBLISHED
)

/**
 * Domain model representing an official Islamic Event with discussion support.
 */
@Serializable
data class CommunityEvent(
    val id: String = "",
    val title: String = "",
    val arabicTitle: String = "",
    val description: String = "",
    val hijriDateFormatted: String = "",
    val isOfficial: Boolean = true,
    val discussionCount: Int = 0
)

/**
 * Visibility scope for Dhikr Challenges.
 */
@Serializable
enum class DhikrChallengeVisibility {
    PRIVATE,
    COMMUNITY
}

/**
 * State of a Dhikr Challenge.
 */
@Serializable
enum class DhikrChallengeStatus {
    ACTIVE,
    COMPLETED,
    ARCHIVED
}

/**
 * Domain model representing a dedicated Dhikr Challenge.
 */
@Serializable
data class DhikrChallenge(
    val id: String = "",
    val title: String = "",
    val dhikr: String = "",
    val arabicText: String = "",
    val transliteration: String = "",
    val description: String = "",
    val dailyTarget: Int = 100,
    val durationDays: Int = 30,
    val startDate: String = "",
    val createdBy: String = "",
    val creatorName: String = "",
    val visibility: DhikrChallengeVisibility = DhikrChallengeVisibility.COMMUNITY,
    val status: DhikrChallengeStatus = DhikrChallengeStatus.ACTIVE,
    val participantCount: Int = 0,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

/**
 * Domain model representing user participation in a Dhikr Challenge.
 */
@Serializable
data class DhikrChallengeParticipant(
    val uid: String = "",
    val challengeId: String = "",
    val joinedAt: Long = System.currentTimeMillis(),
    val currentDay: Int = 1,
    val currentStreak: Int = 0,
    val longestStreak: Int = 0,
    val totalCount: Long = 0L,
    val lastActivityDate: String = "",
    val shareProgressWithCommunity: Boolean = false
)

/**
 * Domain model representing daily progress inside an active Dhikr Challenge.
 */
@Serializable
data class DhikrDailyProgress(
    val date: String = "",
    val count: Int = 0,
    val target: Int = 0,
    val completed: Boolean = false,
    val syncedAt: Long = System.currentTimeMillis()
)

/**
 * Domain model representing a community user profile.
 */
@Serializable
data class CommunityUser(
    val uid: String = "",
    val displayName: String = "",
    val avatarUrl: String = "",
    val isAnonymous: Boolean = true,
    val createdAt: Long = System.currentTimeMillis(),
    val communityStatus: String = "active",
    val activeAvatarFrameId: String? = null,
    val activeProfileBackgroundId: String? = null,
    val activeBadgeId: String? = null
)

/**
 * Target type for moderation reports.
 */
@Serializable
enum class ModerationTargetType {
    POST,
    COMMENT,
    USER,
    CHALLENGE
}

/**
 * Standardized reasons for reporting content or users.
 */
@Serializable
enum class ModerationReason {
    SPAM,
    HARASSMENT,
    HATE,
    OFFENSIVE_CONTENT,
    RELIGIOUS_MISINFORMATION,
    INAPPROPRIATE_CONTENT,
    OTHER
}

/**
 * Domain model representing a moderation report.
 */
@Serializable
data class ModerationReport(
    val id: String = "",
    val reporterUid: String = "",
    val targetType: ModerationTargetType = ModerationTargetType.POST,
    val targetId: String = "",
    val reason: ModerationReason = ModerationReason.OTHER,
    val description: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val status: String = "PENDING"
)
