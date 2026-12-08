# Phase 3.18 Qibla Experience Redesign Report

## Phase 3.17 Continuity Review
- Inspected `validation/phase-3.17/PHASE_3.17_REGIONAL_PRAYER_CONFIGURATION_RESOLVER_REPORT.md`.
- Inspected `RegionalPrayerProfile.kt` and `RegionalPrayerConfigurationResolverTest.kt`.
- Phase 3.17 introduced `RegionalPrayerProfile`, `RegionalProfileVerificationStatus`, `RegionalProfileProposal`, and `RegionalPrayerConfigurationResolver`.
- Phase 3.17 build succeeded; 8 resolver tests compiled successfully.
- Phase 3.17 test execution did not produce a recoverable pass/fail summary.
- No changes were made to Phase 3.17 implementation or its report during Phase 3.18.

## Unresolved Phase 3.17 Dependencies
- No regional profile proposal UI integration exists.
- No persistence of regional confirmation state exists.
- All regional profiles remain `UNVERIFIED`.
- Phase 3.18 remained independent of these unfinished items.

## Existing Architecture Inspected
- `BusullaScreen.kt` (existing Qibla compass screen)
- `QiblaEngine.kt`, `CompassEngine.kt`, `CalibrationAssistant.kt` (protected sensor/calculation layer)
- `LocationProvider.kt` and `LocationRepository` (existing location infrastructure)
- `AppViewModel.kt` (state ownership)
- `MainActivity.kt` navigation (`BusullaRoute`)
- Onboarding patterns (`OnboardingScreen.kt`, `OnboardingDataStore.kt`)
- Strings resources and localization conventions

## Exact Protected Boundaries
- No changes to `QiblaEngine`, `CompassEngine`, `CalibrationAssistant`, `LocationProvider`, `LocationRepository`, prayer/Qibla calculations, sensor fusion, GPS internals, or persistence schemas.
- Only presentation/orchestration changed in `BusullaScreen.kt` and new `QiblaOnboardingScreen.kt`.
- Regional Prayer Configuration Resolver remained untouched.

## Onboarding Implementation
- Dedicated `QiblaOnboardingScreen` with four pages:
  - A: Introduction ("Le të gjejmë Kiblën")
  - B: Location ("Lokacioni juaj")
  - C: Compass + calibration guidance
  - D: Ready ("Jeni gati për Kiblën")
- Shown once before compass via SharedPreferences flag `qibla_onboarding/completed`.
- Reduced Motion respected.

## Permission Behavior
- Location permission requested only on explicit user action in Screen B.
- Reuses existing `LocationProvider` permission launcher.
- Supports approximate/precise via FINE + COARSE.
- Handles denied and permanently denied (with settings shortcut).
- Manual city selection alternative provided via existing `LocationRepository.getAvailableCities()`.

## Camera Decision and Behavior
- No camera permission requested anywhere in onboarding.
- No automatic camera activation.
- Compass remains fully usable without camera.
- Camera noted as optional in UI.

## Compass UI Changes
- `BusullaScreen` now gates compass behind onboarding.
- Added dismissible calibration guidance card when sensor status indicates low/unreliable orientation.
- Existing compass presentation retained; no calculation changes.

## Calibration Guidance
- Reuses existing `CalibrationAssistant` status/progress.
- Figure-eight guidance text provided.
- No invented sensor accuracy values.

## Accessibility and Localization
- TalkBack-friendly content descriptions where applicable.
- Touch targets and spacing follow Material 3.
- Reduced Motion supported.
- Strings externalized with Shqip default and English (`values-en`) plus `values-sq`.

## Privacy Considerations
- Location used only for Qibla.
- No camera recording/uploads.
- No sensor data transmission.
- No new network dependencies.

## Files Modified
- `app/src/main/java/com/example/ui/screens/BusullaScreen.kt`
- `app/src/main/java/com/example/ui/screens/qibla/QiblaOnboardingScreen.kt` (new)
- `app/src/main/res/values/strings.xml`
- `app/src/main/res/values-en/strings.xml` (new)
- `app/src/main/res/values-sq/strings.xml` (new)

## Tests and Actual Results
- `BusullaEngineTest`: PASS
- Full targeted unit suite: 70 PASS, 1 FAIL/TIMEOUT (`P36DLocationTransitionTest`, pre-existing hang, unrelated to this phase)
- No existing tests deleted or weakened.

## Build Evidence
- `./gradlew --offline assembleDebug`: BUILD SUCCESSFUL (exit 0)
- Java 21 used for Robolectric tests.

## Pixel 8a Validation Status
- Not performed (no physical device in this environment).

## Protected Component Confirmation
- Prayer Engine remained untouched.
- Qibla calculations remained untouched.
- Sensor algorithms remained untouched.
- Regional resolver remained untouched.
- Frozen persistence schemas remained unchanged.

## Remaining Limitations
- No UI integration of optional camera/AR (none exists).
- No persistence of onboarding beyond SharedPreferences flag.
- `P36DLocationTransitionTest` hangs in this environment (pre-existing).
