package com.example

import com.example.data.models.community.*
import org.junit.Assert.*
import org.junit.Test

class CommunityFoundationUnitTest {

    @Test
    fun testCommunityPostCreationAndCanonicalSeparation() {
        val post = CommunityPost(
            id = "test_post_1",
            authorId = "user_123",
            authorName = "Besimtar Test",
            postType = CommunityPostType.QURAN_VERSE,
            canonicalReferenceId = "2:286",
            canonicalTitle = "El-Bekare 2:286",
            canonicalSnippet = "Allahu nuk ngarkon asnjë njeri përtej mundësive të tij...",
            userReflection = "Reflektim mbi mëshirën dhe durimin.",
            likeCount = 10,
            commentCount = 2,
            moderationStatus = ModerationStatus.PUBLISHED
        )

        assertEquals("test_post_1", post.id)
        assertEquals(CommunityPostType.QURAN_VERSE, post.postType)
        assertEquals("2:286", post.canonicalReferenceId)
        assertEquals(ModerationStatus.PUBLISHED, post.moderationStatus)
        assertEquals(10, post.likeCount)
        assertFalse(post.isLikedByCurrentUser)
    }

    @Test
    fun testDhikrChallengeModelDefaults() {
        val challenge = DhikrChallenge(
            id = "challenge_test",
            title = "Estagfirullah 100 Ditë",
            dhikr = "Estagfirullah",
            dailyTarget = 1000,
            durationDays = 100,
            visibility = DhikrChallengeVisibility.COMMUNITY,
            status = DhikrChallengeStatus.ACTIVE
        )

        assertEquals(1000, challenge.dailyTarget)
        assertEquals(100, challenge.durationDays)
        assertEquals(DhikrChallengeVisibility.COMMUNITY, challenge.visibility)
        assertEquals(DhikrChallengeStatus.ACTIVE, challenge.status)
    }

    @Test
    fun testModerationReportModel() {
        val report = ModerationReport(
            id = "report_1",
            reporterUid = "user_456",
            targetType = ModerationTargetType.POST,
            targetId = "test_post_1",
            reason = ModerationReason.SPAM,
            description = "Përmbajtje promovuese e papërshtatshme",
            status = "PENDING"
        )

        assertEquals(ModerationTargetType.POST, report.targetType)
        assertEquals(ModerationReason.SPAM, report.reason)
        assertEquals("PENDING", report.status)
    }
}
