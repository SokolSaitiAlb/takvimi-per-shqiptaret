package com.example.ui.screens.cosmetics

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Wallpaper
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.models.cosmetics.CosmeticItem
import com.example.data.models.cosmetics.CosmeticOwnershipState
import com.example.data.models.cosmetics.CosmeticType
import com.example.ui.components.cosmetics.AvatarFrameCard
import com.example.ui.components.cosmetics.ProfileBackgroundCard
import com.example.ui.components.cosmetics.ProfileLivePreviewBanner
import com.example.ui.viewmodels.CosmeticCollectionViewModel
import com.example.ui.viewmodels.OnboardingViewModel

enum class CosmeticCatalogTab(val title: String, val type: CosmeticType?) {
    ALL("Të Gjitha", null),
    AVATAR_FRAMES("Kornizat", CosmeticType.AVATAR_FRAME),
    PROFILE_BACKGROUNDS("Sfondet", CosmeticType.PROFILE_BACKGROUND)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CosmeticCatalogScreen(
    cosmeticViewModel: CosmeticCollectionViewModel,
    onboardingViewModel: OnboardingViewModel,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val uiState by cosmeticViewModel.uiState.collectAsState()
    val onboardingState by onboardingViewModel.uiState.collectAsState()
    val userDisplayName = onboardingState.userProfileState.name.ifBlank { "Besimtar" }

    var selectedTab by remember { mutableStateOf(CosmeticCatalogTab.ALL) }
    val snackbarHostState = remember { SnackbarHostState() }

    // Show error snackbar if error occurs
    LaunchedEffect(uiState.errorMessage) {
        uiState.errorMessage?.let { error ->
            snackbarHostState.showSnackbar(
                message = error,
                duration = SnackbarDuration.Short
            )
            cosmeticViewModel.clearError()
        }
    }

    val filteredItems = remember(uiState.catalog, selectedTab) {
        val tabType = selectedTab.type
        if (tabType == null) {
            // Show avatar frames and profile backgrounds in catalog
            uiState.catalog.filter { 
                it.type == CosmeticType.AVATAR_FRAME || it.type == CosmeticType.PROFILE_BACKGROUND 
            }
        } else {
            uiState.catalog.filter { it.type == tabType }
        }
    }

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .testTag("cosmetic_catalog_screen"),
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "Personalizo Profilin",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("cosmetic_catalog_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Kthehu"
                        )
                    }
                },
                actions = {
                    IconButton(
                        onClick = { cosmeticViewModel.loadCatalogAndUserData() },
                        modifier = Modifier.testTag("cosmetic_catalog_refresh_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = "Rifresko"
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
        }
    ) { padding ->
        LazyVerticalGrid(
            columns = GridCells.Adaptive(minSize = 160.dp),
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 16.dp),
            contentPadding = PaddingValues(top = 12.dp, bottom = 32.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // 1. Live Composite Header Banner Preview
            item(span = { GridItemSpan(maxLineSpan) }) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    ProfileLivePreviewBanner(
                        backgroundId = uiState.equipped.activeProfileBackgroundId,
                        frameId = uiState.equipped.activeAvatarFrameId,
                        displayName = userDisplayName
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                }
            }

            // 2. Filter Tabs (All, Kornizat e Avatarit, Sfondet e Profilit)
            item(span = { GridItemSpan(maxLineSpan) }) {
                PrimaryTabRow(
                    selectedTabIndex = selectedTab.ordinal,
                    containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .padding(bottom = 8.dp)
                ) {
                    CosmeticCatalogTab.values().forEach { tab ->
                        Tab(
                            selected = selectedTab == tab,
                            onClick = {
                                selectedTab = tab
                                cosmeticViewModel.filterByType(tab.type)
                            },
                            text = {
                                Text(
                                    text = tab.title,
                                    fontWeight = if (selectedTab == tab) FontWeight.Bold else FontWeight.Normal,
                                    fontSize = 13.sp
                                )
                            },
                            modifier = Modifier.testTag("catalog_tab_${tab.name.lowercase()}")
                        )
                    }
                }
            }

            // 3. Section Title & Item count
            item(span = { GridItemSpan(maxLineSpan) }) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = when (selectedTab) {
                            CosmeticCatalogTab.ALL -> "Koleksioni i Plotë"
                            CosmeticCatalogTab.AVATAR_FRAMES -> "Kornizat e Avatarit"
                            CosmeticCatalogTab.PROFILE_BACKGROUNDS -> "Sfondet e Profilit"
                        },
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )

                    Text(
                        text = "${filteredItems.size} artikuj",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // 4. Loading indicator or Empty State
            if (uiState.isLoading && filteredItems.isEmpty()) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(180.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(36.dp))
                    }
                }
            } else if (filteredItems.isEmpty()) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 24.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
                        )
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                imageVector = Icons.Default.Info,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(32.dp)
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "Nuk u gjetën artikuj në këtë kategori.",
                                style = MaterialTheme.typography.bodyMedium,
                                textAlign = TextAlign.Center,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            // 5. Cosmetic Cards Grid
            items(
                items = filteredItems,
                key = { it.id }
            ) { item ->
                val ownershipState = cosmeticViewModel.getOwnershipState(item.id)

                when (item.type) {
                    CosmeticType.AVATAR_FRAME -> {
                        AvatarFrameCard(
                            item = item,
                            ownershipState = ownershipState,
                            onEquip = { cosmeticViewModel.equipCosmetic(item.id) },
                            onUnequip = { cosmeticViewModel.unequipCosmetic(item.id) }
                        )
                    }
                    CosmeticType.PROFILE_BACKGROUND -> {
                        ProfileBackgroundCard(
                            item = item,
                            ownershipState = ownershipState,
                            onEquip = { cosmeticViewModel.equipCosmetic(item.id) },
                            onUnequip = { cosmeticViewModel.unequipCosmetic(item.id) }
                        )
                    }
                    else -> {
                        // Fallback for other items
                        AvatarFrameCard(
                            item = item,
                            ownershipState = ownershipState,
                            onEquip = { cosmeticViewModel.equipCosmetic(item.id) },
                            onUnequip = { cosmeticViewModel.unequipCosmetic(item.id) }
                        )
                    }
                }
            }
        }
    }
}
