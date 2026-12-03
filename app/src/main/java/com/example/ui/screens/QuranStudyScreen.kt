package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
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
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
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
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.models.LinguisticNote
import com.example.data.models.RelatedHadith
import com.example.data.models.RelatedVerse
import com.example.data.models.SurahHistoricalContext
import com.example.ui.components.MosqueHeader
import com.example.ui.theme.Shapes
import com.example.ui.viewmodels.AppViewModel
import com.example.ui.viewmodels.QuranStudyViewModel

// Highlight colors palette
private val HighlightColors = listOf(
    Color(0xFFFFFDCC) to "#FFFFFDCC", // Soft Yellow
    Color(0xFFE8F5E9) to "#FFE8F5E9", // Mint Green
    Color(0xFFE3F2FD) to "#FFE3F2FD", // Light Blue
    Color(0xFFFCE4EC) to "#FFFCE4EC", // Soft Pink
    Color(0xFFF3E5F5) to "#FFF3E5F5"  // Soft Purple
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuranStudyScreen(
    surahNumber: Int,
    verseNumber: Int = 1,
    appViewModel: AppViewModel,
    onNavigateBack: () -> Unit,
    onNavigateToVerse: (Int, Int) -> Unit = { _, _ -> },
    onNavigateToWordLearning: (Int, Int) -> Unit = { _, _ -> },
    modifier: Modifier = Modifier,
    viewModel: QuranStudyViewModel = viewModel()
) {
    val context = LocalContext.current
    val uiState by viewModel.uiState.collectAsState()

    LaunchedEffect(surahNumber, verseNumber) {
        viewModel.loadStudySession(surahNumber, verseNumber)
    }

    var showNoteDialog by remember { mutableStateOf(false) }
    var noteInputText by remember { mutableStateOf("") }
    var showColorPicker by remember { mutableStateOf(false) }
    var showAyahJumpDialog by remember { mutableStateOf(false) }

    val surahMeta = uiState.surahMeta
    val tafsir = uiState.tafsirDetail
    val ayah = uiState.currentAyah

    val highlightedBgColor = remember(uiState.highlightColor) {
        uiState.highlightColor?.let { colorStr ->
            try {
                Color(android.graphics.Color.parseColor(colorStr))
            } catch (_: Exception) {
                null
            }
        }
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
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = onNavigateBack,
                        modifier = Modifier.testTag("study_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Kthehu",
                            tint = Color.White
                        )
                    }

                    Column(
                        modifier = Modifier.weight(1f),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "Modi i Studimit (Tefsir)",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White.copy(alpha = 0.9f)
                        )
                        Text(
                            text = "${surahMeta?.albanianName ?: "Sure $surahNumber"} • Ajeti ${uiState.verseNumber}/${uiState.totalVersesInSurah}",
                            fontSize = 11.sp,
                            color = Color.White.copy(alpha = 0.8f)
                        )
                    }

                    IconButton(
                        onClick = { onNavigateToWordLearning(surahNumber, uiState.verseNumber) },
                        modifier = Modifier.testTag("study_word_learning_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Translate,
                            contentDescription = "Mësimi Fjalë-për-Fjalë",
                            tint = Color(0xFF81C784)
                        )
                    }

                    IconButton(
                        onClick = { viewModel.toggleBookmark() },
                        modifier = Modifier.testTag("study_bookmark_button")
                    ) {
                        Icon(
                            imageVector = if (uiState.isBookmarked) Icons.Filled.Bookmark else Icons.Outlined.BookmarkBorder,
                            contentDescription = "Ruaj Studimin",
                            tint = if (uiState.isBookmarked) Color(0xFFFFD700) else Color.White
                        )
                    }
                }
            }
        },
        bottomBar = {
            // Bottom navigation bar for previous / next verse in study mode
            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.95f),
                tonalElevation = 6.dp
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(
                        onClick = { viewModel.previousAyah() },
                        enabled = uiState.verseNumber > 1,
                        modifier = Modifier.testTag("study_prev_verse")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Ajeti Mëparshëm", modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Mëparshëm", fontSize = 12.sp)
                    }

                    Surface(
                        onClick = { showAyahJumpDialog = true },
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier.testTag("study_jump_verse")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Ajeti ${uiState.verseNumber} / ${uiState.totalVersesInSurah}",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            Icon(Icons.Default.ArrowDropDown, contentDescription = null, modifier = Modifier.size(18.dp))
                        }
                    }

                    Button(
                        onClick = { viewModel.nextAyah() },
                        enabled = uiState.verseNumber < uiState.totalVersesInSurah,
                        modifier = Modifier.testTag("study_next_verse")
                    ) {
                        Text("Tjetri", fontSize = 12.sp)
                        Spacer(modifier = Modifier.width(4.dp))
                        Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = "Ajeti Tjetër", modifier = Modifier.size(16.dp))
                    }
                }
            }
        },
        modifier = modifier
    ) { paddingValues ->
        if (uiState.isLoading) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator()
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
                contentPadding = PaddingValues(top = 12.dp, bottom = 24.dp)
            ) {
                // 1. Hero Surah Header Card
                item {
                    SurahStudyHeroHeader(
                        surahMeta = surahMeta,
                        context = uiState.historicalContext,
                        verseNumber = uiState.verseNumber
                    )
                }

                // 2. Ayah Card (Arabic + Translation + Transliteration + Actions)
                item {
                    AyahStudyCard(
                        ayah = ayah,
                        transliteration = tafsir?.transliteration ?: "",
                        highlightedBgColor = highlightedBgColor,
                        userNote = uiState.userNote,
                        onOpenNote = {
                            noteInputText = uiState.userNote?.noteText ?: ""
                            showNoteDialog = true
                        },
                        onToggleColorPicker = { showColorPicker = !showColorPicker },
                        onCopy = {
                            val copyText = "${ayah?.arabic ?: ""}\n\n\"${ayah?.translationSq ?: ""}\"\n— Sure ${surahMeta?.albanianName}, Ajeti ${uiState.verseNumber}"
                            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                            clipboard.setPrimaryClip(ClipData.newPlainText("Ayah Text", copyText))
                            Toast.makeText(context, "Ajeti u kopjua!", Toast.LENGTH_SHORT).show()
                        },
                        onShare = {
                            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_TEXT, "${ayah?.arabic ?: ""}\n\n\"${ayah?.translationSq ?: ""}\"\n— Sure ${surahMeta?.albanianName}, Ajeti ${uiState.verseNumber}")
                            }
                            context.startActivity(Intent.createChooser(shareIntent, "Shpërndaj Ajetin"))
                        }
                    )
                }

                // Inline Color Picker
                if (showColorPicker) {
                    item {
                        HighlightColorPickerCard(
                            selectedColorHex = uiState.highlightColor,
                            onColorSelected = { hex ->
                                viewModel.setHighlightColor(hex)
                                showColorPicker = false
                            }
                        )
                    }
                }

                // Display User Note Card if exists
                if (uiState.userNote != null) {
                    item {
                        UserNoteCard(
                            note = uiState.userNote!!,
                            onEdit = {
                                noteInputText = uiState.userNote?.noteText ?: ""
                                showNoteDialog = true
                            },
                            onDelete = { viewModel.saveUserNote("") }
                        )
                    }
                }

                // 3. Expandable Card: 📖 Tafsir
                item {
                    ExpandableStudyCard(
                        title = "📖 Tefsiri i Ajetit (Ibn Kethir & As-Sa'di)",
                        isExpanded = uiState.expandedCards["tafsir"] ?: true,
                        onToggle = { viewModel.toggleCardExpanded("tafsir") }
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            // Summary badge
                            if (tafsir?.summary?.isNotBlank() == true) {
                                Surface(
                                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
                                    shape = RoundedCornerShape(8.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = "💡 ${tafsir.summary}",
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.padding(10.dp)
                                    )
                                }
                            }

                            // Short Tafsir
                            Text(
                                text = tafsir?.tafsirShort ?: "",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Medium,
                                lineHeight = 21.sp
                            )

                            Divider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

                            // Detailed Tafsir
                            Text(
                                text = "Shpjegimi i Detajuar:",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = tafsir?.tafsirDetailed ?: "",
                                fontSize = 13.5.sp,
                                lineHeight = 22.sp,
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.9f)
                            )

                            // Linguistic Notes section
                            if (tafsir?.linguisticNotes?.isNotEmpty() == true) {
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "🔤 Shënime Gjuhësore & Gramatikë:",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.secondary
                                )
                                tafsir.linguisticNotes.forEach { note ->
                                    LinguisticNoteItem(note = note)
                                }
                            }
                        }
                    }
                }

                // 4. Expandable Card: 📜 Asbabu'n-Nuzul (Reason of Revelation)
                item {
                    val asbab = tafsir?.asbabAlNuzul
                    ExpandableStudyCard(
                        title = "📜 Asbabu'n-Nuzul (Shkaku i Shpalljes)",
                        isExpanded = uiState.expandedCards["asbab"] ?: true,
                        onToggle = { viewModel.toggleCardExpanded("asbab") }
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            if (asbab?.exists == true) {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    SuggestionChip(
                                        onClick = {},
                                        label = { Text(asbab.authenticity, fontSize = 11.sp, fontWeight = FontWeight.Bold) },
                                        colors = SuggestionChipDefaults.suggestionChipColors(
                                            containerColor = MaterialTheme.colorScheme.primaryContainer
                                        )
                                    )
                                    SuggestionChip(
                                        onClick = {},
                                        label = { Text("Burimi: ${asbab.source}", fontSize = 11.sp) }
                                    )
                                }
                                Text(
                                    text = asbab.narration,
                                    fontSize = 13.5.sp,
                                    lineHeight = 21.sp
                                )
                                if (asbab.companions.isNotBlank()) {
                                    Text(
                                        text = "Sahabët e përfshirë: ${asbab.companions}",
                                        fontSize = 12.sp,
                                        color = MaterialTheme.colorScheme.outline
                                    )
                                }
                            } else {
                                Surface(
                                    color = MaterialTheme.colorScheme.surfaceVariant,
                                    shape = RoundedCornerShape(8.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = "Nuk ka raport të vërtetuar lidhur me shkakun e shpalljes për këtë ajet specifik. Ajeti u shpall si udhëzim i përgjithshëm.",
                                        fontSize = 13.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(12.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                // 5. Expandable Card: 📚 Hadithe të Ndërlidhura (Related Hadith)
                if (tafsir?.relatedHadith?.isNotEmpty() == true) {
                    item {
                        ExpandableStudyCard(
                            title = "📚 Hadithe të Ndërlidhura",
                            isExpanded = uiState.expandedCards["hadith"] ?: true,
                            onToggle = { viewModel.toggleCardExpanded("hadith") }
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                tafsir.relatedHadith.forEach { hadith ->
                                    HadithStudyItem(hadith = hadith)
                                }
                            }
                        }
                    }
                }

                // 6. Expandable Card: 💡 Mësime Praktike (Lessons)
                if (tafsir?.lessons?.isNotEmpty() == true) {
                    item {
                        ExpandableStudyCard(
                            title = "💡 Mësime Praktike & Udhëzim i Përditshëm",
                            isExpanded = uiState.expandedCards["lessons"] ?: true,
                            onToggle = { viewModel.toggleCardExpanded("lessons") }
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                tafsir.lessons.forEach { lesson ->
                                    Row(
                                        verticalAlignment = Alignment.Top,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Text("•", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                                        Text(text = lesson, fontSize = 13.5.sp, lineHeight = 20.sp)
                                    }
                                }
                            }
                        }
                    }
                }

                // 7. Expandable Card: 🌍 Korniza Historike (Historical Context)
                if (uiState.historicalContext != null) {
                    item {
                        val ctx = uiState.historicalContext!!
                        ExpandableStudyCard(
                            title = "🌍 Korniza Historike e Sures (${ctx.placeOfRevelation})",
                            isExpanded = uiState.expandedCards["context"] ?: false,
                            onToggle = { viewModel.toggleCardExpanded("context") }
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(text = ctx.historicalBackground, fontSize = 13.5.sp, lineHeight = 21.sp)
                                Text(
                                    text = "Audienca kryesore: ${ctx.mainAudience}",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.secondary
                                )
                            }
                        }
                    }
                }

                // 8. Expandable Card: 🤲 Reflektim (Reflection Questions)
                if (tafsir?.reflection?.isNotEmpty() == true) {
                    item {
                        ExpandableStudyCard(
                            title = "🤲 Pyetje për Reflektim Shpirtëror",
                            isExpanded = uiState.expandedCards["reflection"] ?: false,
                            onToggle = { viewModel.toggleCardExpanded("reflection") }
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                tafsir.reflection.forEach { ref ->
                                    Row(
                                        verticalAlignment = Alignment.Top,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Text("❓", fontSize = 12.sp)
                                        Text(text = ref, fontSize = 13.5.sp, lineHeight = 20.sp, fontWeight = FontWeight.Medium)
                                    }
                                }
                            }
                        }
                    }
                }

                // 9. Expandable Card: 🔗 Versete të Ndërlidhura (Related Verses)
                if (tafsir?.relatedVerses?.isNotEmpty() == true) {
                    item {
                        ExpandableStudyCard(
                            title = "🔗 Versete me Tematikë të Ngjashme",
                            isExpanded = uiState.expandedCards["related_verses"] ?: false,
                            onToggle = { viewModel.toggleCardExpanded("related_verses") }
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                tafsir.relatedVerses.forEach { rv ->
                                    RelatedVerseItem(
                                        rv = rv,
                                        onClick = { onNavigateToVerse(rv.surah, rv.ayah) }
                                    )
                                }
                            }
                        }
                    }
                }

                // 10. Expandable Card: 📚 Referencat (Scholarly References)
                item {
                    ExpandableStudyCard(
                        title = "📚 Burimet & Referencat Dijetare",
                        isExpanded = uiState.expandedCards["references"] ?: false,
                        onToggle = { viewModel.toggleCardExpanded("references") }
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            (tafsir?.references ?: listOf("Tafsir Ibn Kathir", "Tafsir As-Sa'di", "Sahih El-Buhari")).forEach { ref ->
                                Text(
                                    text = "• $ref",
                                    fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    // Dialog for adding / editing user note
    if (showNoteDialog) {
        AlertDialog(
            onDismissRequest = { showNoteDialog = false },
            title = { Text("Shënim Personal per Ajetin $verseNumber") },
            text = {
                OutlinedTextField(
                    value = noteInputText,
                    onValueChange = { noteInputText = it },
                    label = { Text("Shkruaj reflektimin ose shënimin tënd...") },
                    modifier = Modifier.fillMaxWidth(),
                    minLines = 4,
                    maxLines = 8
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.saveUserNote(noteInputText)
                        showNoteDialog = false
                    }
                ) {
                    Text("Ruaj Shënimin")
                }
            },
            dismissButton = {
                TextButton(onClick = { showNoteDialog = false }) {
                    Text("Anulo")
                }
            }
        )
    }

    // Dialog for jumping to specific verse
    if (showAyahJumpDialog) {
        var jumpVerseInput by remember { mutableStateOf(uiState.verseNumber.toString()) }
        AlertDialog(
            onDismissRequest = { showAyahJumpDialog = false },
            title = { Text("Kërce te Ajeti") },
            text = {
                Column {
                    Text("Shkruaj numrin e ajetit (1 - ${uiState.totalVersesInSurah}):", fontSize = 13.sp)
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = jumpVerseInput,
                        onValueChange = { jumpVerseInput = it },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val v = jumpVerseInput.toIntOrNull()
                        if (v != null && v in 1..uiState.totalVersesInSurah) {
                            viewModel.selectVerse(v)
                        }
                        showAyahJumpDialog = false
                    }
                ) {
                    Text("Shko")
                }
            },
            dismissButton = {
                TextButton(onClick = { showAyahJumpDialog = false }) {
                    Text("Anulo")
                }
            }
        )
    }
}

@Composable
fun SurahStudyHeroHeader(
    surahMeta: com.example.data.models.SurahMeta?,
    context: SurahHistoricalContext?,
    verseNumber: Int
) {
    Card(
        shape = Shapes.medium,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = surahMeta?.arabic ?: "",
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "${surahMeta?.albanianName ?: ""} (${surahMeta?.meaning ?: ""})",
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                SuggestionChip(
                    onClick = {},
                    label = { Text("${surahMeta?.revelation ?: "Mekë"} • Sureja nr. ${surahMeta?.number ?: 1}", fontSize = 11.sp) }
                )
                SuggestionChip(
                    onClick = {},
                    label = { Text("${surahMeta?.verses ?: 0} Ajete në total", fontSize = 11.sp) }
                )
            }
        }
    }
}

