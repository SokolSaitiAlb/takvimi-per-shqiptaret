# Phase 3.11 Correction Register

## Corrections

| ID | Severity | Current behavior | Problem | Evidence | Proposed correction | Dependencies | Frozen-contract impact | Authorization |
|---|---|---|---|---|---|---|---|---|
| C-001 | MEDIUM | Fajr/Isha angles not disclosed | Users cannot see configured angles | `PrayerCalculationProfile.kt` | Add disclosure in settings | None | None | Required |
| C-002 | MEDIUM | Asr madhab not disclosed in main UI | Users cannot see active convention | `HomeScreen.kt:2385` | Add disclosure | None | None | Required |
| C-003 | MEDIUM | Imsak offset not disclosed | Users cannot see Imsak convention | `CanonicalPrayerCalculator.kt:58` | Add disclosure | None | None | Required |
| C-004 | LOW | Timezone not disclosed | Users cannot see timezone | `CanonicalPrayerContext.kt` | Add disclosure | None | None | Required |
| C-005 | LOW | Rounding not disclosed | Users cannot see rounding | `AstronomicalPrayerProvider.kt:84` | Add disclosure | None | None | Required |

## Conclusion
No critical corrections required. Transparency improvements recommended.