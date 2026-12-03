package com.example.ui.screens.setup.theme

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Schedule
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.viewmodels.OnboardingViewModel
import com.example.ui.viewmodels.ThemeViewModel
import androidx.lifecycle.viewmodel.compose.viewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ThemeCustomizationScreen(
    onboardingViewModel: OnboardingViewModel,
    onContinueToProfile: () -> Unit,
    onSkipClicked: () -> Unit = {},
    isOnboarding: Boolean = true,
    onBack: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val themeViewModel: ThemeViewModel = viewModel()
    val uiState by onboardingViewModel.uiState.collectAsState()
    val themeState = uiState.themeState

    var showNavBottomSheet by remember { mutableStateOf(false) }
    var fontDropdownExpanded by remember { mutableStateOf(false) }
    var primaryColorDialogShow by remember { mutableStateOf(false) }
    var secondaryColorDialogShow by remember { mutableStateOf(false) }

    val activePrimaryColor = MaterialTheme.colorScheme.background
    val activeAccentColor = MaterialTheme.colorScheme.secondary
    val goldColor = activeAccentColor

    val backgroundGradient = Brush.verticalGradient(
        colors = listOf(activePrimaryColor, activePrimaryColor.copy(alpha = 0.85f))
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(backgroundGradient)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .testTag("theme_customization_screen")
    ) {
        Column(
            modifier = Modifier.fillMaxSize()
        ) {
            // Top Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                horizontalArrangement = if (isOnboarding) Arrangement.End else Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (!isOnboarding) {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = goldColor
                        )
                    }
                    Text(
                        text = "Përshtat Temën",
                        color = goldColor,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.width(48.dp))
                } else {
                    Text(
                        text = "Skip",
                        color = goldColor,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier
                            .clickable { onSkipClicked() }
                            .testTag("skip_button")
                    )
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            // Main Arched Container Card
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .clip(RoundedCornerShape(topStart = 36.dp, topEnd = 36.dp))
                    .border(
                        width = 1.dp,
                        color = goldColor.copy(alpha = 0.8f),
                        shape = RoundedCornerShape(topStart = 36.dp, topEnd = 36.dp)
                    )
                    .background(Color(0xFF042328).copy(alpha = 0.95f))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 24.dp, vertical = 24.dp)
                ) {
                    // Title & Subtitle
                    Text(
                        text = "Customize Your App Theme",
                        color = goldColor,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    Text(
                        text = "Tweak the look and feel to create your perfect digital worship space.",
                        color = Color(0xFFD0E1E4),
                        fontSize = 14.sp,
                        textAlign = TextAlign.Center,
                        lineHeight = 20.sp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                    )

                    Spacer(modifier = Modifier.height(28.dp))

                    // 1. Primary Color Row
                    SectionTitle(text = "Primary Color", color = goldColor)
                    Spacer(modifier = Modifier.height(8.dp))
                    SettingRowCard(
                        icon = Icons.Default.Palette,
                        title = "Color Theme",
                        trailingContent = {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(20.dp)
                                        .clip(CircleShape)
                                        .background(activePrimaryColor)
                                        .border(1.dp, goldColor, CircleShape)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Icon(
                                    imageVector = Icons.Default.ChevronRight,
                                    contentDescription = null,
                                    tint = Color(0xFFB0C4C7)
                                )
                            }
                        },
                        onClick = { primaryColorDialogShow = true }
                    )

                    Spacer(modifier = Modifier.height(24.dp))

                    // 2. Secondary Color Row
                    SectionTitle(text = "Secondary Color", color = goldColor)
                    Spacer(modifier = Modifier.height(8.dp))
                    SettingRowCard(
                        icon = Icons.Default.Palette,
                        title = "Accent Color (Highlights & Icons)",
                        trailingContent = {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(20.dp)
                                        .clip(CircleShape)
                                        .background(activeAccentColor)
                                        .border(1.dp, activePrimaryColor, CircleShape)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Icon(
                                    imageVector = Icons.Default.ChevronRight,
                                    contentDescription = null,
                                    tint = Color(0xFFB0C4C7)
                                )
                            }
                        },
                        onClick = { secondaryColorDialogShow = true }
                    )

                    Spacer(modifier = Modifier.height(24.dp))

                    // 3. Saved Themes Row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        SectionTitle(text = "Saved Themes", color = goldColor)

                        Surface(
                            onClick = {
                                onboardingViewModel.saveCurrentTheme("Custom Gold")
                            },
                            shape = CircleShape,
                            color = Color(0xFF1A3D43),
                            modifier = Modifier.testTag("save_current_theme_btn")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Bookmark,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Save Current Theme",
                                    color = Color.White,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = if (themeState.savedThemes.isEmpty()) {
                            "No saved themes yet. Save your first combination!"
                        } else {
                            "Saved themes: ${themeState.savedThemes.joinToString(", ")}"
                        },
                        color = Color(0xFFA0B7BB),
                        fontSize = 13.sp,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)
                    )

                    Spacer(modifier = Modifier.height(24.dp))

                    // 4. Primary Font Dropdown
                    SectionTitle(text = "Primary font", color = goldColor)
                    Spacer(modifier = Modifier.height(8.dp))
                    Box(modifier = Modifier.fillMaxWidth()) {
                        Surface(
                            onClick = { fontDropdownExpanded = true },
                            shape = RoundedCornerShape(12.dp),
                            color = Color(0xFF072E34),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("primary_font_dropdown")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 14.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(
                                        modifier = Modifier
                                            .size(24.dp)
                                            .clip(RoundedCornerShape(4.dp))
                                            .background(goldColor),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = "A",
                                            color = Color(0xFF021B20),
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 14.sp
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(16.dp))
                                    Text(
                                        text = themeState.selectedFont,
                                        color = Color(0xFFE0E0E0),
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.Medium
                                    )
                                }
                                Icon(
                                    imageVector = Icons.Default.KeyboardArrowDown,
                                    contentDescription = "Select font",
                                    tint = goldColor
                                )
                            }
                        }

                        DropdownMenu(
                            expanded = fontDropdownExpanded,
                            onDismissRequest = { fontDropdownExpanded = false },
                            modifier = Modifier
                                .fillMaxWidth(0.85f)
                                .background(Color(0xFF072E34))
                        ) {
                            listOf("Montserrat", "Roboto", "Amiri", "Scheherazade", "Playfair Display").forEach { fontName ->
                                DropdownMenuItem(
                                    text = { Text(fontName, color = Color.White) },
                                    onClick = {
                                        onboardingViewModel.updateFont(fontName)
                                        fontDropdownExpanded = false
                                    }
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(24.dp))

                    // 5. Time Format Switch
                    SectionTitle(text = "Time Format", color = goldColor)
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Schedule,
                                contentDescription = null,
                                tint = goldColor,
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(modifier = Modifier.width(16.dp))
                            Text(
                                text = "24-Hour",
                                color = Color(0xFFE0E0E0),
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }

                        Switch(
                            checked = themeState.is24HourFormat,
                            onCheckedChange = { onboardingViewModel.update24HourFormat(it) },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Color(0xFF021B20),
                                checkedTrackColor = goldColor,
                                uncheckedThumbColor = Color(0xFF88A1A6),
                                uncheckedTrackColor = Color(0xFF072E34)
                            ),
                            modifier = Modifier.testTag("time_format_switch")
                        )
                    }

                    Spacer(modifier = Modifier.height(24.dp))

                    // 6. Bottom Navigation Section & Live Preview Container
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        SectionTitle(text = "Bottom Navigation", color = goldColor)
                        Text(
                            text = "Change",
                            color = goldColor,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier
                                .clickable { showNavBottomSheet = true }
                                .testTag("change_bottom_nav_button")
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(Color(0xFF021B20).copy(alpha = 0.6f))
                            .border(1.dp, Color(0xFF0E3A42), RoundedCornerShape(16.dp))
                            .clickable { showNavBottomSheet = true }
                            .padding(vertical = 14.dp, horizontal = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        NavPreviewComponent(style = themeState.navigationStyle)
                    }

                    Spacer(modifier = Modifier.height(24.dp))

                    // 7. Background Wallpapers Section
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        SectionTitle(text = "Background Wallpapers", color = goldColor)
                        Text(
                            text = "Change",
                            color = goldColor,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier
                                .clickable {
                                    val wallpapers = listOf("Default Teal", "Islamic Geometric", "Night Mosque", "Gold Arabesque")
                                    val currentIdx = wallpapers.indexOf(themeState.selectedWallpaper)
                                    val nextWallpaper = wallpapers[(currentIdx + 1) % wallpapers.size]
                                    onboardingViewModel.updateWallpaper(nextWallpaper)
                                }
                                .testTag("change_wallpaper_button")
                        )
                    }

                    Spacer(modifier = Modifier.height(32.dp))

                    // Action Button: Finish Setup or Save Changes
                    Button(
                        onClick = {
                            onboardingViewModel.saveThemeSettings()
                            if (isOnboarding) {
                                onContinueToProfile()
                            } else {
                                onBack()
                            }
                        },
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = goldColor,
                            contentColor = Color(0xFF021B20)
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("continue_to_profile_button")
                    ) {
                        Text(
                            text = if (isOnboarding) "Finish Setup & Continue to Profile" else "Ruaj Ndryshimet",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        // Bottom Nav Style Picker Sheet
        if (showNavBottomSheet) {
            BottomNavStyleBottomSheet(
                selectedStyle = themeState.navigationStyle,
                onStyleSelected = { style ->
                    onboardingViewModel.updateNavigationStyle(style)
                },
                onDismissRequest = { showNavBottomSheet = false }
            )
        }

        // Color Dialogs
        if (primaryColorDialogShow) {
            AlertDialog(
                onDismissRequest = { primaryColorDialogShow = false },
                containerColor = Color(0xFF072E34),
                title = { Text("Select Primary Color", color = goldColor, fontWeight = FontWeight.Bold) },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        listOf(
                            "Deep Teal (#062C33)" to "#062C33",
                            "Midnight Black (#021B20)" to "#021B20",
                            "Emerald Dark (#043927)" to "#043927",
                            "Royal Navy (#0A192F)" to "#0A192F",
                            "Deep Maroon (#2D0B16)" to "#2D0B16",
                            "Dark Charcoal (#1E1E1E)" to "#1E1E1E"
                        ).forEach { (label, hex) ->
                            val colorVal = try { Color(android.graphics.Color.parseColor(hex)) } catch (e: Exception) { Color.DarkGray }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable {
                                        onboardingViewModel.updatePrimaryColor(hex)
                                        themeViewModel.updatePrimaryColor(hex)
                                        primaryColorDialogShow = false
                                    }
                                    .padding(vertical = 10.dp, horizontal = 12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(24.dp)
                                        .clip(CircleShape)
                                        .background(colorVal)
                                        .border(1.dp, goldColor, CircleShape)
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Text(label, color = Color.White, fontSize = 14.sp)
                            }
                        }
                    }
                },
                confirmButton = {
                    TextButton(onClick = { primaryColorDialogShow = false }) {
                        Text("Close", color = goldColor)
                    }
                }
            )
        }

        if (secondaryColorDialogShow) {
            AlertDialog(
                onDismissRequest = { secondaryColorDialogShow = false },
                containerColor = Color(0xFF072E34),
                title = { Text("Select Secondary Color (Accent)", color = goldColor, fontWeight = FontWeight.Bold) },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        listOf(
                            "Gold (#E2C068)" to "#E2C068",
                            "Emerald Green (#00A86B)" to "#00A86B",
                            "Royal Blue (#4A90E2)" to "#4A90E2",
                            "Amber Gold (#FFC107)" to "#FFC107",
                            "Coral Pink (#FF6B6B)" to "#FF6B6B",
                            "Warm Sand (#D4A373)" to "#D4A373",
                            "Pure Cyan (#00BCD4)" to "#00BCD4"
                        ).forEach { (label, hex) ->
                            val colorVal = try { Color(android.graphics.Color.parseColor(hex)) } catch (e: Exception) { Color.Yellow }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable {
                                        onboardingViewModel.updateSecondaryColor(hex)
                                        themeViewModel.updateAccentColor(hex)
                                        secondaryColorDialogShow = false
                                    }
                                    .padding(vertical = 10.dp, horizontal = 12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(24.dp)
                                        .clip(CircleShape)
                                        .background(colorVal)
                                        .border(1.dp, goldColor, CircleShape)
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Text(label, color = Color.White, fontSize = 14.sp)
                            }
                        }
                    }
                },
                confirmButton = {
                    TextButton(onClick = { secondaryColorDialogShow = false }) {
                        Text("Close", color = goldColor)
                    }
                }
            )
        }
    }
}

@Composable
private fun SectionTitle(text: String, color: Color) {
    Text(
        text = text,
        color = color,
        fontSize = 15.sp,
        fontWeight = FontWeight.Bold
    )
}

@Composable
private fun SettingRowCard(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    trailingContent: @Composable () -> Unit,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = Color(0xFFE2C068),
                modifier = Modifier.size(22.dp)
            )
            Spacer(modifier = Modifier.width(16.dp))
            Text(
                text = title,
                color = Color(0xFFE0E0E0),
                fontSize = 15.sp,
                fontWeight = FontWeight.Medium
            )
        }
        trailingContent()
    }
}
