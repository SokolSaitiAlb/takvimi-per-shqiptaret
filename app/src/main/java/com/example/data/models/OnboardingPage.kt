package com.example.data.models

sealed class OnboardingPage(
    val title: String,
    val pageIndex: Int
) {
    object Welcome : OnboardingPage("Welcome", 0)
    object Mission : OnboardingPage("Mission", 1)
    object Privacy : OnboardingPage("Privacy", 2)
}
