# Current Onboarding Architecture — Phase 3.14

## Scope
Actual screen inventory and navigation flow.

## Findings
- `OnboardingScreen.kt` uses a 3-page HorizontalPager: WelcomePage, MissionPage, PrivacyPage.
- Skip button sets `showSetupFlow = true`.
- After onboarding, `SetupNavHost` runs with `onSetupCompleted` calling `completeOnboarding`.
- Onboarding completion persists via `OnboardingDataStore`.
- Location, Qibla, and calculation setup occur in `SetupNavHost`.

## Conclusion
The onboarding flow is a two-stage process: welcome pages followed by setup flow. All existing screens are accounted for.