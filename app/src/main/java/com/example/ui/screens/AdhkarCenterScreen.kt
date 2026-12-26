package com.example.ui.screens

import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.widget.Toast
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.models.AdhkarCategoryInfo
import com.example.data.models.AdhkarSection
import com.example.ui.components.MosqueHeader
import com.example.ui.viewmodels.AdhkarViewModel
import com.example.ui.components.VerificationStatusBadge
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdhkarCenterScreen(
    viewModel: AdhkarViewModel,
    modifier: Modifier = Modifier,
    onBack: () -> Unit = {}
) {
    val context = LocalContext.current
    val clipboardManager = LocalClipboardManager.current
    val scope = rememberCoroutineScope()
    val uiState by viewModel.uiState.collectAsState()

    var showReminderDialog by rememberSaveable { mutableStateOf(false) }
    var activeNoteSectionId by remember { mutableStateOf<String?>(null) }
    var noteInputText by remember { mutableStateOf("") }

    @android.annotation.SuppressLint("MissingPermission")
    fun triggerHaptic(isDone: Boolean = false) {
        try {
            val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val vibratorManager = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager
                vibratorManager.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                context.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                if (isDone) vibrator.vibrate(VibrationEffect.createOneShot(120, VibrationEffect.DEFAULT_AMPLITUDE))
                else vibrator.vibrate(VibrationEffect.createOneShot(35, 80))
            } else {
                @Suppress("DEPRECATION")
                vibrator.vibrate(if (isDone) 120L else 35L)
            }
        } catch (_: Exception) {}
    }

    Scaffold(
        topBar = {
            MosqueHeader(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(95.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 8.dp)
                        .padding(top = 18.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("back_button")) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Prapa",
                            tint = Color.White
                        )
                    }

                    Box(
                        modifier = Modifier.weight(1f),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = "Dhikri dhe Lutjet",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                            Text(
                                text = "🔥 Streaku ditor: ${uiState.dailyStreak} ditë",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White.copy(alpha = 0.85f)
                            )
                        }
                    }

                    IconButton(
                        onClick = { showReminderDialog = true },
                        modifier = Modifier.testTag("reminder_settings_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Notifications,
                            contentDescription = "Përkujtuesit",
                            tint = Color.White
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(MaterialTheme.colorScheme.background)
        ) {
            // Search Bar & Recommended Row
            Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                OutlinedTextField(
                    value = uiState.searchQuery,
                    onValueChange = { viewModel.setSearchQuery(it) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("adhkar_search_input"),
                    placeholder = { Text("Kërko sipas titullit, arabishtes, përkthimit apo temës...") },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = "Kërko") },
                    trailingIcon = {
                        if (uiState.searchQuery.isNotEmpty()) {
                            IconButton(onClick = { viewModel.setSearchQuery("") }) {
                                Icon(Icons.Default.Clear, contentDescription = "Pastro")
                            }
                        }
                    },
                    shape = RoundedCornerShape(16.dp),
                    singleLine = true
                )
            }

            // Categories horizontal bar
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                items(uiState.categories) { cat ->
                    val isSelected = uiState.selectedCategory?.id == cat.id
                    FilterChip(
                        selected = isSelected,
                        onClick = {
                            viewModel.selectCategory(cat.id)
                            triggerHaptic()
                        },
                        label = {
                            Text(
                                text = cat.title,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                            )
                        },
                        leadingIcon = {
                            val icon = when (cat.id) {
                                "morning" -> Icons.Default.WbSunny
                                "evening" -> Icons.Default.NightsStay
                                "after_prayer" -> Icons.Default.Mosque
                                "sleep" -> Icons.Default.Bedtime
                                "travel" -> Icons.Default.DirectionsCar
                                "food" -> Icons.Default.Restaurant
                                "illness" -> Icons.Default.Healing
                                "rain" -> Icons.Default.WaterDrop
                                "quran_duas" -> Icons.Default.MenuBook
                                else -> Icons.Default.AutoAwesome
                            }
                            Icon(icon, contentDescription = cat.title, modifier = Modifier.size(16.dp))
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                        ),
                        modifier = Modifier.testTag("chip_${cat.id}")
                    )
                }
            }

            // Main Content Area
            val currentArticle = uiState.currentArticle
            val filteredSections = remember(currentArticle, uiState.searchQuery) {
                if (currentArticle == null) emptyList()
                else if (uiState.searchQuery.isBlank()) currentArticle.sections
                else {
                    val q = uiState.searchQuery.trim()
                    currentArticle.sections.filter { sec ->
                        sec.title.contains(q, ignoreCase = true) ||
                                sec.arabic.contains(q, ignoreCase = true) ||
                                sec.transliteration.contains(q, ignoreCase = true) ||
                                sec.translation.contains(q, ignoreCase = true) ||
                                sec.meaning.contains(q, ignoreCase = true) ||
                                sec.tags.any { t -> t.contains(q, ignoreCase = true) }
                    }
                }
            }

            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Category Header Banner Card
                item {
                    currentArticle?.let { article ->
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(20.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.25f)
                            ),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.3f))
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = article.title,
                                            style = MaterialTheme.typography.titleLarge,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        Text(
                                            text = article.description,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.padding(top = 4.dp)
                                        )
                                    }

                                    // Circular Progress Ring
                                    Box(
                                        modifier = Modifier
                                            .size(64.dp)
                                            .padding(4.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        CircularProgressIndicator(
                                            progress = { uiState.completionPercentage },
                                            modifier = Modifier.fillMaxSize(),
                                            color = MaterialTheme.colorScheme.primary,
                                            strokeWidth = 5.dp,
                                            trackColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f)
                                        )
                                        Text(
                                            text = "${(uiState.completionPercentage * 100).toInt()}%",
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }

                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = 12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        AssistChip(
                                            onClick = { },
                                            label = { Text("Koha: ~${article.readingTime} min") },
                                            leadingIcon = { Icon(Icons.Default.AccessTime, contentDescription = null, modifier = Modifier.size(14.dp)) }
                                        )
                                        AssistChip(
                                            onClick = { },
                                            label = { Text(article.difficulty) },
                                            leadingIcon = { Icon(Icons.Default.Star, contentDescription = null, modifier = Modifier.size(14.dp)) }
                                        )
                                    }

                                    IconButton(
                                        onClick = {
                                            viewModel.resetAllCounters()
                                            triggerHaptic()
                                        }
                                    ) {
                                        Icon(Icons.Default.Refresh, contentDescription = "Riset të gjitha", tint = MaterialTheme.colorScheme.primary)
                                    }
                                }
                            }
                        }
                    }
                }

                // Random Dua Discovery Card
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.3f)),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.2f))
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                modifier = Modifier.weight(1f),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                                Column {
                                    Text("Zulo një lutje të ditës", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                    val random = uiState.randomDua
                                    if (random != null) {
                                        Text(random.first, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                            }
                            Button(
                                onClick = {
                                    viewModel.getRandomDua()
                                    val randomCat = uiState.randomDua?.second?.id
                                    if (randomCat != null) {
                                        viewModel.selectCategory(randomCat)
                                    }
                                    triggerHaptic()
                                },
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text("Rastësore")
                            }
                        }
                    }
                }

                // Supplication Cards List
                items(filteredSections, key = { it.id }) { section ->
                    val doneCount = uiState.completedSectionCounts[section.id] ?: 0
                    val isCompleted = doneCount >= section.repetitions
                    val isFav = uiState.favorites.contains(section.id)
                    val sectionNote = uiState.notes[section.id] ?: ""

                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("adhkar_item_${section.id}"),
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = if (isCompleted) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.12f)
                            else MaterialTheme.colorScheme.surface
                        ),
                        border = BorderStroke(
                            1.dp,
                            if (isCompleted) MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)
                            else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
                        )
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            // Section Header Row
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = section.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.weight(1f)
                                )

                                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    IconButton(onClick = { viewModel.toggleFavorite(section.id) }) {
                                        Icon(
                                            imageVector = if (isFav) Icons.Default.Star else Icons.Outlined.StarBorder,
                                            contentDescription = "E preferuar",
                                            tint = if (isFav) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }

                                    IconButton(
                                        onClick = {
                                            activeNoteSectionId = section.id
                                            noteInputText = sectionNote
                                        }
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.EditNote,
                                            contentDescription = "Shënime",
                                            tint = if (sectionNote.isNotEmpty()) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }

                                    IconButton(
                                        onClick = {
                                            val shareText = "${section.title}\n\n${section.arabic}\n\n${section.transliteration}\n\n${section.translation}\n\nBurimi: ${section.references.joinToString(", ")}"
                                            val intent = Intent(Intent.ACTION_SEND).apply {
                                                type = "text/plain"
                                                putExtra(Intent.EXTRA_TEXT, shareText)
                                            }
                                            context.startActivity(Intent.createChooser(intent, "Shpërndaj Lutjen"))
                                        }
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.Share,
                                            contentDescription = "Shpërndaj",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }

                            // Arabic Text Display
                            if (section.arabic.isNotEmpty()) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 12.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f))
                                        .padding(14.dp)
                                ) {
                                    Column {
                                        Text(
                                            text = section.arabic,
                                            fontSize = 22.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            textAlign = TextAlign.End,
                                            fontFamily = FontFamily.Serif,
                                            lineHeight = 36.sp,
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                        Row(
                                            modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                                            horizontalArrangement = Arrangement.End
                                        ) {
                                            IconButton(
                                                onClick = {
                                                    clipboardManager.setText(AnnotatedString(section.arabic))
                                                    Toast.makeText(context, "Kopjuar arabishtja", Toast.LENGTH_SHORT).show()
                                                },
                                                modifier = Modifier.size(28.dp)
                                            ) {
                                                Icon(Icons.Default.ContentCopy, contentDescription = "Kopjo", modifier = Modifier.size(16.dp))
                                            }
                                        }
                                    }
                                }
                            }

                            // Transliteration
                            if (section.transliteration.isNotEmpty()) {
                                Text(
                                    text = section.transliteration,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Medium,
                                    color = MaterialTheme.colorScheme.secondary,
                                    modifier = Modifier.padding(bottom = 6.dp)
                                )
                            }

                            // Translation
                            Text(
                                text = section.translation,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(bottom = 8.dp)
                            )

                            // Meaning / Explanation Box
                            if (section.meaning.isNotEmpty()) {
                                Surface(
                                    color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.25f),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)
                                ) {
                                    Text(
                                        text = "Kuptimi: ${section.meaning}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onTertiaryContainer,
                                        modifier = Modifier.padding(10.dp)
                                    )
                                }
                            }

                            // Benefits list
                            if (section.benefits.isNotEmpty()) {
                                Column(modifier = Modifier.padding(vertical = 4.dp)) {
                                    Text("Dobitë & Virtutet:", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                                    section.benefits.forEach { b ->
                                        Text("• $b", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                            }

                            // Hadith & Quran references
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 6.dp),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                section.hadith.forEach { h ->
                                    SuggestionChip(
                                        onClick = { },
                                        label = { Text("${h.source} (${h.authenticity})") },
                                        icon = { Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(12.dp)) }
                                    )
                                    VerificationStatusBadge(status = h.verificationStatus)
                                }
                                section.quran.forEach { q ->
                                    SuggestionChip(
                                        onClick = { },
                                        label = { Text("${q.surah} ${q.verse}") },
                                        icon = { Icon(Icons.Default.MenuBook, contentDescription = null, modifier = Modifier.size(12.dp)) }
                                    )
                                }
                            }

                            // Personal Note badge if saved
                            if (sectionNote.isNotEmpty()) {
                                Surface(
                                    color = MaterialTheme.colorScheme.surfaceVariant,
                                    shape = RoundedCornerShape(8.dp),
                                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(Icons.Default.EditNote, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                                        Text("Shënimi im: $sectionNote", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                            }

                            Divider(modifier = Modifier.padding(vertical = 10.dp), color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

                            // Repetition Interactive Counter Control
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text(
                                        text = "Përsëritje: $doneCount / ${section.repetitions}",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isCompleted) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                    )
                                    if (isCompleted) {
                                        Icon(
                                            imageVector = Icons.Default.CheckCircle,
                                            contentDescription = "Përfunduar",
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }

                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    IconButton(
                                        onClick = {
                                            viewModel.decrementCounter(section.id)
                                            triggerHaptic()
                                        },
                                        enabled = doneCount > 0,
                                        modifier = Modifier.size(36.dp)
                                    ) {
                                        Icon(Icons.Default.Remove, contentDescription = "Zvogëlo")
                                    }

                                    Button(
                                        onClick = {
                                            viewModel.incrementCounter(section.id, section.repetitions)
                                            val isNowCompleted = (doneCount + 1) >= section.repetitions
                                            triggerHaptic(isNowCompleted)
                                        },
                                        shape = RoundedCornerShape(12.dp),
                                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)
                                    ) {
                                        Text("+ 1", fontWeight = FontWeight.Bold)
                                    }

                                    IconButton(
                                        onClick = {
                                            viewModel.resetCounter(section.id)
                                            triggerHaptic()
                                        },
                                        modifier = Modifier.size(36.dp)
                                    ) {
                                        Icon(Icons.Default.Refresh, contentDescription = "Riset", modifier = Modifier.size(16.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Personal Note Dialog
    activeNoteSectionId?.let { sectionId ->
        AlertDialog(
            onDismissRequest = { activeNoteSectionId = null },
            title = { Text("Shënime Personale") },
            text = {
                OutlinedTextField(
                    value = noteInputText,
                    onValueChange = { noteInputText = it },
                    label = { Text("Shkruani shënimet tuaja...") },
                    modifier = Modifier.fillMaxWidth(),
                    minLines = 3
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.saveNote(sectionId, noteInputText)
                        activeNoteSectionId = null
                        triggerHaptic()
                    }
                ) {
                    Text("Ruaj")
                }
            },
            dismissButton = {
                TextButton(onClick = { activeNoteSectionId = null }) {
                    Text("Anulo")
                }
            }
        )
    }

    // Reminders & Notifications Dialog
    if (showReminderDialog) {
        AlertDialog(
            onDismissRequest = { showReminderDialog = false },
            title = { Text("Përkujtuesit e Adhkarit", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("Vendosni përkujtueset ditore për adhkarët kryesorë:", style = MaterialTheme.typography.bodyMedium)

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("🌅 Dhikri i Mëngjesit (06:30)")
                        Switch(
                            checked = uiState.morningReminderEnabled,
                            onCheckedChange = { viewModel.toggleMorningReminder(it) }
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("🌙 Dhikri i Mbrëmjes (17:30)")
                        Switch(
                            checked = uiState.eveningReminderEnabled,
                            onCheckedChange = { viewModel.toggleEveningReminder(it) }
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("😴 Lutjet para Gjumit (22:30)")
                        Switch(
                            checked = uiState.sleepReminderEnabled,
                            onCheckedChange = { viewModel.toggleSleepReminder(it) }
                        )
                    }
                }
            },
            confirmButton = {
                Button(onClick = { showReminderDialog = false }) {
                    Text("Mbyll")
                }
            }
        )
    }
}
