# Architecture Design — Phase 3.2

## Minimum-Change Design

Preserve the existing call flow:

`PrayerEngine → CanonicalPrayerCalculator → AstronomicalPrayerProvider → Adhan 1.2.1`

## Conceptual Responsibilities

| Layer | Purpose | Inputs | Outputs | Ownership | Existing Equivalent | Refactoring Requirement | Compatibility Risks |
|---|---|---|---|---|---|---|---|
| Solar Astronomy | Solar position and transit | Coordinates, date, timezone | Solar data | Adhan 1.2.1 | `AstronomicalPrayerProvider` | None | Adhan version lock |
| Prayer Calculation | Prayer times | Solar data, profile | Prayer times | `AstronomicalPrayerProvider` | Existing | None | None |
| Calculation Profile | Angles, Asr, high-latitude | Settings | Profile | `PrayerCalculationProfile` | Existing | Add Imsak policy | None |
| Geographic/Timezone | Coordinates, timezone | Location settings | Context | `CanonicalPrayerContextResolver` | Existing | None | DST edge cases |
| High-Latitude Policy | Polar handling | Coordinates, date, rule | Adjusted times | Adhan + profile | Existing | None | Untested edge cases |
| Rounding/Adjustments | Display formatting | Raw times | Strings | Provider formatter | Existing | Define policy | None |
| Imsak/Fasting Display | Imsak semantics | Fajr, offset | Imsak time | `AdhanExtensions` / provider | Existing | Separate from Fajr | None |
| Validation/Regression | Test coverage | Expected values | Pass/fail | Tests | Existing | Add BIK comparison tests | None |

## Key Principles

- Preserve frozen contracts.
- Avoid unnecessary abstractions.
- Keep BIK-specific adjustments out of the calculation provider.
- Label provisional parameters clearly.