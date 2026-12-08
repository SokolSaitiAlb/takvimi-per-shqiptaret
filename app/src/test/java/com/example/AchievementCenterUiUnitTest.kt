package com.example

import android.app.Application
import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.models.achievements.AchievementCatalog
import com.example.data.models.achievements.AchievementCategory
import com.example.data.models.achievements.AchievementDefinition
import com.example.data.models.achievements.AchievementMetrics
import com.example.data.models.achievements.AchievementRewardResolver
import com.example.data.models.achievements.UserAchievementProgress
import com.example.data.models.cosmetics.CosmeticCatalog
import com.example.data.models.cosmetics.CosmeticItem
import com.example.data.models.cosmetics.CosmeticOwnershipState
import com.example.data.models.cosmetics.CosmeticRarity
import com.example.data.models.cosmetics.CosmeticType
import com.example.data.models.cosmetics.EquippedCosmetics
import com.example.data.models.cosmetics.OwnedCosmetic
import com.example.data.models.cosmetics.UnlockSource
import com.example.data.repository.achievements.AchievementEvaluator
import com.example.data.repository.cosmetics.CosmeticRepository
import com.example.data.repository.cosmetics.FirebaseCosmeticRepositoryImpl
import com.example.ui.screens.AchievementFilterCategory
import com.example.ui.viewmodels.CosmeticCollectionViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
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
import org.robolectric.shadows.ShadowLooper

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class AchievementCenterUiUnitTest {

    private lateinit var context: Context
    private lateinit var app: Application
    private lateinit var cosmeticRepository: FirebaseCosmeticRepositoryImpl
    private val testDispatcher: TestDispatcher = StandardTestDispatcher()

    @Before
    fun setup() {
        Dispatchers.setMain(testDispatcher)
        context = ApplicationProvider.getApplicationContext()
        app = ApplicationProvider.getApplicationContext()
        cosmeticRepository = FirebaseCosmeticRepositoryImpl(context)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun testAchievementFilterCategories_MapAccuratelyToDomainCategories() {
        assertEquals(null, AchievementFilterCategory.ALL.category)
        assertEquals(AchievementCategory.PRAYER, AchievementFilterCategory.PRAYER.category)
        assertEquals(AchievementCategory.QURAN, AchievementFilterCategory.QURAN.category)
        assertEquals(AchievementCategory.DHIKR, AchievementFilterCategory.DHIKR.category)
        assertEquals(AchievementCategory.FASTING, AchievementFilterCategory.FASTING.category)
        assertEquals(AchievementCategory.TRIVIA, AchievementFilterCategory.TRIVIA.category)
        assertEquals(AchievementCategory.COMMUNITY, AchievementFilterCategory.COMMUNITY.category)
        assertEquals(null, AchievementFilterCategory.OTHER.category)
    }

    @Test
    fun testAchievementStates_Locked_InProgress_Unlocked_Calculation() {
        val definition = AchievementDefinition(
            id = "test_streak",
            title = "Test Streak",
            description = "Test Streak Description",
            category = AchievementCategory.PRAYER,
            threshold = 10
        )

        // 1. Locked State (0 progress)
        val lockedProgress = UserAchievementProgress(
            definition = definition,
            currentProgress = 0,
            isUnlocked = false
        )
        assertEquals(0, lockedProgress.currentProgress)
        assertEquals(0f, lockedProgress.progressPercentage, 0.001f)
        assertFalse(lockedProgress.isUnlocked)

        // 2. In-Progress State (5 / 10)
        val inProgress = UserAchievementProgress(
            definition = definition,
            currentProgress = 5,
            isUnlocked = false
        )
        assertEquals(5, inProgress.currentProgress)
        assertEquals(0.5f, inProgress.progressPercentage, 0.001f)
        assertFalse(inProgress.isUnlocked)

        // 3. Unlocked State (10 / 10)
        val unlockedProgress = UserAchievementProgress(
            definition = definition,
            currentProgress = 10,
            isUnlocked = true,
            unlockedAt = 1700000000000L
        )
        assertEquals(10, unlockedProgress.currentProgress)
        assertEquals(1.0f, unlockedProgress.progressPercentage, 0.001f)
        assertTrue(unlockedProgress.isUnlocked)

        // 4. Progress above threshold clamps safely to 1.0f
        val clampedProgress = UserAchievementProgress(
            definition = definition,
            currentProgress = 25,
            isUnlocked = true
        )
        assertEquals(25, clampedProgress.currentProgress)
        assertEquals(1.0f, clampedProgress.progressPercentage, 0.001f)
    }

    @Test
    fun testAllAchievementRewards_ResolveToCanonicalCosmeticItems() {
        for (achievement in AchievementCatalog.ALL_ACHIEVEMENTS) {
            if (achievement.rewardCosmeticId != null) {
                val rewardItem = AchievementRewardResolver.resolveReward(achievement.id)
                assertNotNull("Reward for ${achievement.id} should resolve", rewardItem)
                assertEquals(achievement.rewardCosmeticId, rewardItem?.id)
                assertEquals(UnlockSource.ACHIEVEMENT, rewardItem?.unlockSource)
                assertTrue("Reward cosmetic must be enabled", rewardItem?.enabled == true)
            } else {
                val rewardItem = AchievementRewardResolver.resolveReward(achievement.id)
                assertNull("Non-reward achievement ${achievement.id} should resolve to null", rewardItem)
            }
        }
    }

    @Test
    fun testCosmeticRarities_ExistAndHaveValidTiers() {
        val allItems = CosmeticCatalog.ALL_ITEMS
        assertTrue(allItems.any { it.rarity == CosmeticRarity.COMMON })
        assertTrue(allItems.any { it.rarity == CosmeticRarity.RARE })
        assertTrue(allItems.any { it.rarity == CosmeticRarity.EPIC })
    }

    @Test
    fun testOfflineResilience_EvaluateAllWithZeroMetricsDoesNotCrash() {
        val emptyMetrics = AchievementMetrics()
        val results = AchievementEvaluator.evaluateAll(
            metrics = emptyMetrics,
            unlockedAchievementIds = emptySet(),
            unlockedTimestamps = emptyMap()
        )

        assertEquals(AchievementCatalog.ALL_ACHIEVEMENTS.size, results.size)
        assertTrue(results.all { !it.isUnlocked })
        assertTrue(results.all { it.currentProgress == 0 })
    }

    @Test
    fun testEquipFlow_UnlockedAchievementCosmeticCanBeEquipped() = runTest {
        val testUid = "user_achievement_test"
        val cosmeticId = "frame_emerald_crescent"

        // 1. Initial State: LOCKED
        assertEquals(CosmeticOwnershipState.LOCKED, cosmeticRepository.getOwnershipState(testUid, cosmeticId))

        // 2. Cannot equip when locked
        val lockedEquipResult = cosmeticRepository.equipCosmetic(testUid, cosmeticId)
        assertTrue(lockedEquipResult.isFailure)

        // 3. Unlock via Achievement flow
        val unlockResult = cosmeticRepository.unlockCosmetic(
            uid = testUid,
            cosmeticId = cosmeticId,
            source = UnlockSource.ACHIEVEMENT
        )
        assertTrue(unlockResult.isSuccess)
        assertEquals(CosmeticOwnershipState.OWNED, cosmeticRepository.getOwnershipState(testUid, cosmeticId))

        // 4. Equip succeeds
        val equipResult = cosmeticRepository.equipCosmetic(testUid, cosmeticId)
        assertTrue(equipResult.isSuccess)
        assertEquals(CosmeticOwnershipState.EQUIPPED, cosmeticRepository.getOwnershipState(testUid, cosmeticId))

        // 5. Unequip succeeds
        val unequipResult = cosmeticRepository.unequipCosmetic(testUid, cosmeticId)
        assertTrue(unequipResult.isSuccess)
        assertEquals(CosmeticOwnershipState.OWNED, cosmeticRepository.getOwnershipState(testUid, cosmeticId))
    }

    @Test
    fun testCosmeticCollectionViewModel_EquipAndUnequipIntegratesWithUiState() = runTest {
        val fakeRepo = FakeAchievementCosmeticRepository()
        fakeRepo.unlockCosmetic("local_user", "frame_crescent_gold", UnlockSource.ACHIEVEMENT)

        val viewModel = CosmeticCollectionViewModel(
            application = app,
            cosmeticRepository = fakeRepo
        )
        testDispatcher.scheduler.advanceUntilIdle()
        ShadowLooper.idleMainLooper()

        val targetCosmeticId = "frame_crescent_gold"
        viewModel.equipCosmetic(targetCosmeticId)
        testDispatcher.scheduler.advanceUntilIdle()
        ShadowLooper.idleMainLooper()

        assertEquals(CosmeticOwnershipState.EQUIPPED, viewModel.getOwnershipState(targetCosmeticId))

        viewModel.unequipCosmetic(targetCosmeticId)
        testDispatcher.scheduler.advanceUntilIdle()
        ShadowLooper.idleMainLooper()

        assertEquals(CosmeticOwnershipState.OWNED, viewModel.getOwnershipState(targetCosmeticId))
    }

    @Test
    fun testAchievementCenter_NavigationAndDiscoveryProperties() {
        // Verify all achievements in catalog have localized titles and descriptions
        for (item in AchievementCatalog.ALL_ACHIEVEMENTS) {
            assertTrue("Achievement title should not be blank", item.title.isNotBlank())
            assertTrue("Achievement description should not be blank", item.description.isNotBlank())
            assertTrue("Achievement threshold must be positive", item.threshold > 0)
        }

        // Verify all achievement rewards link to valid enabled cosmetic items
        val rewardedAchievements = AchievementCatalog.ALL_ACHIEVEMENTS.filter { it.rewardCosmeticId != null }
        assertTrue("Must have rewarded achievements", rewardedAchievements.isNotEmpty())

        for (ach in rewardedAchievements) {
            val cosmetic = CosmeticCatalog.getItemById(ach.rewardCosmeticId!!)
            assertNotNull("Cosmetic ${ach.rewardCosmeticId} must exist in catalog", cosmetic)
            assertEquals("Reward cosmetic must have ACHIEVEMENT source", UnlockSource.ACHIEVEMENT, cosmetic?.unlockSource)
            assertTrue("Reward cosmetic must be enabled", cosmetic?.enabled == true)
        }
    }

    @Test
    fun testAchievementProgress_ProgressEvaluations_AllCategories() {
        val testMetrics = AchievementMetrics(
            totalPrayers = 1,
            prayerStreak = 7,
            totalDhikr = 100,
            dhikrStreak = 7,
            fastingDaysCount = 1,
            totalQuizzes = 5,
            communityPostsCount = 1,
            hasJoinedChallenge = true
        )

        val progressList = AchievementEvaluator.evaluateAll(
            metrics = testMetrics,
            unlockedAchievementIds = setOf("first_prayer"),
            unlockedTimestamps = mapOf("first_prayer" to 1700000000000L)
        )

        val firstPrayerProgress = progressList.first { it.definition.id == "first_prayer" }
        assertTrue("First prayer should be unlocked", firstPrayerProgress.isUnlocked)
        assertEquals(1, firstPrayerProgress.currentProgress)
        assertEquals(1.0f, firstPrayerProgress.progressPercentage, 0.001f)

        val streak7Progress = progressList.first { it.definition.id == "prayer_streak_7" }
        assertTrue("7-day streak should be unlocked", streak7Progress.isUnlocked)
        assertEquals(7, streak7Progress.currentProgress)
        assertEquals(1.0f, streak7Progress.progressPercentage, 0.001f)

        val streak30Progress = progressList.first { it.definition.id == "prayer_streak_30" }
        assertFalse("30-day streak should still be locked", streak30Progress.isUnlocked)
        assertEquals(7, streak30Progress.currentProgress)
        assertEquals(7f / 30f, streak30Progress.progressPercentage, 0.001f)
    }

    @Test
    fun testSecurity_SupporterCosmeticsCannotBeUnlockedViaAchievementFlow() = runTest {
        val testUid = "security_test_uid"
        val supporterCosmetics = CosmeticCatalog.ALL_ITEMS.filter { it.unlockSource == UnlockSource.SUPPORTER }
        assertTrue("Supporter cosmetics must exist", supporterCosmetics.isNotEmpty())

        for (supporterItem in supporterCosmetics) {
            // Verifies no achievement in catalog maps to a supporter cosmetic
            val matchingAchievement = AchievementCatalog.ALL_ACHIEVEMENTS.find { it.rewardCosmeticId == supporterItem.id }
            assertNull("No achievement should ever reward a supporter cosmetic directly", matchingAchievement)
        }
    }

    private class FakeAchievementCosmeticRepository : CosmeticRepository {
        private val _owned = MutableStateFlow<Map<String, OwnedCosmetic>>(emptyMap())
        private val _equipped = MutableStateFlow(EquippedCosmetics())

        override val ownedCosmeticsFlow: StateFlow<Map<String, OwnedCosmetic>> = _owned.asStateFlow()
        override val equippedCosmeticsFlow: StateFlow<EquippedCosmetics> = _equipped.asStateFlow()

        override suspend fun getCatalog(): Result<List<CosmeticItem>> {
            return Result.success(CosmeticCatalog.ALL_ITEMS)
        }

        override suspend fun getCosmeticById(id: String): CosmeticItem? {
            return CosmeticCatalog.getItemById(id)
        }

        override suspend fun getCosmeticsByType(type: CosmeticType): Result<List<CosmeticItem>> {
            return Result.success(CosmeticCatalog.ALL_ITEMS.filter { it.type == type })
        }

        override suspend fun getOwnedCosmetics(uid: String): Result<List<OwnedCosmetic>> {
            return Result.success(_owned.value.values.toList())
        }

        override suspend fun getOwnershipState(uid: String, cosmeticId: String): CosmeticOwnershipState {
            val isEquipped = when (cosmeticId) {
                _equipped.value.activeAvatarFrameId,
                _equipped.value.activeProfileBackgroundId,
                _equipped.value.activeThemeId,
                _equipped.value.activeBadgeId -> true
                else -> false
            }
            if (isEquipped) return CosmeticOwnershipState.EQUIPPED
            return if (_owned.value.containsKey(cosmeticId)) CosmeticOwnershipState.OWNED else CosmeticOwnershipState.LOCKED
        }

        override suspend fun equipCosmetic(uid: String, cosmeticId: String): Result<Unit> {
            val item = CosmeticCatalog.getItemById(cosmeticId) ?: return Result.failure(IllegalArgumentException())
            if (!_owned.value.containsKey(cosmeticId)) return Result.failure(IllegalStateException("Not owned"))
            _equipped.value = when (item.type) {
                CosmeticType.AVATAR_FRAME -> _equipped.value.copy(activeAvatarFrameId = cosmeticId)
                CosmeticType.PROFILE_BACKGROUND -> _equipped.value.copy(activeProfileBackgroundId = cosmeticId)
                CosmeticType.APP_THEME -> _equipped.value.copy(activeThemeId = cosmeticId)
                CosmeticType.BADGE -> _equipped.value.copy(activeBadgeId = cosmeticId)
            }
            return Result.success(Unit)
        }

        override suspend fun unequipCosmetic(uid: String, cosmeticId: String): Result<Unit> {
            val item = CosmeticCatalog.getItemById(cosmeticId) ?: return Result.failure(IllegalArgumentException())
            _equipped.value = when (item.type) {
                CosmeticType.AVATAR_FRAME -> if (_equipped.value.activeAvatarFrameId == cosmeticId) _equipped.value.copy(activeAvatarFrameId = null) else _equipped.value
                CosmeticType.PROFILE_BACKGROUND -> if (_equipped.value.activeProfileBackgroundId == cosmeticId) _equipped.value.copy(activeProfileBackgroundId = null) else _equipped.value
                CosmeticType.APP_THEME -> if (_equipped.value.activeThemeId == cosmeticId) _equipped.value.copy(activeThemeId = null) else _equipped.value
                CosmeticType.BADGE -> if (_equipped.value.activeBadgeId == cosmeticId) _equipped.value.copy(activeBadgeId = null) else _equipped.value
            }
            return Result.success(Unit)
        }

        override suspend fun initializeStarterCosmetics(uid: String): Result<Unit> {
            return Result.success(Unit)
        }

        override suspend fun unlockCosmetic(uid: String, cosmeticId: String, source: UnlockSource): Result<Unit> {
            val updated = _owned.value.toMutableMap()
            updated[cosmeticId] = OwnedCosmetic(cosmeticId, equipped = false, source = source)
            _owned.value = updated
            return Result.success(Unit)
        }
    }
}