@Composable
fun AyahStudyCard(
    ayah: com.example.data.models.AyahItem?,
    transliteration: String,
    highlightedBgColor: Color?,
    userNote: com.example.data.database.QuranNoteEntity?,
    onOpenNote: () -> Unit,
    onToggleColorPicker: () -> Unit,
    onCopy: () -> Unit,
    onShare: () -> Unit
) {
    Card(
        shape = Shapes.medium,
        colors = CardDefaults.cardColors(
            containerColor = highlightedBgColor ?: MaterialTheme.colorScheme.surface
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Verse Number badge + Actions
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(32.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = "${ayah?.verseNumber ?: 1}",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    IconButton(onClick = onToggleColorPicker, modifier = Modifier.size(36.dp)) {
                        Icon(Icons.Outlined.ColorLens, contentDescription = "Zgjidh Ngjyrën", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                    }
                    IconButton(onClick = onOpenNote, modifier = Modifier.size(36.dp)) {
                        Icon(
                            imageVector = if (userNote != null) Icons.Filled.EditNote else Icons.Outlined.EditNote,
                            contentDescription = "Shënim Personal",
                            tint = if (userNote != null) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    IconButton(onClick = onCopy, modifier = Modifier.size(36.dp)) {
                        Icon(Icons.Outlined.ContentCopy, contentDescription = "Kopjo", tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
                    }
                    IconButton(onClick = onShare, modifier = Modifier.size(36.dp)) {
                        Icon(Icons.Outlined.Share, contentDescription = "Shpërndaj", tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
                    }
                }
            }

            // Arabic Text
            Text(
                text = ayah?.arabic ?: "",
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Right,
                lineHeight = 42.sp,
                modifier = Modifier.fillMaxWidth()
            )

            // Transliteration
            if (transliteration.isNotBlank()) {
                Text(
                    text = transliteration,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.primary,
                    fontStyle = androidx.compose.ui.text.font.FontStyle.Italic
                )
            }

            // Translation
            Text(
                text = "\"${ayah?.translationSq ?: ""}\"",
                fontSize = 14.5.sp,
                lineHeight = 22.sp,
                fontWeight = FontWeight.Normal
            )
        }
    }
}

@Composable
fun HighlightColorPickerCard(
    selectedColorHex: String?,
    onColorSelected: (String?) -> Unit
) {
    Card(
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Ngjyra:", fontSize = 12.sp, fontWeight = FontWeight.Bold)
            HighlightColors.forEach { (color, hex) ->
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(color)
                        .border(
                            width = if (selectedColorHex == hex) 2.dp else 0.dp,
                            color = if (selectedColorHex == hex) MaterialTheme.colorScheme.primary else Color.Transparent,
                            shape = CircleShape
                        )
                        .clickable { onColorSelected(hex) }
                )
            }
            TextButton(onClick = { onColorSelected(null) }) {
                Text("Pastro", fontSize = 11.sp, color = MaterialTheme.colorScheme.error)
            }
        }
    }
}

@Composable
fun UserNoteCard(
    note: com.example.data.database.QuranNoteEntity,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    Card(
        shape = Shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.6f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("📝 Shënimi Yt Personal", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onTertiaryContainer)
                Row {
                    IconButton(onClick = onEdit, modifier = Modifier.size(28.dp)) {
                        Icon(Icons.Default.Edit, contentDescription = "Edito", modifier = Modifier.size(16.dp))
                    }
                    IconButton(onClick = onDelete, modifier = Modifier.size(28.dp)) {
                        Icon(Icons.Default.Delete, contentDescription = "Fshi", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(16.dp))
                    }
                }
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(text = note.noteText, fontSize = 13.sp, lineHeight = 19.sp, color = MaterialTheme.colorScheme.onTertiaryContainer)
        }
    }
}

@Composable
fun ExpandableStudyCard(
    title: String,
    isExpanded: Boolean,
    onToggle: () -> Unit,
    content: @Composable () -> Unit
) {
    Card(
        shape = Shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onToggle() }
                    .padding(14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = title,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Icon(
                    imageVector = if (isExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                    contentDescription = if (isExpanded) "Mbyll" else "Hap",
                    tint = MaterialTheme.colorScheme.primary
                )
            }

            AnimatedVisibility(
                visible = isExpanded,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 14.dp, end = 14.dp, bottom = 14.dp)
                ) {
                    Divider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f), modifier = Modifier.padding(bottom = 12.dp))
                    content()
                }
            }
        }
    }
}

