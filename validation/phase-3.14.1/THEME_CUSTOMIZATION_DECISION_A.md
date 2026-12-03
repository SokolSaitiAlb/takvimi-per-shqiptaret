# Theme Customization — Decision A — Phase 3.14.1

## Scope
Investigate theme customization.

## Findings
- Theme customization is accessible via `ThemeCustomizationRoute` in `MainActivity.kt:595`.
- Settings screen has a "Përzgjedhja e Temës" card that navigates to theme customization.
- `OnboardingDataStore` and `OnboardingViewModel` persist theme state.
- Saved themes are stored in `ThemeState.savedThemes`.
- No onboarding completion dependency was found in the inspected theme code.

## Conclusion
Advanced theme customization should be relocated to Settings. Onboarding may retain a basic theme selector if it provides meaningful value. Existing theme data must be preserved. No removal of theme functionality is recommended.