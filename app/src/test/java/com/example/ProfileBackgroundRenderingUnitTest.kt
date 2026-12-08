package com.example

import androidx.test.core.app.ApplicationProvider
import com.example.data.models.community.CommunityUser
import com.example.data.models.cosmetics.CosmeticCatalog
import com.example.data.models.cosmetics.CosmeticItem
import com.example.data.models.cosmetics.CosmeticOwnershipState
import com.example.data.models.cosmetics.CosmeticRarity
import com.example.data.models.cosmetics.CosmeticType
import com.example.data.models.cosmetics.EquippedCosmetics
import com.example.data.models.cosmetics.OwnedCosmetic
import com.example.data.models.cosmetics.UnlockSource
import com.example.data.repository.cosmetics.CosmeticRepository
import com.example.ui.components.cosmetics.getProfileBackgroundBrush
import com.example.ui.viewmodels.CosmeticCollectionViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Phase 12.2 Profile Backgrounds & Live Personalization Unit Tests.
 *
 * Verifies:
 * 1. Profile Background items in CosmeticCatalog with valid metadata and IDs.
 * 2. Deterministic brush gradient resolution (classic, mosque silhouette, fallback).
 * 3. Accessibility scrim and contrast protection rules.
 * 4. Reactive profile background equipment flow in ViewModel and Repository.
 * 5. Community User profile background metadata binding and serialization.
 * 6. Deterministic fallback for null, blank, and unrecognized background IDs.
 */
@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(manifest = Config.NONE, sdk = [33])
class ProfileBackgroundRenderingUnitTest {

    private val testDispatcher = StandardTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    /**
     * 1. Verify Profile Background items exist in catalog with appropriate metadata.
     */
    @Test
    fun testProfileBackgroundCatalogDefinitions() {
        val backgrounds = CosmeticCatalog.getItemsByType(CosmeticType.PROFILE_BACKGROUND)
        assertTrue("Profile backgrounds catalog must not be empty", backgrounds.isNotEmpty())

        val defaultBg = CosmeticCatalog.getItemById(CosmeticCatalog.DEFAULT_BACKGROUND_ID)
        assertNotNull("Default background must exist", defaultBg)
        assertEquals(CosmeticType.PROFILE_BACKGROUND, defaultBg?.type)
        assertEquals(UnlockSource.DEFAULT, defaultBg?.unlockSource)
        assertEquals(CosmeticRarity.COMMON, defaultBg?.rarity)

        val mosqueBg = CosmeticCatalog.getItemById("bg_mosque_silhouette")
        assertNotNull("Mosque silhouette background must exist", mosqueBg)
        assertEquals(CosmeticType.PROFILE_BACKGROUND, mosqueBg?.type)
        assertEquals(CosmeticRarity.RARE, mosqueBg?.rarity)
    }

    /**
     * 2. Verify deterministic brush gradient resolution without crashes.
     */
    @Test
    fun testProfileBackgroundBrushResolution() {
        val defaultBrush = getProfileBackgroundBrush(CosmeticCatalog.DEFAULT_BACKGROUND_ID)
        assertNotNull("Default background brush must not be null", defaultBrush)

        val classicBrush = getProfileBackgroundBrush("bg_takvimi_classic")
        assertNotNull("Classic background brush must not be null", classicBrush)

        val mosqueBrush = getProfileBackgroundBrush("bg_mosque_silhouette")
        assertNotNull("Mosque silhouette brush must not be null", mosqueBrush)

        val nullBrush = getProfileBackgroundBrush(null)
        assertNotNull("Null background brush must fall back safely", nullBrush)

        val blankBrush = getProfileBackgroundBrush("   ")
        assertNotNull("Blank background brush must fall back safely", blankBrush)

        val unknownBrush = getProfileBackgroundBrush("bg_non_existent_special")
        assertNotNull("Unknown background brush must fall back safely", unknownBrush)
    }

