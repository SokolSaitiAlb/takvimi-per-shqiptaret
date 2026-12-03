# Test Coverage Audit — Phase 3.1

## Existing Tests

Relevant test files:

- `app/src/test/java/com/example/engine/IndependentAstronomicalPrayerEngineTest.kt` (8 tests)
- `app/src/test/java/com/example/KosovoPrayerCalculationUnitTest.kt` (4 tests)
- `app/src/test/java/com/example/KosovoPrayerMethodologyUnitTest.kt` (4 tests)
- `app/src/test/java/com/example/engine/PrayerCalculationStandardizationTest.kt`
- `app/src/test/java/com/example/engine/CanonicalPrayerCalculatorTest.kt`
- `app/src/test/java/com/example/engine/CanonicalPrayerContextTest.kt`
- `app/src/test/java/com/example/engine/PrayerPipelineAuditTest.kt`
- `app/src/test/java/com/example/engine/CanonicalPrayerEngineIntegrationTest.kt`

## Verified Coverage

- Deterministic calculation.
- Imsak/Fajr separation.
- Hanafi vs Shafi'i Asr ordering.
- Coordinate effects on sunrise.
- Prayer order sequence.
- Multi-year support.
- Metadata transparency.
- Kosovo profile identity.
- City isolation.
- Timezone resolution.
- Kosovo methodology wording.

## Missing Coverage

- Official BIK comparison tests.
- DST transition tests.
- Leap-year tests.
- High-latitude edge cases.
- City offset application tests.
- Rounding policy tests.
- Regression tests for multiple Kosovo cities.
- Official dataset validation tests.

## Recommended Future Test Categories

1. Astronomical determinism and precision tests.
2. Timezone and DST transition tests.
3. High-latitude and polar tests.
4. Kosovo parameter regression tests.
5. Official BIK comparison tests.
6. City offset application tests.
7. Imsak interval tests.
8. Rounding and formatting tests.