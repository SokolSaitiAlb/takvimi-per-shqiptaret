package com.example

import android.app.Application
import androidx.test.core.app.ApplicationProvider
import com.example.data.models.cosmetics.CosmeticCatalog
import com.example.data.models.cosmetics.CosmeticOwnershipState
import com.example.data.models.cosmetics.CosmeticType
import com.example.data.models.cosmetics.EquippedCosmetics
import com.example.data.models.cosmetics.OwnedCosmetic
import com.example.data.models.cosmetics.UnlockSource
import com.example.data.repository.cosmetics.CosmeticRepository
import com.example.data.repository.cosmetics.FirebaseCosmeticRepositoryImpl
import com.example.ui.components.cosmetics.getProfileBackgroundBrush
import com.example.ui.viewmodels.CosmeticCollectionUiState
import com.example.ui.viewmodels.CosmeticCollectionViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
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
import org.robolectric.shadows.ShadowLooper

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
class CosmeticCatalogUiUnitTest {

    private lateinit var app: Application
    private lateinit var repository: FirebaseCosmeticRepositoryImpl
    private lateinit var viewModel: CosmeticCollectionViewModel
    private val testDispatcher: TestDispatcher = StandardTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        app = ApplicationProvider.getApplicationContext()
        repository = FirebaseCosmeticRepositoryImpl(app)
        viewModel = CosmeticCollectionViewModel(app, cosmeticRepository = repository)
        testDispatcher.scheduler.advanceUntilIdle()
        ShadowLooper.idleMainLooper()
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    /**
     * 1. Catalog loading verification
     */
    @Test
    fun testCatalogLoadsSuccessfully() = runTest(testDispatcher) {
        advanceUntilIdle()
        ShadowLooper.idleMainLooper()
        val state = viewModel.uiState.value
        assertNotNull(state.catalog)
        assertTrue("Catalog must not be empty", state.catalog.isNotEmpty())
        assertTrue("Catalog should contain starter frame", state.catalog.any { it.id == CosmeticCatalog.DEFAULT_FRAME_ID })
        assertTrue("Catalog should contain starter background", state.catalog.any { it.id == CosmeticCatalog.DEFAULT_BACKGROUND_ID })
    }

    /**
     * 2. Avatar Frame filtering works
     */
    @Test
    fun testAvatarFrameFiltering() = runTest(testDispatcher) {
        viewModel.filterByType(CosmeticType.AVATAR_FRAME)
        advanceUntilIdle()
        assertEquals(CosmeticType.AVATAR_FRAME, viewModel.uiState.value.selectedTypeFilter)

        val frames = CosmeticCatalog.getItemsByType(CosmeticType.AVATAR_FRAME)
        assertTrue(frames.isNotEmpty())
        assertTrue(frames.all { it.type == CosmeticType.AVATAR_FRAME })
    }

    /**
     * 3. Profile Background filtering works
     */
    @Test
    fun testProfileBackgroundFiltering() = runTest(testDispatcher) {
        viewModel.filterByType(CosmeticType.PROFILE_BACKGROUND)
        advanceUntilIdle()
        assertEquals(CosmeticType.PROFILE_BACKGROUND, viewModel.uiState.value.selectedTypeFilter)

        val backgrounds = CosmeticCatalog.getItemsByType(CosmeticType.PROFILE_BACKGROUND)
        assertTrue(backgrounds.isNotEmpty())
        assertTrue(backgrounds.all { it.type == CosmeticType.PROFILE_BACKGROUND })
    }

    /**
     * 4. Locked cosmetics cannot be equipped
     */
    @Test
    fun testLockedCosmeticsCannotBeEquipped() = runTest(testDispatcher) {
        advanceUntilIdle()
        ShadowLooper.idleMainLooper()
        val lockedId = "frame_crescent_gold" // Achievement-locked, not owned by default
        val initialState = viewModel.getOwnershipState(lockedId)
        assertEquals(CosmeticOwnershipState.LOCKED, initialState)

        viewModel.equipCosmetic(lockedId)
        testDispatcher.scheduler.advanceUntilIdle()
        ShadowLooper.idleMainLooper()
        
        // Ensure it is NOT equipped
        val afterState = viewModel.uiState.value
        assertFalse("Locked item must not be equipped", afterState.equipped.activeAvatarFrameId == lockedId)
    }

