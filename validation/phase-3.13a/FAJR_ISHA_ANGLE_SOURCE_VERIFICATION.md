# Fajr and Isha Angle Source Verification — Phase 3.13A

## Scope
Verify Fajr/Isha angle sources.

## Findings
- `SetupState` defaults: customAnglesFajr 18.0, customAnglesIsha 16.5.
- `PrayerCalculationProfile.kt` defines `REGIONAL_REFERENCE_KOSOVO` with fajrAngle 18.0, ishaAngle 16.5.
- `CanonicalPrayerCalculator` uses `PrayerCalculationProfile.fromSettingsName()` and copies angles.
- HomeScreen displays hardcoded "18.0°" and "16.5°" for Kosovo.
- The UI values match the engine values for the Kosovo regional profile.

## Conclusion
Fajr/Isha angles are sourced from the profile and match the UI display. They are provisional and not officially verified.