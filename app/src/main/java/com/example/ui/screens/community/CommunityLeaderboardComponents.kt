package com.example.ui.screens.community

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.models.community.*
import com.example.ui.components.cosmetics.TakvimiAvatar
import java.text.NumberFormat
import java.util.Locale

@Composable
fun CommunityLeaderboardSection(
    selectedPeriod: LeaderboardPeriod,
    selectedCategory: LeaderboardCategory,
    leaderboardEntries: List<CommunityLeaderboardEntry>,
    userContribution: CommunityLeaderboardEntry?,
    globalMilestones: List<CommunityMilestone>,
    privacySettings: CommunityPrivacySettings,
    isLoading: Boolean,
    onSelectPeriod: (LeaderboardPeriod) -> Unit,
    onSelectCategory: (LeaderboardCategory) -> Unit,
    onToggleOptIn: () -> Unit,
    onUpdatePrivacy: (CommunityPrivacySettings) -> Unit,
    modifier: Modifier = Modifier
) {
    var showPrivacyDialog by remember { mutableStateOf(false) }
    var selectedMilestoneForDetail by remember { mutableStateOf<CommunityMilestone?>(null) }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("community_leaderboard_section"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // 1. Ethical Quranic Motivation Banner
        item {
            EthicalMotivationBanner(
                onOpenPrivacy = { showPrivacyDialog = true }
            )
        }

        // 2. Global Milestones Header & Carousel
        item {
            GlobalMilestonesSection(
                milestones = globalMilestones,
                onMilestoneClick = { selectedMilestoneForDetail = it }
            )
        }

        // 3. User Contribution Status Card (Sticky prominence)
        item {
            UserContributionCard(
                contribution = userContribution,
                privacySettings = privacySettings,
                onToggleOptIn = onToggleOptIn,
                onOpenPrivacyDialog = { showPrivacyDialog = true }
            )
        }

        // 4. Period & Category Filter Selectors
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Renditja e Kontributeve",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground
                )

                // Period Filter Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    LeaderboardPeriod.values().forEach { period ->
                        val isSelected = period == selectedPeriod
                        FilterChip(
                            selected = isSelected,
                            onClick = { onSelectPeriod(period) },
                            label = { Text(period.displayNameSq, fontSize = 13.sp) },
                            leadingIcon = if (isSelected) {
                                { Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp)) }
                            } else null,
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                            ),
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                // Category Filter Row
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    items(LeaderboardCategory.values()) { category ->
                        val isSelected = category == selectedCategory
                        FilterChip(
                            selected = isSelected,
                            onClick = { onSelectCategory(category) },
                            label = { Text(category.displayNameSq, fontSize = 12.sp) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = Color(0xFFE2C068).copy(alpha = 0.25f),
                                selectedLabelColor = Color(0xFFE2C068)
                            )
                        )
                    }
                }
            }
        }

        // 5. Podium for Top 3 Entries
        if (leaderboardEntries.size >= 3) {
            item {
                LeaderboardPodium(
                    topEntries = leaderboardEntries.take(3)
                )
            }
        }

        // 6. List of entries (Rank 4+)
        val remainingEntries = if (leaderboardEntries.size >= 3) leaderboardEntries.drop(3) else leaderboardEntries
        if (remainingEntries.isNotEmpty()) {
            items(remainingEntries, key = { "${it.userId}_${it.rank}_${it.period.name}_${it.category.name}" }) { entry ->
                LeaderboardRowItem(entry = entry)
            }
        } else if (leaderboardEntries.isEmpty() && !isLoading) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Groups,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(48.dp)
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = "Bëhu i pari që kontribuon!",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Plotësoni namazet, dhikrin apo leximin e Kuranit për të parë përparimin e përbashkët.",
                            style = MaterialTheme.typography.bodySmall,
                            textAlign = TextAlign.Center,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        if (isLoading) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                }
            }
        }
    }

    // Privacy Settings Dialog
    if (showPrivacyDialog) {
        CommunityPrivacyDialog(
            settings = privacySettings,
            onDismiss = { showPrivacyDialog = false },
            onSave = { updated ->
                onUpdatePrivacy(updated)
                showPrivacyDialog = false
            }
        )
    }

    // Milestone Detail Dialog
    selectedMilestoneForDetail?.let { milestone ->
        MilestoneDetailDialog(
            milestone = milestone,
            onDismiss = { selectedMilestoneForDetail = null }
        )
    }
}

@Composable
fun EthicalMotivationBanner(
    onOpenPrivacy: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("leaderboard_ethical_banner"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = Color(0xFF072E34)
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.AutoAwesome,
                        contentDescription = null,
                        tint = Color(0xFFE2C068),
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "Gara në Punë të Mira",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFFE2C068)
                    )
                }
                IconButton(
                    onClick = onOpenPrivacy,
                    modifier = Modifier.size(28.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Shield,
                        contentDescription = "Privatësia",
                        tint = Color.White.copy(alpha = 0.8f),
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            Spacer(Modifier.height(8.dp))
            Text(
                text = "«Andaj, garoni në punë të mira!» — Sure El-Bekare: 148",
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                color = Color.White
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = "Qëllimi i këtij komuniteti është motivimi i ndërsjellë në vepra të mira për hir të Allahut.",
                style = MaterialTheme.typography.bodySmall,
                color = Color.White.copy(alpha = 0.75f)
            )
        }
    }
}

