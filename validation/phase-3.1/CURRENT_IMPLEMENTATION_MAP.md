# Current Implementation Map — Phase 3.1

## Relevant Source Files

| File | Role |
|---|---|
| `app/src/main/java/com/example/engine/AstronomicalPrayerProvider.kt` | Adhan-based calculation provider |
| `app/src/main/java/com/example/engine/PrayerCalculationProfile.kt` | Calculation profiles and angles |
| `app/src/main/java/com/example/engine/CanonicalPrayerCalculator.kt` | Production calculation entry wrapper |
| `app/src/main/java/com/example/engine/PrayerEngine.kt` | Application orchestration and canonical context |
| `app/src/main/java/com/example/engine/CanonicalPrayerContext.kt` | Location/profile/timezone resolution |
| `app/src/main/java/com/example/engine/AdhanExtensions.kt` | Imsak and Tahajjud helpers |
| `app/src/main/java/com/example/engine/profiles/KosovoRegionalPrayerProfile.kt` | Kosovo metadata, offsets, Temkin |
| `app/src/main/java/com/example/engine/profiles/KosovoRegionalProfileResolver.kt` | Kosovo profile resolution |
| `app/src/main/java/com/example/data/preferences/PrayerPreferencesManager.kt` | Calculation settings |
| `app/src/main/java/com/example/data/repository/LocationRepository.kt` | Location settings |
| `app/src/main/java/com/takvimi/shqiptaret/data/PrayerRepository.kt` | City metadata and datasets |

## Call Graph

1. `PrayerEngine.calculateCanonicalPrayerTimes()` (`PrayerEngine.kt:240`)
2. `CanonicalPrayerCalculator.calculate()` (`CanonicalPrayerCalculator.kt:17`)
3. `AstronomicalPrayerProvider.calculatePrayerTimes()` (`AstronomicalPrayerProvider.kt:38`)
4. Adhan `PrayerTimes(...)` (`AstronomicalPrayerProvider.kt:82`)
5. `CanonicalDayPrayerTimes` returned with metadata (`AstronomicalPrayerProvider.kt:111-121`)

## Data Flow

- Coordinates and timezone originate from `CanonicalPrayerContext`.
- Calculation profile originates from `PrayerCalculationSettings`.
- The provider does not read annual timetable JSON.
- City metadata is used for coordinate/timezone and regional profile identity only.
- No city-specific minute offset is applied by the provider.

## Configuration Flow

- `PrayerPreferencesManager` stores calculation method, Asr madhab, and high-latitude rule.
- `CanonicalPrayerCalculator.resolveCalculationProfile()` maps settings to `PrayerCalculationProfile`.
- `isRegionalReference()` forces Hanafi Asr for "Regional Reference" or "Kosovo Regional".

## Calculation Ownership

| Component | Owns |
|---|---|
| `AstronomicalPrayerProvider` | Solar calculation via Adhan |
| `CanonicalPrayerCalculator` | Profile resolution and Imsak interval |
| `CanonicalPrayerContextResolver` | Coordinates, timezone, regional profile |
| `KosovoRegionalPrayerProfile` | Metadata, offsets, Temkin (not applied) |
| `PrayerEngine` | Orchestration and state |