package com.example.data.models.cosmetics

/**
 * Centralized, versioned static catalog providing canonical cosmetic item definitions.
 * Future phases can load remote catalog updates while relying on this deterministic base.
 */
object CosmeticCatalog {

    const val CURRENT_CATALOG_VERSION = 1
    const val CURRENT_SCHEMA_VERSION = 1

    // Starter / Default cosmetic item IDs
    const val DEFAULT_FRAME_ID = "frame_default_none"
    const val DEFAULT_BACKGROUND_ID = "bg_default_classic"
    const val DEFAULT_THEME_ID = "theme_dark_coral"
    const val DEFAULT_BADGE_ID = "badge_founding_believer"

    /**
     * Foundational catalog definition list.
     */
    val ALL_ITEMS: List<CosmeticItem> = listOf(
        // Avatar Frames
        CosmeticItem(
            id = DEFAULT_FRAME_ID,
            type = CosmeticType.AVATAR_FRAME,
            name = "Kornizë Klasike",
            description = "Kornizë fillestare e thjeshtë dhe elegante.",
            assetKey = "frame_classic",
            collectionId = "starter_collection",
            rarity = CosmeticRarity.COMMON,
            unlockSource = UnlockSource.DEFAULT,
            enabled = true,
            schemaVersion = CURRENT_SCHEMA_VERSION,
            catalogVersion = CURRENT_CATALOG_VERSION
        ),
        CosmeticItem(
            id = "frame_crescent_gold",
            type = CosmeticType.AVATAR_FRAME,
            name = "Gjysmëhëna e Artë",
            description = "Kornizë me motive islamike të praruara.",
            assetKey = "frame_crescent_gold",
            collectionId = "achievements_collection",
            rarity = CosmeticRarity.RARE,
            unlockSource = UnlockSource.ACHIEVEMENT,
            enabled = true,
            schemaVersion = CURRENT_SCHEMA_VERSION,
            catalogVersion = CURRENT_CATALOG_VERSION
        ),
        CosmeticItem(
            id = "frame_emerald_crescent",
            type = CosmeticType.AVATAR_FRAME,
            name = "Gjysmëhëna e Smeraldit",
            description = "Kornizë elegante smeraldi e praruar për besnikëri 30-ditore në namaz.",
            assetKey = "frame_emerald_crescent",
            collectionId = "achievements_collection",
            rarity = CosmeticRarity.EPIC,
            unlockSource = UnlockSource.ACHIEVEMENT,
            enabled = true,
            schemaVersion = CURRENT_SCHEMA_VERSION,
            catalogVersion = CURRENT_CATALOG_VERSION
        ),
        CosmeticItem(
            id = "frame_dhikr_silver",
            type = CosmeticType.AVATAR_FRAME,
            name = "Korniza e Argjendtë e Dhikrit",
            description = "Kornizë e hijshme me rruaza argjendi për 7 ditë seri dhikri.",
            assetKey = "frame_dhikr_silver",
            collectionId = "achievements_collection",
            rarity = CosmeticRarity.RARE,
            unlockSource = UnlockSource.ACHIEVEMENT,
            enabled = true,
            schemaVersion = CURRENT_SCHEMA_VERSION,
            catalogVersion = CURRENT_CATALOG_VERSION
        ),
        CosmeticItem(
            id = "frame_community_participant",
            type = CosmeticType.AVATAR_FRAME,
            name = "Korniza e Bashkimit",
            description = "Kornizë e bukur komunitare për pjesëmarrje në sfidat e përbashkëta.",
            assetKey = "frame_community_participant",
            collectionId = "achievements_collection",
            rarity = CosmeticRarity.RARE,
            unlockSource = UnlockSource.ACHIEVEMENT,
            enabled = true,
            schemaVersion = CURRENT_SCHEMA_VERSION,
            catalogVersion = CURRENT_CATALOG_VERSION
        ),

        // Profile Backgrounds
        CosmeticItem(
            id = DEFAULT_BACKGROUND_ID,
            type = CosmeticType.PROFILE_BACKGROUND,
            name = "Sfondi Takvimi Klasik",
            description = "Sfondi i errët tradicional i Takvimit.",
            assetKey = "bg_takvimi_classic",
            collectionId = "starter_collection",
            rarity = CosmeticRarity.COMMON,
            unlockSource = UnlockSource.DEFAULT,
            enabled = true,
            schemaVersion = CURRENT_SCHEMA_VERSION,
            catalogVersion = CURRENT_CATALOG_VERSION
        ),
        CosmeticItem(
            id = "bg_mosque_silhouette",
            type = CosmeticType.PROFILE_BACKGROUND,
            name = "Silueta e Xhamisë",
            description = "Sfond dekorativ me kupola dhe minare në muzg.",
            assetKey = "bg_mosque_silhouette",
            collectionId = "achievements_collection",
            rarity = CosmeticRarity.RARE,
            unlockSource = UnlockSource.ACHIEVEMENT,
            enabled = true,
            schemaVersion = CURRENT_SCHEMA_VERSION,
            catalogVersion = CURRENT_CATALOG_VERSION
        ),
        CosmeticItem(
            id = "bg_dhikr_serenity",
            type = CosmeticType.PROFILE_BACKGROUND,
            name = "Qetësia e Dhikrit",
            description = "Sfond shpirtëror i gjelbër me dritë të ngrohtë të qetësisë.",
            assetKey = "bg_dhikr_serenity",
            collectionId = "achievements_collection",
            rarity = CosmeticRarity.RARE,
            unlockSource = UnlockSource.ACHIEVEMENT,
            enabled = true,
            schemaVersion = CURRENT_SCHEMA_VERSION,
            catalogVersion = CURRENT_CATALOG_VERSION
        ),

        // App Themes
        CosmeticItem(
            id = DEFAULT_THEME_ID,
            type = CosmeticType.APP_THEME,
            name = "Dark Coral-Red",
            description = "Tema zyrtare e Takvimit me nuanca korale dhe të errët.",
            assetKey = "theme_dark_coral",
            collectionId = "starter_collection",
            rarity = CosmeticRarity.COMMON,
            unlockSource = UnlockSource.DEFAULT,
            enabled = true,
            schemaVersion = CURRENT_SCHEMA_VERSION,
            catalogVersion = CURRENT_CATALOG_VERSION
        ),
        CosmeticItem(
            id = "theme_emerald_gold",
            type = CosmeticType.APP_THEME,
            name = "Smerald & Ar",
            description = "Temë e gjelbër fisnike me thekse të arta, falas për të gjithë.",
            assetKey = "theme_emerald_gold",
            collectionId = "community_collection",
            rarity = CosmeticRarity.EPIC,
            unlockSource = UnlockSource.DEFAULT,
            enabled = true,
            schemaVersion = CURRENT_SCHEMA_VERSION,
            catalogVersion = CURRENT_CATALOG_VERSION
        ),

        // Badges
        CosmeticItem(
            id = DEFAULT_BADGE_ID,
            type = CosmeticType.BADGE,
            name = "Besimtar i Përkushtuar",
            description = "Shenjë e pranisë dhe pjesëmarrjes në komunitetin Takvimi.",
            assetKey = "badge_believer",
            collectionId = "community_collection",
            rarity = CosmeticRarity.COMMON,
            unlockSource = UnlockSource.DEFAULT,
            enabled = true,
            schemaVersion = CURRENT_SCHEMA_VERSION,
            catalogVersion = CURRENT_CATALOG_VERSION
        ),
        CosmeticItem(
            id = "badge_dhikr_bronze",
            type = CosmeticType.BADGE,
            name = "Medalja e Dhikrit (100)",
            description = "Medalje nderi për përfundimin e 100 dhikreve.",
            assetKey = "badge_dhikr_bronze",
            collectionId = "achievements_collection",
            rarity = CosmeticRarity.COMMON,
            unlockSource = UnlockSource.ACHIEVEMENT,
            enabled = true,
            schemaVersion = CURRENT_SCHEMA_VERSION,
            catalogVersion = CURRENT_CATALOG_VERSION
        ),
        CosmeticItem(
            id = "badge_community_pioneer",
            type = CosmeticType.BADGE,
            name = "Pionier i Komunitetit",
            description = "Shenjë nderi për pjesëmarrje aktive dhe dobi në komunitet.",
            assetKey = "badge_community_pioneer",
            collectionId = "achievements_collection",
            rarity = CosmeticRarity.RARE,
            unlockSource = UnlockSource.ACHIEVEMENT,
            enabled = true,
            schemaVersion = CURRENT_SCHEMA_VERSION,
            catalogVersion = CURRENT_CATALOG_VERSION
        ),
        CosmeticItem(
            id = "badge_supporter_gold",
            type = CosmeticType.BADGE,
            name = "Mbështetës Bamirës",
            description = "Shenjë nderi për mbështetësit e zhvillimit të aplikacionit.",
            assetKey = "badge_supporter",
            collectionId = "supporter_collection",
            rarity = CosmeticRarity.EPIC,
            unlockSource = UnlockSource.SUPPORTER,
            enabled = true,
            schemaVersion = CURRENT_SCHEMA_VERSION,
            catalogVersion = CURRENT_CATALOG_VERSION
        )
    )

    private val itemMap: Map<String, CosmeticItem> = ALL_ITEMS.associateBy { it.id }

    fun getItemById(id: String): CosmeticItem? = itemMap[id]

    fun getItemsByType(type: CosmeticType): List<CosmeticItem> {
        return ALL_ITEMS.filter { it.type == type && it.enabled }
    }

    fun getDefaultItems(): List<CosmeticItem> {
        return ALL_ITEMS.filter { it.unlockSource == UnlockSource.DEFAULT && it.enabled }
    }

    fun getStarterOwnedCosmetics(): List<OwnedCosmetic> {
        return getDefaultItems().map { item ->
            OwnedCosmetic(
                cosmeticId = item.id,
                unlockedAt = 0L,
                source = UnlockSource.DEFAULT,
                equipped = (item.id == DEFAULT_FRAME_ID || item.id == DEFAULT_BACKGROUND_ID || item.id == DEFAULT_THEME_ID || item.id == DEFAULT_BADGE_ID),
                schemaVersion = CURRENT_SCHEMA_VERSION
            )
        }
    }
}