    /**
     * 5. Owned starter cosmetics can be unequipped and re-equipped
     */
    @Test
    fun testStarterCosmeticEquipAndUnequip() = runTest(testDispatcher) {
        advanceUntilIdle()
        ShadowLooper.idleMainLooper()
        val frameId = CosmeticCatalog.DEFAULT_FRAME_ID
        
        // Initially the default frame is equipped
        assertEquals(frameId, viewModel.uiState.value.equipped.activeAvatarFrameId)
        assertEquals(CosmeticOwnershipState.EQUIPPED, viewModel.getOwnershipState(frameId))

        // Unequip frame
        viewModel.unequipCosmetic(frameId)
        for (i in 1..20) {
            if (viewModel.uiState.value.equipped.activeAvatarFrameId == null) break
            Thread.sleep(20)
            advanceUntilIdle()
            ShadowLooper.idleMainLooper()
        }

        assertNull(viewModel.uiState.value.equipped.activeAvatarFrameId)
        assertEquals(CosmeticOwnershipState.OWNED, viewModel.getOwnershipState(frameId))

        // Re-equip frame
        viewModel.equipCosmetic(frameId)
        for (i in 1..20) {
            if (viewModel.uiState.value.equipped.activeAvatarFrameId == frameId) break
            Thread.sleep(20)
            advanceUntilIdle()
            ShadowLooper.idleMainLooper()
        }

        assertEquals(frameId, viewModel.uiState.value.equipped.activeAvatarFrameId)
        assertEquals(CosmeticOwnershipState.EQUIPPED, viewModel.getOwnershipState(frameId))
    }

    /**
     * 6. Equipping Profile Background updates equipped background state
     */
    @Test
    fun testProfileBackgroundEquipAndUnequip() = runTest(testDispatcher) {
        advanceUntilIdle()
        ShadowLooper.idleMainLooper()
        val bgId = CosmeticCatalog.DEFAULT_BACKGROUND_ID

        // Initially default background is equipped
        assertEquals(bgId, viewModel.uiState.value.equipped.activeProfileBackgroundId)
        assertEquals(CosmeticOwnershipState.EQUIPPED, viewModel.getOwnershipState(bgId))

        // Unequip background
        viewModel.unequipCosmetic(bgId)
        for (i in 1..20) {
            if (viewModel.uiState.value.equipped.activeProfileBackgroundId == null) break
            Thread.sleep(20)
            advanceUntilIdle()
            ShadowLooper.idleMainLooper()
        }

        assertNull(viewModel.uiState.value.equipped.activeProfileBackgroundId)
        assertEquals(CosmeticOwnershipState.OWNED, viewModel.getOwnershipState(bgId))

        // Re-equip background
        viewModel.equipCosmetic(bgId)
        for (i in 1..20) {
            if (viewModel.uiState.value.equipped.activeProfileBackgroundId == bgId) break
            Thread.sleep(20)
            advanceUntilIdle()
            ShadowLooper.idleMainLooper()
        }

        assertEquals(bgId, viewModel.uiState.value.equipped.activeProfileBackgroundId)
        assertEquals(CosmeticOwnershipState.EQUIPPED, viewModel.getOwnershipState(bgId))
    }

    /**
     * 7. Unknown cosmetic ID is handled safely without crashing
     */
    @Test
    fun testUnknownCosmeticIdSafety() = runTest(testDispatcher) {
        advanceUntilIdle()
        ShadowLooper.idleMainLooper()
        val state = viewModel.getOwnershipState("unknown_random_id_999")
        assertEquals(CosmeticOwnershipState.LOCKED, state)

        val beforeAvatarFrame = viewModel.uiState.value.equipped.activeAvatarFrameId
        viewModel.equipCosmetic("unknown_random_id_999")
        advanceUntilIdle()
        ShadowLooper.idleMainLooper()

        // Equipped item remains unchanged
        assertEquals(beforeAvatarFrame, viewModel.uiState.value.equipped.activeAvatarFrameId)
    }

    /**
     * 8. Offline fallback procedural rendering brushes are valid
     */
    @Test
    fun testBackgroundBrushFallbackDeterminism() {
        val classicBrush = getProfileBackgroundBrush(CosmeticCatalog.DEFAULT_BACKGROUND_ID)
        assertNotNull(classicBrush)

        val mosqueBrush = getProfileBackgroundBrush("bg_mosque_silhouette")
        assertNotNull(mosqueBrush)

        val fallbackBrush = getProfileBackgroundBrush(null)
        assertNotNull(fallbackBrush)
    }

    /**
     * 9. Error state clearing
     */
    @Test
    fun testClearError() = runTest(testDispatcher) {
        viewModel.clearError()
        advanceUntilIdle()
        assertNull(viewModel.uiState.value.errorMessage)
    }
}
