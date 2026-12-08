package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.HourglassTop
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.models.achievements.AchievementCategory
import com.example.data.models.achievements.AchievementDefinition
import com.example.data.models.achievements.AchievementRewardResolver
import com.example.data.models.achievements.UserAchievementProgress
import com.example.data.models.cosmetics.CosmeticCatalog
import com.example.data.models.cosmetics.CosmeticItem
import com.example.data.models.cosmetics.CosmeticOwnershipState
import com.example.data.models.cosmetics.CosmeticRarity
import com.example.data.models.cosmetics.CosmeticType
import com.example.ui.components.cosmetics.TakvimiAvatar
import com.example.ui.components.cosmetics.TakvimiProfileBackground
import com.example.ui.viewmodels.CosmeticCollectionViewModel
import com.example.ui.viewmodels.WorshipTrackerViewModel

/**
 * Filter categories for the Achievement Center.
 */
enum class AchievementFilterCategory(val label: String, val category: AchievementCategory?) {
    ALL("Të Gjitha", null),
    PRAYER("Namazi", AchievementCategory.PRAYER),
    QURAN("Kur'ani", AchievementCategory.QURAN),
    DHIKR("Dhikri", AchievementCategory.DHIKR),
    FASTING("Agjërimi", AchievementCategory.FASTING),
    TRIVIA("Dija", AchievementCategory.TRIVIA),
    COMMUNITY("Komuniteti", AchievementCategory.COMMUNITY),
    OTHER("Të Tjera", null)
}

/**
 * Rarity Chip Composable adhering strictly to Takvimi Design Palette.
 */
@Composable
fun RarityChip(
    rarity: CosmeticRarity,
    modifier: Modifier = Modifier
) {
    val (label, tintColor) = when (rarity) {
        CosmeticRarity.COMMON -> "E Zakonshme" to Color(0xFF90A4AE)
        CosmeticRarity.RARE -> "E Rrallë" to Color(0xFF0288D1)
        CosmeticRarity.EPIC -> "Epike" to Color(0xFFAB47BC)
        CosmeticRarity.LEGENDARY -> "Legjendare" to Color(0xFFE2C068)
    }

    Surface(
        modifier = modifier.testTag("rarity_chip_${rarity.name.lowercase()}"),
        shape = RoundedCornerShape(6.dp),
        color = tintColor.copy(alpha = 0.15f),
        border = BorderStroke(0.5.dp, tintColor.copy(alpha = 0.5f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(5.dp)
                    .clip(CircleShape)
                    .background(tintColor)
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = tintColor,
                fontSize = 10.sp
            )
        }
    }
}

