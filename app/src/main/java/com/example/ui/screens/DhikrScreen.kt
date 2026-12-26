package com.example.ui.screens

import android.content.Context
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
import androidx.compose.foundation.text.KeyboardOptions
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
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.viewmodels.AppViewModel
import com.example.ui.components.MosqueHeader
import com.example.data.models.Dhikr
import com.example.data.preferences.DhikrPreferencesManager
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DhikrScreen(
    viewModel: AppViewModel,
    modifier: Modifier = Modifier,
    onBack: () -> Unit = {}
) {
    val context = LocalContext.current
    val dhikrPrefs = remember { DhikrPreferencesManager(context) }
    val scope = rememberCoroutineScope()

    val dhikrSessions by viewModel.dhikrSessions.collectAsState(initial = emptyList())
    val customDhikrsState by viewModel.customDhikrs.collectAsState(initial = emptyList())
    val favorites by viewModel.allFavorites.collectAsState(initial = emptyList())
    val dailyDhikr by viewModel.dailyDhikr.collectAsState()

    val statistics by viewModel.dhikrStatistics.collectAsState(initial = emptyList())
    val todayStats = remember(statistics) {
        val dateLabel = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.getDefault()).format(java.util.Date())
        statistics.find { it.dateLabel == dateLabel }
    }
    val lifetimeTotal = remember(statistics) { statistics.sumOf { it.totalCount } }

    val categories = remember {
        listOf(
            "default" to "Cikli Ditor",
            "morning" to "Mëngjes",
            "evening" to "Mbrëmje",
            "prayer" to "Namaz",
            "general" to "Përgjithshme",
            "custom" to "Personalizuar"
        )
    }

    var selectedTab by rememberSaveable { mutableStateOf("default") }

    val dbDhikrs = remember(selectedTab, customDhikrsState) {
        when (selectedTab) {
            "custom" -> customDhikrsState.map {
                Dhikr("custom_${it.id}", "custom", it.name, "", "", it.translation, it.defaultTarget, "Personalizuar\nShënime: ${it.notes}")
            }
            "default" -> listOf(
                Dhikr("default_subhanallah", "default", "SubhanAllah", "سُبْحَانَ اللَّهِ", "SubḥanAllāh", "Lavdi i qoftë Allahut", 33, "Cikli Sunet pas Namazit"),
                Dhikr("default_alhamdulillah", "default", "Alhamdulillah", "الْحَمْدُ لِلَّهِ", "Alḥamdulillāh", "Falënderimi i takon Allahut", 33, "Cikli Sunet pas Namazit"),
                Dhikr("default_allahuakbar", "default", "Allahu Akbar", "اللَّهُ أَكْبَرُ", "Allāhu Akbar", "Allahu është më i Madhi", 33, "Cikli Sunet pas Namazit")
            )
            else -> viewModel.dhikrRepository.getDhikrsByCategory(selectedTab)
        }
    }

    var loadedDhikr by remember { mutableStateOf<Dhikr?>(null) }
    var defaultCycleIndex by rememberSaveable { mutableStateOf(0) }

    LaunchedEffect(dbDhikrs, dailyDhikr) {
        if (loadedDhikr == null) {
            val lastId = dhikrPrefs.lastActiveDhikrId
            loadedDhikr = dbDhikrs.find { it.id == lastId } ?: dbDhikrs.firstOrNull()
        }
    }

    val activeDhikr = loadedDhikr ?: Dhikr(
        id = "tasbih_custom", category = "general", title = "Tesbih", arabic = "سُبْحَانَ اللَّهِ", transliteration = "SubḥanAllāh", translation = "Lavdi i qoftë Allahut", count = 33, source = "Tranzicion"
    )

    val activeSession = dhikrSessions.find { it.dhikrId == activeDhikr.id }
    val roomCount = activeSession?.count ?: 0
    var displayCount by remember(activeDhikr.id) { mutableStateOf(roomCount) }
    LaunchedEffect(roomCount) { displayCount = roomCount }
    var isTransitioning by remember { mutableStateOf(false) }
    val savedTarget = activeSession?.target ?: activeDhikr.count

    var selectedTarget by remember(activeDhikr.id, savedTarget) { mutableStateOf(savedTarget) }
    var showAddDialog by rememberSaveable { mutableStateOf(false) }
    var showCustomTargetDialog by rememberSaveable { mutableStateOf(false) }

    var hapticsEnabled by rememberSaveable { mutableStateOf(dhikrPrefs.hapticsEnabled) }
    var soundEnabled by rememberSaveable { mutableStateOf(dhikrPrefs.soundEnabled) }

    fun triggerClickFeedback(isMilestone: Boolean = false) {
        if (hapticsEnabled) {
            try {
                val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    val vibratorManager = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager
                    vibratorManager.defaultVibrator
                } else {
                    @Suppress("DEPRECATION")
                    context.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
                }
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    if (isMilestone) vibrator.vibrate(VibrationEffect.createOneShot(150, VibrationEffect.DEFAULT_AMPLITUDE))
                    else vibrator.vibrate(VibrationEffect.createOneShot(40, 100))
                } else {
                    @Suppress("DEPRECATION")
                    vibrator.vibrate(if (isMilestone) 150L else 40L)
                }
            } catch (ex: Exception) {}
        }
    }

    Scaffold(
        topBar = {
            MosqueHeader(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(90.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 8.dp)
                        .padding(top = 16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = { viewModel.endDhikrSession(activeDhikr.id, activeDhikr.title, displayCount); onBack() }) {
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
                        Text(
                            text = "Dhikr & Tasbih",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }

                    IconButton(onClick = { showAddDialog = true }) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = "Shto",
                            tint = Color.White
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        Column(modifier = Modifier.fillMaxSize().padding(innerPadding).background(MaterialTheme.colorScheme.background)) {
            // Stats Row
            Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp), horizontalArrangement = Arrangement.SpaceEvenly) {
                StatCard(title = "Sot", value = "${todayStats?.totalCount ?: 0}", color = MaterialTheme.colorScheme.primary)
                StatCard(title = "Sot (Seanca)", value = "${todayStats?.sessionCount ?: 0}", color = MaterialTheme.colorScheme.secondary)
                StatCard(title = "Jeta", value = "$lifetimeTotal", color = MaterialTheme.colorScheme.tertiary)
            }

            LazyColumn(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        items(categories) { (catId, catLabel) ->
                            FilterChip(
                                selected = selectedTab == catId,
                                onClick = { selectedTab = catId; triggerClickFeedback() },
                                label = { Text(catLabel) },
                                colors = FilterChipDefaults.filterChipColors(selectedContainerColor = MaterialTheme.colorScheme.primaryContainer, selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer)
                            )
                        }
                    }
                }

                items(dbDhikrs) { item ->
                    val isFavorite = favorites.any { it.id == item.id }
                    val isCurrentCounted = (activeDhikr.id == item.id)

                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = if (isCurrentCounted) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.15f) else MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, if (isCurrentCounted) MaterialTheme.colorScheme.primary.copy(alpha = 0.4f) else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
                        modifier = Modifier.fillMaxWidth().clickable {
                            viewModel.endDhikrSession(activeDhikr.id, activeDhikr.title, displayCount)
                            loadedDhikr = item
                            dhikrPrefs.lastActiveDhikrId = item.id
                            selectedTarget = item.count
                            triggerClickFeedback()
                        }
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text(text = item.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = if (isCurrentCounted) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface)
                                IconButton(onClick = { viewModel.toggleFavorite(item.id, "dhikr", item.title, item.translation) }) {
                                    Icon(imageVector = if (isFavorite) Icons.Default.Star else Icons.Outlined.StarBorder, contentDescription = "Favorite", tint = if (isFavorite) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                            if (item.arabic.isNotEmpty()) Text(item.arabic, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.secondary, textAlign = TextAlign.End, modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp))
                            Text(item.translation, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            if (item.source.isNotEmpty()) Text("Burimi/Shënime: ${item.source}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha=0.6f), modifier = Modifier.padding(top=8.dp))
                        }
                    }
                }
            }

            // Digital Tasbih Panel
            Card(
                modifier = Modifier.fillMaxWidth().padding(16.dp),
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.2f))
            ) {
                Column(modifier = Modifier.padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        IconButton(onClick = { hapticsEnabled = !hapticsEnabled; dhikrPrefs.hapticsEnabled = hapticsEnabled; if(hapticsEnabled) triggerClickFeedback() }) {
                            Icon(if (hapticsEnabled) Icons.Default.Vibration else Icons.Default.PhoneAndroid, contentDescription = "Vibration", tint = if (hapticsEnabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface.copy(alpha=0.3f))
                        }
                        Text(activeDhikr.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, modifier = Modifier.align(Alignment.CenterVertically))
                        IconButton(onClick = { soundEnabled = !soundEnabled; dhikrPrefs.soundEnabled = soundEnabled }) {
                            Icon(if (soundEnabled) Icons.Default.VolumeUp else Icons.Default.VolumeOff, contentDescription = "Sound", tint = if (soundEnabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface.copy(alpha=0.3f))
                        }
                    }

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf(33, 99, 100).forEach { target ->
                                val isSelected = (selectedTarget == target)
                                Box(modifier = Modifier.clip(RoundedCornerShape(8.dp)).background(if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface).clickable { selectedTarget = target; triggerClickFeedback() }.padding(vertical = 4.dp, horizontal = 8.dp)) {
                                    Text(target.toString(), style = MaterialTheme.typography.labelSmall, color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                            TextButton(onClick = { showCustomTargetDialog = true }, contentPadding = PaddingValues(0.dp)) { Text("Custom", fontSize = 10.sp) }
                        }
                        IconButton(onClick = { viewModel.resetDhikr(activeDhikr.id, selectedTarget); triggerClickFeedback() }, modifier = Modifier.size(32.dp)) {
                            Icon(Icons.Default.Refresh, "Refresh", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                        }
                    }

                    val rawPercentage = if (selectedTarget > 0) (displayCount.toFloat() / selectedTarget).coerceIn(0f, 1f) else 0f
                    val percentage by animateFloatAsState(targetValue = rawPercentage, animationSpec = tween(300))

                    var isPressed by remember { mutableStateOf(false) }
                    val scale by animateFloatAsState(if (isPressed) 0.92f else 1f, spring(stiffness = Spring.StiffnessMedium))

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = { if (displayCount > 0) { viewModel.decrementDhikr(activeDhikr.id, selectedTarget); triggerClickFeedback() } }) {
                            Icon(Icons.Default.Remove, "Remove")
                        }
                        Spacer(modifier = Modifier.width(20.dp))

                        Box(
                            modifier = Modifier
                                .size(140.dp)
                                .scale(scale)
                                .clip(CircleShape)
                                .background(Brush.radialGradient(colors = listOf(MaterialTheme.colorScheme.primary.copy(alpha = 0.2f), MaterialTheme.colorScheme.surface)))
                                .border(2.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.3f), CircleShape)
                                .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {
                                    if (isTransitioning) return@clickable
                                    scope.launch {
                                        isTransitioning = true
                                        isPressed = true
                                        val surahSequenceIds = listOf("dhikr_morning_2", "dhikr_morning_3", "dhikr_morning_4")
                                        val isSurahSequence = activeDhikr.id in surahSequenceIds
                                        if (isSurahSequence && displayCount < 3) {
                                            val newCount = displayCount + 1
                                            if (newCount >= 3) {
                                                displayCount = 3
                                                triggerClickFeedback(isMilestone = true)
                                                viewModel.incrementDhikr(activeDhikr.id, 3)
                                                delay(100)
                                                viewModel.endDhikrSession(activeDhikr.id, activeDhikr.title, 3)
                                                viewModel.resetDhikr(activeDhikr.id, 3)
                                                val currentIndex = surahSequenceIds.indexOf(activeDhikr.id)
                                                val nextIndex = currentIndex + 1
                                                if (nextIndex < surahSequenceIds.size) {
                                                    val nextId = surahSequenceIds[nextIndex]
                                                    val nextDhikr = dbDhikrs.find { it.id == nextId }
                                                    if (nextDhikr != null) {
                                                        loadedDhikr = nextDhikr
                                                        selectedTarget = nextDhikr.count
                                                        dhikrPrefs.lastActiveDhikrId = nextDhikr.id
                                                        Toast.makeText(context, "Kalimi në suren tjetër", Toast.LENGTH_SHORT).show()
                                                    } else {
                                                        Toast.makeText(context, "Gabim: Sureja tjetër nuk u gjet", Toast.LENGTH_SHORT).show()
                                                    }
                                                } else {
                                                    Toast.makeText(context, "Sekuenca u përfundua", Toast.LENGTH_SHORT).show()
                                                }
                                            } else {
                                                displayCount = newCount
                                                triggerClickFeedback()
                                                viewModel.incrementDhikr(activeDhikr.id, 3)
                                            }
                                        } else if (selectedTab == "default" && displayCount + 1 >= selectedTarget) {
                                            displayCount = (displayCount + 1).coerceAtMost(selectedTarget)
                                            triggerClickFeedback(isMilestone = true)
                                            viewModel.incrementDhikr(activeDhikr.id, selectedTarget)
                                            delay(100)
                                            viewModel.endDhikrSession(activeDhikr.id, activeDhikr.title, displayCount)
                                            viewModel.resetDhikr(activeDhikr.id, selectedTarget)
                                            defaultCycleIndex = (defaultCycleIndex + 1) % 3
                                            loadedDhikr = dbDhikrs[defaultCycleIndex]
                                            selectedTarget = loadedDhikr?.count ?: 33
                                            dhikrPrefs.lastActiveDhikrId = loadedDhikr?.id
                                            Toast.makeText(context, "Sapo kaluat në dhikrin tjetër!", Toast.LENGTH_SHORT).show()
                                        } else if (displayCount < selectedTarget) {
                                            displayCount = (displayCount + 1).coerceAtMost(selectedTarget)
                                            if (displayCount == selectedTarget) {
                                                triggerClickFeedback(isMilestone = true)
                                                Toast.makeText(context, "Synimi u arrit: ${activeDhikr.title}", Toast.LENGTH_SHORT).show()
                                            } else {
                                                triggerClickFeedback()
                                            }
                                            viewModel.incrementDhikr(activeDhikr.id, selectedTarget)
                                        }
                                        delay(100)
                                        isPressed = false
                                        isTransitioning = false
                                    }
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator(progress = { percentage }, modifier = Modifier.size(134.dp), color = MaterialTheme.colorScheme.primary, strokeWidth = 6.dp, trackColor = Color.Transparent)
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                AnimatedContent(targetState = displayCount, transitionSpec = { slideInVertically { height -> height } + fadeIn() togetherWith slideOutVertically { height -> -height } + fadeOut() }) { count ->
                                    Text(count.toString(), fontSize = 48.sp, fontWeight = FontWeight.Black, fontFamily = FontFamily.Monospace, color = MaterialTheme.colorScheme.primary)
                                }
                                Text("/$selectedTarget", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }

                        Spacer(modifier = Modifier.width(20.dp))
                        Box(modifier = Modifier.size(48.dp).clip(CircleShape).background(if (displayCount >= selectedTarget && displayCount != 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface), contentAlignment = Alignment.Center) {
                            Icon(Icons.Default.Check, "Goal met", tint = if (displayCount >= selectedTarget && displayCount != 0) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.2f))
                        }
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        var nameInput by remember { mutableStateOf("") }
        var transInput by remember { mutableStateOf("") }
        var notesInput by remember { mutableStateOf("") }
        var targetInput by remember { mutableStateOf("33") }

        AlertDialog(
            onDismissRequest = { showAddDialog = false },
            title = { Text("Shto Dhikër të Ri", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(value = nameInput, onValueChange = { nameInput = it }, label = { Text("Fjala apo Fraza") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = transInput, onValueChange = { transInput = it }, label = { Text("Kuptimi") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = notesInput, onValueChange = { notesInput = it }, label = { Text("Shënime opsionale") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = targetInput, onValueChange = { targetInput = it.filter { char -> char.isDigit() } }, label = { Text("Synimi") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = { Button(onClick = { if (nameInput.isNotBlank()) { viewModel.addCustomDhikr(nameInput, transInput, targetInput.toIntOrNull() ?: 33, notesInput); showAddDialog = false } }) { Text("Shto") } },
            dismissButton = { TextButton(onClick = { showAddDialog = false }) { Text("Anulo") } },
            shape = RoundedCornerShape(20.dp)
        )
    }

    if (showCustomTargetDialog) {
        var customTargetInput by remember { mutableStateOf(selectedTarget.toString()) }
        AlertDialog(
            onDismissRequest = { showCustomTargetDialog = false },
            title = { Text("Vendos Synim të Ri") },
            text = { OutlinedTextField(value = customTargetInput, onValueChange = { customTargetInput = it.filter { c -> c.isDigit() } }, label = { Text("Maksimumi") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.fillMaxWidth()) },
            confirmButton = { Button(onClick = { selectedTarget = customTargetInput.toIntOrNull() ?: 33; showCustomTargetDialog = false; triggerClickFeedback() }) { Text("Përdor") } },
            dismissButton = { TextButton(onClick = { showCustomTargetDialog = false }) { Text("Anulo") } }
        )
    }
}

@Composable
fun StatCard(title: String, value: String, color: Color) {
    Card(
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = color.copy(alpha = 0.1f)),
        modifier = Modifier.width(110.dp)
    ) {
        Column(modifier = Modifier.padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
            Text(text = title, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = color, textAlign = TextAlign.Center)
            Text(text = value, fontSize = 22.sp, fontWeight = FontWeight.Black, color = color)
        }
    }
}
