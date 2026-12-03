package com.example.ui.screens.community

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.models.community.*
import com.example.ui.components.ParchmentBackground
import com.example.ui.viewmodels.CommunityViewModel
import java.text.NumberFormat
import java.time.LocalDate
import java.time.format.DateTimeFormatter

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CommunityChallengeDetailScreen(
    challengeId: String,
    viewModel: CommunityViewModel,
    onNavigateBack: () -> Unit,
    onNavigateToCounter: (String) -> Unit
) {
    val context = LocalContext.current
    val challenge by viewModel.currentChallengeDetail.collectAsState()
    val participant by viewModel.currentParticipantState.collectAsState()
    val todayProgress by viewModel.todayProgress.collectAsState()
    val currentUser by viewModel.currentUser.collectAsState()
    val selectedUserProfile by viewModel.selectedUserProfile.collectAsState()

    var showLeaveDialog by remember { mutableStateOf(false) }
    var showReportDialog by remember { mutableStateOf(false) }

    LaunchedEffect(challengeId) {
        viewModel.loadChallengeDetail(challengeId)
    }

    val primaryGreen = Color(0xFF1B5E20)
    val goldAccent = Color(0xFFD4AF37)

    if (showLeaveDialog) {
        AlertDialog(
            onDismissRequest = { showLeaveDialog = false },
            title = { Text("Largohu nga Sfida") },
            text = { Text("A jeni i sigurt që dëshironi të largoheni nga kjo sfidë? Progresi juaj lokal do të ruhet.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showLeaveDialog = false
                        viewModel.leaveChallenge(challengeId) {
                            Toast.makeText(context, "U larguat nga sfida.", Toast.LENGTH_SHORT).show()
                        }
                    }
                ) {
                    Text("Largohu", color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showLeaveDialog = false }) {
                    Text("Anulo")
                }
            }
        )
    }

    ParchmentBackground {
        Scaffold(
            containerColor = Color.Transparent,
            topBar = {
                TopAppBar(
                    title = {
                        Text(
                            text = challenge?.title ?: "Sfida e Dhikrit",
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
                        IconButton(onClick = { showReportDialog = true }) {
                            Icon(
                                Icons.Outlined.Flag,
                                contentDescription = "Raporto Sfidën",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (participant != null) {
                            IconButton(onClick = { showLeaveDialog = true }) {
                                Icon(
                                    Icons.Outlined.ExitToApp,
                                    contentDescription = "Largohu nga sfida",
                                    tint = MaterialTheme.colorScheme.error
                                )
                            }
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.95f)
                    )
                )
            },
            bottomBar = {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    color = MaterialTheme.colorScheme.surface,
                    tonalElevation = 6.dp,
                    shadowElevation = 8.dp
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        if (participant == null) {
                            Button(
                                onClick = {
                                    viewModel.joinChallenge(challengeId, shareProgress = false) {
                                        Toast.makeText(context, "Mirë se erdhët në sfidë!", Toast.LENGTH_SHORT).show()
                                    }
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(52.dp),
                                shape = RoundedCornerShape(16.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = primaryGreen)
                            ) {
                                Icon(Icons.Default.GroupAdd, contentDescription = null)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Bashkohu në Sfidë",
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        } else {
                            Button(
                                onClick = { onNavigateToCounter(challengeId) },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(52.dp),
                                shape = RoundedCornerShape(16.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = primaryGreen)
                            ) {
                                Icon(Icons.Default.TouchApp, contentDescription = null)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Numëro Dhikrin Tani",
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }
        ) { paddingValues ->
            if (challenge == null) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(paddingValues),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = primaryGreen)
                }
            } else {
                val currentChallenge = challenge!!
                val currentDailyCount = todayProgress?.count ?: 0
                val progressRatio = DhikrStreakCalculator.getProgressRatio(currentDailyCount, currentChallenge.dailyTarget)
                val totalTarget = currentChallenge.dailyTarget.toLong() * currentChallenge.durationDays.toLong()
                val totalTargetFormatted = NumberFormat.getIntegerInstance().format(totalTarget)

                // Compute End Date
                val endDateFormatted = try {
                    val start = LocalDate.parse(currentChallenge.startDate)
                    val end = start.plusDays(currentChallenge.durationDays.toLong() - 1)
                    end.format(DateTimeFormatter.ofPattern("dd.MM.yyyy"))
                } catch (e: Exception) {
                    "${currentChallenge.durationDays} ditë nga fillimi"
                }

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(paddingValues)
                        .verticalScroll(rememberScrollState())
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    // Main Challenge Card
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.95f)
                        ),
                        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            // Badge
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = goldAccent.copy(alpha = 0.18f)
                            ) {
                                Text(
                                    text = "🏆 Sfidë ${currentChallenge.durationDays}-Ditore • $totalTargetFormatted Dhikre",
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF8D6E00)
                                )
                            }

                            Spacer(modifier = Modifier.height(14.dp))

                            Text(
                                text = currentChallenge.title,
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.Center
                            )

                            if (currentChallenge.arabicText.isNotBlank()) {
                                Spacer(modifier = Modifier.height(12.dp))
                                Text(
                                    text = currentChallenge.arabicText,
                                    style = MaterialTheme.typography.headlineMedium.copy(
                                        lineHeight = 36.sp
                                    ),
                                    fontWeight = FontWeight.Bold,
                                    color = primaryGreen,
                                    textAlign = TextAlign.Center
                                )
                            }

                            if (currentChallenge.transliteration.isNotBlank()) {
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = currentChallenge.transliteration,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center
                                )
                            }

                            if (currentChallenge.description.isNotBlank()) {
                                Spacer(modifier = Modifier.height(14.dp))
                                Text(
                                    text = currentChallenge.description,
                                    style = MaterialTheme.typography.bodyMedium,
                                    textAlign = TextAlign.Center,
                                    lineHeight = 22.sp,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }

                    // User Daily Progress Card
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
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
                                Text(
                                    text = "Progresi i Sotëm",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "${NumberFormat.getIntegerInstance().format(currentDailyCount)} / ${NumberFormat.getIntegerInstance().format(currentChallenge.dailyTarget)}",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = primaryGreen
                                )
                            }

                            Spacer(modifier = Modifier.height(10.dp))

                            LinearProgressIndicator(
                                progress = { progressRatio },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(10.dp)
                                    .clip(RoundedCornerShape(5.dp)),
                                color = primaryGreen,
                                trackColor = MaterialTheme.colorScheme.surfaceVariant
                            )

                            Spacer(modifier = Modifier.height(8.dp))

                            Text(
                                text = if (progressRatio >= 1f) {
                                    "🎉 Urime! E keni plotësuar synimin ditor për sot!"
                                } else {
                                    "${DhikrStreakCalculator.formatPercentage(currentDailyCount, currentChallenge.dailyTarget)} e përfunduar"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = if (progressRatio >= 1f) primaryGreen else MaterialTheme.colorScheme.onSurfaceVariant,
                                fontWeight = if (progressRatio >= 1f) FontWeight.Bold else FontWeight.Normal
                            )
                        }
                    }

                    // Streak & Stats Row
                    if (participant != null) {
                        val userPart = participant!!
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Card(
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(14.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.9f))
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text("🔥 ${userPart.currentStreak} Ditë", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium, color = Color(0xFFD84315))
                                    Text("Vazhdimësia", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }

                            Card(
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(14.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.9f))
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text("⚡ ${userPart.longestStreak} Ditë", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium, color = goldAccent)
                                    Text("Rekordi", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }

                            Card(
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(14.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.9f))
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(NumberFormat.getIntegerInstance().format(userPart.totalCount), fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium, color = primaryGreen)
                                    Text("Totali Juaj", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }

                    // Key Challenge Stats Grid
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Card(
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(14.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.9f))
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Icon(Icons.Default.Groups, contentDescription = null, tint = primaryGreen, modifier = Modifier.size(24.dp))
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(text = "${currentChallenge.participantCount}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                Text(text = "Pjesëmarrës", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }

                        Card(
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(14.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.9f))
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Icon(Icons.Default.TrackChanges, contentDescription = null, tint = goldAccent, modifier = Modifier.size(24.dp))
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(text = NumberFormat.getIntegerInstance().format(currentChallenge.dailyTarget), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                Text(text = "Synimi Ditor", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }

                        Card(
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(14.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.9f))
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Icon(Icons.Default.CalendarMonth, contentDescription = null, tint = Color(0xFF1565C0), modifier = Modifier.size(24.dp))
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(text = "${currentChallenge.durationDays} Ditë", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                Text(text = "Deri: $endDateFormatted", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }

                    // Privacy Settings Card
                    if (participant != null) {
                        val userPart = participant!!
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.88f))
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Shpërndaj progresin me komunitetin",
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = if (userPart.shareProgressWithCommunity) "Progresi juaj llogaritet në tabelën e përbashkët." else "Progresi juaj mbetet vetëm në pajisjen tuaj (Privat).",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Switch(
                                    checked = userPart.shareProgressWithCommunity,
                                    onCheckedChange = { isChecked ->
                                        viewModel.updateSharingPreference(challengeId, isChecked) {
                                            Toast.makeText(context, "Cilësimi i privatësisë u përditësua.", Toast.LENGTH_SHORT).show()
                                        }
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    // Report Challenge Dialog
    if (showReportDialog) {
        var selectedReason by remember { mutableStateOf(ModerationReason.INAPPROPRIATE_CONTENT) }
        var reportDescription by remember { mutableStateOf("") }

        AlertDialog(
            onDismissRequest = { showReportDialog = false },
            title = {
                Text("Raporto Sfidën", fontWeight = FontWeight.Bold)
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Zgjidhni arsyen pse kjo sfidë nuk është e përshtatshme:",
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
                        viewModel.reportContent(ModerationTargetType.CHALLENGE, challengeId, selectedReason, reportDescription) {
                            Toast.makeText(context, "Raporti për sfidën u dërgua për rishikim. Faleminderit!", Toast.LENGTH_LONG).show()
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
}
