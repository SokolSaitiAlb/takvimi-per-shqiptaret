# Astronomical Validation Results — Phase 3.3

## Scope

- Independent reference: NOAA solar equations.
- Implementation under test: Adhan 1.2.1.
- Locations: 9 (including Oslo and Jakarta).
- Dates: 13 per location/profile.
- Profiles: 3.
- Total comparisons: 2,100 prayer-time rows.

## Results

| Prayer | Rows | Max difference | Mean absolute difference | Median | Within 1 minute |
|---|---:|---:|---:|---:|---:|
| Fajr | 348 | 1 min | 0.46 min | 0 min | 348 |
| Sunrise | 351 | 1 min | 0.49 min | 0 min | 351 |
| Dhuhr | 351 | 1 min | 0.50 min | 0 min | 351 |
| Asr | 351 | 3 min | 1.05 min | 1 min | 288 |
| Maghrib | 351 | 3 min | 0.95 min | 1 min | 300 |
| Isha | 348 | 4 min | 1.08 min | 1 min | 277 |

Overall: 1,915 of 2,100 comparisons (91.2%) are within 1 minute. Maximum difference is 4 minutes.

## Interpretation

- Differences are small and consistent with refraction, solar-disk, and elevation conventions.
- No calculation-order or sign errors were detected.
- Dhuhr and sunrise are the closest.
- Asr, Maghrib, and Isha show the largest differences, as expected for convention-dependent definitions.

## DST Results

- Prishtina 2026-03-28/29/30 and 2026-10-24/25/26 were tested.
- Differences remain 0 to 2 minutes across the DST transition.
- No double DST correction or date rollover error was detected.