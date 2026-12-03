package com.example

import com.example.data.models.cosmetics.CosmeticCatalog
import com.example.data.models.cosmetics.CosmeticItem
import com.example.data.models.cosmetics.CosmeticOwnershipState
import com.example.data.models.cosmetics.CosmeticRarity
import com.example.data.models.cosmetics.CosmeticType
import com.example.data.models.cosmetics.EquippedCosmetics
import com.example.data.models.cosmetics.OwnedCosmetic
import com.example.data.models.cosmetics.UnlockSource
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CosmeticFoundationUnitTest {

    private val json = Json { ignoreUnknownKeys = true; prettyPrint = false }

    /**
     * 1. Valid cosmetic item serialization and deserialization
     */
    @Test
    fun testCosmeticItemSerialization() {
        val originalItem = CosmeticItem(
            id = "frame_golden_dome",
            type = CosmeticType.AVATAR_FRAME,
            name = "Kupola e Artë",
            description = "Kornizë e veçantë me motive nga Jeruzalemi.",
            assetKey = "frame_golden_dome_key",
            collectionId = "jerusalem_special",
            rarity = CosmeticRarity.EPIC,
            unlockSource = UnlockSource.ACHIEVEMENT,
            isSeasonal = false,
            enabled = true,
            schemaVersion = 1,
            catalogVersion = 1
        )

        val serialized = json.encodeToString(originalItem)
        assertTrue("Serialized JSON must contain id", serialized.contains("frame_golden_dome"))
        assertTrue("Serialized JSON must contain type", serialized.contains("AVATAR_FRAME"))
        assertTrue("Serialized JSON must contain unlockSource", serialized.contains("ACHIEVEMENT"))

        val deserialized = json.decodeFromString<CosmeticItem>(serialized)
        assertEquals(originalItem.id, deserialized.id)
        assertEquals(originalItem.type, deserialized.type)
        assertEquals(originalItem.rarity, deserialized.rarity)
        assertEquals(originalItem.unlockSource, deserialized.unlockSource)
        assertEquals(1, deserialized.schemaVersion)
        assertEquals(1, deserialized.catalogVersion)
    }

    /**
     * 2. OwnedCosmetic Map conversion and immutability validation
     */
    @Test
    fun testOwnedCosmeticMapConversion() {
        val originalOwned = OwnedCosmetic(
            cosmeticId = "badge_supporter_gold",
            unlockedAt = 1771680000000L,
            source = UnlockSource.SUPPORTER,
            equipped = true,
            schemaVersion = 1
        )

        val map = originalOwned.toMap()
        assertEquals("badge_supporter_gold", map["cosmeticId"])
        assertEquals(1771680000000L, map["unlockedAt"])
        assertEquals("SUPPORTER", map["source"])
        assertEquals(true, map["equipped"])
        assertEquals(1, map["schemaVersion"])

        val reconstructed = OwnedCosmetic.fromMap(map)
        assertEquals(originalOwned.cosmeticId, reconstructed.cosmeticId)
        assertEquals(originalOwned.unlockedAt, reconstructed.unlockedAt)
        assertEquals(originalOwned.source, reconstructed.source)
        assertTrue(reconstructed.equipped)
    }

    /**
     * 3. Fallback behavior for unmapped unlock sources
     */
    @Test
    fun testOwnedCosmeticUnknownSourceFallback() {
        val corruptedMap = mapOf<String, Any>(
            "cosmeticId" to "frame_unknown",
            "unlockedAt" to 123456789L,
            "source" to "NON_EXISTENT_FUTURE_SOURCE_V99",
            "equipped" to false,
            "schemaVersion" to 1
        )

        val reconstructed = OwnedCosmetic.fromMap(corruptedMap)
        assertEquals(UnlockSource.DEFAULT, reconstructed.source)
    }

    /**
     * 4. Cosmetic Catalog starter definitions and type query verification
     */
    @Test
    fun testCosmeticCatalogQueryIntegrity() {
        val allItems = CosmeticCatalog.ALL_ITEMS
        assertTrue("Catalog must not be empty", allItems.isNotEmpty())

        val frames = CosmeticCatalog.getItemsByType(CosmeticType.AVATAR_FRAME)
        assertTrue("Must contain avatar frames", frames.isNotEmpty())
        assertTrue("All frames must match type", frames.all { it.type == CosmeticType.AVATAR_FRAME })

        val backgrounds = CosmeticCatalog.getItemsByType(CosmeticType.PROFILE_BACKGROUND)
        assertTrue("Must contain profile backgrounds", backgrounds.isNotEmpty())
        assertTrue("All backgrounds must match type", backgrounds.all { it.type == CosmeticType.PROFILE_BACKGROUND })

        val themes = CosmeticCatalog.getItemsByType(CosmeticType.APP_THEME)
        assertTrue("Must contain app themes", themes.isNotEmpty())
        assertTrue("All themes must match type", themes.all { it.type == CosmeticType.APP_THEME })

        val badges = CosmeticCatalog.getItemsByType(CosmeticType.BADGE)
        assertTrue("Must contain badges", badges.isNotEmpty())
        assertTrue("All badges must match type", badges.all { it.type == CosmeticType.BADGE })

        val starterItems = CosmeticCatalog.getDefaultItems()
        assertTrue("Must have default starter items", starterItems.isNotEmpty())
        assertTrue("All starter items must have DEFAULT source", starterItems.all { it.unlockSource == UnlockSource.DEFAULT })
    }

    /**
     * 5. EquippedCosmetics Snapshot structure verification
     */
    @Test
    fun testEquippedCosmeticsSnapshot() {
        val equipped = EquippedCosmetics(
            activeAvatarFrameId = "frame_classic",
            activeProfileBackgroundId = "bg_takvimi_classic",
            activeThemeId = "theme_dark_coral",
            activeBadgeId = "badge_believer"
        )

        assertEquals("frame_classic", equipped.activeAvatarFrameId)
        assertEquals("bg_takvimi_classic", equipped.activeProfileBackgroundId)
        assertEquals("theme_dark_coral", equipped.activeThemeId)
        assertEquals("badge_believer", equipped.activeBadgeId)

        val unequipped = EquippedCosmetics()
        assertNull(unequipped.activeAvatarFrameId)
        assertNull(unequipped.activeProfileBackgroundId)
        assertNull(unequipped.activeThemeId)
        assertNull(unequipped.activeBadgeId)
    }

    /**
     * 6. Ownership state domain categorization
     */
    @Test
    fun testCosmeticOwnershipStateTransitions() {
        val ownedMap = mapOf(
            "frame_default_none" to OwnedCosmetic("frame_default_none", equipped = true),
            "frame_crescent_gold" to OwnedCosmetic("frame_crescent_gold", equipped = false)
        )
        val equipped = EquippedCosmetics(activeAvatarFrameId = "frame_default_none")

        // 1. Equipped state
        val state1 = if ("frame_default_none" == equipped.activeAvatarFrameId) {
            CosmeticOwnershipState.EQUIPPED
        } else if (ownedMap.containsKey("frame_default_none")) {
            CosmeticOwnershipState.OWNED
        } else {
            CosmeticOwnershipState.LOCKED
        }
        assertEquals(CosmeticOwnershipState.EQUIPPED, state1)

        // 2. Owned but not equipped
        val state2 = if ("frame_crescent_gold" == equipped.activeAvatarFrameId) {
            CosmeticOwnershipState.EQUIPPED
        } else if (ownedMap.containsKey("frame_crescent_gold")) {
            CosmeticOwnershipState.OWNED
        } else {
            CosmeticOwnershipState.LOCKED
        }
        assertEquals(CosmeticOwnershipState.OWNED, state2)

        // 3. Locked / Unowned
        val state3 = if ("theme_emerald_gold" == equipped.activeThemeId) {
            CosmeticOwnershipState.EQUIPPED
        } else if (ownedMap.containsKey("theme_emerald_gold")) {
            CosmeticOwnershipState.OWNED
        } else {
            CosmeticOwnershipState.LOCKED
        }
        assertEquals(CosmeticOwnershipState.LOCKED, state3)
    }
}
