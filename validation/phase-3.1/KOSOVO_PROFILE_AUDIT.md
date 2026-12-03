# Kosovo Profile Audit — Phase 3.1

| Parameter | Existing Value | Source | Applied? | Calculation Stage | Confidence | Notes |
|---|---|---|---|---|---|---|
| Fajr angle | 18.0° | `PrayerCalculationProfile.kt` (`REGIONAL_REFERENCE_KOSOVO`) | Yes, when profile selected | `AstronomicalPrayerProvider.calculatePrayerTimes()` | Medium (provisional) | Not officially verified by BIK |
| Isha angle | 16.5° | `PrayerCalculationProfile.kt` (`REGIONAL_REFERENCE_KOSOVO`) | Yes, when profile selected | `AstronomicalPrayerProvider.calculatePrayerTimes()` | Medium (provisional) | Not officially verified by BIK |
| Asr convention | Hanafi | `PrayerCalculationProfile.kt`, `CanonicalPrayerCalculator` | Yes | Provider `madhab` | Medium (provisional) | Not officially verified by BIK |
| Temkin | 1.5° (6 min) | `KosovoRegionalPrayerProfile.kt` | No | Metadata only | High (documented) | Documented by BIK |
| Sunrise adjustment | 6 minutes earlier | `KosovoRegionalPrayerProfile.kt` (implied by Temkin text) | No | Metadata only | Medium | Not applied by provider |
| Sunset adjustment | 6 minutes later | `KosovoRegionalPrayerProfile.kt` (implied by Temkin text) | No | Metadata only | Medium | Not applied by provider |
| Deçan altitude adjustment | Not implemented | None | No | None | Unknown | Not implemented |
| City offsets | Sharri +2, Ferizaj -1, Gjilan -1, Prishtina -1, Podujeva -1, Vushtrri -1, Presheva -2 | `KosovoRegionalPrayerProfile.kt` | No | Metadata only | High (documented) | Published by BIK; scope unresolved |
| Sabah interval after Imsak | 20 min (2025/2026), 18 min (2024) | BIK PDFs | No, app uses 10 min | `CanonicalPrayerCalculator.IMSAK_INTERVAL_MINUTES` | High (documented) | App convention differs from BIK |
| Reference coordinate | 42.5° N, 21.0° E | `KosovoRegionalPrayerProfile.kt` (`KosovoDefault`) | No, metadata only | None | High (documented) | BIK reference |
| Regional profile status | `APPROXIMATION_ONLY` | `KosovoRegionalPrayerProfile.kt` | Informational | None | High | Correctly labeled |

## Key Findings

1. The app's Kosovo parameters (18°/16.5°, Hanafi) are provisional and are not officially verified by BIK.
2. BIK city offsets and Temkin are stored as metadata but are not applied by the calculation provider.
3. The app's Imsak interval (10 minutes) differs from BIK's documented interval (20 minutes in 2025/2026).
4. The regional profile is correctly labeled `APPROXIMATION_ONLY`.