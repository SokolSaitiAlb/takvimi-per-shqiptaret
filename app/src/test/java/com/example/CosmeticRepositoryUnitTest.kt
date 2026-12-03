package com.example

import androidx.test.core.app.ApplicationProvider
import com.example.data.models.cosmetics.CosmeticCatalog
import com.example.data.models.cosmetics.CosmeticOwnershipState
import com.example.data.models.cosmetics.CosmeticType
import com.example.data.repository.cosmetics.FirebaseCosmeticRepositoryImpl
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class CosmeticRepositoryUnitTest {

    private lateinit var context: android.content.Context
    private lateinit var repository: FirebaseCosmeticRepositoryImpl

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        repository = FirebaseCosmeticRepositoryImpl(context)
    }

    /**
     * 1. Catalog loading verification
     */
    @Test
    fun testGetCatalogReturnsAllEnabledItems() = runBlocking {
        val result = repository.getCatalog()
        assertTrue("Catalog result should be successful", result.isSuccess)
        val catalog = result.getOrNull()
        assertNotNull(catalog)
        assertTrue("Catalog must contain items", catalog!!.isNotEmpty())
    }

    /**
     * 2. Querying by individual ID
     */
    @Test
    fun testGetCosmeticById() = runBlocking {
        val defaultFrame = repository.getCmeticById(CosmeticCatalog.DEFAULT_FRAME_ID)
        assertNotNull(defaultFrame)
        assertEquals(CosmeticCatalog.DEFAULT_FRAME_ID, defaultFrame!!.id)

        val nonExistent = repository.getCosmeticById("non_existent_id_xyz")
        assertNull(nonExistent)
    }

    private suspend fun FirebaseCosmeticRepositoryImpl.getCmeticById(id: String) = getCosmeticById(id)

    /**
     * 3. Querying by type
     */
    @Test
    fun testGetCosmeticsByType() = runBlocking {
        val framesResult = repository.getCosmeticsByType(CosmeticType.AVATAR_FRAME)
        assertTrue(framesResult.isSuccess)
        val frames = framesResult.getOrNull()
        assertNotNull(frames)
        assertTrue(frames!!.all { it.type == CosmeticType.AVATAR_FRAME })

        val themesResult = repository.getCosmeticsByType(CosmeticType.APP_THEME)
        assertTrue(themesResult.isSuccess)
        val themes = themesResult.getOrNull()
        assertNotNull(themes)
        assertTrue(themes!!.all { it.type == CosmeticType.APP_THEME })
    }

    /**
     * 4. Offline ownership retrieval fallback
     */
    @Test
    fun testGetOwnedCosmeticsFallback() = runBlocking {
        val result = repository.getOwnedCosmetics("test_uid_123")
        assertTrue("Owned cosmetics retrieval should succeed offline", result.isSuccess)
        val owned = result.getOrNull()
        assertNotNull(owned)
        assertTrue("Starter cosmetics must be present", owned!!.isNotEmpty())
    }

    /**
     * 5. Ownership state checking
     */
    @Test
    fun testGetOwnershipState() = runBlocking {
        val stateStarter = repository.getOwnershipState("test_uid", CosmeticCatalog.DEFAULT_FRAME_ID)
        // Starter frame is equipped by default
        assertEquals(CosmeticOwnershipState.EQUIPPED, stateStarter)

        val stateLocked = repository.getOwnershipState("test_uid", "theme_emerald_gold")
        // Supporter epic theme is not owned by default
        assertEquals(CosmeticOwnershipState.LOCKED, stateLocked)
    }

    /**
     * 6. Attempting to equip an unowned item must fail cleanly
     */
    @Test
    fun testEquipUnownedItemFails() = runBlocking {
        val result = repository.equipCosmetic("test_uid", "theme_emerald_gold")
        assertTrue("Equipping unowned item must fail", result.isFailure)
        assertTrue(
            "Exception should mention unowned status",
            result.exceptionOrNull()?.message?.contains("does not own") == true
        )
    }

    /**
     * 7. Attempting to equip a non-existent item must fail
     */
    @Test
    fun testEquipNonExistentItemFails() = runBlocking {
        val result = repository.equipCosmetic("test_uid", "completely_fake_item")
        assertTrue("Equipping non-existent item must fail", result.isFailure)
    }
}
