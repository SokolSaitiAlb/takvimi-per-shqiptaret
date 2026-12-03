package com.example.ui.screens.setup

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.preferences.defaultTimezoneFor
import com.example.ui.screens.setup.qibla.QiblaSetupScreen
import com.example.ui.screens.setup.theme.ThemeCustomizationScreen
import com.example.ui.screens.setup.theme.UserProfileSetupScreen
import com.example.ui.viewmodels.OnboardingViewModel
import java.util.TimeZone

@Composable
fun SetupNavHost(
    onSetupCompleted: () -> Unit,
    modifier: Modifier = Modifier,
    setupViewModel: SetupViewModel = viewModel(),
    onboardingViewModel: OnboardingViewModel = viewModel()
) {
    val state by setupViewModel.uiState.collectAsState()

    val finishSetup: () -> Unit = {
        onboardingViewModel.completeOnboarding {
            setupViewModel.completeSetup(onFinished = onSetupCompleted)
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        AnimatedContent(
            targetState = state.currentStep,
            transitionSpec = { fadeIn() togetherWith fadeOut() },
            label = "setup_step_transition"
        ) { step ->
            when (step) {
                0 -> LocationSetupScreen(
                    onAutoLocationSelected = {
                        setupViewModel.fetchAutoLocation {
                            setupViewModel.setStep(1)
                        }
                    },
                    onManualLocationSelected = {
                        setupViewModel.setStep(10) // 10 is Manual Search
                    },
                    onSkipClicked = finishSetup
                )
                10 -> ManualLocationSearchScreen(
                    onLocationSelected = { address ->
                        val cityName = address.locality ?: address.subAdminArea ?: address.adminArea ?: "Unknown"
                        val countryCode = address.countryCode ?: "xk"
                        val tz = defaultTimezoneFor(countryCode)
                        setupViewModel.setAutoLocationEnabled(false, cityName, address.latitude, address.longitude, tz, countryCode)
                        setupViewModel.setStep(1)
                    },
                    onBack = {
                        setupViewModel.setStep(0)
                    }
                )
                1 -> CalculationMethodScreen(
                    state = state,
                    onConfirmClicked = {
                        setupViewModel.setStep(2)
                    },
                    onSkipClicked = finishSetup
                )
                2 -> NotificationPreferencesScreen(
                    state = state,
                    onNotificationsEnabledChanged = { enabled ->
                        setupViewModel.setNotificationsEnabled(enabled)
                    },
                    onCycleSound = { prayer ->
                        setupViewModel.cyclePrayerSound(prayer)
                    },
                    onSaveClicked = {
                        setupViewModel.setStep(3)
                    },
                    onSkipClicked = finishSetup
                )
                3 -> QiblaSetupScreen(
                    onConfirmClicked = {
                        setupViewModel.setStep(4)
                    },
                    onSkipClicked = finishSetup
                )
                4 -> ThemeCustomizationScreen(
                    onboardingViewModel = onboardingViewModel,
                    onContinueToProfile = {
                        setupViewModel.setStep(5)
                    },
                    onSkipClicked = finishSetup
                )
                5 -> UserProfileSetupScreen(
                    onboardingViewModel = onboardingViewModel,
                    onCompleteSetup = {
                        setupViewModel.setStep(6)
                    },
                    onSkipClicked = finishSetup
                )
                6 -> com.example.ui.screens.supporter.SupporterOnboardingScreen(
                    onContinueClicked = finishSetup
                )
            }
        }
    }
}