@Composable
fun GlobalMilestonesSection(
    milestones: List<CommunityMilestone>,
    onMilestoneClick: (CommunityMilestone) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.Flag,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "Synimet e Përbashkëta Globale",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            items(milestones, key = { it.id }) { milestone ->
                MilestoneCardItem(
                    milestone = milestone,
                    onClick = { onMilestoneClick(milestone) }
                )
            }
        }
    }
}

@Composable
fun MilestoneCardItem(
    milestone: CommunityMilestone,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val formatter = NumberFormat.getNumberInstance(Locale.GERMANY)
    val formattedCurrent = formatter.format(milestone.currentValue)
    val formattedTarget = formatter.format(milestone.targetValue)

    Card(
        onClick = onClick,
        modifier = modifier
            .width(280.dp)
            .testTag("milestone_card_${milestone.id}"),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
                ) {
                    Text(
                        text = milestone.category.displayNameSq,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }

                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = if (milestone.isCompleted) Color(0xFF4CAF50).copy(alpha = 0.2f) else Color(0xFFE2C068).copy(alpha = 0.2f)
                ) {
                    Text(
                        text = "${String.format("%.1f", milestone.progressPercentage)}%",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (milestone.isCompleted) Color(0xFF4CAF50) else Color(0xFFE2C068),
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            }

            Spacer(Modifier.height(8.dp))
            Text(
                text = milestone.title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Spacer(Modifier.height(10.dp))
            LinearProgressIndicator(
                progress = { milestone.progressPercentage / 100f },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(4.dp)),
                color = Color(0xFFE2C068),
                trackColor = MaterialTheme.colorScheme.surface
            )

            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "$formattedCurrent / $formattedTarget",
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.Group,
                        contentDescription = null,
                        modifier = Modifier.size(14.dp),
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = "${milestone.participantCount}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }
    }
}

@Composable
fun UserContributionCard(
    contribution: CommunityLeaderboardEntry?,
    privacySettings: CommunityPrivacySettings,
    onToggleOptIn: () -> Unit,
    onOpenPrivacyDialog: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("user_contribution_status_card"),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    TakvimiAvatar(
                        frameId = contribution?.avatarFrameId,
                        displayName = contribution?.displayName ?: "Unë",
                        size = 40.dp
                    )
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text(
                            text = contribution?.displayName ?: "Kontributi Yt",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        val statusText = if (privacySettings.optInLeaderboard) "Publik në Renditje" else "Renditje Private (Çaktivizuar)"
                        Text(
                            text = statusText,
                            style = MaterialTheme.typography.bodySmall,
                            color = if (privacySettings.optInLeaderboard) Color(0xFF4CAF50) else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)
                ) {
                    Text(
                        text = "${contribution?.contributionScore ?: 0} pikë",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
            }

            Spacer(Modifier.height(12.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
            Spacer(Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Shfaq kontributin tim në renditje",
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.weight(1f)
                )
                Switch(
                    checked = privacySettings.optInLeaderboard,
                    onCheckedChange = { onToggleOptIn() },
                    modifier = Modifier.testTag("leaderboard_opt_in_toggle")
                )
            }
        }
    }
}

@Composable
fun LeaderboardPodium(
    topEntries: List<CommunityLeaderboardEntry>,
    modifier: Modifier = Modifier
) {
    if (topEntries.size < 3) return

    val first = topEntries[0]
    val second = topEntries[1]
    val third = topEntries[2]

    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("leaderboard_podium"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "🏆 Pjesëmarrësit Kryesorë",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
            Spacer(Modifier.height(14.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.Bottom
            ) {
                // Rank 2 (Silver)
                PodiumColumn(
                    entry = second,
                    rank = 2,
                    podiumColor = Color(0xFFB0BEC5),
                    height = 95.dp
                )

                // Rank 1 (Gold)
                PodiumColumn(
                    entry = first,
                    rank = 1,
                    podiumColor = Color(0xFFE2C068),
                    height = 120.dp
                )

                // Rank 3 (Bronze)
                PodiumColumn(
                    entry = third,
                    rank = 3,
                    podiumColor = Color(0xFFCD7F32),
                    height = 80.dp
                )
            }
        }
    }
}

