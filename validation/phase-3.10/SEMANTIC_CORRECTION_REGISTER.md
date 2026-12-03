# Semantic Correction Register — Phase 3.10

## Corrections

| ID | Priority | Current behavior | Problem | Evidence | Recommendation | Affected components | Dependencies | Risk | Authorization |
|---|---|---|---|---|---|---|---|---|---|
| SC-001 | MEDIUM | Imsak is Fajr - 10 min | 10 min is a product convention | `CanonicalPrayerCalculator.kt` | Disclose as product convention | UI, settings | None | Low | Required |
| SC-002 | MEDIUM | Asr convention not disclosed | Users cannot see active convention | `PrayerCalculationProfile.kt` | Add disclosure | UI | None | Low | Required |
| SC-003 | LOW | Minor terminology inconsistencies | Regional colloquial terms | HomeScreen labels | Standardize labels | UI | None | Low | Optional |

## Conclusion
No critical semantic corrections required. Minor UX improvements recommended.