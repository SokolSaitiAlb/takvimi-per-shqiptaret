package com.example.ui.screens.setup

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.OnboardingColors

@Composable
fun CalculationMethodScreen(
    state: SetupState,
    onConfirmClicked: () -> Unit,
    onSkipClicked: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(OnboardingColors.BackgroundGradient)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .testTag("calculation_method_screen")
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
                        .testTag("skip_calculation_button")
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
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    // Circle Prayer Mat + Clock Icon
                    Box(
                        modifier = Modifier
                            .size(120.dp)
                            .clip(CircleShape)
                            .border(1.5.dp, OnboardingColors.GoldBorder, CircleShape)
                            .background(Color(0xFF03191D)),
                        contentAlignment = Alignment.Center
                    ) {
                        PrayerMatClockIcon(modifier = Modifier.size(75.dp))
                    }

                    Spacer(modifier = Modifier.height(20.dp))

                    // Title
                    Text(
                        text = "Prayer Calculation Method",
                        color = OnboardingColors.TextGold,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    // Subtitle
                    Text(
                        text = "Select the calculation method that matches your local mosque or preferred school of thought.",
                        color = OnboardingColors.TextLightGray,
                        fontSize = 14.sp,
                        lineHeight = 19.sp,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 8.dp)
                    )

                    Spacer(modifier = Modifier.height(20.dp))

                    // Structured Info Card (Gold Border)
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
                            // Header Location
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = if (state.autoDetectedLocation.isBlank()) "Location: unavailable" else "Auto-Detected Location: ",
                                    color = OnboardingColors.TextLightGray,
                                    fontSize = 13.sp
                                )
                                Text(
                                    text = if (state.autoDetectedLocation.isBlank()) "" else state.autoDetectedLocation,
                                    color = OnboardingColors.TextGold,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }

                            HorizontalDivider(
                                color = OnboardingColors.GoldBorder.copy(alpha = 0.3f),
                                thickness = 1.dp
                            )

                            // Active Radio Selection
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Regional Reference (Kosova)",
                                        color = OnboardingColors.TextWhite,
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "Status: APPROXIMATION_ONLY (Kosovo 18.0° / 16.5° · Hanefi)",
                                        color = OnboardingColors.PrimaryGold,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }

                                RadioButton(
                                    selected = true,
                                    onClick = null,
                                    colors = RadioButtonDefaults.colors(
                                        selectedColor = OnboardingColors.PrimaryGold,
                                        unselectedColor = OnboardingColors.TextMuted
                                    )
                                )
                            }

                            // Details List
                            Column(
                                modifier = Modifier.padding(top = 4.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                DetailRow(
                                    label = "Calculation Method",
                                    value = "${state.selectedCalculationMethod}\n18.0° / 16.5°"
                                )
                                DetailRow(
                                    label = "Llogaritja Rajonale",
                                    value = "APPROXIMATION_ONLY\n(Kosovo Engine: Fajr 18°, Isha 16.5°, Asr Hanefi)"
                                )
                                DetailRow(
                                    label = "Custom Angles",
                                    value = "Fajr ${state.customAnglesFajr}° / Isha ${state.customAnglesIsha}°"
                                )
                                DetailRow(
                                    label = "Manual Corrections",
                                    value = state.manualCorrections.joinToString(", ")
                                )
                                DetailRow(
                                    label = "Asr Calculation - Madhab",
                                    value = state.asrMadhab
                                )
                                DetailRow(
                                    label = "High Latitude Adjustment",
                                    value = state.highLatitudeRule
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Action Button
            Button(
                onClick = onConfirmClicked,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("confirm_calculation_method_button"),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = OnboardingColors.PrimaryGold,
                    contentColor = Color(0xFF021B20)
                )
            ) {
                Text(
                    text = "Confirm Calculation Method",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
private fun DetailRow(label: String, value: String) {
    Column {
        Text(
            text = label,
            color = OnboardingColors.TextMuted,
            fontSize = 12.5.sp
        )
        Text(
            text = value,
            color = OnboardingColors.TextLightGray,
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium
        )
    }
}

@Composable
private fun PrayerMatClockIcon(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val gold = Color(0xFFE2C068)

        // Draw Mat Outline
        val matPath = Path().apply {
            moveTo(w * 0.25f, h * 0.20f)
            lineTo(w * 0.75f, h * 0.20f)
            lineTo(w * 0.75f, h * 0.80f)
            lineTo(w * 0.25f, h * 0.80f)
            close()
        }
        drawPath(matPath, color = gold)

        // Fringes on top & bottom
        for (i in 0..6) {
            val x = w * (0.28f + i * 0.07f)
            drawLine(gold, Offset(x, h * 0.14f), Offset(x, h * 0.20f), strokeWidth = 3f)
            drawLine(gold, Offset(x, h * 0.80f), Offset(x, h * 0.86f), strokeWidth = 3f)
        }

        // Clock Circle in top corner
        drawCircle(
            color = Color(0xFF03191D),
            radius = w * 0.16f,
            center = Offset(w * 0.70f, h * 0.30f)
        )
        drawCircle(
            color = gold,
            radius = w * 0.14f,
            center = Offset(w * 0.70f, h * 0.30f),
            style = androidx.compose.ui.graphics.drawscope.Stroke(width = 3f)
        )
        // Clock Hands
        drawLine(gold, Offset(w * 0.70f, h * 0.30f), Offset(w * 0.70f, h * 0.22f), strokeWidth = 3f)
        drawLine(gold, Offset(w * 0.70f, h * 0.30f), Offset(w * 0.76f, h * 0.30f), strokeWidth = 3f)
    }
}
