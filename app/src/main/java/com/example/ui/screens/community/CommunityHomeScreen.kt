package com.example.ui.screens.community

import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.components.cosmetics.TakvimiAvatar
import com.example.R
import com.example.data.models.community.*
import com.example.ui.components.TakvimiHeritagePattern
import com.example.ui.components.TakvimiTopAppBar
import com.example.ui.theme.DarkPrimary
import com.example.ui.theme.DarkSecondary
import com.example.ui.viewmodels.CommunityFeedUiState
import com.example.ui.viewmodels.CommunityViewModel
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CommunityHomeScreen(
    viewModel: CommunityViewModel = viewModel(),
    onNavigateBack: () -> Unit,
    onNavigateToQuran: () -> Unit = {},
    onNavigateToHadith: () -> Unit = {},
    onNavigateToPostDetail: (String) -> Unit = {},
    onNavigateToChallengeDetail: (String) -> Unit = {},
    onNavigateToCreateChallenge: () -> Unit = {},
    onNavigateToEventDiscussion: (String) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val selectedTab by viewModel.selectedTabIndex.collectAsStateWithLifecycle()
    val feedState by viewModel.feedState.collectAsStateWithLifecycle()
    val challenges by viewModel.challenges.collectAsStateWithLifecycle()
    val isLoadingMore by viewModel.isLoadingMore.collectAsStateWithLifecycle()
    val hasMorePosts by viewModel.hasMorePosts.collectAsStateWithLifecycle()
    val currentUser by viewModel.currentUser.collectAsStateWithLifecycle()

    val selectedPeriod by viewModel.selectedLeaderboardPeriod.collectAsStateWithLifecycle()
    val selectedCategory by viewModel.selectedLeaderboardCategory.collectAsStateWithLifecycle()
    val leaderboardEntries by viewModel.leaderboardEntries.collectAsStateWithLifecycle()
    val userContribution by viewModel.userContribution.collectAsStateWithLifecycle()
    val globalMilestones by viewModel.globalMilestones.collectAsStateWithLifecycle()
    val privacySettings by viewModel.privacySettings.collectAsStateWithLifecycle()
    val isLoadingLeaderboard by viewModel.isLoadingLeaderboard.collectAsStateWithLifecycle()

    var showReportDialog by remember { mutableStateOf(false) }
    var reportTargetPostId by remember { mutableStateOf<String?>(null) }
    var showGuidelinesDialog by remember { mutableStateOf(false) }
    var showNameDialog by remember { mutableStateOf(false) }
    var showNotificationPrefsDialog by remember { mutableStateOf(false) }

    if (showNotificationPrefsDialog) {
        NotificationPreferencesDialog(
            onDismiss = { showNotificationPrefsDialog = false }
        )
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = onNavigateToCreateChallenge,
                icon = { Icon(Icons.Default.Add, contentDescription = null) },
                text = { Text("Krijo Sfidë Dhikri", fontWeight = FontWeight.Bold) },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.testTag("create_challenge_fab")
            )
        },
        topBar = {
            TakvimiTopAppBar(
                title = stringResource(R.string.community_title),
                navigationIcon = {
                    IconButton(
                        onClick = onNavigateBack,
                        modifier = Modifier.testTag("community_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Kthehu"
                        )
                    }
                },
                actions = {
                    IconButton(
                        onClick = { showNotificationPrefsDialog = true },
                        modifier = Modifier.testTag("community_notifications_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Notifications,
                            contentDescription = "Preferencat e Njoftimeve"
                        )
                    }
                    IconButton(
                        onClick = { showGuidelinesDialog = true },
                        modifier = Modifier.testTag("community_guidelines_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Info,
                            contentDescription = "Udhëzuesi i Komunitetit"
                        )
                    }
                    IconButton(
                        onClick = { showNameDialog = true },
                        modifier = Modifier.testTag("community_profile_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.AccountCircle,
                            contentDescription = "Profili"
                        )
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(MaterialTheme.colorScheme.background)
        ) {
            // Community Tab Row (6 Tabs: Për ty, Sfida, Kurani, Hadithe, Ngjarje, Kontributi)
            val tabs = listOf(
                stringResource(R.string.community_tab_for_you),
                "Sfidat",
                stringResource(R.string.community_tab_quran),
                stringResource(R.string.community_tab_hadith),
                stringResource(R.string.community_tab_events),
                stringResource(R.string.community_tab_leaderboard)
            )

            ScrollableTabRow(
                selectedTabIndex = selectedTab,
                edgePadding = 16.dp,
                containerColor = MaterialTheme.colorScheme.surface,
                contentColor = MaterialTheme.colorScheme.primary,
                divider = {},
                indicator = { tabPositions ->
                    if (selectedTab < tabPositions.size) {
                        TabRowDefaults.SecondaryIndicator(
                            Modifier.tabIndicatorOffset(tabPositions[selectedTab]),
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            ) {
                tabs.forEachIndexed { index, title ->
                    Tab(
                        selected = selectedTab == index,
                        onClick = { viewModel.selectTab(index) },
                        text = {
                            Text(
                                text = title,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = if (selectedTab == index) FontWeight.Bold else FontWeight.Medium
                            )
                        }
                    )
                }
            }

            // Tab Content
            when (selectedTab) {
                1 -> {
                    // Sfidat e Dhikrit Tab
                    DhikrChallengesSection(
                        challenges = challenges,
                        onJoin = { challenge ->
                            viewModel.joinChallenge(challenge.id)
                        },
                        onChallengeClick = { challenge ->
                            onNavigateToChallengeDetail(challenge.id)
                        },
                        onCreateChallenge = onNavigateToCreateChallenge
                    )
                }
                4 -> {
                    // Ngjarje Tab
                    val officialEvents by viewModel.events.collectAsStateWithLifecycle()
                    EventsDiscussionsSection(
                        events = officialEvents,
                        feedState = feedState,
                        onToggleLike = { postId -> viewModel.toggleLike(postId) },
                        onEventClick = { event -> onNavigateToEventDiscussion(event.id) }
                    )
                }
                5 -> {
                    // Kontributi & Renditja e Komunitetit
                    CommunityLeaderboardSection(
                        selectedPeriod = selectedPeriod,
                        selectedCategory = selectedCategory,
                        leaderboardEntries = leaderboardEntries,
                        userContribution = userContribution,
                        globalMilestones = globalMilestones,
                        privacySettings = privacySettings,
                        isLoading = isLoadingLeaderboard,
                        onSelectPeriod = { viewModel.selectLeaderboardPeriod(it) },
                        onSelectCategory = { viewModel.selectLeaderboardCategory(it) },
                        onToggleOptIn = { viewModel.toggleLeaderboardOptIn() },
                        onUpdatePrivacy = { viewModel.updatePrivacySettings(it) }
                    )
                }
                else -> {
                    // Paginated Feed (Për ty, Kurani, Hadithe)
                    CommunityFeedSection(
                        feedState = feedState,
                        isLoadingMore = isLoadingMore,
                        hasMorePosts = hasMorePosts,
                        onLoadMore = { viewModel.loadMorePosts() },
                        onToggleLike = { viewModel.toggleLike(it) },
                        onPostClick = { postId ->
                            val post = (feedState as? CommunityFeedUiState.Success)?.posts?.find { it.id == postId }
                            if (post?.postType == CommunityPostType.DHIKR_CHALLENGE) {
                                onNavigateToChallengeDetail(post.canonicalReferenceId.ifBlank { post.id })
                            } else {
                                onNavigateToPostDetail(postId)
                            }
                        },
                        onReport = { postId ->
                            reportTargetPostId = postId
                            showReportDialog = true
                        },
                        onBlockUser = { authorId ->
                            viewModel.blockUser(authorId)
                        }
                    )
                }
            }
        }
    }

    // Report Dialog
    if (showReportDialog && reportTargetPostId != null) {
        ReportContentDialog(
            onDismiss = {
                showReportDialog = false
                reportTargetPostId = null
            },
            onConfirmReport = { reason, desc ->
                viewModel.reportContent(
                    targetType = ModerationTargetType.POST,
                    targetId = reportTargetPostId ?: "",
                    reason = reason,
                    description = desc
                )
                showReportDialog = false
                reportTargetPostId = null
            }
        )
    }

    // Community Guidelines Dialog
    if (showGuidelinesDialog) {
        CommunityGuidelinesDialog(onDismiss = { showGuidelinesDialog = false })
    }

    // Display Name Dialog
    if (showNameDialog) {
        ChangeNameDialog(
            currentName = currentUser?.displayName ?: "",
            onDismiss = { showNameDialog = false },
            onConfirm = { newName ->
                viewModel.updateDisplayName(newName)
                showNameDialog = false
            }
        )
    }
}

@Composable
fun CommunityFeedSection(
    feedState: CommunityFeedUiState,
    isLoadingMore: Boolean = false,
    hasMorePosts: Boolean = false,
    onLoadMore: () -> Unit = {},
    onToggleLike: (String) -> Unit,
    onPostClick: (String) -> Unit = {},
    onReport: (String) -> Unit,
    onBlockUser: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    when (feedState) {
        is CommunityFeedUiState.Loading -> {
            Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
        }
        is CommunityFeedUiState.Error -> {
            Box(modifier = modifier.fillMaxSize().padding(16.dp), contentAlignment = Alignment.Center) {
                Text(
                    text = feedState.message,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.error
                )
            }
        }
        is CommunityFeedUiState.Success -> {
            if (feedState.posts.isEmpty()) {
                Box(modifier = modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                    Text(
                        text = stringResource(R.string.community_empty_feed),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                val listState = androidx.compose.foundation.lazy.rememberLazyListState()

                // Trigger loadMore when approaching bottom
                val shouldLoadMore = remember {
                    derivedStateOf {
                        val totalItems = listState.layoutInfo.totalItemsCount
                        val lastVisibleItem = listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
                        totalItems > 0 && lastVisibleItem >= totalItems - 3
                    }
                }

                LaunchedEffect(shouldLoadMore.value) {
                    if (shouldLoadMore.value && hasMorePosts && !isLoadingMore) {
                        onLoadMore()
                    }
                }

                LazyColumn(
                    state = listState,
                    modifier = modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(feedState.posts, key = { it.id }) { post ->
                        CommunityPostCard(
                            post = post,
                            onClick = { onPostClick(post.id) },
                            onToggleLike = { onToggleLike(post.id) },
                            onReport = { onReport(post.id) },
                            onBlockAuthor = { onBlockUser(post.authorId) }
                        )
                    }

                    if (isLoadingMore) {
                        item {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 12.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(24.dp),
                                    strokeWidth = 2.dp
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun NgjarjePlaceholderSection(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)),
            border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.15f))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(
                    imageVector = Icons.Default.Event,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(48.dp)
                )
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = "Ngjarjet & Festat Islame",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Diskutimet vëllazërore dhe temat zyrtare rreth ngjarjeve dhe festave islame do të jenë në dispozicion në fazën e ardhshme.",
                    style = MaterialTheme.typography.bodyMedium,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
fun CommunityPostCard(
    post: CommunityPost,
    onClick: () -> Unit = {},
    onToggleLike: () -> Unit,
    onReport: () -> Unit,
    onBlockAuthor: () -> Unit,
    modifier: Modifier = Modifier
) {
    var menuExpanded by remember { mutableStateOf(false) }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("community_post_card_${post.id}"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = androidx.compose.foundation.BorderStroke(
            1.dp,
            MaterialTheme.colorScheme.outline.copy(alpha = 0.12f)
        ),
        onClick = onClick
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            // Author & Header Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    TakvimiAvatar(
                        displayName = post.authorName,
                        avatarUrl = post.authorAvatar,
                        size = 40.dp,
                        modifier = Modifier.testTag("post_author_avatar_${post.id}")
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = post.authorName,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = formatTimestamp(post.createdAt),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                // Type Badge & Menu
                Row(verticalAlignment = Alignment.CenterVertically) {
                    val (badgeText, badgeIcon) = when (post.postType) {
                        CommunityPostType.QURAN_VERSE -> "Kurani" to Icons.AutoMirrored.Filled.MenuBook
                        CommunityPostType.HADITH -> "Hadith" to Icons.Default.FormatQuote
                        CommunityPostType.ISLAMIC_EVENT -> "Ngjarje" to Icons.Default.Event
                        CommunityPostType.DHIKR_CHALLENGE -> "Sfidë" to Icons.Default.Favorite
                    }

                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.6f)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = badgeIcon,
                                contentDescription = null,
                                modifier = Modifier.size(12.dp),
                                tint = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = badgeText,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                        }
                    }

                    Box {
                        IconButton(onClick = { menuExpanded = true }) {
                            Icon(
                                imageVector = Icons.Default.MoreVert,
                                contentDescription = "Opsionet"
                            )
                        }
                        DropdownMenu(
                            expanded = menuExpanded,
                            onDismissRequest = { menuExpanded = false }
                        ) {
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.community_report)) },
                                onClick = {
                                    menuExpanded = false
                                    onReport()
                                },
                                leadingIcon = {
                                    Icon(Icons.Outlined.Report, contentDescription = null)
                                }
                            )
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.community_block_user)) },
                                onClick = {
                                    menuExpanded = false
                                    onBlockAuthor()
                                },
                                leadingIcon = {
                                    Icon(Icons.Outlined.Block, contentDescription = null)
                                }
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Canonical Religious Text Snippet (Distinct Verified Block)
            if (post.canonicalTitle.isNotBlank()) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                    border = androidx.compose.foundation.BorderStroke(
                        1.dp,
                        MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)
                    )
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(
                            text = post.canonicalTitle,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        if (post.canonicalSnippet.isNotBlank()) {
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "« ${post.canonicalSnippet} »",
                                style = MaterialTheme.typography.bodyMedium,
                                fontStyle = androidx.compose.ui.text.font.FontStyle.Italic,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
            }

            // User Reflection
            Text(
                text = post.userReflection,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface
            )

            Spacer(modifier = Modifier.height(14.dp))

            // Actions (Like, Comment, Share)
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Like Button
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { onToggleLike() }
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = if (post.isLikedByCurrentUser) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                        contentDescription = "Pëlqej",
                        tint = if (post.isLikedByCurrentUser) Color.Red else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "${post.likeCount}",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Spacer(modifier = Modifier.width(16.dp))

                // Comment Button
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Outlined.ChatBubbleOutline,
                        contentDescription = "Komente",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "${post.commentCount}",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
fun DhikrChallengesSection(
    challenges: List<DhikrChallenge>,
    onJoin: (DhikrChallenge) -> Unit,
    onChallengeClick: (DhikrChallenge) -> Unit = {},
    onCreateChallenge: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "🤲 Sfida të Dhikrit në Komunitet",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Bashkohuni me besimtarë të tjerë në përkujtimin e vazhdueshëm të Allahut dhe ruajtjen e vazhdimësisë ditore.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                    )
                }
            }
        }

        items(challenges, key = { it.id }) { challenge ->
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = androidx.compose.foundation.BorderStroke(
                    1.dp,
                    MaterialTheme.colorScheme.outline.copy(alpha = 0.12f)
                ),
                onClick = { onChallengeClick(challenge) }
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = challenge.title,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.secondaryContainer
                        ) {
                            Text(
                                text = "${challenge.participantCount} pjesëmarrës",
                                style = MaterialTheme.typography.labelSmall,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                color = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                        }
                    }

                    if (challenge.arabicText.isNotBlank()) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = challenge.arabicText,
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = challenge.description,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Spacer(modifier = Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "🎯 ${challenge.dailyTarget} në ditë · ${challenge.durationDays} ditë",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Button(
                            onClick = { onJoin(challenge) },
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text("Bashkohu")
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun EventsDiscussionsSection(
    events: List<CommunityEvent>,
    feedState: CommunityFeedUiState,
    onToggleLike: (String) -> Unit,
    onEventClick: (CommunityEvent) -> Unit = {},
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text(
                text = "📅 Ngjarjet & Diskutimet Zyrtare",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
        }

        items(events, key = { it.id }) { event ->
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = androidx.compose.foundation.BorderStroke(
                    1.dp,
                    MaterialTheme.colorScheme.outline.copy(alpha = 0.12f)
                ),
                onClick = { onEventClick(event) }
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = event.title,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            if (event.arabicTitle.isNotBlank()) {
                                Text(
                                    text = event.arabicTitle,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.primaryContainer
                        ) {
                            Text(
                                text = event.hijriDateFormatted,
                                style = MaterialTheme.typography.labelSmall,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = event.description,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "💬 ${event.discussionCount} reflektime nga komuniteti",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.secondary
                    )
                }
            }
        }
    }
}

@Composable
fun ReportContentDialog(
    onDismiss: () -> Unit,
    onConfirmReport: (ModerationReason, String) -> Unit
) {
    var selectedReason by remember { mutableStateOf(ModerationReason.SPAM) }
    var descriptionText by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Raporto përmbajtjen") },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "Zgjidhni arsyen pse kjo përmbajtje nuk është e përshtatshme:",
                    style = MaterialTheme.typography.bodyMedium
                )
                Spacer(modifier = Modifier.height(8.dp))
                ModerationReason.values().forEach { reason ->
                    val label = when (reason) {
                        ModerationReason.SPAM -> "Spam ose reklamë"
                        ModerationReason.HARASSMENT -> "Ngacmim ose ofendim"
                        ModerationReason.HATE -> "Gjuhë e urrejtjes"
                        ModerationReason.OFFENSIVE_CONTENT -> "Përmbajtje fyese"
                        ModerationReason.RELIGIOUS_MISINFORMATION -> "Dezinformim fetar"
                        ModerationReason.INAPPROPRIATE_CONTENT -> "E papërshtatshme"
                        ModerationReason.OTHER -> "Tjetër"
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { selectedReason = reason }
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = selectedReason == reason,
                            onClick = { selectedReason = reason }
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(text = label, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirmReport(selectedReason, descriptionText) }
            ) {
                Text("Dërgo Raportin")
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
fun CommunityGuidelinesDialog(onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.community_guidelines_title)) },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "Mirë se vini në Komunitetin e Takvimit!\n\n" +
                            "• Integriteti Fetar: Tekstet e Kuranit dhe Haditheve referencohen në mënyrë kanonike nga baza zyrtare e të dhënave.\n" +
                            "• Reflektime Personale: Ndani përvojat dhe mësimet tuaja shpirtërore me mirësjellje dhe vëllazëri.\n" +
                            "• Respekti: Çdo përmbajtje fyese ose dezinformuese moderohet dhe hiqet menjëherë.",
                    style = MaterialTheme.typography.bodyMedium
                )
            }
        },
        confirmButton = {
            Button(onClick = onDismiss) {
                Text("E kuptova")
            }
        }
    )
}

@Composable
fun ChangeNameDialog(
    currentName: String,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    var nameText by remember { mutableStateOf(currentName) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Emri në Komunitet") },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(
                    value = nameText,
                    onValueChange = { nameText = it },
                    label = { Text("Emri juaj") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (nameText.isNotBlank()) onConfirm(nameText)
                }
            ) {
                Text("Ruaj")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Anulo")
            }
        }
    )
}

private fun formatTimestamp(timestamp: Long): String {
    val diff = System.currentTimeMillis() - timestamp
    return when {
        diff < 60000 -> "Tani"
        diff < 3600000 -> "${diff / 60000}m më parë"
        diff < 86400000 -> "${diff / 3600000}h më parë"
        else -> SimpleDateFormat("dd MMM", Locale("sq")).format(Date(timestamp))
    }
}