@Composable
fun PodiumColumn(
    entry: CommunityLeaderboardEntry,
    rank: Int,
    podiumColor: Color,
    height: androidx.compose.ui.unit.Dp,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.width(90.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        if (rank == 1) {
            Icon(
                imageVector = Icons.Default.EmojiEvents,
                contentDescription = "Gold Crown",
                tint = Color(0xFFE2C068),
                modifier = Modifier.size(24.dp)
            )
            Spacer(Modifier.height(2.dp))
        }

        TakvimiAvatar(
            frameId = entry.avatarFrameId,
            displayName = entry.displayName,
            size = if (rank == 1) 48.dp else 40.dp
        )

        Spacer(Modifier.height(4.dp))
        Text(
            text = entry.displayName,
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center
        )

        Text(
            text = "${entry.contributionScore}",
            style = MaterialTheme.typography.labelSmall,
            color = podiumColor,
            fontWeight = FontWeight.Bold
        )

        Spacer(Modifier.height(6.dp))
        Surface(
            shape = RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp),
            color = podiumColor.copy(alpha = 0.25f),
            modifier = Modifier
                .fillMaxWidth()
                .height(height)
                .border(1.dp, podiumColor.copy(alpha = 0.5f), RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp))
        ) {
            Box(contentAlignment = Alignment.Center) {
                Text(
                    text = "#$rank",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = podiumColor
                )
            }
        }
    }
}

@Composable
fun LeaderboardRowItem(
    entry: CommunityLeaderboardEntry,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("leaderboard_item_${entry.rank}"),
        shape = RoundedCornerShape(10.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (entry.isCurrentUser) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f) else MaterialTheme.colorScheme.surfaceVariant
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surface,
                    modifier = Modifier.size(28.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = "${entry.rank}",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                Spacer(Modifier.width(12.dp))
                TakvimiAvatar(
                    frameId = entry.avatarFrameId,
                    displayName = entry.displayName,
                    size = 36.dp
                )

                Spacer(Modifier.width(10.dp))
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = entry.displayName,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = if (entry.isCurrentUser) FontWeight.Bold else FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (entry.isCurrentUser) {
                            Spacer(Modifier.width(6.dp))
                            Surface(
                                shape = RoundedCornerShape(4.dp),
                                color = MaterialTheme.colorScheme.primary
                            ) {
                                Text(
                                    text = "Ti",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onPrimary,
                                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                                )
                            }
                        }
                    }

                    if (entry.activeBadgeId != null) {
                        Text(
                            text = "Besimtar i Përkushtuar",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }

            Text(
                text = "${entry.contributionScore} pikë",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
        }
    }
}

@Composable
fun CommunityPrivacyDialog(
    settings: CommunityPrivacySettings,
    onDismiss: () -> Unit,
    onSave: (CommunityPrivacySettings) -> Unit
) {
    var optIn by remember { mutableStateOf(settings.optInLeaderboard) }
    var showCosmetics by remember { mutableStateOf(settings.showCosmeticsInLeaderboard) }
    var showBadges by remember { mutableStateOf(settings.showBadgesInLeaderboard) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Outlined.Shield, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.width(8.dp))
                Text("Privatësia në Komunitet", fontWeight = FontWeight.Bold)
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Text(
                    text = "Takvimi respekton parimin islam të sinqeritetit (Ihlas). Të dhënat tuaja të detajuara të adhurimit mbeten gjithmonë private në pajisjen tuaj.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                HorizontalDivider()

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Pjesëmarrja në Renditje", fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.bodyMedium)
                        Text("Kur është aktive, emri juaj shfaqet në listën e kontributit.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Switch(
                        checked = optIn,
                        onCheckedChange = { optIn = it },
                        modifier = Modifier.testTag("dialog_opt_in_switch")
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Shfaq Kornizën e Avatarit", fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.bodyMedium)
                        Text("Shfaq kornizën tuaj kozmetike në renditje.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Switch(
                        checked = showCosmetics,
                        onCheckedChange = { showCosmetics = it },
                        enabled = optIn
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Shfaq Medaljet & Arritjet", fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.bodyMedium)
                        Text("Shfaq medaljet tuaja nderuese.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Switch(
                        checked = showBadges,
                        onCheckedChange = { showBadges = it },
                        enabled = optIn
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        CommunityPrivacySettings(
                            optInLeaderboard = optIn,
                            showCosmeticsInLeaderboard = showCosmetics,
                            showBadgesInLeaderboard = showBadges
                        )
                    )
                },
                modifier = Modifier.testTag("dialog_save_privacy_button")
            ) {
                Text("Ruaj Ndryshimet")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Anulo")
            }
        }
    )
}

@Composable
fun MilestoneDetailDialog(
    milestone: CommunityMilestone,
    onDismiss: () -> Unit
) {
    val formatter = NumberFormat.getNumberInstance(Locale.GERMANY)
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(milestone.title, fontWeight = FontWeight.Bold)
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(milestone.description, style = MaterialTheme.typography.bodyMedium)

                Spacer(Modifier.height(4.dp))
                LinearProgressIndicator(
                    progress = { milestone.progressPercentage / 100f },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(10.dp)
                        .clip(RoundedCornerShape(5.dp)),
                    color = Color(0xFFE2C068)
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        "Arritur: ${formatter.format(milestone.currentValue)}",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        "Synimi: ${formatter.format(milestone.targetValue)}",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                Text(
                    "Pjesëmarrës: ${milestone.participantCount} besimtarë",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary
                )

                if (milestone.celebrationMessage.isNotBlank()) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = milestone.celebrationMessage,
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(10.dp),
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = onDismiss) {
                Text("Mbyll")
            }
        }
    )
}
