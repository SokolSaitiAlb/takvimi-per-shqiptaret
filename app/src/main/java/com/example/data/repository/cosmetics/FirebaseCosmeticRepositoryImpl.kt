package com.example.data.repository.cosmetics

import android.content.Context
import com.example.data.models.cosmetics.CosmeticCatalog
import com.example.data.models.cosmetics.CosmeticItem
import com.example.data.models.cosmetics.CosmeticOwnershipState
import com.example.data.models.cosmetics.CosmeticType
import com.example.data.models.cosmetics.EquippedCosmetics
import com.example.data.models.cosmetics.OwnedCosmetic
import com.example.data.models.cosmetics.UnlockSource
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

/**
 * Production Firebase implementation of [CosmeticRepository].
 * Enforces server/trusted domain authority over ownership while allowing client equipment toggles.
 * Provides resilient offline fallback if Firebase services are unreachable.
 */
class FirebaseCosmeticRepositoryImpl(
    private val context: Context,
    private val scope: CoroutineScope = CoroutineScope(Dispatchers.IO)
) : CosmeticRepository {

    private val firestore: FirebaseFirestore? by lazy {
        try {
            FirebaseFirestore.getInstance()
        } catch (e: Exception) {
            null
        }
    }

    // Local cached states initialized with starter cosmetics
    private val _ownedCosmetics = MutableStateFlow<Map<String, OwnedCosmetic>>(
        CosmeticCatalog.getStarterOwnedCosmetics().associateBy { it.cosmeticId }
    )
    override val ownedCosmeticsFlow: StateFlow<Map<String, OwnedCosmetic>> = _ownedCosmetics.asStateFlow()

    private val _equippedCosmetics = MutableStateFlow(
        EquippedCosmetics(
            activeAvatarFrameId = CosmeticCatalog.DEFAULT_FRAME_ID,
            activeProfileBackgroundId = CosmeticCatalog.DEFAULT_BACKGROUND_ID,
            activeThemeId = CosmeticCatalog.DEFAULT_THEME_ID,
            activeBadgeId = CosmeticCatalog.DEFAULT_BADGE_ID
        )
    )
    override val equippedCosmeticsFlow: StateFlow<EquippedCosmetics> = _equippedCosmetics.asStateFlow()

    override suspend fun getCatalog(): Result<List<CosmeticItem>> = withContext(Dispatchers.IO) {
        // Return canonical catalog definitions
        Result.success(CosmeticCatalog.ALL_ITEMS.filter { it.enabled })
    }

    override suspend fun getCosmeticById(id: String): CosmeticItem? {
        return CosmeticCatalog.getItemById(id)
    }

    override suspend fun getCosmeticsByType(type: CosmeticType): Result<List<CosmeticItem>> = withContext(Dispatchers.IO) {
        Result.success(CosmeticCatalog.getItemsByType(type))
    }

    override suspend fun getOwnedCosmetics(uid: String): Result<List<OwnedCosmetic>> = withContext(Dispatchers.IO) {
        if (uid.isBlank()) {
            return@withContext Result.success(CosmeticCatalog.getStarterOwnedCosmetics())
        }

        val db = firestore
        if (db == null) {
            // Offline / local fallback
            return@withContext Result.success(_ownedCosmetics.value.values.toList())
        }

        try {
            val snapshot = db.collection("users")
                .document(uid)
                .collection("cosmetics")
                .get()
                .await()

            if (snapshot.isEmpty) {
                // Initialize starter cosmetics if empty
                initializeStarterCosmetics(uid)
                return@withContext Result.success(CosmeticCatalog.getStarterOwnedCosmetics())
            }

            val ownedList = snapshot.documents.mapNotNull { doc ->
                val data = doc.data ?: return@mapNotNull null
                OwnedCosmetic.fromMap(data)
            }

            val ownedMap = ownedList.associateBy { it.cosmeticId }
            _ownedCosmetics.value = ownedMap

            // Also synchronize equipped state from user profile
            val userDoc = db.collection("users").document(uid).get().await()
            if (userDoc.exists()) {
                _equippedCosmetics.value = EquippedCosmetics(
                    activeAvatarFrameId = userDoc.getString("activeAvatarFrameId") ?: CosmeticCatalog.DEFAULT_FRAME_ID,
                    activeProfileBackgroundId = userDoc.getString("activeProfileBackgroundId") ?: CosmeticCatalog.DEFAULT_BACKGROUND_ID,
                    activeThemeId = userDoc.getString("activeThemeId") ?: CosmeticCatalog.DEFAULT_THEME_ID,
                    activeBadgeId = userDoc.getString("activeBadgeId") ?: CosmeticCatalog.DEFAULT_BADGE_ID
                )
            }

            Result.success(ownedList)
        } catch (e: Exception) {
            // Gracefully fallback to current local state on network error
            Result.success(_ownedCosmetics.value.values.toList())
        }
    }

    override suspend fun getOwnershipState(uid: String, cosmeticId: String): CosmeticOwnershipState {
        val equipped = _equippedCosmetics.value
        val isEquipped = when (cosmeticId) {
            equipped.activeAvatarFrameId,
            equipped.activeProfileBackgroundId,
            equipped.activeThemeId,
            equipped.activeBadgeId -> true
            else -> false
        }

        if (isEquipped) {
            return CosmeticOwnershipState.EQUIPPED
        }

        val ownedMap = _ownedCosmetics.value
        return if (ownedMap.containsKey(cosmeticId)) {
            CosmeticOwnershipState.OWNED
        } else {
            CosmeticOwnershipState.LOCKED
        }
    }

    override suspend fun equipCosmetic(uid: String, cosmeticId: String): Result<Unit> = withContext(Dispatchers.IO) {
        val item = CosmeticCatalog.getItemById(cosmeticId)
            ?: return@withContext Result.failure(IllegalArgumentException("Cosmetic with ID $cosmeticId does not exist"))

        val isOwned = _ownedCosmetics.value.containsKey(cosmeticId)
        if (!isOwned) {
            return@withContext Result.failure(IllegalStateException("User does not own cosmetic $cosmeticId"))
        }

        // Update local equipped flow state immediately
        val currentEquipped = _equippedCosmetics.value
        val updatedEquipped = when (item.type) {
            CosmeticType.AVATAR_FRAME -> currentEquipped.copy(activeAvatarFrameId = cosmeticId)
            CosmeticType.PROFILE_BACKGROUND -> currentEquipped.copy(activeProfileBackgroundId = cosmeticId)
            CosmeticType.APP_THEME -> currentEquipped.copy(activeThemeId = cosmeticId)
            CosmeticType.BADGE -> currentEquipped.copy(activeBadgeId = cosmeticId)
        }
        _equippedCosmetics.value = updatedEquipped

        // Update local owned items equipped flag
        val updatedOwnedMap = _ownedCosmetics.value.toMutableMap()
        // Un-equip previous items of same type
        updatedOwnedMap.forEach { (id, owned) ->
            val otherItem = CosmeticCatalog.getItemById(id)
            if (otherItem?.type == item.type) {
                updatedOwnedMap[id] = owned.copy(equipped = (id == cosmeticId))
            }
        }
        _ownedCosmetics.value = updatedOwnedMap

        if (uid.isNotBlank() && firestore != null) {
            try {
                val db = firestore!!
                val profileField = when (item.type) {
                    CosmeticType.AVATAR_FRAME -> "activeAvatarFrameId"
                    CosmeticType.PROFILE_BACKGROUND -> "activeProfileBackgroundId"
                    CosmeticType.APP_THEME -> "activeThemeId"
                    CosmeticType.BADGE -> "activeBadgeId"
                }

                // Update user document active cosmetic pointer
                db.collection("users").document(uid)
                    .set(mapOf(profileField to cosmeticId), SetOptions.merge())
                    .await()

                // Mark cosmetic document equipped state
                db.collection("users").document(uid)
                    .collection("cosmetics")
                    .document(cosmeticId)
                    .set(mapOf("equipped" to true), SetOptions.merge())
                    .await()
            } catch (e: Exception) {
                // Return success for offline state while logging/tolerating
                return@withContext Result.success(Unit)
            }
        }

        Result.success(Unit)
    }

    override suspend fun unequipCosmetic(uid: String, cosmeticId: String): Result<Unit> = withContext(Dispatchers.IO) {
        val item = CosmeticCatalog.getItemById(cosmeticId)
            ?: return@withContext Result.failure(IllegalArgumentException("Cosmetic with ID $cosmeticId does not exist"))

        val currentEquipped = _equippedCosmetics.value
        val updatedEquipped = when (item.type) {
            CosmeticType.AVATAR_FRAME -> if (currentEquipped.activeAvatarFrameId == cosmeticId) currentEquipped.copy(activeAvatarFrameId = null) else currentEquipped
            CosmeticType.PROFILE_BACKGROUND -> if (currentEquipped.activeProfileBackgroundId == cosmeticId) currentEquipped.copy(activeProfileBackgroundId = null) else currentEquipped
            CosmeticType.APP_THEME -> if (currentEquipped.activeThemeId == cosmeticId) currentEquipped.copy(activeThemeId = null) else currentEquipped
            CosmeticType.BADGE -> if (currentEquipped.activeBadgeId == cosmeticId) currentEquipped.copy(activeBadgeId = null) else currentEquipped
        }
        _equippedCosmetics.value = updatedEquipped

        // Update local owned flag
        val currentOwned = _ownedCosmetics.value[cosmeticId]
        if (currentOwned != null) {
            val updatedMap = _ownedCosmetics.value.toMutableMap()
            updatedMap[cosmeticId] = currentOwned.copy(equipped = false)
            _ownedCosmetics.value = updatedMap
        }

        if (uid.isNotBlank() && firestore != null) {
            try {
                val db = firestore!!
                val profileField = when (item.type) {
                    CosmeticType.AVATAR_FRAME -> "activeAvatarFrameId"
                    CosmeticType.PROFILE_BACKGROUND -> "activeProfileBackgroundId"
                    CosmeticType.APP_THEME -> "activeThemeId"
                    CosmeticType.BADGE -> "activeBadgeId"
                }

                db.collection("users").document(uid)
                    .set(mapOf(profileField to null), SetOptions.merge())
                    .await()

                db.collection("users").document(uid)
                    .collection("cosmetics")
                    .document(cosmeticId)
                    .set(mapOf("equipped" to false), SetOptions.merge())
                    .await()
            } catch (e: Exception) {
                return@withContext Result.success(Unit)
            }
        }

        Result.success(Unit)
    }

    override suspend fun initializeStarterCosmetics(uid: String): Result<Unit> = withContext(Dispatchers.IO) {
        val starterList = CosmeticCatalog.getStarterOwnedCosmetics()
        _ownedCosmetics.value = starterList.associateBy { it.cosmeticId }

        if (uid.isNotBlank() && firestore != null) {
            try {
                val db = firestore!!
                val batch = db.batch()
                starterList.forEach { owned ->
                    val docRef = db.collection("users")
                        .document(uid)
                        .collection("cosmetics")
                        .document(owned.cosmeticId)
                    batch.set(docRef, owned.toMap(), SetOptions.merge())
                }
                batch.commit().await()
            } catch (e: Exception) {
                // Offline fallback
                return@withContext Result.success(Unit)
            }
        }
        Result.success(Unit)
    }

    override suspend fun unlockCosmetic(
        uid: String,
        cosmeticId: String,
        source: UnlockSource
    ): Result<Unit> = withContext(Dispatchers.IO) {
        val item = CosmeticCatalog.getItemById(cosmeticId)
            ?: return@withContext Result.failure(IllegalArgumentException("Cosmetic with ID $cosmeticId does not exist"))

        // Security boundary: Only allow legitimate achievement / default / non-privileged unlocks
        if (source == UnlockSource.SUPPORTER || source == UnlockSource.ADMIN) {
            return@withContext Result.failure(SecurityException("Cannot unlock privileged cosmetic $cosmeticId via standard unlock flow"))
        }

        // Idempotency: Verify whether already owned
        val currentOwned = _ownedCosmetics.value
        if (currentOwned.containsKey(cosmeticId)) {
            // Already owned, idempotent success preserving original unlockedAt timestamp and source
            return@withContext Result.success(Unit)
        }

        val newOwned = OwnedCosmetic(
            cosmeticId = cosmeticId,
            unlockedAt = System.currentTimeMillis(),
            source = source,
            equipped = false,
            schemaVersion = CosmeticCatalog.CURRENT_SCHEMA_VERSION
        )

        // Optimistically update local in-memory flow immediately
        val updatedMap = currentOwned.toMutableMap()
        updatedMap[cosmeticId] = newOwned
        _ownedCosmetics.value = updatedMap

        if (uid.isNotBlank() && firestore != null) {
            try {
                val db = firestore!!
                db.collection("users")
                    .document(uid)
                    .collection("cosmetics")
                    .document(cosmeticId)
                    .set(newOwned.toMap(), SetOptions.merge())
                    .await()
            } catch (e: Exception) {
                // Return success for offline state while tolerating transient network errors
                return@withContext Result.success(Unit)
            }
        }

        Result.success(Unit)
    }
}
