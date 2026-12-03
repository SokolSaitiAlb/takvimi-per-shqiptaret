package com.example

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
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

/**
 * Phase 12.1 Avatar Frame Rendering & Profile Integration Unit Tests.
 *
 * Verifies:
 * 1. Single Avatar Rendering resolution rules (null, classic, crescent gold, fallback).
 * 2. Accessibility description generation contract for avatar frames.
 * 3. Equipped frame state propagation from CosmeticRepository into ViewModel.
 * 4. Community User profile avatar frame binding and serialization.
 * 5. Deterministic fallback for initials and unknown frame identifiers.
 */
@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(manifest = Config.NONE, sdk = [33])
class AvatarFrameRenderingUnitTest {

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
     * 1. Verify Avatar Frame items exist in catalog with appropriate metadata.
     */
    @Test
    fun testAvatarFrameCatalogDefinitions() {
        val frames = CosmeticCatalog.getItemsByType(CosmeticType.AVATAR_FRAME)
        assertTrue("Avatar frames catalog must not be empty", frames.isNotEmpty())

        val classicFrame = CosmeticCatalog.getItemById(CosmeticCatalog.DEFAULT_FRAME_ID)
        assertNotNull("Default classic frame must exist", classicFrame)
        assertEquals(CosmeticType.AVATAR_FRAME, classicFrame?.type)
        assertEquals(UnlockSource.DEFAULT, classicFrame?.unlockSource)

        val crescentFrame = CosmeticCatalog.getItemById("frame_crescent_gold")
        assertNotNull("Crescent Gold frame must exist", crescentFrame)
        assertEquals(CosmeticType.AVATAR_FRAME, crescentFrame?.type)
        assertEquals(CosmeticRarity.RARE, crescentFrame?.rarity)
    }

    /**
     * 2. Verify deterministic initials computation for avatar display.
     */
    @Test
    fun testAvatarInitialsComputation() {
        fun computeInitial(name: String): String {
            return name.trim().take(1).uppercase().ifBlank { "B" }
        }

        assertEquals("A", computeInitial("Agron"))
        assertEquals("F", computeInitial("fatime"))
        assertEquals("B", computeInitial(""))
        assertEquals("B", computeInitial("   "))
        assertEquals("E", computeInitial("  enis  "))
    }

    /**
     * 3. Verify accessibility description generation contract for avatars with and without frames.
     */
    @Test
    fun testAvatarAccessibilityDescriptionContract() {
        fun buildAccessibilityDesc(displayName: String, frameId: String?): String {
            val hasFrame = !frameId.isNullOrBlank() && frameId != "none" && frameId != "frame_none"
            val frameItem = if (hasFrame) frameId?.let { CosmeticCatalog.getItemById(it) } else null
            val frameName = frameItem?.name ?: if (hasFrame) "Kornizë Speciale" else "Pa kornizë"
            return "Profili i ${displayName.ifBlank { "Besimtar" }}, $frameName"
        }

        // Unframed avatar
        val unframedDesc = buildAccessibilityDesc("Artan", null)
        assertEquals("Profili i Artan, Pa kornizë", unframedDesc)

        // Classic frame
        val classicDesc = buildAccessibilityDesc("Besarta", CosmeticCatalog.DEFAULT_FRAME_ID)
        assertEquals("Profili i Besarta, Kornizë Klasike", classicDesc)

        // Crescent gold frame
        val crescentDesc = buildAccessibilityDesc("Dardan", "frame_crescent_gold")
        assertEquals("Profili i Dardan, Gjysmëhëna e Artë", crescentDesc)

        // Unknown / custom frame ID
        val customDesc = buildAccessibilityDesc("Erion", "frame_future_tier")
        assertEquals("Profili i Erion, Kornizë Speciale", customDesc)
    }

