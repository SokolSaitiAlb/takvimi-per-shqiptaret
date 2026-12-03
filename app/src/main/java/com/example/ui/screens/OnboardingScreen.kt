package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.screens.onboarding.MissionPage
import com.example.ui.screens.onboarding.PrivacyPage
import com.example.ui.screens.onboarding.WelcomePage
import com.example.ui.screens.setup.SetupNavHost
import com.example.R
import com.example.ui.theme.OnboardingColors
import com.example.ui.viewmodels.AppViewModel
import com.example.ui.viewmodels.OnboardingViewModel
import kotlinx.coroutines.launch

@Composable
fun OnboardingScreen(
    viewModel: AppViewModel,
    modifier: Modifier = Modifier,
    onboardingViewModel: OnboardingViewModel = viewModel()
) {
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val pagerState = rememberPagerState(initialPage = 0, pageCount = { 3 })
    val selectedLanguage by onboardingViewModel.selectedLanguage.collectAsState()

    var showSetupFlow by remember { mutableStateOf(false) }
    var showFinale by remember { mutableStateOf(false) }
    var hasFinished by remember { mutableStateOf(false) }

    val reducedMotion = remember {
        try {
            android.provider.Settings.Global.getFloat(
                context.contentResolver,
                android.provider.Settings.Global.ANIMATOR_DURATION_SCALE,
                1f
            ) == 0f
        } catch (e: Exception) {
            false
        }
    }

    val onFinishFirstLaunch: () -> Unit = {
        onboardingViewModel.completeOnboarding {
            scope.launch {
                viewModel.locationRepository.completeFirstLaunch()
                viewModel.refreshAllData()
            }
        }
    }

    AnimatedContent(
        targetState = when {
            showFinale -> 2
            showSetupFlow -> 1
            else -> 0
        },
        transitionSpec = { fadeIn() togetherWith fadeOut() },
        label = "onboarding_transition"
    ) { state ->
        when (state) {
            2 -> OnboardingFinale(
                reducedMotion = reducedMotion,
                onComplete = {
                    if (!hasFinished) {
                        hasFinished = true
                        onFinishFirstLaunch()
                    }
                }
            )
            1 -> SetupNavHost(
                onSetupCompleted = { showFinale = true },
                modifier = modifier
            )
            else -> {
            Box(
                modifier = modifier
                    .fillMaxSize()
                    .background(OnboardingColors.BackgroundGradient)
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .testTag("onboarding_screen")
            ) {
                Column(
                    modifier = Modifier.fillMaxSize()
                ) {
                    // Top Bar with "Skip" option
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 24.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.End,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Skip",
                            color = OnboardingColors.TextGold,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier
                                .clickable { showSetupFlow = true }
                                .testTag("skip_button")
                        )
                    }

                    // Horizontal Pager for 3 Pages
                    HorizontalPager(
                        state = pagerState,
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                    ) { page ->
                        when (page) {
                            0 -> WelcomePage(
                                selectedLanguage = selectedLanguage,
                                onLanguageSelected = { lang -> onboardingViewModel.setLanguage(lang) },
                                onNextClicked = {
                                    scope.launch { pagerState.animateScrollToPage(1) }
                                },
                                onRestoreClicked = { showSetupFlow = true },
                                onAboutUsClicked = { scope.launch { pagerState.animateScrollToPage(1) } }
                            )
                            1 -> MissionPage(
                                selectedLanguage = selectedLanguage,
                                onNextClicked = {
                                    scope.launch { pagerState.animateScrollToPage(2) }
                                },
                                onReadMoreClicked = { scope.launch { pagerState.animateScrollToPage(2) } }
                            )
                            2 -> PrivacyPage(
                                selectedLanguage = selectedLanguage,
                                onCompleteClicked = { showSetupFlow = true },
                                onPrivacyPolicyClicked = { showSetupFlow = true }
                            )
                        }
                    }

                    // 3-Dot Page Indicator
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 12.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        repeat(3) { index ->
                            val isSelected = pagerState.currentPage == index
                            Box(
                                modifier = Modifier
                                    .padding(horizontal = 4.dp)
                                    .size(if (isSelected) 10.dp else 8.dp)
                                    .clip(CircleShape)
                                    .background(if (isSelected) OnboardingColors.ActiveDot else OnboardingColors.InactiveDot)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                }
            }
        }
    }
}


}
@Composable
private fun OnboardingFinale(
    reducedMotion: Boolean,
    onComplete: () -> Unit
) {
    val scope = rememberCoroutineScope()
    val step = remember { Animatable(0f) }
    val zoom = remember { Animatable(1f) }
    val transitionAlpha = remember { Animatable(0f) }

    LaunchedEffect(Unit) {
        if (reducedMotion) {
            kotlinx.coroutines.delay(300)
            onComplete()
            return@LaunchedEffect
        }
        step.animateTo(1f, animationSpec = tween(400))
        kotlinx.coroutines.delay(200)
        step.animateTo(2f, animationSpec = tween(400))
        kotlinx.coroutines.delay(200)
        transitionAlpha.animateTo(1f, animationSpec = tween(600))
        zoom.animateTo(1.2f, animationSpec = tween(600))
        onComplete()
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Image(
            painter = painterResource(id = R.drawable.kaaba_doors_closed),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
            alpha = 1f - step.value.coerceIn(0f, 1f)
        )
        Image(
            painter = painterResource(id = R.drawable.kaaba_doors_half_open),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
            alpha = if (step.value in 0f..1f) step.value else (2f - step.value).coerceIn(0f, 1f)
        )
        Image(
            painter = painterResource(id = R.drawable.kaaba_doors_fully_open),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
            alpha = (step.value - 1f).coerceIn(0f, 1f)
        )
        Image(
            painter = painterResource(id = R.drawable.kaaba_doors_transition),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    scaleX = zoom.value
                    scaleY = zoom.value
                },
            alpha = transitionAlpha.value
        )
    }
}


