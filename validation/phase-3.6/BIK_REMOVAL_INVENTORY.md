# BIK Removal Inventory — Phase 3.6

## Scope
Identify BIK-related production references.

## Findings
BIK-related references are limited to regional profile metadata and calculation profile naming. No BIK datasets or tables are bundled in production assets. Key references include:

- `app/src/main/java/com/example/engine/profiles/KosovoRegionalPrayerProfile.kt`
- `app/src/main/java/com/example/engine/PrayerCalculationProfile.kt`
- `app/src/main/java/com/example/engine/CanonicalPrayerCalculator.kt`
- `app/src/main/java/com/example/ui/screens/HomeScreen.kt`
- `app/src/main/java/com/example/ui/screens/setup/CalculationMethodScreen.kt`
- `app/src/main/java/com/example/ui/screens/setup/SetupState.kt`
- Test files referencing "Regional Reference"

## Conclusion
BIK-related references are confined to methodology metadata and UI labels. No BIK datasets are bundled. Removal can be planned in a future controlled cleanup phase. No files were modified.