package com.example.data.repository.cosmetics

import com.example.data.models.cosmetics.CosmeticItem
import com.example.data.models.cosmetics.CosmeticOwnershipState
import com.example.data.models.cosmetics.CosmeticType
import com.example.data.models.cosmetics.EquippedCosmetics
import com.example.data.models.cosmetics.OwnedCosmetic
import kotlinx.coroutines.flow.StateFlow

/**
 * Domain repository interface for managing cosmetic items, user ownership, and equipment.
 * Ensures clean separation between UI components and backend/storage implementations.
 */
interface CosmeticRepository {

    /**
     * Observable stream of owned cosmetics keyed by cosmetic ID.
     */
    val ownedCosmeticsFlow: StateFlow<Map<String, OwnedCosmetic>>

    /**
     * Observable stream of currently equipped cosmetic IDs.
     */
    val equippedCosmeticsFlow: StateFlow<EquippedCosmetics>

    /**
     * Retrieves the entire active cosmetic catalog.
     */
    suspend fun getCatalog(): Result<List<CosmeticItem>>

    /**
     * Retrieves a single cosmetic item definition by its ID.
     */
    suspend fun getCosmeticById(id: String): CosmeticItem?

    /**
     * Retrieves cosmetic items filtered by type.
     */
    suspend fun getCosmeticsByType(type: CosmeticType): Result<List<CosmeticItem>>

    /**
     * Retrieves all verified cosmetics owned by a user.
     */
    suspend fun getOwnedCosmetics(uid: String): Result<List<OwnedCosmetic>>

    /**
     * Evaluates whether a user has [CosmeticOwnershipState.LOCKED], [CosmeticOwnershipState.OWNED],
     * or [CosmeticOwnershipState.EQUIPPED] for a given cosmetic ID.
     */
    suspend fun getOwnershipState(uid: String, cosmeticId: String): CosmeticOwnershipState

    /**
     * Equips an owned cosmetic item. Fails if the user does not own the item.
     */
    suspend fun equipCosmetic(uid: String, cosmeticId: String): Result<Unit>

    /**
     * Unequips an equipped cosmetic item.
     */
    suspend fun unequipCosmetic(uid: String, cosmeticId: String): Result<Unit>

    /**
     * Initializes default starter cosmetics for a new user if not already present.
     */
    suspend fun initializeStarterCosmetics(uid: String): Result<Unit>

    /**
     * Unlocks a cosmetic item for a user idempotently under verified conditions.
     * Prevents duplicate ownership records and preserves original unlock timestamp.
     */
    suspend fun unlockCosmetic(
        uid: String,
        cosmeticId: String,
        source: com.example.data.models.cosmetics.UnlockSource = com.example.data.models.cosmetics.UnlockSource.ACHIEVEMENT
    ): Result<Unit>
}
