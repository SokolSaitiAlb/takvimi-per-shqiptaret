package com.example.ui.screens.setup.theme

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Person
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
import com.example.ui.components.cosmetics.TakvimiAvatar
import com.example.ui.components.cosmetics.TakvimiProfileBackground
import com.example.ui.viewmodels.OnboardingViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UserProfileSetupScreen(
    onboardingViewModel: OnboardingViewModel,
    onCompleteSetup: () -> Unit,
    onSkipClicked: () -> Unit = {},
    isOnboarding: Boolean = true,
    onBack: () -> Unit = {},
    onNavigateToCosmetics: (() -> Unit)? = null,
    equippedFrameId: String? = null,
    equippedBackgroundId: String? = null,
    modifier: Modifier = Modifier
) {
    val uiState by onboardingViewModel.uiState.collectAsState()
    val userProfileState = uiState.userProfileState

    var ageDropdownExpanded by remember { mutableStateOf(false) }

    val goldColor = Color(0xFFE2C068)
    val backgroundGradient = Brush.verticalGradient(
        colors = listOf(Color(0xFF021B20), Color(0xFF062C33))
    )

    val ageRanges = listOf("18–24", "25–34", "35–44", "45–54", "55+")
    val genders = listOf("Male", "Female", "Prefer not to say")

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(backgroundGradient)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .testTag("user_profile_setup_screen")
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
                        text = "Profili i Përdoruesit",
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
                            .testTag("profile_skip_button")
                    )
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            // Main Arched Container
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
            ) {
                TakvimiProfileBackground(
                    backgroundId = equippedBackgroundId,
                    scrimAlpha = 0.4f,
                    showPattern = true,
                    modifier = Modifier.fillMaxSize()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 24.dp, vertical = 24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        // Profile Background -> Avatar Frame -> Avatar -> Username identity stack
                        TakvimiAvatar(
                            frameId = equippedFrameId,
                            displayName = userProfileState.name,
                            size = 120.dp,
                            modifier = Modifier.testTag("user_profile_avatar_preview")
                        )

                        Spacer(modifier = Modifier.height(16.dp))

                        // Title & Subtitle
                        Text(
                            text = if (userProfileState.name.isNotBlank()) userProfileState.name else "Profili i Përdoruesit",
                            color = goldColor,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center
                        )

                        Spacer(modifier = Modifier.height(8.dp))

                        Text(
                            text = "Këto të dhëna janë opsionale dhe ju ndihmojnë të personalizoni përvojën tuaj në Takvim.",
                            color = Color(0xFFD0E1E4),
                            fontSize = 13.sp,
                            textAlign = TextAlign.Center,
                            lineHeight = 19.sp,
                            modifier = Modifier.padding(horizontal = 12.dp)
                        )

                        Spacer(modifier = Modifier.height(24.dp))

                        // Form Fields Box with Gold Border Container
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(Color(0xFF031E23).copy(alpha = 0.85f))
                                .border(1.dp, goldColor.copy(alpha = 0.8f), RoundedCornerShape(16.dp))
                                .padding(18.dp)
                        ) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(20.dp)
                        ) {
                            // 1. Name Field
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    text = "Name (Optional)",
                                    color = Color(0xFFE0E0E0),
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Medium
                                )

                                OutlinedTextField(
                                    value = userProfileState.name,
                                    onValueChange = { onboardingViewModel.updateUserName(it) },
                                    singleLine = true,
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedContainerColor = Color(0xFF072E34),
                                        unfocusedContainerColor = Color(0xFF072E34),
                                        focusedBorderColor = goldColor,
                                        unfocusedBorderColor = Color(0xFF1E4C54),
                                        focusedTextColor = Color.White,
                                        unfocusedTextColor = Color.White
                                    ),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("user_name_input")
                                )
                            }

                            // 2. Gender Selection
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    text = "Gender (Optional)",
                                    color = Color(0xFFE0E0E0),
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Medium
                                )

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    genders.forEach { genderOption ->
                                        val isSelected = userProfileState.gender.equals(genderOption, ignoreCase = true)
                                        Surface(
                                            onClick = { onboardingViewModel.updateGender(genderOption) },
                                            shape = RoundedCornerShape(10.dp),
                                            color = if (isSelected) goldColor else Color(0xFF072E34),
                                            border = BorderStroke(
                                                width = if (isSelected) 1.5.dp else 1.dp,
                                                color = if (isSelected) goldColor else Color(0xFF1E4C54)
                                            ),
                                            modifier = Modifier
                                                .weight(1f)
                                                .testTag("gender_chip_${genderOption.lowercase().replace(" ", "_")}")
                                        ) {
                                            Text(
                                                text = genderOption,
                                                color = if (isSelected) Color(0xFF021B20) else Color(0xFFE0E0E0),
                                                fontSize = 12.sp,
                                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                                textAlign = TextAlign.Center,
                                                modifier = Modifier.padding(vertical = 12.dp, horizontal = 4.dp)
                                            )
                                        }
                                    }
                                }
                            }

                            // 3. Age Range Dropdown
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    text = "Age Range (Optional)",
                                    color = Color(0xFFE0E0E0),
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Medium
                                )

                                Box(modifier = Modifier.fillMaxWidth()) {
                                    Surface(
                                        onClick = { ageDropdownExpanded = true },
                                        shape = RoundedCornerShape(12.dp),
                                        color = Color(0xFF072E34),
                                        border = BorderStroke(1.dp, Color(0xFF1E4C54)),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("age_range_dropdown")
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 16.dp, vertical = 14.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = userProfileState.ageRange,
                                                color = Color.White,
                                                fontSize = 14.sp,
                                                fontWeight = FontWeight.Medium
                                            )
                                            Icon(
                                                imageVector = Icons.Default.ArrowDropDown,
                                                contentDescription = "Select age range",
                                                tint = goldColor
                                            )
                                        }
                                    }

                                    DropdownMenu(
                                        expanded = ageDropdownExpanded,
                                        onDismissRequest = { ageDropdownExpanded = false },
                                        modifier = Modifier
                                            .fillMaxWidth(0.85f)
                                            .background(Color(0xFF072E34))
                                    ) {
                                        ageRanges.forEach { age ->
                                            DropdownMenuItem(
                                                text = { Text(age, color = Color.White) },
                                                onClick = {
                                                    onboardingViewModel.updateAgeRange(age)
                                                    ageDropdownExpanded = false
                                                }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(24.dp))

                    if (!isOnboarding && onNavigateToCosmetics != null) {
                        OutlinedButton(
                            onClick = onNavigateToCosmetics,
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.outlinedButtonColors(
                                contentColor = goldColor
                            ),
                            border = BorderStroke(1.5.dp, goldColor.copy(alpha = 0.8f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .testTag("open_cosmetics_catalog_button")
                        ) {
                            Text(
                                text = "🎨 Personalizo Kornizën & Sfondin",
                                fontSize = 15.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }

                        Spacer(modifier = Modifier.height(12.dp))
                    }

                    // Primary Action Button: Next / Ruaj Ndryshimet
                    Button(
                        onClick = {
                            onboardingViewModel.saveUserProfile()
                            if (isOnboarding) {
                                onCompleteSetup()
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
                            .testTag("complete_profile_next_button")
                    ) {
                        Text(
                            text = if (isOnboarding) "Next" else "Ruaj Ndryshimet",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}
}