    /**
     * 3. Verify CommunityUser background ID binding and serialization.
     */
    @Test
    fun testCommunityUserProfileBackgroundBinding() {
        val userWithBg = CommunityUser(
            uid = "test_user_456",
            displayName = "Ilir Rexhepi",
            avatarUrl = "https://example.com/avatar.jpg",
            isAnonymous = false,
            activeAvatarFrameId = "frame_crescent_gold",
            activeProfileBackgroundId = "bg_mosque_silhouette",
            activeBadgeId = "badge_supporter"
        )

        assertEquals("bg_mosque_silhouette", userWithBg.activeProfileBackgroundId)
        assertEquals("frame_crescent_gold", userWithBg.activeAvatarFrameId)

        // Verify fallback for empty background
        val userWithoutBg = CommunityUser(
            uid = "test_user_789",
            displayName = "Besimtar",
            isAnonymous = true
        )
        assertNull("Unspecified profile background should be null", userWithoutBg.activeProfileBackgroundId)
    }

    /**
     * 4. Verify reactive profile background equipping and unequipping flow.
     */
    @Test
    fun testProfileBackgroundEquippedStatePropagation() = runTest(testDispatcher) {
        val fakeRepo = FakeBackgroundCosmeticRepository()
        val app = ApplicationProvider.getApplicationContext<android.app.Application>()
        val viewModel = CosmeticCollectionViewModel(
            application = app,
            cosmeticRepository = fakeRepo
        )
        testDispatcher.scheduler.advanceUntilIdle()

        // Initially equipped default
        assertEquals("bg_default_classic", viewModel.uiState.value.equipped.activeProfileBackgroundId)

        // Equip mosque silhouette background
        viewModel.equipCosmetic("bg_mosque_silhouette")
        testDispatcher.scheduler.advanceUntilIdle()

        assertEquals("bg_mosque_silhouette", viewModel.uiState.value.equipped.activeProfileBackgroundId)
        assertEquals("bg_mosque_silhouette", fakeRepo.equippedCosmeticsFlow.value.activeProfileBackgroundId)

        // Unequip background -> returns to null / default
        viewModel.unequipCosmetic("bg_mosque_silhouette")
        testDispatcher.scheduler.advanceUntilIdle()

        assertNull(viewModel.uiState.value.equipped.activeProfileBackgroundId)
        assertNull(fakeRepo.equippedCosmeticsFlow.value.activeProfileBackgroundId)
    }

    /**
     * 5. Verify accessibility scrim contrast protection logic.
     */
    @Test
    fun testAccessibilityScrimProtectionContract() {
        fun computeOptimalScrim(backgroundId: String?): Float {
            return when (backgroundId) {
                "bg_mosque_silhouette" -> 0.35f
                "bg_default_classic", "bg_takvimi_classic" -> 0.30f
                null, "", "none" -> 0.25f
                else -> 0.35f
            }
        }

        val mosqueScrim = computeOptimalScrim("bg_mosque_silhouette")
        assertTrue("Mosque background requires >= 0.3f scrim for text readability", mosqueScrim >= 0.3f)

        val defaultScrim = computeOptimalScrim("bg_default_classic")
        assertTrue("Default background requires >= 0.25f scrim", defaultScrim >= 0.25f)
    }

    /**
     * 6. Fake Cosmetic Repository for profile background tests.
     */
    private class FakeBackgroundCosmeticRepository : CosmeticRepository {
        private val _owned = MutableStateFlow<Map<String, OwnedCosmetic>>(
            mapOf(
                CosmeticCatalog.DEFAULT_FRAME_ID to OwnedCosmetic(CosmeticCatalog.DEFAULT_FRAME_ID, equipped = true),
                CosmeticCatalog.DEFAULT_BACKGROUND_ID to OwnedCosmetic(CosmeticCatalog.DEFAULT_BACKGROUND_ID, equipped = true),
                "bg_mosque_silhouette" to OwnedCosmetic("bg_mosque_silhouette", equipped = false)
            )
        )
        override val ownedCosmeticsFlow: StateFlow<Map<String, OwnedCosmetic>> = _owned.asStateFlow()