/**
 * Production-ready Achievement Center for Takvimi për Shqiptarët.
 * Displays user achievements, real progression, rewards preview, and direct equipment integration.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AchievementsScreen(
    onNavigateBack: () -> Unit,
    onNavigateToCosmetics: (() -> Unit)? = null,
    worshipViewModel: WorshipTrackerViewModel = viewModel(),
    cosmeticViewModel: CosmeticCollectionViewModel = viewModel()
) {
    val evaluatedList by worshipViewModel.evaluatedAchievements.collectAsState()
    val cosmeticState by cosmeticViewModel.uiState.collectAsState()
    val newlyUnlockedAlert by worshipViewModel.newlyUnlockedAlert.collectAsState()

    var selectedFilter by remember { mutableStateOf(AchievementFilterCategory.ALL) }
    var selectedRewardAchievement by remember { mutableStateOf<UserAchievementProgress?>(null) }
    val snackbarHostState = remember { SnackbarHostState() }

    val filteredList = remember(evaluatedList, selectedFilter) {
        when (selectedFilter) {
            AchievementFilterCategory.ALL -> evaluatedList
            AchievementFilterCategory.PRAYER -> evaluatedList.filter { it.definition.category == AchievementCategory.PRAYER }
            AchievementFilterCategory.QURAN -> evaluatedList.filter { it.definition.category == AchievementCategory.QURAN }
            AchievementFilterCategory.DHIKR -> evaluatedList.filter { it.definition.category == AchievementCategory.DHIKR }
            AchievementFilterCategory.FASTING -> evaluatedList.filter { it.definition.category == AchievementCategory.FASTING }
            AchievementFilterCategory.TRIVIA -> evaluatedList.filter { it.definition.category == AchievementCategory.TRIVIA }
            AchievementFilterCategory.COMMUNITY -> evaluatedList.filter { it.definition.category == AchievementCategory.COMMUNITY }
            AchievementFilterCategory.OTHER -> evaluatedList.filter {
                it.definition.category == AchievementCategory.GENERAL ||
                it.definition.category !in listOf(
                    AchievementCategory.PRAYER,
                    AchievementCategory.QURAN,
                    AchievementCategory.DHIKR,
                    AchievementCategory.FASTING,
                    AchievementCategory.TRIVIA,
                    AchievementCategory.COMMUNITY
                )
            }
        }
    }

    val unlockedCount = evaluatedList.count { it.isUnlocked }
    val totalCount = evaluatedList.size

    val goldColor = Color(0xFFE2C068)
    val darkEmerald = Color(0xFF021B20)

    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .testTag("achievements_screen"),
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "Arritjet & Badges",
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.titleLarge
                        )
                        Text(
                            text = "Përparimi dhe shpërblimet tuaja",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                navigationIcon = {
                    IconButton(
                        onClick = onNavigateBack,
                        modifier = Modifier.testTag("achievements_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Mbrapa"
                        )
                    }
                },
                actions = {
                    if (onNavigateToCosmetics != null) {
                        IconButton(
                            onClick = onNavigateToCosmetics,
                            modifier = Modifier.testTag("open_cosmetics_from_achievements")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Palette,
                                contentDescription = "Personalizo Profilin",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp),
            contentPadding = PaddingValues(top = 12.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // 1. Header Progress Summary Card
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("achievements_summary_card"),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                    ),
                    shape = RoundedCornerShape(18.dp),
                    border = BorderStroke(
                        1.dp,
                        goldColor.copy(alpha = 0.35f)
                    )
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "ARRITJET TUAJA",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = goldColor
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = "$unlockedCount / $totalCount të përfunduara",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .size(52.dp)
                                    .clip(CircleShape)
                                    .background(goldColor),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.EmojiEvents,
                                    contentDescription = "Trofeu i Arritjeve",
                                    tint = darkEmerald,
                                    modifier = Modifier.size(30.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        val targetProgress = if (totalCount > 0) unlockedCount.toFloat() / totalCount else 0f
                        val animatedOverallPercent by animateFloatAsState(
                            targetValue = targetProgress,
                            animationSpec = tween(durationMillis = 500),
                            label = "overall_progress"
                        )

                        LinearProgressIndicator(
                            progress = { animatedOverallPercent },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(10.dp)
                                .clip(RoundedCornerShape(5.dp)),
                            color = goldColor,
                            trackColor = MaterialTheme.colorScheme.surfaceVariant
                        )

                        Spacer(modifier = Modifier.height(8.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${unlockedCount} të zhbllokuara",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "${(targetProgress * 100).toInt()}% e përfunduar",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = goldColor
                            )
                        }
                    }
                }
            }

            // 2. Filter Category Scrollable Chips / Tabs
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .testTag("achievements_filter_tabs"),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AchievementFilterCategory.values().forEach { tab ->
                        val isSelected = selectedFilter == tab
                        FilterChip(
                            selected = isSelected,
                            onClick = { selectedFilter = tab },
                            label = {
                                Text(
                                    text = tab.label,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    fontSize = 13.sp
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = goldColor.copy(alpha = 0.25f),
                                selectedLabelColor = MaterialTheme.colorScheme.onSurface,
                                containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = isSelected,
                                selectedBorderColor = goldColor,
                                borderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.15f)
                            ),
                            modifier = Modifier.testTag("filter_tab_${tab.name.lowercase()}")
                        )
                    }
                }
            }

            // 3. Empty State or Items List
            if (filteredList.isEmpty()) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 40.dp, horizontal = 16.dp)
                            .testTag("achievements_empty_state"),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(64.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.surfaceVariant),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.EmojiEvents,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                                    modifier = Modifier.size(36.dp)
                                )
                            }
                            Text(
                                text = "Arritjet do të shfaqen këtu",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.Center
                            )
                            Text(
                                text = "Vazhdo të përdorësh Takvimi për Shqiptarët dhe përparimi yt do të regjistrohet këtu.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            } else {
                items(
                    items = filteredList,
                    key = { it.definition.id }
                ) { item ->
                    val rewardCosmeticId = item.definition.rewardCosmeticId
                    val isEquipped = rewardCosmeticId != null && (
                        cosmeticState.equipped.activeAvatarFrameId == rewardCosmeticId ||
                        cosmeticState.equipped.activeProfileBackgroundId == rewardCosmeticId ||
                        cosmeticState.equipped.activeThemeId == rewardCosmeticId ||
                        cosmeticState.equipped.activeBadgeId == rewardCosmeticId
                    )

                    AchievementItemCard(
                        item = item,
                        isRewardEquipped = isEquipped,
                        onClick = {
                            selectedRewardAchievement = item
                        },
                        onQuickEquip = {
                            if (rewardCosmeticId != null && item.isUnlocked) {
                                cosmeticViewModel.equipCosmetic(rewardCosmeticId)
                            }
                        }
                    )
                }
            }
        }
    }

    // 4. Reward Details & Live Equip Dialog
    selectedRewardAchievement?.let { progressItem ->
        AchievementDetailDialog(
            progressItem = progressItem,
            cosmeticState = cosmeticState,
            onDismiss = { selectedRewardAchievement = null },
            onEquip = { cosmeticId ->
                cosmeticViewModel.equipCosmetic(cosmeticId)
            },
            onUnequip = { cosmeticId ->
                cosmeticViewModel.unequipCosmetic(cosmeticId)
            },
            onNavigateToCosmetics = onNavigateToCosmetics
        )
    }

    // 5. Newly Unlocked Celebration Dialog (Idempotent)
    newlyUnlockedAlert?.let { achievement ->
        AchievementUnlockCelebrationDialog(
            achievement = achievement,
            onDismiss = { worshipViewModel.dismissAchievementAlert() },
            onEquipReward = { rewardId ->
                cosmeticViewModel.equipCosmetic(rewardId)
                worshipViewModel.dismissAchievementAlert()
            },
            onNavigateToCosmetics = onNavigateToCosmetics
        )
    }
}

/**
 * Detailed Dialog presenting full achievement information, requirement breakdown, and live cosmetic preview.
 */