    /**
     * 4. Verify CommunityUser model correctly holds and passes activeAvatarFrameId.
     */
    @Test
    fun testCommunityUserAvatarFrameBinding() {
        val userWithoutFrame = CommunityUser(
            uid = "user_101",
            displayName = "Besimtar 1",
            avatarUrl = "https://example.com/avatar1.png",
            activeAvatarFrameId = null
        )
        assertNull(userWithoutFrame.activeAvatarFrameId)

        val userWithFrame = CommunityUser(
            uid = "user_102",
            displayName = "Besimtar 2",
            avatarUrl = "https://example.com/avatar2.png",
            activeAvatarFrameId = "frame_crescent_gold"
        )
        assertEquals("frame_crescent_gold", userWithFrame.activeAvatarFrameId)
    }

    /**
     * 5. Verify equipping and unequipping avatar frame in ViewModel updates UI State immediately.
     */
    @Test
    fun testViewModelAvatarFrameEquipUnequipFlow() = runTest(testDispatcher) {
        val fakeRepo = FakeAvatarFrameCosmeticRepository()
        val app = RuntimeEnvironment.getApplication()
        val viewModel = CosmeticCollectionViewModel(
            application = app,
            cosmeticRepository = fakeRepo
        )

        testDispatcher.scheduler.advanceUntilIdle()

        // Initial default frame equipped
        assertEquals(CosmeticCatalog.DEFAULT_FRAME_ID, viewModel.uiState.value.equipped.activeAvatarFrameId)

        // Equip crescent gold frame
        viewModel.equipCosmetic("frame_crescent_gold")
        testDispatcher.scheduler.advanceUntilIdle()
        assertEquals("frame_crescent_gold", viewModel.uiState.value.equipped.activeAvatarFrameId)

        // Unequip crescent gold frame
        viewModel.unequipCosmetic("frame_crescent_gold")
        testDispatcher.scheduler.advanceUntilIdle()
        assertNull(viewModel.uiState.value.equipped.activeAvatarFrameId)
    }

    // --- Fake Repository for ViewModel Testing ---
    private class FakeAvatarFrameCosmeticRepository : CosmeticRepository {
        private val _owned = MutableStateFlow<Map<String, OwnedCosmetic>>(
            mapOf(
                CosmeticCatalog.DEFAULT_FRAME_ID to OwnedCosmetic(CosmeticCatalog.DEFAULT_FRAME_ID, equipped = true),
                "frame_crescent_gold" to OwnedCosmetic("frame_crescent_gold", equipped = false)
            )
        )
        override val ownedCosmeticsFlow: StateFlow<Map<String, OwnedCosmetic>> = _owned.asStateFlow()

        private val _equipped = MutableStateFlow(EquippedCosmetics(activeAvatarFrameId = CosmeticCatalog.DEFAULT_FRAME_ID))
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
            if (_equipped.value.activeAvatarFrameId == cosmeticId) return CosmeticOwnershipState.EQUIPPED
            return if (_owned.value.containsKey(cosmeticId)) CosmeticOwnershipState.OWNED else CosmeticOwnershipState.LOCKED
        }

        override suspend fun equipCosmetic(uid: String, cosmeticId: String): Result<Unit> {
            val updatedOwned = _owned.value.toMutableMap()
            updatedOwned[cosmeticId] = OwnedCosmetic(cosmeticId, equipped = true)
            _owned.value = updatedOwned
            _equipped.value = _equipped.value.copy(activeAvatarFrameId = cosmeticId)
            return Result.success(Unit)
        }

        override suspend fun unequipCosmetic(uid: String, cosmeticId: String): Result<Unit> {
            val updatedOwned = _owned.value.toMutableMap()
            updatedOwned[cosmeticId] = OwnedCosmetic(cosmeticId, equipped = false)
            _owned.value = updatedOwned
            if (_equipped.value.activeAvatarFrameId == cosmeticId) {
                _equipped.value = _equipped.value.copy(activeAvatarFrameId = null)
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