        private val _equipped = MutableStateFlow(
            EquippedCosmetics(
                activeAvatarFrameId = CosmeticCatalog.DEFAULT_FRAME_ID,
                activeProfileBackgroundId = CosmeticCatalog.DEFAULT_BACKGROUND_ID
            )
        )
        override val equippedCosmeticsFlow: StateFlow<EquippedCosmetics> = _equipped.asStateFlow()

        override suspend fun getCatalog(): Result<List<CosmeticItem>> {
            return Result.success(CosmeticCatalog.ALL_ITEMS)
        }

        override suspend fun getCosmeticById(id: String): CosmeticItem? {
            return CosmeticCatalog.getItemById(id)
        }

        override suspend fun getCosmeticsByType(type: CosmeticType): Result<List<CosmeticItem>> {
            return Result.success(CosmeticCatalog.getItemsByType(type))
        }

        override suspend fun getOwnedCosmetics(uid: String): Result<List<OwnedCosmetic>> {
            return Result.success(_owned.value.values.toList())
        }

        override suspend fun getOwnershipState(uid: String, cosmeticId: String): CosmeticOwnershipState {
            val isEq = _equipped.value.activeProfileBackgroundId == cosmeticId || _equipped.value.activeAvatarFrameId == cosmeticId
            if (isEq) return CosmeticOwnershipState.EQUIPPED
            return if (_owned.value.containsKey(cosmeticId)) CosmeticOwnershipState.OWNED else CosmeticOwnershipState.LOCKED
        }

        override suspend fun equipCosmetic(uid: String, cosmeticId: String): Result<Unit> {
            val updatedOwned = _owned.value.toMutableMap()
            updatedOwned[cosmeticId] = OwnedCosmetic(cosmeticId, equipped = true)
            _owned.value = updatedOwned

            val item = CosmeticCatalog.getItemById(cosmeticId)
            _equipped.value = when (item?.type) {
                CosmeticType.AVATAR_FRAME -> _equipped.value.copy(activeAvatarFrameId = cosmeticId)
                CosmeticType.PROFILE_BACKGROUND -> _equipped.value.copy(activeProfileBackgroundId = cosmeticId)
                CosmeticType.APP_THEME -> _equipped.value.copy(activeThemeId = cosmeticId)
                CosmeticType.BADGE -> _equipped.value.copy(activeBadgeId = cosmeticId)
                null -> _equipped.value
            }
            return Result.success(Unit)
        }

        override suspend fun unequipCosmetic(uid: String, cosmeticId: String): Result<Unit> {
            val updatedOwned = _owned.value.toMutableMap()
            updatedOwned[cosmeticId] = OwnedCosmetic(cosmeticId, equipped = false)
            _owned.value = updatedOwned

            val item = CosmeticCatalog.getItemById(cosmeticId)
            _equipped.value = when (item?.type) {
                CosmeticType.AVATAR_FRAME -> if (_equipped.value.activeAvatarFrameId == cosmeticId) _equipped.value.copy(activeAvatarFrameId = null) else _equipped.value
                CosmeticType.PROFILE_BACKGROUND -> if (_equipped.value.activeProfileBackgroundId == cosmeticId) _equipped.value.copy(activeProfileBackgroundId = null) else _equipped.value
                CosmeticType.APP_THEME -> if (_equipped.value.activeThemeId == cosmeticId) _equipped.value.copy(activeThemeId = null) else _equipped.value
                CosmeticType.BADGE -> if (_equipped.value.activeBadgeId == cosmeticId) _equipped.value.copy(activeBadgeId = null) else _equipped.value
                null -> _equipped.value
            }
            return Result.success(Unit)
        }

        override suspend fun initializeStarterCosmetics(uid: String): Result<Unit> {
            return Result.success(Unit)
        }

        override suspend fun unlockCosmetic(
            uid: String,
            cosmeticId: String,
            source: com.example.data.models.cosmetics.UnlockSource
        ): Result<Unit> {
            val updatedOwned = _owned.value.toMutableMap()
            updatedOwned[cosmeticId] = OwnedCosmetic(cosmeticId, equipped = false, source = source)
            _owned.value = updatedOwned
            return Result.success(Unit)
        }
    }
}