@Composable
fun AchievementDetailDialog(
    progressItem: UserAchievementProgress,
    cosmeticState: com.example.ui.viewmodels.CosmeticCollectionUiState,
    onDismiss: () -> Unit,
    onEquip: (String) -> Unit,
    onUnequip: (String) -> Unit,
    onNavigateToCosmetics: (() -> Unit)? = null
) {
    val goldColor = Color(0xFFE2C068)
    val rewardCosmetic = progressItem.rewardCosmetic ?: progressItem.definition.rewardCosmeticId?.let { CosmeticCatalog.getItemById(it) }
    val rewardId = rewardCosmetic?.id
    val isRewardEquipped = rewardId != null && (
        cosmeticState.equipped.activeAvatarFrameId == rewardId ||
        cosmeticState.equipped.activeProfileBackgroundId == rewardId ||
        cosmeticState.equipped.activeThemeId == rewardId ||
        cosmeticState.equipped.activeBadgeId == rewardId
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.testTag("achievement_reward_dialog"),
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(
                    imageVector = if (progressItem.isUnlocked) Icons.Default.CardGiftcard else Icons.Default.Lock,
                    contentDescription = null,
                    tint = if (progressItem.isUnlocked) goldColor else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(24.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (progressItem.isUnlocked) "Shpërblim i Zhbllokuar! 🎉" else "Detajet e Arritjes",
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.titleMedium
                )
            }
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Header details
                Text(
                    text = progressItem.definition.title,
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.titleMedium,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = progressItem.definition.description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(12.dp))

                // Progress Bar in Dialog
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = if (progressItem.isUnlocked) "Statusi: E arritur ✓" else "Përparimi",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = if (progressItem.isUnlocked) goldColor else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "${progressItem.currentProgress} / ${progressItem.definition.threshold}",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    LinearProgressIndicator(
                        progress = { progressItem.progressPercentage },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(RoundedCornerShape(4.dp)),
                        color = if (progressItem.isUnlocked) goldColor else MaterialTheme.colorScheme.primary,
                        trackColor = MaterialTheme.colorScheme.surfaceVariant
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Reward Cosmetic Preview Box
                if (rewardCosmetic != null) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                        border = BorderStroke(
                            1.dp,
                            if (progressItem.isUnlocked) goldColor.copy(alpha = 0.5f) else MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "SHPËRBLIMI",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = if (progressItem.isUnlocked) goldColor else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                RarityChip(rarity = rewardCosmetic.rarity)
                            }

                            Spacer(modifier = Modifier.height(12.dp))

                            // Live Preview using Canonical Renderers
                            when (rewardCosmetic.type) {
                                CosmeticType.AVATAR_FRAME -> {
                                    TakvimiAvatar(
                                        frameId = rewardCosmetic.id,
                                        displayName = "Takvimi",
                                        size = 72.dp
                                    )
                                }
                                CosmeticType.PROFILE_BACKGROUND -> {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(72.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                    ) {
                                        TakvimiProfileBackground(
                                            modifier = Modifier.fillMaxSize(),
                                            backgroundId = rewardCosmetic.id
                                        )
                                    }
                                }
                                else -> {
                                    Box(
                                        modifier = Modifier
                                            .size(56.dp)
                                            .clip(CircleShape)
                                            .background(goldColor.copy(alpha = 0.2f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.EmojiEvents,
                                            contentDescription = null,
                                            tint = goldColor,
                                            modifier = Modifier.size(32.dp)
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(10.dp))

                            Text(
                                text = rewardCosmetic.name,
                                fontWeight = FontWeight.Bold,
                                style = MaterialTheme.typography.titleSmall
                            )
                            Text(
                                text = rewardCosmetic.description,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                if (progressItem.isUnlocked) {
                    if (isRewardEquipped) {
                        Text(
                            text = "✓ Ky artikull është aktualisht në përdorim në profilin tuaj.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary,
                            textAlign = TextAlign.Center,
                            fontWeight = FontWeight.SemiBold
                        )
                    } else {
                        Text(
                            text = "Artikulli është i zhbllokuar! Mund ta vendosni tani në profilin tuaj.",
                            style = MaterialTheme.typography.bodySmall,
                            color = goldColor,
                            textAlign = TextAlign.Center,
                            fontWeight = FontWeight.Medium
                        )
                    }
                } else {
                    val remaining = (progressItem.definition.threshold - progressItem.currentProgress).coerceAtLeast(0)
                    Text(
                        text = "🔒 I kyçur: Edhe $remaining për ta zhbllokuar falas.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                }
            }
        },
        confirmButton = {
            if (progressItem.isUnlocked && rewardId != null) {
                if (isRewardEquipped) {
                    OutlinedButton(
                        onClick = { onUnequip(rewardId) },
                        modifier = Modifier.testTag("dialog_unequip_cosmetic_button")
                    ) {
                        Text("Hiq nga Përdorimi")
                    }
                } else {
                    Button(
                        onClick = { onEquip(rewardId) },
                        modifier = Modifier.testTag("dialog_equip_cosmetic_button")
                    ) {
                        Text("Përdor Tani")
                    }
                }
            } else if (onNavigateToCosmetics != null) {
                TextButton(onClick = {
                    onDismiss()
                    onNavigateToCosmetics()
                }) {
                    Text("Shiko Katalogun")
                }
            } else {
                TextButton(onClick = onDismiss) {
                    Text("Në Rregull")
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Mbyll")
            }
        }
    )
}

/**
 * Idempotent, elegant Islamic Unlock Celebration Dialog.
 */
@Composable
fun AchievementUnlockCelebrationDialog(
    achievement: AchievementDefinition,
    onDismiss: () -> Unit,
    onEquipReward: (String) -> Unit,
    onNavigateToCosmetics: (() -> Unit)? = null
) {
    val goldColor = Color(0xFFE2C068)
    val darkEmerald = Color(0xFF021B20)
    val haptic = LocalHapticFeedback.current

    LaunchedEffect(achievement.id) {
        try {
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        } catch (_: Exception) {}
    }

    val rewardCosmetic = achievement.rewardCosmeticId?.let { CosmeticCatalog.getItemById(it) }

    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.testTag("newly_unlocked_achievement_dialog"),
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(goldColor),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.EmojiEvents,
                        contentDescription = null,
                        tint = darkEmerald,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text(
                        text = "Urime! Arritje e Re 🏆",
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        text = "Objektiv i përmbushur me sukses",
                        style = MaterialTheme.typography.labelSmall,
                        color = goldColor
                    )
                }
            }
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = achievement.title,
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.titleLarge,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = achievement.description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )

                if (rewardCosmetic != null) {
                    Spacer(modifier = Modifier.height(14.dp))
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                        border = BorderStroke(1.dp, goldColor.copy(alpha = 0.5f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Default.CardGiftcard,
                                        contentDescription = null,
                                        tint = goldColor,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "Shpërblim i Fituar!",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = goldColor
                                    )
                                }
                                RarityChip(rarity = rewardCosmetic.rarity)
                            }

                            Spacer(modifier = Modifier.height(10.dp))

                            // Live Cosmetic Preview
                            when (rewardCosmetic.type) {
                                CosmeticType.AVATAR_FRAME -> {
                                    TakvimiAvatar(
                                        frameId = rewardCosmetic.id,
                                        displayName = "Takvimi",
                                        size = 64.dp
                                    )
                                }
                                CosmeticType.PROFILE_BACKGROUND -> {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(60.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                    ) {
                                        TakvimiProfileBackground(
                                            modifier = Modifier.fillMaxSize(),
                                            backgroundId = rewardCosmetic.id
                                        )
                                    }
                                }
                                else -> {
                                    Icon(
                                        imageVector = Icons.Default.AutoAwesome,
                                        contentDescription = null,
                                        tint = goldColor,
                                        modifier = Modifier.size(32.dp)
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(6.dp))

                            Text(
                                text = rewardCosmetic.name,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            if (rewardCosmetic != null) {
                Button(
                    onClick = { onEquipReward(rewardCosmetic.id) },
                    modifier = Modifier.testTag("celebration_equip_reward_button")
                ) {
                    Text("Përdor Tani")
                }
            } else if (onNavigateToCosmetics != null) {
                Button(
                    onClick = {
                        onDismiss()
                        onNavigateToCosmetics()
                    },
                    modifier = Modifier.testTag("celebration_view_reward_button")
                ) {
                    Text("Personalizo Profilin")
                }
            } else {
                Button(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("celebration_continue_button")
                ) {
                    Text("Vazhdo")
                }
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("celebration_dismiss_button")
            ) {
                Text("Mbyll")
            }
        }
    )
}

/**
 * Individual Achievement Card supporting LOCKED, IN_PROGRESS, and COMPLETED states.
 */
@Composable
fun AchievementItemCard(
    item: UserAchievementProgress,
    isRewardEquipped: Boolean = false,
    onClick: () -> Unit,
    onQuickEquip: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val goldColor = Color(0xFFE2C068)
    val darkEmerald = Color(0xFF021B20)

    val isCompleted = item.isUnlocked
    val isInProgress = !item.isUnlocked && item.currentProgress > 0
    val isLocked = !item.isUnlocked && item.currentProgress == 0

    val cardColor = when {
        isCompleted -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
        isInProgress -> MaterialTheme.colorScheme.surface.copy(alpha = 0.9f)
        else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
    }

    val cardBorder = when {
        isCompleted -> BorderStroke(1.dp, goldColor.copy(alpha = 0.45f))
        isInProgress -> BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.3f))
        else -> BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.08f))
    }

    val rewardCosmetic = item.rewardCosmetic ?: item.definition.rewardCosmeticId?.let { CosmeticCatalog.getItemById(it) }

    val accessibilitySemanticsDescription = buildString {
        append("Arritja: ${item.definition.title}. ")
        if (isCompleted) {
            append("Statusi: E arritur dhe e zhbllokuar. ")
        } else if (isInProgress) {
            append("Statusi: Në progres, ${item.currentProgress} nga ${item.definition.threshold}, ${(item.progressPercentage * 100).toInt()} përqind e përfunduar. ")
        } else {
            append("Statusi: E mbyllur, 0 nga ${item.definition.threshold}. ")
        }
        rewardCosmetic?.let {
            append("Shpërblimi: ${it.name}. ")
            if (isRewardEquipped) append("Aktualisht në përdorim.")
        }
    }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .semantics { contentDescription = accessibilitySemanticsDescription }
            .testTag("achievement_card_${item.definition.id}"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = cardColor),
        border = cardBorder
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Icon Indicator (LOCKED vs IN_PROGRESS vs COMPLETED)
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(
                        when {
                            isCompleted -> goldColor
                            isInProgress -> MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)
                            else -> MaterialTheme.colorScheme.surfaceVariant
                        }
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = when {
                        isCompleted -> Icons.Default.EmojiEvents
                        isInProgress -> Icons.Default.Star
                        else -> Icons.Default.Lock
                    },
                    contentDescription = if (isCompleted) "Zhbllokuar" else if (isInProgress) "Në Progres" else "I kyçur",
                    tint = when {
                        isCompleted -> darkEmerald
                        isInProgress -> MaterialTheme.colorScheme.primary
                        else -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                    },
                    modifier = Modifier.size(24.dp)
                )
            }

            Spacer(modifier = Modifier.width(14.dp))

            // Details Column
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = item.definition.title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )

                    if (isCompleted) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = goldColor.copy(alpha = 0.2f)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Check,
                                    contentDescription = null,
                                    tint = Color(0xFF8B6F20),
                                    modifier = Modifier.size(12.dp)
                                )
                                Spacer(modifier = Modifier.width(3.dp))
                                Text(
                                    text = "U zhbllokua",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF8B6F20)
                                )
                            }
                        }
                    } else if (isInProgress) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)
                        ) {
                            Text(
                                text = "${(item.progressPercentage * 100).toInt()}%",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))

                Text(
                    text = item.definition.description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )

                // Reward Cosmetic Pill if attached
                rewardCosmetic?.let { cosmetic ->
                    Spacer(modifier = Modifier.height(8.dp))
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = if (isCompleted) goldColor.copy(alpha = 0.15f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                        border = BorderStroke(
                            0.5.dp,
                            if (isCompleted) goldColor.copy(alpha = 0.4f) else MaterialTheme.colorScheme.outline.copy(alpha = 0.15f)
                        ),
                        modifier = Modifier
                            .clickable(onClick = onClick)
                            .testTag("reward_pill_${item.definition.id}")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = if (isCompleted) Icons.Default.CardGiftcard else Icons.Default.Lock,
                                contentDescription = null,
                                tint = if (isCompleted) Color(0xFFC59E37) else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Shpërblimi: ${cosmetic.name}",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = if (isCompleted) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            RarityChip(rarity = cosmetic.rarity)

                            if (isRewardEquipped) {
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "• Në përdorim",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }

                // Progress Bar (for non-unlocked items)
                if (!isCompleted) {
                    val remaining = (item.definition.threshold - item.currentProgress).coerceAtLeast(0)
                    Spacer(modifier = Modifier.height(8.dp))
                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "${item.currentProgress} / ${item.definition.threshold}",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (remaining > 0 && item.definition.threshold > 1) {
                                Text(
                                    text = "Edhe $remaining të mbetura",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        val animatedItemProgress by animateFloatAsState(
                            targetValue = item.progressPercentage,
                            animationSpec = tween(durationMillis = 400),
                            label = "item_progress_${item.definition.id}"
                        )
                        LinearProgressIndicator(
                            progress = { animatedItemProgress },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(3.dp)),
                            color = MaterialTheme.colorScheme.primary,
                            trackColor = MaterialTheme.colorScheme.surfaceVariant
                        )
                    }
                }
            }
        }
    }
}
