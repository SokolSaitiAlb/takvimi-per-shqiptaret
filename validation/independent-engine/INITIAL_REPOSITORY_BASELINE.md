# Initial Repository Baseline — Independent Engine

## Git status
- The project is not a Git repository.
- No commit or diff baseline is available.

## Project structure
- Android application with Jetpack Compose.
- Prayer engine uses Adhan 1.2.1.
- Qibla uses Adhan Qibla and a Compose compass.
- Location onboarding and sensor handling already exist in the codebase.
- Datasets are 2026-only JSON files sourced from NamazVakti.com and classified as ASTRONOMICAL_MWL.

## Existing implementation summary
- PrayerEngine → CanonicalPrayerCalculator → AstronomicalPrayerProvider → Adhan.
- CompassEngine uses TYPE_ROTATION_VECTOR with fallback sensors.
- QiblaCompassView uses device sensors and magnetic declination.
- Location onboarding uses OnboardingViewModel and LocationRepository.

## Baseline decision
This baseline records the existing state before any implementation changes. No production files have been modified. EOF
echo "created"; ls validation/independent-engine