@Composable
fun LinguisticNoteItem(note: LinguisticNote) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
        shape = RoundedCornerShape(8.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(text = note.meaning, fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
                if (note.grammar.isNotBlank()) {
                    Text(text = note.grammar, fontSize = 11.sp, color = MaterialTheme.colorScheme.outline)
                }
            }
            Text(text = note.word, fontSize = 18.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
        }
    }
}

@Composable
fun HadithStudyItem(hadith: RelatedHadith) {
    Surface(
        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.3f),
        shape = RoundedCornerShape(10.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                Text(text = "${hadith.collection} • ${hadith.reference}", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.secondary)
                SuggestionChip(
                    onClick = {},
                    label = { Text(hadith.authenticity, fontSize = 10.sp, fontWeight = FontWeight.Bold) }
                )
            }
            if (hadith.arabic.isNotBlank()) {
                Text(text = hadith.arabic, fontSize = 16.sp, textAlign = TextAlign.Right, modifier = Modifier.fillMaxWidth())
            }
            Text(text = "\"${hadith.translation}\"", fontSize = 13.sp, lineHeight = 19.sp)
            if (hadith.explanation.isNotBlank()) {
                Text(text = "Shpjegim: ${hadith.explanation}", fontSize = 12.sp, color = MaterialTheme.colorScheme.outline)
            }
        }
    }
}

@Composable
fun RelatedVerseItem(rv: RelatedVerse, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.3f),
        shape = RoundedCornerShape(8.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                Text(text = "Sure ${rv.surah}, Ajeti ${rv.ayah}", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                Text(text = rv.theme, fontSize = 11.sp, color = MaterialTheme.colorScheme.outline)
            }
            if (rv.arabic.isNotBlank()) {
                Text(text = rv.arabic, fontSize = 15.sp, textAlign = TextAlign.Right, modifier = Modifier.fillMaxWidth())
            }
            Text(text = rv.translation, fontSize = 12.5.sp, lineHeight = 18.sp)
        }
    }
}
