package com.example.data.repository.community

import com.example.data.models.community.*
import kotlinx.coroutines.flow.StateFlow

/**
 * Authentication repository interface for Community users.
 * Supports frictionless anonymous authentication with seamless future account linking.
 */
interface AuthRepository {
    val currentUser: StateFlow<CommunityUser?>
    val isAnonymous: StateFlow<Boolean>

    suspend fun ensureAuthenticated(): Result<CommunityUser>
    suspend fun updateDisplayName(name: String): Result<Unit>
    suspend fun signOut(): Result<Unit>
}

/**
 * Repository interface for Community Posts, Feed, and Discussions.
 */
interface CommunityRepository {
    suspend fun getFeed(
        limit: Int = 20,
        lastVisiblePostId: String? = null,
        filterType: CommunityPostType? = null
    ): Result<List<CommunityPost>>

    suspend fun getPostById(postId: String): Result<CommunityPost?>

    suspend fun createPost(
        postType: CommunityPostType,
        canonicalReferenceId: String,
        canonicalTitle: String,
        canonicalSnippet: String = "",
        userReflection: String
    ): Result<CommunityPost>

    suspend fun getAuthoredPostsCount(authorId: String): Int = 0

    suspend fun toggleLike(postId: String): Result<Boolean>

    suspend fun getComments(postId: String, limit: Int = 50): Result<List<CommunityComment>>

    suspend fun addComment(postId: String, text: String): Result<CommunityComment>

    suspend fun deleteComment(postId: String, commentId: String): Result<Unit>

    suspend fun getOfficialEvents(): Result<List<CommunityEvent>>
}

/**
 * Repository interface for Dhikr Challenges, Participation, and Progress tracking.
 */
interface DhikrChallengeRepository {
    suspend fun getChallenges(
        limit: Int = 20,
        lastVisibleId: String? = null
    ): Result<List<DhikrChallenge>>

    suspend fun getChallengeById(challengeId: String): Result<DhikrChallenge?>

    suspend fun createChallenge(challenge: DhikrChallenge): Result<DhikrChallenge>

    suspend fun joinChallenge(challengeId: String, shareProgress: Boolean = false): Result<DhikrChallengeParticipant>

    suspend fun leaveChallenge(challengeId: String): Result<Unit>

    suspend fun updateSharingPreference(challengeId: String, shareProgress: Boolean): Result<Unit>

    suspend fun getUserParticipantState(challengeId: String): Result<DhikrChallengeParticipant?>

    suspend fun recordProgress(challengeId: String, date: String, addedCount: Int): Result<DhikrDailyProgress>

    suspend fun getDailyProgress(challengeId: String, date: String): Result<DhikrDailyProgress?>

    suspend fun syncPendingProgress(): Result<Unit>
}

/**
 * Repository interface for content reporting, user blocking, and moderation filters.
 */
interface CommunityModerationRepository {
    suspend fun reportContent(
        targetType: ModerationTargetType,
        targetId: String,
        reason: ModerationReason,
        description: String
    ): Result<Unit>

    suspend fun blockUser(blockedUid: String): Result<Unit>

    suspend fun unblockUser(blockedUid: String): Result<Unit>

    suspend fun getBlockedUserIds(): Result<Set<String>>
}

/**
 * Repository interface for Community Leaderboards, Global Milestones, and User Privacy Controls.
 */
interface CommunityLeaderboardRepository {
    suspend fun getLeaderboard(
        period: LeaderboardPeriod,
        category: LeaderboardCategory,
        limit: Int = 20
    ): Result<List<CommunityLeaderboardEntry>>

    fun observeLeaderboard(
        period: LeaderboardPeriod,
        category: LeaderboardCategory
    ): kotlinx.coroutines.flow.Flow<List<CommunityLeaderboardEntry>>

    suspend fun getMyContribution(
        period: LeaderboardPeriod,
        category: LeaderboardCategory
    ): Result<CommunityLeaderboardEntry?>

    suspend fun syncMyContribution(): Result<Unit>

    suspend fun getGlobalMilestones(): Result<List<CommunityMilestone>>

    fun observeGlobalMilestones(): kotlinx.coroutines.flow.Flow<List<CommunityMilestone>>

    suspend fun getMilestoneById(milestoneId: String): Result<CommunityMilestone?>

    fun observePrivacySettings(): kotlinx.coroutines.flow.Flow<CommunityPrivacySettings>

    suspend fun updatePrivacySettings(settings: CommunityPrivacySettings): Result<Unit>
}

