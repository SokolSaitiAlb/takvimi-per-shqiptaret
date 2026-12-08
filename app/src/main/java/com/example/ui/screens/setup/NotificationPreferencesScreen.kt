package com.example.ui.screens.setup

import android.Manifest
import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.OnboardingColors
import com.google.accompanist.permissions.ExperimentalPermissionsApi
import com.google.accompanist.permissions.isGranted
import com.google.accompanist.permissions.rememberPermissionState

@OptIn(ExperimentalPermissionsApi::class)
@Composable
fun NotificationPreferencesScreen(
    state: SetupState,
    onNotificationsEnabledChanged: (Boolean) -> Unit,
    onCycleSound: (String) -> Unit,
    onSaveClicked: () -> Unit,
    onSkipClicked: () -> Unit,
    modifier: Modifier = Modifier
) {
    val postNotificationPermissionState = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        rememberPermissionState(permission = Manifest.permission.POST_NOTIFICATIONS)
    } else {
        null
    }

    val scrollState = rememberScrollState()

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(OnboardingColors.BackgroundGradient)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .testTag("notification_preferences_screen")
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 20.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top Bar with Skip Option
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
                        .testTag("skip_notifications_button")
                )
            }

            // Arch Framed Main Container
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .clip(RoundedCornerShape(topStart = 140.dp, topEnd = 140.dp, bottomStart = 24.dp, bottomEnd = 24.dp))
                    .border(
                        width = 1.dp,
                        color = OnboardingColors.GoldBorder,
                        shape = RoundedCornerShape(topStart = 140.dp, topEnd = 140.dp, bottomStart = 24.dp, bottomEnd = 24.dp)
                    )
                    .background(OnboardingColors.CardBackground)
                    .padding(20.dp),
                contentAlignment = Alignment.TopCenter
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(scrollState)
                ) {
                    Spacer(modifier = Modifier.height(4.dp))

                    // Bell Top Icon
                    Box(
                        modifier = Modifier
                            .size(90.dp)
                            .clip(CircleShape)
                            .border(1.5.dp, OnboardingColors.GoldBorder, CircleShape)
                            .background(Color(0xFF03191D)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Notifications,
                            contentDescription = "Notifications Bell",
                            tint = OnboardingColors.PrimaryGold,
                            modifier = Modifier.size(50.dp)
                        )
                    }

                    // Title
                    Text(
                        text = "Notification Preferences",
                        color = OnboardingColors.TextGold,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center
                    )

                    // Description
                    Text(
                        text = "Configure notifications to help you stay connected with your prayers throughout the day.",
                        color = OnboardingColors.TextLightGray,
                        fontSize = 13.5.sp,
                        lineHeight = 18.sp,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 8.dp)
                    )

                    Spacer(modifier = Modifier.height(6.dp))

                    // Preferences Card with Gold Border
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, OnboardingColors.GoldBorder, RoundedCornerShape(14.dp)),
                        shape = RoundedCornerShape(14.dp),
                        color = Color(0xFF03191D)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            // Master Switch Row
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Enable Prayer Notifications",
                                    color = OnboardingColors.TextWhite,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold
                                )

                                Switch(
                                    checked = state.notificationsEnabled,
                                    onCheckedChange = { checked ->
                                        onNotificationsEnabledChanged(checked)
                                        if (checked && postNotificationPermissionState != null) {
                                            postNotificationPermissionState.launchPermissionRequest()
                                        }
                                    },
                                    colors = SwitchDefaults.colors(
                                        checkedThumbColor = Color(0xFF021B20),
                                        checkedTrackColor = OnboardingColors.PrimaryGold,
                                        uncheckedThumbColor = OnboardingColors.TextMuted,
                                        uncheckedTrackColor = Color(0xFF03191D)
                                    ),
                                    modifier = Modifier.testTag("enable_prayer_notifications_switch")
                                )
                            }

                            HorizontalDivider(
                                color = OnboardingColors.GoldBorder.copy(alpha = 0.3f),
                                thickness = 1.dp
                            )

                            // List of Prayers
                            val prayers = listOf("Fajr", "Sunrise", "Dhuhr", "Asr", "Maghrib", "Isha")
                            prayers.forEach { prayer ->
                                val setting = state.prayerNotifications[prayer] ?: PrayerNotificationSetting(prayer)
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 4.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column {
                                        Text(
                                            text = prayer,
                                            color = OnboardingColors.TextWhite,
                                            fontSize = 14.5.sp,
                                            fontWeight = FontWeight.Medium
                                        )
                                        Text(
                                            text = setting.sound,
                                            color = OnboardingColors.TextMuted,
                                            fontSize = 12.5.sp
                                        )
                                    }

                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Text(
                                            text = "Test",
                                            color = OnboardingColors.TextGold,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Medium,
                                            textDecoration = TextDecoration.Underline,
                                            modifier = Modifier
                                                .clickable { /* Test sound playback */ }
                                                .padding(horizontal = 4.dp)
                                        )

                                        IconButton(
                                            onClick = { onCycleSound(prayer) },
                                            modifier = Modifier.size(28.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                                contentDescription = "Change sound for $prayer",
                                                tint = OnboardingColors.PrimaryGold
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Save Action Button
            Button(
                onClick = {
                    if (postNotificationPermissionState != null && !postNotificationPermissionState.status.isGranted) {
                        postNotificationPermissionState.launchPermissionRequest()
                    }
                    onSaveClicked()
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("save_notifications_button"),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = OnboardingColors.PrimaryGold,
                    contentColor = Color(0xFF021B20)
                )
            ) {
                Text(
                    text = "Save Notifications",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}
