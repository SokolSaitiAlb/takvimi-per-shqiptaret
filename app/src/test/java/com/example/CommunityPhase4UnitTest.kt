package com.example

import com.example.data.models.community.*
import org.junit.Assert.*
import org.junit.Test

class CommunityPhase4UnitTest {

    @Test
    fun testLikeCountAndToggleLogic() {
        val initialPost = CommunityPost(
            id = "post_like_1",
            authorId = "user_1",
            authorName = "Besimtar 1",
            postType = CommunityPostType.QURAN_VERSE,
            canonicalReferenceId = "1:1",
            canonicalTitle = "El-Fatiha 1:1",
            userReflection = "Test reflection",
            likeCount = 5,
            isLikedByCurrentUser = false
        )

        // Simulate liking the post
        val likedPost = initialPost.copy(
            isLikedByCurrentUser = true,
            likeCount = initialPost.likeCount + 1
        )

        assertEquals(6, likedPost.likeCount)
        assertTrue(likedPost.isLikedByCurrentUser)

        // Simulate unliking the post
        val unlikedPost = likedPost.copy(
            isLikedByCurrentUser = false,
            likeCount = (likedPost.likeCount - 1).coerceAtLeast(0)
        )

        assertEquals(5, unlikedPost.likeCount)
        assertFalse(unlikedPost.isLikedByCurrentUser)
    }

    @Test
    fun testCommentCreationAndValidation() {
        val comment = CommunityComment(
            id = "comment_123",
            postId = "post_like_1",
            authorId = "user_2",
            authorName = "Ahmad",
            text = "Subhanallah, Elhamdulilah",
            createdAt = System.currentTimeMillis(),
            moderationStatus = ModerationStatus.PUBLISHED
        )

        assertEquals("comment_123", comment.id)
        assertEquals("post_like_1", comment.postId)
        assertEquals("user_2", comment.authorId)
        assertEquals("Subhanallah, Elhamdulilah", comment.text)
        assertEquals(ModerationStatus.PUBLISHED, comment.moderationStatus)
        assertTrue(comment.text.isNotBlank())
        assertTrue(comment.text.length <= 1000)
    }

    @Test
    fun testCommentOwnershipCheck() {
        val currentUserId = "user_auth_777"
        val ownComment = CommunityComment(
            id = "c1",
            postId = "p1",
            authorId = currentUserId,
            authorName = "Me",
            text = "Kjo është përgjigja ime."
        )
        val otherComment = CommunityComment(
            id = "c2",
            postId = "p1",
            authorId = "user_other_888",
            authorName = "Tjetër",
            text = "Përgjigje nga tjetër dikush."
        )

        assertTrue(ownComment.authorId == currentUserId)
        assertFalse(otherComment.authorId == currentUserId)
    }

    @Test
    fun testBlockedUserFiltering() {
        val blockedUserIds = setOf("blocked_user_999")

        val posts = listOf(
            CommunityPost(id = "p1", authorId = "allowed_user_100", authorName = "A", postType = CommunityPostType.HADITH, canonicalReferenceId = "h1", canonicalTitle = "H1", userReflection = "R1"),
            CommunityPost(id = "p2", authorId = "blocked_user_999", authorName = "B", postType = CommunityPostType.HADITH, canonicalReferenceId = "h2", canonicalTitle = "H2", userReflection = "R2"),
            CommunityPost(id = "p3", authorId = "allowed_user_200", authorName = "C", postType = CommunityPostType.HADITH, canonicalReferenceId = "h3", canonicalTitle = "H3", userReflection = "R3")
        )

        val filteredPosts = posts.filter { it.authorId !in blockedUserIds }

        assertEquals(2, filteredPosts.size)
        assertFalse(filteredPosts.any { it.authorId == "blocked_user_999" })
    }

    @Test
    fun testAllModerationReportTargetsAndReasons() {
        val postReport = ModerationReport(
            id = "rep_1",
            reporterUid = "rep_user",
            targetType = ModerationTargetType.POST,
            targetId = "post_100",
            reason = ModerationReason.RELIGIOUS_MISINFORMATION,
            description = "Tekst jo i saktë",
            status = "PENDING"
        )

        val commentReport = ModerationReport(
            id = "rep_2",
            reporterUid = "rep_user",
            targetType = ModerationTargetType.COMMENT,
            targetId = "comment_200",
            reason = ModerationReason.HARASSMENT,
            description = "Fjalor jo i duhur",
            status = "PENDING"
        )

        val userReport = ModerationReport(
            id = "rep_3",
            reporterUid = "rep_user",
            targetType = ModerationTargetType.USER,
            targetId = "user_300",
            reason = ModerationReason.SPAM,
            description = "Spam profil",
            status = "PENDING"
        )

        val challengeReport = ModerationReport(
            id = "rep_4",
            reporterUid = "rep_user",
            targetType = ModerationTargetType.CHALLENGE,
            targetId = "challenge_400",
            reason = ModerationReason.INAPPROPRIATE_CONTENT,
            description = "Përmbajtje jo e përshtatshme",
            status = "PENDING"
        )

        assertEquals(ModerationTargetType.POST, postReport.targetType)
        assertEquals(ModerationTargetType.COMMENT, commentReport.targetType)
        assertEquals(ModerationTargetType.USER, userReport.targetType)
        assertEquals(ModerationTargetType.CHALLENGE, challengeReport.targetType)
    }

    @Test
    fun testUserProfileModel() {
        val user = CommunityUser(
            uid = "user_abc",
            displayName = "Besimtar i Përkushtuar",
            avatarUrl = "https://example.com/avatar.jpg",
            isAnonymous = false,
            createdAt = System.currentTimeMillis(),
            communityStatus = "ACTIVE"
        )

        assertEquals("user_abc", user.uid)
        assertEquals("Besimtar i Përkushtuar", user.displayName)
        assertFalse(user.isAnonymous)
        assertEquals("ACTIVE", user.communityStatus)
    }
}
