# BIK Reference Inventory — Phase 3.7

## Scope
Repository-wide inventory of BIK-related references.

## Findings
BIK references occur in:
- Production source metadata and profiles: `KosovoRegionalPrayerProfile.kt`, `PrayerCalculationProfile.kt`, `CanonicalPrayerCalculator.kt`.
- UI and setup labels: `HomeScreen.kt`, `CalculationMethodScreen.kt`, `SetupState.kt`.
- Tests: `KosovoRegionalPrayerProfileTest.kt`, `PrayerPipelineAuditTest.kt`, `CanonicalPrayerCalculatorTest.kt`.
- Documentation: `docs/DATA_PROVENANCE.md`, `docs/PRAYER_CALCULATION_SPEC.md`.
- Historical validation reports under `validation/`.

No BIK annual timetable datasets are bundled in production assets. The project assets are classified as `ASTRONOMICAL_MWL` and sourced from NamazVakti.com.

## Conclusion
BIK references are metadata, profile, UI-label, test, and historical-documentation references. They are not production data dependencies.