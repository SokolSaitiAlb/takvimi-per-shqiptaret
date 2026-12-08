package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.models.achievements.AchievementCatalog
import com.example.data.models.achievements.AchievementCategory
import com.example.data.models.achievements.AchievementDefinition
import com.example.data.models.achievements.AchievementMetrics
import com.example.data.models.achievements.AchievementRewardResolver
import com.example.data.models.cosmetics.CosmeticCatalog
import com.example.data.models.cosmetics.CosmeticOwnershipState
import com.example.data.models.cosmetics.CosmeticType
import com.example.data.models.cosmetics.UnlockSource
import com.example.data.repository.achievements.AchievementEvaluator
import com.example.data.repository.cosmetics.FirebaseCosmeticRepositoryImpl
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class AchievementRewardsUnitTest {

    private lateinit var context: Context
    private lateinit var cosmeticRepository: FirebaseCosmeticRepositoryImpl

    @Before
    fun setup() {
        context = ApplicationProvider.getApplicationContext()
        cosmeticRepository = FirebaseCosmeticRepositoryImpl(context)
    }

    @Test
    fun testAchievementRewardResolver_ReturnsAchievementUnlockSourceOnly() {
        val firstPrayerReward = AchievementRewardResolver.resolveReward("first_prayer")
        assertNotNull(firstPrayerReward)
        assertEquals("frame_crescent_gold", firstPrayerReward?.id)
        assertEquals(UnlockSource.ACHIEVEMENT, firstPrayerReward?.unlockSource)

        val prayer7Reward = AchievementRewardResolver.resolveReward("prayer_streak_7")
        assertNotNull(prayer7Reward)
        assertEquals("bg_mosque_silhouette", prayer7Reward?.id)
        assertEquals(UnlockSource.ACHIEVEMENT, prayer7Reward?.unlockSource)

        val prayer30Reward = AchievementRewardResolver.resolveReward("prayer_streak_30")
        assertNotNull(prayer30Reward)
        assertEquals("frame_emerald_crescent", prayer30Reward?.id)
        assertEquals(UnlockSource.ACHIEVEMENT, prayer30Reward?.unlockSource)

        val dhikr100Reward = AchievementRewardResolver.resolveReward("dhikr_100")
        assertNotNull(dhikr100Reward)
        assertEquals("badge_dhikr_bronze", dhikr100Reward?.id)
        assertEquals(UnlockSource.ACHIEVEMENT, dhikr100Reward?.unlockSource)

        val dhikr1000Reward = AchievementRewardResolver.resolveReward("dhikr_1000")
        assertNotNull(dhikr1000Reward)
        assertEquals("bg_dhikr_serenity", dhikr1000Reward?.id)
        assertEquals(UnlockSource.ACHIEVEMENT, dhikr1000Reward?.unlockSource)

        val nonExistent = AchievementRewardResolver.resolveReward("unknown_achievement_xyz")
        assertNull(nonExistent)
    }

    @Test
    fun testAchievementRewardResolver_ReverseLookupMatchesCorrectly() {
        val achievementForFrame = AchievementRewardResolver.getAchievementForCosmetic("frame_crescent_gold")
        assertNotNull(achievementForFrame)
        assertEquals("first_prayer", achievementForFrame?.id)

        val achievementForBg = AchievementRewardResolver.getAchievementForCosmetic("bg_mosque_silhouette")
        assertNotNull(achievementForBg)
        assertEquals("prayer_streak_7", achievementForBg?.id)
    }

    @Test
    fun testAchievementEvaluator_CorrectProgressCalculations() {
        val metrics = AchievementMetrics(
            totalPrayers = 15,
            prayerStreak = 7,
            totalDhikr = 150,
            dhikrStreak = 7,
            communityPostsCount = 3,
            hasJoinedChallenge = true,
            totalQuizzes = 2,
            hasPerfectScore = true,
            fastingDaysCount = 5,
            totalReadingSessions = 4,
            juzCompleted = 1
        )

        val firstPrayerDef = AchievementCatalog.getAchievementById("first_prayer")!!
        val prayerStreak7Def = AchievementCatalog.getAchievementById("prayer_streak_7")!!
        val prayerStreak30Def = AchievementCatalog.getAchievementById("prayer_streak_30")!!
        val firstQuranDef = AchievementCatalog.getAchievementById("first_quran")!!
        val quranJuz1Def = AchievementCatalog.getAchievementById("quran_juz_1")!!
        val dhikr100Def = AchievementCatalog.getAchievementById("dhikr_100")!!
        val dhikr1000Def = AchievementCatalog.getAchievementById("dhikr_1000")!!
        val dhikrStreak7Def = AchievementCatalog.getAchievementById("dhikr_streak_7")!!
        val firstFastingDef = AchievementCatalog.getAchievementById("first_fasting")!!
        val fasting7Def = AchievementCatalog.getAchievementById("fasting_7")!!
        val fastingRamadanDef = AchievementCatalog.getAchievementById("fasting_ramadan")!!
        val firstQuizDef = AchievementCatalog.getAchievementById("first_quiz")!!
        val perfectQuizDef = AchievementCatalog.getAchievementById("perfect_quiz")!!
        val communityFirstPostDef = AchievementCatalog.getAchievementById("community_first_post")!!
        val communityFirstChallengeDef = AchievementCatalog.getAchievementById("community_first_challenge")!!

        assertEquals(15, AchievementEvaluator.getProgressForAchievement(firstPrayerDef, metrics))
        assertEquals(7, AchievementEvaluator.getProgressForAchievement(prayerStreak7Def, metrics))
        assertEquals(7, AchievementEvaluator.getProgressForAchievement(prayerStreak30Def, metrics))
        assertEquals(4, AchievementEvaluator.getProgressForAchievement(firstQuranDef, metrics))
        assertEquals(1, AchievementEvaluator.getProgressForAchievement(quranJuz1Def, metrics))
        assertEquals(150, AchievementEvaluator.getProgressForAchievement(dhikr100Def, metrics))
        assertEquals(150, AchievementEvaluator.getProgressForAchievement(dhikr1000Def, metrics))
        assertEquals(7, AchievementEvaluator.getProgressForAchievement(dhikrStreak7Def, metrics))
        assertEquals(5, AchievementEvaluator.getProgressForAchievement(firstFastingDef, metrics))
        assertEquals(5, AchievementEvaluator.getProgressForAchievement(fasting7Def, metrics))
        assertEquals(5, AchievementEvaluator.getProgressForAchievement(fastingRamadanDef, metrics))
        assertEquals(2, AchievementEvaluator.getProgressForAchievement(firstQuizDef, metrics))
        assertEquals(1, AchievementEvaluator.getProgressForAchievement(perfectQuizDef, metrics))
        assertEquals(3, AchievementEvaluator.getProgressForAchievement(communityFirstPostDef, metrics))
        assertEquals(1, AchievementEvaluator.getProgressForAchievement(communityFirstChallengeDef, metrics))
    }

    @Test
    fun testAchievementEvaluator_FindsNewlyCompletedAchievementsIdempotently() {
        val metrics = AchievementMetrics(
            totalPrayers = 1,
            prayerStreak = 7,
            totalDhikr = 0
        )

        // Case 1: No achievements unlocked yet
        val newlyCompleted1 = AchievementEvaluator.findNewlyCompletedAchievements(
            metrics = metrics,
            unlockedAchievementIds = emptySet()
        )
        val newlyCompletedIds = newlyCompleted1.map { it.id }.toSet()
        assertTrue(newlyCompletedIds.contains("first_prayer"))
        assertTrue(newlyCompletedIds.contains("prayer_streak_7"))
        assertFalse(newlyCompletedIds.contains("prayer_streak_30"))

        // Case 2: "first_prayer" is already recorded as unlocked
        val newlyCompleted2 = AchievementEvaluator.findNewlyCompletedAchievements(
            metrics = metrics,
            unlockedAchievementIds = setOf("first_prayer")
        )
        val newlyCompletedIds2 = newlyCompleted2.map { it.id }.toSet()
        assertFalse(newlyCompletedIds2.contains("first_prayer"))
        assertTrue(newlyCompletedIds2.contains("prayer_streak_7"))
    }

    @Test
    fun testCosmeticRepository_UnlocksCosmeticDeterministicallyAndIdempotently() = runTest {
        val cosmeticId = "frame_crescent_gold"

        // Initial state before unlock
        val initialStatus = cosmeticRepository.getOwnershipState("test_user", cosmeticId)
        assertEquals(CosmeticOwnershipState.LOCKED, initialStatus)

        // Unlock achievement cosmetic
        val unlockResult = cosmeticRepository.unlockCosmetic(
            uid = "test_user",
            cosmeticId = cosmeticId,
            source = UnlockSource.ACHIEVEMENT
        )
        assertTrue(unlockResult.isSuccess)

        val updatedStatus = cosmeticRepository.getOwnershipState("test_user", cosmeticId)
        assertEquals(CosmeticOwnershipState.OWNED, updatedStatus)

        // Idempotent duplicate unlock should succeed gracefully
        val duplicateUnlockResult = cosmeticRepository.unlockCosmetic(
            uid = "test_user",
            cosmeticId = cosmeticId,
            source = UnlockSource.ACHIEVEMENT
        )
        assertTrue(duplicateUnlockResult.isSuccess)

        // Should now be equippable
        val equipResult = cosmeticRepository.equipCosmetic("test_user", cosmeticId)
        assertTrue(equipResult.isSuccess)
        assertEquals(CosmeticOwnershipState.EQUIPPED, cosmeticRepository.getOwnershipState("test_user", cosmeticId))
    }

    @Test
    fun testCosmeticRepository_RejectsSupporterCosmeticUnlockViaStandardFlow() = runTest {
        val supporterThemeId = "theme_emerald_gold"

        val unlockResult = cosmeticRepository.unlockCosmetic(
            uid = "test_user",
            cosmeticId = supporterThemeId,
            source = UnlockSource.SUPPORTER
        )
        assertTrue(unlockResult.isFailure)
        assertTrue(unlockResult.exceptionOrNull() is SecurityException)
    }
}
