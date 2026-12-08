package com.example.ui.screens.community

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.models.community.*
import com.example.ui.components.ParchmentBackground
import com.example.ui.components.cosmetics.TakvimiAvatar
import com.example.ui.viewmodels.CommunityViewModel
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CommunityPostDetailScreen(
    postId: String,
    viewModel: CommunityViewModel,
    onNavigateBack: () -> Unit,
    onNavigateToQuranReader: (Int, Int) -> Unit = { _, _ -> },
    onNavigateToHadithDetail: (String) -> Unit = {}
) {
    val context = LocalContext.current
    val post by viewModel.currentPostDetail.collectAsState()
    val comments by viewModel.postComments.collectAsState()
    val isSubmittingComment by viewModel.isSubmittingComment.collectAsState()
    val currentUser by viewModel.currentUser.collectAsState()
    val selectedUserProfile by viewModel.selectedUserProfile.collectAsState()

    var commentInput by remember { mutableStateOf("") }
    var showReportDialog by remember { mutableStateOf(false) }
    var reportTargetCommentId by remember { mutableStateOf<String?>(null) }
    var showBlockDialog by remember { mutableStateOf(false) }
    var blockTargetAuthorId by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(postId) {
        viewModel.loadPostDetail(postId)
    }

    val primaryGreen = Color(0xFF1B5E20)
    val goldAccent = Color(0xFFD4AF37)

    ParchmentBackground {
        Scaffold(
            containerColor = Color.Transparent,
            topBar = {
                TopAppBar(
                    title = {
                        Text(
                            text = post?.canonicalTitle ?: "Diskutim në Komunitet",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    },
                    navigationIcon = {
                        IconButton(onClick = onNavigateBack) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Mbrapa")
                        }
                    },
                    actions = {
                        IconButton(
                            onClick = {
                                reportTargetCommentId = null
                                showReportDialog = true
                            }
                        ) {
                            Icon(
                                Icons.Outlined.Flag,
                                contentDescription = "Raporto Postimin",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.95f)
                    )
                )
            },
            bottomBar = {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .imePadding(),
                    color = MaterialTheme.colorScheme.surface,
                    tonalElevation = 6.dp,
                    shadowElevation = 8.dp
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = commentInput,
                            onValueChange = { commentInput = it },
                            placeholder = { Text("Shkruani mendimin tuaj me edukatë...", fontSize = 13.sp) },
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp, max = 120.dp),
                            shape = RoundedCornerShape(24.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = primaryGreen,
                                unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant
                            ),
                            maxLines = 4
                        )

                        FilledIconButton(
                            onClick = {
                                if (commentInput.isNotBlank()) {
                                    val textToSend = commentInput
                                    commentInput = ""
                                    viewModel.addComment(postId, textToSend) {
                                        Toast.makeText(context, "Komenti u dërgua!", Toast.LENGTH_SHORT).show()
                                    }
                                }
                            },
                            enabled = commentInput.isNotBlank() && !isSubmittingComment,
                            colors = IconButtonDefaults.filledIconButtonColors(
                                containerColor = primaryGreen,
                                contentColor = Color.White
                            )
                        ) {
                            if (isSubmittingComment) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    color = Color.White,
                                    strokeWidth = 2.dp
                                )
                            } else {
                                Icon(Icons.Default.Send, contentDescription = "Dërgo Komentin")
                            }
                        }
                    }
                }
            }
        ) { paddingValues ->
            if (post == null) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(paddingValues),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = primaryGreen)
                }
            } else {
                val currentPost = post!!
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(paddingValues)
                        .padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    contentPadding = PaddingValues(top = 12.dp, bottom = 24.dp)
                ) {
                    // Post Card Item
                    item {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.95f)
                            ),
                            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp)
                            ) {
                                // Author Header
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    TakvimiAvatar(
                                        displayName = currentPost.authorName,
                                        avatarUrl = currentPost.authorAvatar,
                                        size = 42.dp,
                                        modifier = Modifier.testTag("post_detail_author_avatar")
                                    )
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = currentPost.authorName,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = formatRelativeTime(currentPost.createdAt),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }

                                    // Type Tag
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = when (currentPost.postType) {
                                            CommunityPostType.QURAN_VERSE -> primaryGreen.copy(alpha = 0.12f)
                                            CommunityPostType.HADITH -> goldAccent.copy(alpha = 0.18f)
                                            CommunityPostType.ISLAMIC_EVENT -> Color(0xFF1565C0).copy(alpha = 0.12f)
                                            CommunityPostType.DHIKR_CHALLENGE -> Color(0xFF6A1B9A).copy(alpha = 0.12f)
                                        }
                                    ) {
                                        Text(
                                            text = when (currentPost.postType) {
                                                CommunityPostType.QURAN_VERSE -> "Kuran"
                                                CommunityPostType.HADITH -> "Hadith"
                                                CommunityPostType.ISLAMIC_EVENT -> "Ngjarje"
                                                CommunityPostType.DHIKR_CHALLENGE -> "Sfidë Dhikri"
                                            },
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = when (currentPost.postType) {
                                                CommunityPostType.QURAN_VERSE -> primaryGreen
                                                CommunityPostType.HADITH -> Color(0xFF8D6E00)
                                                CommunityPostType.ISLAMIC_EVENT -> Color(0xFF1565C0)
                                                CommunityPostType.DHIKR_CHALLENGE -> Color(0xFF6A1B9A)
                                            }
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.height(14.dp))

                                // Canonical Scripture Card
                                if (currentPost.canonicalTitle.isNotBlank()) {
                                    Surface(
                                        modifier = Modifier.fillMaxWidth(),
                                        shape = RoundedCornerShape(12.dp),
                                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                                        border = androidx.compose.foundation.BorderStroke(
                                            1.dp,
                                            when (currentPost.postType) {
                                                CommunityPostType.QURAN_VERSE -> primaryGreen.copy(alpha = 0.4f)
                                                CommunityPostType.HADITH -> goldAccent.copy(alpha = 0.5f)
                                                else -> MaterialTheme.colorScheme.outlineVariant
                                            }
                                        )
                                    ) {
                                        Column(modifier = Modifier.padding(12.dp)) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                Icon(
                                                    Icons.Default.Verified,
                                                    contentDescription = null,
                                                    tint = when (currentPost.postType) {
                                                        CommunityPostType.QURAN_VERSE -> primaryGreen
                                                        CommunityPostType.HADITH -> goldAccent
                                                        else -> MaterialTheme.colorScheme.primary
                                                    },
                                                    modifier = Modifier.size(16.dp)
                                                )
                                                Text(
                                                    text = currentPost.canonicalTitle,
                                                    style = MaterialTheme.typography.labelMedium,
                                                    fontWeight = FontWeight.Bold,
                                                    color = when (currentPost.postType) {
                                                        CommunityPostType.QURAN_VERSE -> primaryGreen
                                                        CommunityPostType.HADITH -> Color(0xFF8D6E00)
                                                        else -> MaterialTheme.colorScheme.primary
                                                    }
                                                )
                                            }

                                            if (currentPost.canonicalSnippet.isNotBlank()) {
                                                Spacer(modifier = Modifier.height(6.dp))
                                                Text(
                                                    text = currentPost.canonicalSnippet,
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    lineHeight = 22.sp,
                                                    color = MaterialTheme.colorScheme.onSurface
                                                )
                                            }

                                            // Canonical Navigation Button
                                            when (currentPost.postType) {
                                                CommunityPostType.QURAN_VERSE -> {
                                                    val parts = currentPost.canonicalReferenceId.split(":")
                                                    val surah = parts.getOrNull(0)?.toIntOrNull() ?: 1
                                                    val verse = parts.getOrNull(1)?.toIntOrNull() ?: 1
                                                    Spacer(modifier = Modifier.height(8.dp))
                                                    TextButton(
                                                        onClick = { onNavigateToQuranReader(surah, verse) },
                                                        colors = ButtonDefaults.textButtonColors(contentColor = primaryGreen),
                                                        contentPadding = PaddingValues(horizontal = 4.dp, vertical = 2.dp)
                                                    ) {
                                                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null, modifier = Modifier.size(14.dp))
                                                        Spacer(modifier = Modifier.width(4.dp))
                                                        Text("Lexo ajetin në Kur'an", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                                    }
                                                }
                                                CommunityPostType.HADITH -> {
                                                    if (currentPost.canonicalReferenceId.isNotBlank()) {
                                                        Spacer(modifier = Modifier.height(8.dp))
                                                        TextButton(
                                                            onClick = { onNavigateToHadithDetail(currentPost.canonicalReferenceId) },
                                                            colors = ButtonDefaults.textButtonColors(contentColor = Color(0xFF8D6E00)),
                                                            contentPadding = PaddingValues(horizontal = 4.dp, vertical = 2.dp)
                                                        ) {
                                                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null, modifier = Modifier.size(14.dp))
                                                            Spacer(modifier = Modifier.width(4.dp))
                                                            Text("Lexo hadithin e plotë", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                                        }
                                                    }
                                                }
                                                else -> {}
                                            }
                                        }
                                    }
                                }

                                // User Personal Reflection
                                if (currentPost.userReflection.isNotBlank()) {
                                    Spacer(modifier = Modifier.height(14.dp))
                                    Text(
                                        text = "Reflektimi:",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = currentPost.userReflection,
                                        style = MaterialTheme.typography.bodyLarge,
                                        lineHeight = 24.sp,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }

                                Spacer(modifier = Modifier.height(16.dp))
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                                Spacer(modifier = Modifier.height(8.dp))

                                // Action Controls Row
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    TextButton(
                                        onClick = { viewModel.toggleLike(currentPost.id) }
                                    ) {
                                        Icon(
                                            imageVector = if (currentPost.isLikedByCurrentUser) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                                            contentDescription = "Pëlqe",
                                            tint = if (currentPost.isLikedByCurrentUser) Color.Red else MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = "${currentPost.likeCount} Pëlqime",
                                            color = if (currentPost.isLikedByCurrentUser) Color.Red else MaterialTheme.colorScheme.onSurfaceVariant,
                                            fontWeight = if (currentPost.isLikedByCurrentUser) FontWeight.Bold else FontWeight.Normal
                                        )
                                    }

                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(
                                            Icons.Outlined.ChatBubbleOutline,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Text(
                                            text = "${comments.size} Komente",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Comments Header
                    item {
                        Text(
                            text = "Diskutimi & Komentet (${comments.size})",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(top = 8.dp, bottom = 4.dp)
                        )
                    }

                    if (comments.isEmpty()) {
                        item {
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.7f)
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(24.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Icon(
                                        Icons.Outlined.Chat,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                                        modifier = Modifier.size(36.dp)
                                    )
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Text(
                                        text = "Ende nuk ka komente.",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = "Bëhu i pari që ndan një mendim apo lutje!",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                                    )
                                }
                            }
                        }
                    } else {
                        items(comments, key = { it.id }) { comment ->
                            var commentMenuExpanded by remember { mutableStateOf(false) }
                            val isOwnComment = currentUser != null && (currentUser?.uid == comment.authorId || comment.authorId == "local_anonymous_user")

                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(12.dp),
                                colors = CardDefaults.cardColors(
                                    containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f)
                                )
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(12.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            TakvimiAvatar(
                                                displayName = comment.authorName,
                                                avatarUrl = comment.authorAvatar,
                                                size = 32.dp,
                                                modifier = Modifier.testTag("comment_author_avatar_${comment.id}")
                                            )
                                            Column {
                                                Text(
                                                    text = comment.authorName,
                                                    style = MaterialTheme.typography.labelLarge,
                                                    fontWeight = FontWeight.Bold
                                                )
                                                Text(
                                                    text = formatRelativeTime(comment.createdAt),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }

                                        Box {
                                            IconButton(
                                                onClick = { commentMenuExpanded = true },
                                                modifier = Modifier.size(24.dp)
                                            ) {
                                                Icon(
                                                    Icons.Outlined.MoreVert,
                                                    contentDescription = "Opsione",
                                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            }
                                            DropdownMenu(
                                                expanded = commentMenuExpanded,
                                                onDismissRequest = { commentMenuExpanded = false }
                                            ) {
                                                DropdownMenuItem(
                                                    text = { Text("Shih Profilin") },
                                                    onClick = {
                                                        commentMenuExpanded = false
                                                        viewModel.showUserProfileById(comment.authorId, comment.authorName, comment.authorAvatar)
                                                    },
                                                    leadingIcon = { Icon(Icons.Default.Person, contentDescription = null) }
                                                )
                                                if (isOwnComment) {
                                                    DropdownMenuItem(
                                                        text = { Text("Fshi Komentin") },
                                                        onClick = {
                                                            commentMenuExpanded = false
                                                            viewModel.deleteComment(postId, comment.id) {
                                                                Toast.makeText(context, "Komenti u fshi.", Toast.LENGTH_SHORT).show()
                                                            }
                                                        },
                                                        leadingIcon = { Icon(Icons.Outlined.Delete, contentDescription = null, tint = MaterialTheme.colorScheme.error) }
                                                    )
                                                } else {
                                                    DropdownMenuItem(
                                                        text = { Text("Raporto Komentin") },
                                                        onClick = {
                                                            commentMenuExpanded = false
                                                            reportTargetCommentId = comment.id
                                                            showReportDialog = true
                                                        },
                                                        leadingIcon = { Icon(Icons.Outlined.Flag, contentDescription = null) }
                                                    )
                                                    DropdownMenuItem(
                                                        text = { Text("Blloko Autorin") },
                                                        onClick = {
                                                            commentMenuExpanded = false
                                                            viewModel.blockUser(comment.authorId) {
                                                                Toast.makeText(context, "Përdoruesi u bllokua.", Toast.LENGTH_SHORT).show()
                                                            }
                                                        },
                                                        leadingIcon = { Icon(Icons.Outlined.Block, contentDescription = null, tint = MaterialTheme.colorScheme.error) }
                                                    )
                                                }
                                            }
                                        }
                                    }

                                    Spacer(modifier = Modifier.height(8.dp))
                                    Text(
                                        text = comment.text,
                                        style = MaterialTheme.typography.bodyMedium,
                                        lineHeight = 20.sp,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // User Profile Dialog
    selectedUserProfile?.let { userProfile ->
        CommunityUserProfileDialog(
            user = userProfile,
            currentUser = currentUser,
            onDismiss = { viewModel.clearUserProfile() },
            onBlockUser = { uid ->
                viewModel.blockUser(uid) {
                    Toast.makeText(context, "Përdoruesi u bllokua.", Toast.LENGTH_SHORT).show()
                }
            },
            onReportUser = { uid ->
                viewModel.reportContent(ModerationTargetType.USER, uid, ModerationReason.HARASSMENT, "Raportim përdoruesi") {
                    Toast.makeText(context, "Raporti u dërgua. Faleminderit!", Toast.LENGTH_SHORT).show()
                }
            },
            onUpdateDisplayName = { newName ->
                viewModel.updateDisplayName(newName) {
                    Toast.makeText(context, "Emri u përditësua me sukses.", Toast.LENGTH_SHORT).show()
                }
            }
        )
    }

    // Report Dialog
    if (showReportDialog) {
        var selectedReason by remember { mutableStateOf(ModerationReason.INAPPROPRIATE_CONTENT) }
        var reportDescription by remember { mutableStateOf("") }

        AlertDialog(
            onDismissRequest = { showReportDialog = false },
            title = {
                Text("Raporto Përmbajtjen", fontWeight = FontWeight.Bold)
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Zgjidhni arsyen pse kjo përmbajtje nuk është e përshtatshme për komunitetin:",
                        style = MaterialTheme.typography.bodySmall
                    )
                    listOf(
                        ModerationReason.INAPPROPRIATE_CONTENT to "Përmbajtje e papërshtatshme",
                        ModerationReason.RELIGIOUS_MISINFORMATION to "Tekst fetar i pasaktë / Dezinformim",
                        ModerationReason.SPAM to "Spam ose reklamim",
                        ModerationReason.HARASSMENT to "Ngacmim ose ofendim",
                        ModerationReason.OTHER to "Arsye tjetër"
                    ).forEach { (reason, label) ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            RadioButton(
                                selected = selectedReason == reason,
                                onClick = { selectedReason = reason }
                            )
                            Text(label, style = MaterialTheme.typography.bodyMedium)
                        }
                    }

                    OutlinedTextField(
                        value = reportDescription,
                        onValueChange = { reportDescription = it },
                        placeholder = { Text("Përshkrim shtesë (opsionale)") },
                        modifier = Modifier.fillMaxWidth(),
                        maxLines = 3
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val targetType = if (reportTargetCommentId != null) ModerationTargetType.COMMENT else ModerationTargetType.POST
                        val targetId = reportTargetCommentId ?: postId
                        viewModel.reportContent(targetType, targetId, selectedReason, reportDescription) {
                            Toast.makeText(context, "Raporti u dërgua për rishikim. Faleminderit!", Toast.LENGTH_LONG).show()
                        }
                        showReportDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = primaryGreen)
                ) {
                    Text("Dërgo Raportin")
                }
            },
            dismissButton = {
                TextButton(onClick = { showReportDialog = false }) {
                    Text("Anulo")
                }
            }
        )
    }
}

private fun formatRelativeTime(timestamp: Long): String {
    val now = System.currentTimeMillis()
    val diff = now - timestamp
    val seconds = diff / 1000
    val minutes = seconds / 60
    val hours = minutes / 60
    val days = hours / 24

    return when {
        minutes < 1 -> "Sapo"
        minutes < 60 -> "$minutes min më parë"
        hours < 24 -> "$hours orë më parë"
        days < 7 -> "$days ditë më parë"
        else -> SimpleDateFormat("d MMM yyyy", Locale("sq", "AL")).format(Date(timestamp))
    }
}
