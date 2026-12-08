package com.example.ui.screens.setup

import android.Manifest
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.OnboardingColors
import com.google.accompanist.permissions.ExperimentalPermissionsApi
import com.google.accompanist.permissions.rememberMultiplePermissionsState

@OptIn(ExperimentalPermissionsApi::class)
@Composable
fun LocationSetupScreen(
    onAutoLocationSelected: () -> Unit,
    onManualLocationSelected: () -> Unit,
    onSkipClicked: () -> Unit,
    modifier: Modifier = Modifier
) {
    val locationPermissionsState = rememberMultiplePermissionsState(
        permissions = listOf(
            Manifest.permission.ACCESS_FINE_LOCATION,
            Manifest.permission.ACCESS_COARSE_LOCATION
        )
    )

    LaunchedEffect(locationPermissionsState.allPermissionsGranted) {
        if (locationPermissionsState.allPermissionsGranted && locationPermissionsState.shouldShowRationale.not()) {
            // Permission granted after prompt
            // Note: only trigger if user actively clicked, handled in button click
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(OnboardingColors.BackgroundGradient)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .testTag("location_setup_screen")
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 20.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top Bar with Skip Button
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Skip",
                    color = OnboardingColors.TextGold,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier
                        .clickable { onSkipClicked() }
                        .testTag("skip_location_button")
                )
            }

            // Arch Framed Main Container
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .clip(RoundedCornerShape(topStart = 160.dp, topEnd = 160.dp, bottomStart = 24.dp, bottomEnd = 24.dp))
                    .border(
                        width = 1.dp,
                        color = OnboardingColors.GoldBorder,
                        shape = RoundedCornerShape(topStart = 160.dp, topEnd = 160.dp, bottomStart = 24.dp, bottomEnd = 24.dp)
                    )
                    .background(OnboardingColors.CardBackground)
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    // Top Circle Pin Icon
                    Box(
                        modifier = Modifier
                            .size(130.dp)
                            .clip(CircleShape)
                            .border(1.5.dp, OnboardingColors.GoldBorder, CircleShape)
                            .background(Color(0xFF03191D)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.LocationOn,
                            contentDescription = "Location Pin",
                            tint = OnboardingColors.PrimaryGold,
                            modifier = Modifier.size(70.dp)
                        )
                    }

                    Spacer(modifier = Modifier.height(24.dp))

                    // Title
                    Text(
                        text = "Accurate Prayer Times",
                        color = OnboardingColors.TextGold,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    // Body Paragraph 1
                    Text(
                        text = "The Salat (5 daily prayers) is the second pillar of Islam and the first thing that we will account for on the day of judgment. InshaAllah this app will help you stay on track and perform them on time.",
                        color = OnboardingColors.TextLightGray,
                        fontSize = 14.sp,
                        lineHeight = 20.sp,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 4.dp)
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    // Body Paragraph 2 (Italicized guidance)
                    Text(
                        text = "When Automatic Location is enabled, Takvimi për Shqiptarët uses your device location to calculate accurate prayer times for your current area. Your location remains on your device and is not stored or shared with third parties.",
                        color = OnboardingColors.TextLightGray.copy(alpha = 0.9f),
                        fontSize = 13.sp,
                        fontStyle = FontStyle.Italic,
                        lineHeight = 18.sp,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 4.dp)
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    // Body Paragraph 3 (Privacy explanation)
                    Text(
                        text = "When using Manual Location, only the location you select will be used to calculate prayer times. Your location data remains on your device and is not shared with third parties.",
                        color = OnboardingColors.TextLightGray.copy(alpha = 0.85f),
                        fontSize = 12.5.sp,
                        fontStyle = FontStyle.Italic,
                        lineHeight = 17.sp,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 4.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Action Buttons Section
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Primary Gold Button: Enable Automatic Location
                Button(
                    onClick = {
                        if (locationPermissionsState.allPermissionsGranted) {
                            onAutoLocationSelected()
                        } else {
                            locationPermissionsState.launchMultiplePermissionRequest()
                            onAutoLocationSelected()
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("enable_auto_location_button"),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = OnboardingColors.PrimaryGold,
                        contentColor = Color(0xFF021B20)
                    )
                ) {
                    Text(
                        text = "Enable Automatic Location",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                // OR Divider Text
                Text(
                    text = "OR",
                    color = OnboardingColors.TextGold,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium
                )

                // Secondary Outlined Button: Enter Location Manually
                OutlinedButton(
                    onClick = onManualLocationSelected,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("enter_manual_location_button"),
                    shape = RoundedCornerShape(12.dp),
                    border = CardDefaults.outlinedCardBorder().copy(
                        brush = androidx.compose.ui.graphics.SolidColor(OnboardingColors.GoldBorder)
                    ),
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = OnboardingColors.PrimaryGold
                    )
                ) {
                    Text(
                        text = "Enter Location Manually",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}
