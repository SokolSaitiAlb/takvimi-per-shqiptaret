package com.example.ui.screens.supporter

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.viewmodels.SupporterOnboardingViewModel

/**
 * Forwarding facade preserving backward compatibility with existing navigation calls,
 * delegating directly to the canonical [com.albkestrel.takvimi_per_shqiptaret.SupporterOnboardingScreen].
 */
@Composable
fun SupporterOnboardingScreen(
    onContinueClicked: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: SupporterOnboardingViewModel = viewModel()
) {
    com.albkestrel.takvimi_per_shqiptaret.SupporterOnboardingScreen(
        onContinueClicked = onContinueClicked,
        modifier = modifier,
        viewModel = viewModel
    )
}
