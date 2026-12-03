package com.example.ui.screens.setup.qibla

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.theme.OnboardingColors

@Composable
fun QiblaSetupScreen(
    onConfirmClicked: () -> Unit,
    onSkipClicked: () -> Unit = {},
    showSkipButton: Boolean = true,
    subtitleText: String? = "Choose Qibla compass style",
    modifier: Modifier = Modifier,
    viewModel: QiblaViewModel = viewModel()
) {
    val state by viewModel.uiState.collectAsState()
    val listState = rememberLazyListState()

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(OnboardingColors.BackgroundGradient)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .testTag("qibla_setup_screen")
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 20.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top Bar with Optional Skip Button
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (showSkipButton) {
                    Text(
                        text = "Skip",
                        color = OnboardingColors.TextGold,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier
                            .clickable { onSkipClicked() }
                            .testTag("skip_qibla_button")
                    )
                } else {
                    Spacer(modifier = Modifier.height(24.dp))
                }
            }

            // Main Arched Container Framed in Gold
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .clip(RoundedCornerShape(topStart = 150.dp, topEnd = 150.dp, bottomStart = 24.dp, bottomEnd = 24.dp))
                    .border(
                        width = 1.dp,
                        color = OnboardingColors.GoldBorder,
                        shape = RoundedCornerShape(topStart = 150.dp, topEnd = 150.dp, bottomStart = 24.dp, bottomEnd = 24.dp)
                    )
                    .background(OnboardingColors.CardBackground)
                    .padding(16.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxSize()
                ) {
                    Spacer(modifier = Modifier.height(12.dp))

                    // 1. Central Animating Compass Preview
                    QiblaPreview(
                        style = state.selectedStyle,
                        headingAngle = state.headingAngle,
                        qiblaBearing = state.qiblaBearing,
                        modifier = Modifier.padding(vertical = 8.dp)
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    // 2. Titles & 11-Style Selector Box
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Qibla Setup",
                            color = OnboardingColors.TextGold,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center
                        )

                        Spacer(modifier = Modifier.height(4.dp))

                        Text(
                            text = subtitleText ?: "Choose Qibla compass style",
                            color = OnboardingColors.TextLightGray,
                            fontSize = 14.sp,
                            textAlign = TextAlign.Center
                        )

                        Spacer(modifier = Modifier.height(14.dp))

                        // 3. Horizontal 11-Style Selector List enclosed in a Gold-bordered Box
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.dp, OnboardingColors.GoldBorder, RoundedCornerShape(16.dp)),
                            shape = RoundedCornerShape(16.dp),
                            color = Color(0xFF03191D)
                        ) {
                            LazyRow(
                                state = listState,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 12.dp, horizontal = 8.dp)
                                    .testTag("qibla_styles_lazy_row"),
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                items(QiblaStyle.allStyles, key = { it.id }) { style ->
                                    QiblaSelectorItem(
                                        style = style,
                                        isSelected = style.index == state.selectedStyleIndex,
                                        onSelect = {
                                            viewModel.selectStyle(style.index)
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Action Button: Confirm Qibla Setup
            Button(
                onClick = {
                    viewModel.confirmSetup(onCompleted = onConfirmClicked)
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("confirm_qibla_setup_button"),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = OnboardingColors.PrimaryGold,
                    contentColor = Color(0xFF021B20)
                )
            ) {
                Text(
                    text = "Confirm Qibla Setup",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}
