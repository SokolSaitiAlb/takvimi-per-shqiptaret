package com.example.data.models.cosmetics

import kotlinx.serialization.Serializable

/**
 * Extensible categorization of cosmetic items.
 */
@Serializable
enum class CosmeticType {
    AVATAR_FRAME,
    PROFILE_BACKGROUND,
    APP_THEME,
    BADGE
}

/**
 * Rarity tier for cosmetic items.
 */
@Serializable
enum class CosmeticRarity {
    COMMON,
    RARE,
    EPIC,
    LEGENDARY
}

/**
 * Origin source determining how a cosmetic item is unlocked.
 * Unlock sources describe provenance; legacy SUPPORTER values remain readable for compatibility.
 */
@Serializable
enum class UnlockSource {
    DEFAULT,
    ACHIEVEMENT,
    SEASONAL,
    COMMUNITY,
    SUPPORTER,
    ADMIN
}

/**
 * Domain-level ownership and equipment state for UI representation.
 */
@Serializable
enum class CosmeticOwnershipState {
    LOCKED,
    OWNED,
    EQUIPPED
}

/**
 * Strongly typed model representing a cosmetic item in the catalog.
 * Supports versioning via [schemaVersion] and [catalogVersion].
 */
@Serializable
data class CosmeticItem(
    val id: String,
    val type: CosmeticType,
    val name: String,
    val description: String,
    val assetKey: String,
    val collectionId: String? = null,
    val rarity: CosmeticRarity = CosmeticRarity.COMMON,
    val unlockSource: UnlockSource = UnlockSource.DEFAULT,
    val isSeasonal: Boolean = false,
    val enabled: Boolean = true,
    val schemaVersion: Int = 1,
    val catalogVersion: Int = 1
)

/**
 * Represents a user's verified ownership of a specific cosmetic item.
 * Written and validated under server/trusted application authority.
 */
@Serializable
data class OwnedCosmetic(
    val cosmeticId: String,
    val unlockedAt: Long = System.currentTimeMillis(),
    val source: UnlockSource = UnlockSource.DEFAULT,
    val equipped: Boolean = false,
    val schemaVersion: Int = 1
) {
    fun toMap(): Map<String, Any> {
        return mapOf(
            "cosmeticId" to cosmeticId,
            "unlockedAt" to unlockedAt,
            "source" to source.name,
            "equipped" to equipped,
            "schemaVersion" to schemaVersion
        )
    }

    companion object {
        fun fromMap(map: Map<String, Any>): OwnedCosmetic {
            val sourceStr = map["source"] as? String ?: UnlockSource.DEFAULT.name
            val resolvedSource = try {
                UnlockSource.valueOf(sourceStr)
            } catch (e: Exception) {
                UnlockSource.DEFAULT
            }

            return OwnedCosmetic(
                cosmeticId = map["cosmeticId"] as? String ?: "",
                unlockedAt = (map["unlockedAt"] as? Number)?.toLong() ?: System.currentTimeMillis(),
                source = resolvedSource,
                equipped = map["equipped"] as? Boolean ?: false,
                schemaVersion = (map["schemaVersion"] as? Number)?.toInt() ?: 1
            )
        }
    }
}

/**
 * Immutable snapshot of currently equipped cosmetic IDs for a user.
 */
@Serializable
data class EquippedCosmetics(
    val activeAvatarFrameId: String? = null,
    val activeProfileBackgroundId: String? = null,
    val activeThemeId: String? = null,
    val activeBadgeId: String? = null
)
