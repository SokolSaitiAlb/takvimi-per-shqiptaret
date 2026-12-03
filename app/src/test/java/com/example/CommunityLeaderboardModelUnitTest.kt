package com.example

import com.example.data.models.community.*
import org.junit.Assert.*
import org.junit.Test

class CommunityLeaderboardModelUnitTest {

    @Test
    fun testLeaderboardEntryCreation() {
        val entry = CommunityLeaderboardEntry(
            userId = "user_123",
            displayName = "Besimtar Test",
            avatarFrameId = "frame_emerald_crescent",
            profileBackgroundId = "bg_mosque_silhouette",
            activeBadgeId = "badge_community_pioneer",
            contributionScore = 2500L,
            rank = 1,
            period = LeaderboardPeriod.MONTHLY,
            category = LeaderboardCategory.OVERALL_KHAIR,
            isCurrentUser = false
        )

        assertEquals("user_123", entry.userId)
        assertEquals("Besimtar Test", entry.displayName)
        assertEquals(2500L, entry.contributionScore)
        assertEquals(1, entry.rank)
        assertEquals(LeaderboardPeriod.MONTHLY, entry.period)
        assertEquals(LeaderboardCategory.OVERALL_KHAIR, entry.category)
        assertFalse(entry.isCurrentUser)
    }

    @Test
    fun testMilestoneProgressCalculations() {
        val milestone = CommunityMilestone(
            id = "test_milestone",
            title = "1,000,000 Salavate",
            description = "Test milestone",
            category = MilestoneCategory.DHIKR,
            targetValue = 1_000_000L,
            currentValue = 750_000L,
            participantCount = 500,
            rewardCosmeticId = "frame_community_participant",
            isCompleted = false
        )

        assertEquals(75.0f, milestone.progressPercentage, 0.01f)
        assertEquals(250_000L, milestone.remainingValue)
        assertFalse(milestone.isCompleted)
    }

    @Test
    fun testMilestoneZeroTargetSafeguard() {
        val milestone = CommunityMilestone(
            id = "zero_test",
            targetValue = 0L,
            currentValue = 0L
        )

        assertEquals(0.0f, milestone.progressPercentage, 0.01f)
        assertEquals(0L, milestone.remainingValue)
    }

    @Test
    fun testPrivacySettingsDefaults() {
        val defaultPrivacy = CommunityPrivacySettings()
        // Default MUST be strictly OFF for leaderboard opt-in to protect privacy and avoid unwanted public exposure
        assertFalse(defaultPrivacy.optInLeaderboard)
        assertTrue(defaultPrivacy.showCosmeticsInLeaderboard)
        assertTrue(defaultPrivacy.showBadgesInLeaderboard)
    }
}
