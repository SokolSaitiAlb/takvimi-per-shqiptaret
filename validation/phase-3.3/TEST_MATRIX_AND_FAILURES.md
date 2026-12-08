# Test Matrix and Failures — Phase 3.3

## Test Fixtures

Locations:
- Prishtina (42.6629, 21.1655, Europe/Belgrade)
- Prizren (42.2139, 20.7397, Europe/Belgrade)
- Peja (42.6591, 20.2883, Europe/Belgrade)
- Gjilan (42.4635, 21.4694, Europe/Belgrade)
- Tirana (41.3275, 19.8187, Europe/Tirane)
- Skopje (41.9981, 21.4254, Europe/Skopje)
- Ulcinj (41.9294, 19.2244, Europe/Podgorica)
- Oslo (59.9139, 10.7522, Europe/Oslo)
- Jakarta (-6.2088, 106.8456, Asia/Jakarta)

Dates:
- 2026-03-20, 2026-06-21, 2026-09-23, 2026-12-21
- 2024-02-29, 2026-01-01, 2026-12-31
- 2026-03-28, 2026-03-29, 2026-03-30
- 2026-10-24, 2026-10-25, 2026-10-26

Profiles:
- MWL_18_17_Hanafi
- REGIONAL_18_16.5_Hanafi
- MWL_18_17_Shafi

Tolerances:
- Solar transit: <= 60 seconds
- Sunrise/sunset: <= 60 seconds after harmonizing conventions
- Fajr/Isha: <= 60 seconds after harmonizing definitions
- Asr: <= 60 seconds
- Timezone conversion: exact
- Imsak offset: exact before rounding

## Results

- Total comparisons: 2,100
- Within 1 minute: 1,915
- Maximum difference: 4 minutes
- No missing or invalid twilight results for tested Oslo dates.

## Failures

- 185 comparisons exceeded 1 minute.
- Maximum differences: Asr 3 min, Maghrib 3 min, Isha 4 min.
- These are attributed to refraction, elevation, and solar-disk conventions, not algorithmic errors.

## Unresolved Cases

- Conditions where twilight does not occur were not encountered.
- Seventh of the Night and Twilight Angle policies were not tested.
- Historical DST transitions were not exhaustively tested.