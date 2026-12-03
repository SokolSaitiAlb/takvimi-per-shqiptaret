package com.example.ui.screens.community

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.models.community.*
import com.example.ui.components.ParchmentBackground
import com.example.ui.viewmodels.CommunityViewModel
import java.text.NumberFormat
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreateDhikrChallengeScreen(
    viewModel: CommunityViewModel,
    onNavigateBack: () -> Unit
) {
    val context = LocalContext.current

    val dhikrPresets = listOf(
        PresetDhikrInfo("Estagfirullah", "أَسْتَغْفِرُ اللَّهَ", "Astaghfirullah", "Kërkim falje nga Allahu"),
        PresetDhikrInfo("Subhanallah", "سُبْحَانَ اللَّهِ", "Subhanallah", "Lavdërim dhe madhërim i Allahut"),
        PresetDhikrInfo("Elhamdulilah", "الْحَمْدُ لِلَّهِ", "Alhamdulillah", "Falënderim për çdo mirësi"),
        PresetDhikrInfo("Allahu Ekber", "اللَّهُ أَكْبَرُ", "Allahu Akbar", "Allahu është më i Madhi"),
        PresetDhikrInfo("La ilahe il-lallah", "لَا إِلَهَ إِلَّا اللَّهُ", "La ilaha illallah", "Dëshmia e Njëshmërisë së Zotit"),
        PresetDhikrInfo("Allahumme sali ala Muhammed", "اللَّهُمَّ صَلِّ عَلَى مُحَمَّدٍ", "Allahumma salli 'ala Muhammad", "Salavate mbi Profetin ﷺ"),
        PresetDhikrInfo("E personalizuar", "", "", "Dhikr i zgjedhur vetjak")
    )

    var selectedPresetIndex by remember { mutableIntStateOf(0) }
    var customDhikrTitle by remember { mutableStateOf("") }
    var customArabicText by remember { mutableStateOf("") }
    var customTransliteration by remember { mutableStateOf("") }

    var title by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var dailyTarget by remember { mutableIntStateOf(10000) }
    var customDailyTargetText by remember { mutableStateOf("") }
    var isCustomTargetActive by remember { mutableStateOf(false) }

    var durationDays by remember { mutableIntStateOf(100) }
    var isPublic by remember { mutableStateOf(true) }
    var shareProgressWithCommunity by remember { mutableStateOf(false) }

    val primaryGreen = Color(0xFF1B5E20)
    val goldAccent = Color(0xFFD4AF37)

    val activePreset = dhikrPresets[selectedPresetIndex]
    val isCustomPreset = activePreset.name == "E personalizuar"

    val effectiveArabic = if (isCustomPreset) customArabicText else activePreset.arabic
    val effectiveTransliteration = if (isCustomPreset) customTransliteration else activePreset.transliteration
    val effectiveDhikr = if (isCustomPreset) customDhikrTitle else activePreset.name

    val totalCount = dailyTarget.toLong() * durationDays.toLong()
    val totalCountFormatted = NumberFormat.getIntegerInstance().format(totalCount)

    ParchmentBackground {
        Scaffold(
            containerColor = Color.Transparent,
            topBar = {
                TopAppBar(
                    title = {
                        Text(
                            text = "Krijo Sfidë Dhikri",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    },
                    navigationIcon = {
                        IconButton(onClick = onNavigateBack) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Mbrapa")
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
                    tonalElevation = 6.dp
                ) {
                    Button(
                        onClick = {
                            val computedTitle = if (title.isNotBlank()) {
                                title.trim()
                            } else if (isCustomPreset && customDhikrTitle.isNotBlank()) {
                                "Sfida: $customDhikrTitle"
                            } else {
                                "${activePreset.name} $durationDays Ditë"
                            }

                            if (computedTitle.length < 3) {
                                Toast.makeText(context, "Ju lutem shkruani një titull të vlefshëm për sfidën", Toast.LENGTH_SHORT).show()
                                return@Button
                            }

                            if (dailyTarget <= 0 || dailyTarget > 100000) {
                                Toast.makeText(context, "Synimi ditor duhet të jetë midis 1 dhe 100,000", Toast.LENGTH_SHORT).show()
                                return@Button
                            }

                            val today = LocalDate.now(ZoneId.systemDefault()).format(DateTimeFormatter.ISO_LOCAL_DATE)

                            val newChallenge = DhikrChallenge(
                                id = "",
                                title = computedTitle,
                                dhikr = effectiveDhikr.ifBlank { "Dhikr" },
                                arabicText = effectiveArabic,
                                transliteration = effectiveTransliteration,
                                description = description.trim(),
                                dailyTarget = dailyTarget,
                                durationDays = durationDays,
                                startDate = today,
                                visibility = if (isPublic) DhikrChallengeVisibility.COMMUNITY else DhikrChallengeVisibility.PRIVATE,
                                status = DhikrChallengeStatus.ACTIVE
                            )

                            viewModel.createChallenge(newChallenge) {
                                Toast.makeText(context, "Sfida u krijua dhe u botua me sukses!", Toast.LENGTH_SHORT).show()
                                onNavigateBack()
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp)
                            .height(54.dp),
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = primaryGreen)
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Krijo & Fillo Sfidën", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                    }
                }
            }
        ) { paddingValues ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Dynamic Summary Card
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = primaryGreen.copy(alpha = 0.08f)
                    ),
                    border = androidx.compose.foundation.BorderStroke(1.dp, primaryGreen.copy(alpha = 0.2f))
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Përmbledhja e Sfidës",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = primaryGreen
                            )
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = if (isPublic) goldAccent.copy(alpha = 0.2f) else MaterialTheme.colorScheme.surfaceVariant
                            ) {
                                Text(
                                    text = if (isPublic) "Publike në Komunitet" else "Vetjake (Private)",
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isPublic) Color(0xFF7B5E00) else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        Text(
                            text = "${NumberFormat.getIntegerInstance().format(dailyTarget)} dhikre/ditë × $durationDays ditë",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Totali i synuar: $totalCountFormatted përsëritje",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = primaryGreen
                        )
                    }
                }

                // Title Input
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.9f))
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = "Titulli i Sfidës (Opsionale)",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedTextField(
                            value = title,
                            onValueChange = { title = it },
                            placeholder = { Text("P.sh. Estagfirullah 100 Ditë") },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp)
                        )
                    }
                }

                // Dhikr Preset Selection
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.9f))
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = "Zgjidhni Dhikrin",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(10.dp))

                        dhikrPresets.forEachIndexed { index, preset ->
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp),
                                shape = RoundedCornerShape(10.dp),
                                color = if (selectedPresetIndex == index) primaryGreen.copy(alpha = 0.12f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                                onClick = { selectedPresetIndex = index }
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(preset.name, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyMedium)
                                        Text(preset.meaning, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    if (preset.arabic.isNotBlank()) {
                                        Text(
                                            text = preset.arabic,
                                            fontWeight = FontWeight.Bold,
                                            color = primaryGreen,
                                            style = MaterialTheme.typography.titleMedium
                                        )
                                    }
                                }
                            }
                        }

                        if (isCustomPreset) {
                            Spacer(modifier = Modifier.height(12.dp))
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = Color(0xFFFFE082).copy(alpha = 0.35f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "⚠️ Dhikr i personalizuar nga përdoruesi",
                                    modifier = Modifier.padding(8.dp),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF6D4C00)
                                )
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            OutlinedTextField(
                                value = customDhikrTitle,
                                onValueChange = { customDhikrTitle = it },
                                label = { Text("Emri i Dhikrit") },
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(10.dp)
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            OutlinedTextField(
                                value = customArabicText,
                                onValueChange = { customArabicText = it },
                                label = { Text("Teksti Arabisht (Opsionale)") },
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(10.dp)
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            OutlinedTextField(
                                value = customTransliteration,
                                onValueChange = { customTransliteration = it },
                                label = { Text("Transliterimi (Shqip)") },
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(10.dp)
                            )
                        }
                    }
                }

                // Daily Target Selection
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.9f))
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = "Synimi Ditor: ${NumberFormat.getIntegerInstance().format(dailyTarget)} përsëritje / ditë",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(10.dp))

                        val presetTargets = listOf(100, 500, 1000, 2000, 5000, 10000)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            presetTargets.take(3).forEach { target ->
                                FilterChip(
                                    selected = (!isCustomTargetActive && dailyTarget == target),
                                    onClick = {
                                        isCustomTargetActive = false
                                        dailyTarget = target
                                    },
                                    label = { Text(NumberFormat.getIntegerInstance().format(target)) }
                                )
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            presetTargets.drop(3).forEach { target ->
                                FilterChip(
                                    selected = (!isCustomTargetActive && dailyTarget == target),
                                    onClick = {
                                        isCustomTargetActive = false
                                        dailyTarget = target
                                    },
                                    label = { Text(NumberFormat.getIntegerInstance().format(target)) }
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedTextField(
                            value = customDailyTargetText,
                            onValueChange = { input ->
                                customDailyTargetText = input.filter { it.isDigit() }
                                val parsed = customDailyTargetText.toIntOrNull()
                                if (parsed != null && parsed > 0) {
                                    dailyTarget = parsed
                                    isCustomTargetActive = true
                                }
                            },
                            placeholder = { Text("Ose shkruani synim tjetër (p.sh. 10000)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(10.dp)
                        )
                    }
                }

                // Duration Selection
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.9f))
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = "Kohëzgjatja: $durationDays Ditë",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(10.dp))

                        val presetDurations = listOf(7, 14, 30, 40, 100, 365)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            presetDurations.take(3).forEach { days ->
                                FilterChip(
                                    selected = durationDays == days,
                                    onClick = { durationDays = days },
                                    label = { Text("$days ditë") }
                                )
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            presetDurations.drop(3).forEach { days ->
                                FilterChip(
                                    selected = durationDays == days,
                                    onClick = { durationDays = days },
                                    label = { Text("$days ditë") }
                                )
                            }
                        }
                    }
                }

                // Visibility & Privacy Card
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.9f))
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = "Privatësia dhe Dukshmëria",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(10.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Publike në Komunitet", fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.bodyMedium)
                                Text("Sfida shfaqet në faqen e Komunitetit dhe besimtarët e tjerë mund të bashkohen.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Switch(
                                checked = isPublic,
                                onCheckedChange = { isPublic = it }
                            )
                        }

                        HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Shpërndaj progresin tim me komunitetin", fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.bodyMedium)
                                Text("E çaktivizuar si parazgjedhje (Private). Aktivizoni vetëm nëse dëshironi që numri juaj të llogaritet në tabelën e përbashkët.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Switch(
                                checked = shareProgressWithCommunity,
                                onCheckedChange = { shareProgressWithCommunity = it }
                            )
                        }
                    }
                }

                // Description / Nijeti
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.9f))
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = "Përshkrimi ose Qëllimi (Nijeti)",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedTextField(
                            value = description,
                            onValueChange = { description = it },
                            placeholder = { Text("P.sh. Për kërkim falje, begati në jetë dhe afërsi me Allahun...") },
                            modifier = Modifier.fillMaxWidth(),
                            maxLines = 4,
                            shape = RoundedCornerShape(12.dp)
                        )
                    }
                }
            }
        }
    }
}

private data class PresetDhikrInfo(
    val name: String,
    val arabic: String,
    val transliteration: String,
    val meaning: String
)
