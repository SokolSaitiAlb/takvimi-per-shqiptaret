package com.example

import com.example.data.models.community.*
import org.junit.Assert.*
import org.junit.Test

class DhikrChallengeUnitTest {

    @Test
    fun testDhikrDailyProgressModel() {
        val progress = DhikrDailyProgress(
            date = "2026-08-20",
            count = 1000,
            target = 1000,
            completed = true
        )

        assertEquals("2026-08-20", progress.date)
        assertEquals(1000, progress.count)
        assertEquals(1000, progress.target)
        assertTrue(progress.completed)
    }

    @Test
    fun testDhikrChallengeParticipantModel() {
        val participant = DhikrChallengeParticipant(
            uid = "user_123",
            challengeId = "challenge_1",
            joinedAt = System.currentTimeMillis(),
            currentDay = 5,
            currentStreak = 4,
            longestStreak = 4,
            totalCount = 5000L,
            shareProgressWithCommunity = false
        )

        assertEquals("user_123", participant.uid)
        assertEquals("challenge_1", participant.challengeId)
        assertEquals(5, participant.currentDay)
        assertEquals(4, participant.currentStreak)
        assertEquals(5000L, participant.totalCount)
        assertFalse(participant.shareProgressWithCommunity)
    }

    @Test
    fun testDhikrChallengeValidation() {
        val challenge = DhikrChallenge(
            id = "c_1",
            title = "Estagfirullah 100 Ditë",
            dhikr = "Estagfirullah",
            dailyTarget = 1000,
            durationDays = 100,
            createdBy = "user_777",
            visibility = DhikrChallengeVisibility.COMMUNITY,
            status = DhikrChallengeStatus.ACTIVE
        )

        assertEquals("c_1", challenge.id)
        assertEquals(1000, challenge.dailyTarget)
        assertEquals(100, challenge.durationDays)
        assertEquals(DhikrChallengeVisibility.COMMUNITY, challenge.visibility)
        assertEquals(DhikrChallengeStatus.ACTIVE, challenge.status)
    }
}
