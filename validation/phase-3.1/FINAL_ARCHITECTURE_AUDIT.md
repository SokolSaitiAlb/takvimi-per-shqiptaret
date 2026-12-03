# Phase 3.1 — Independent Prayer Engine Architecture Audit

## Executive Summary

The existing prayer-time architecture is an astronomical calculation stack built on Adhan 1.2.1. It provides coordinate-based calculation, configurable angles, Hanafi/Shafi'i Asr, high-latitude rules, IANA timezone conversion, and deterministic metadata. It does not use BIK annual tables as a runtime source of truth, although it contains Kosovo-specific provisional parameters (18°/16.5°, Hanafi) that are not officially verified by BIK.

The architecture is suitable for a future independent astronomical engine, but Kosovo-specific adjustments must not be presented as official BIK values. City offsets, Temkin, and other institutional adjustments are not applied by the calculation provider, which is appropriate for an independent engine.

## Existing Calculation Architecture

- Entry point: `PrayerEngine.calculateCanonicalPrayerTimes()` (`PrayerEngine.kt:240-275`).
- Core calculator: `CanonicalPrayerCalculator.calculate()` (`CanonicalPrayerCalculator.kt:17-30`).
- Provider: `AstronomicalPrayerProvider.calculatePrayerTimes()` (`AstronomicalPrayerProvider.kt:38-123`).
- Context resolver: `CanonicalPrayerContextResolver` (`CanonicalPrayerContext.kt:70-260`).
- Configuration: `PrayerCalculationProfile` (`PrayerCalculationProfile.kt`).
- Kosovo profile metadata: `KosovoRegionalPrayerProfile` (`KosovoRegionalPrayerProfile.kt`).
- Imsak: fixed interval before Fajr, default 10 minutes (`CanonicalPrayerCalculator.kt:58`, `AstronomicalPrayerProvider.kt:44`).

## Adhan Dependency Findings

- Adhan 1.2.1 is declared in `gradle/libs.versions.toml:2,50` and used in `app/build.gradle.kts:103`.
- The provider uses `CalculationMethod`, `CalculationParameters`, `Coordinates`, `PrayerTimes`, `Madhab`, `HighLatitudeRule`, and `DateComponents`.
- Custom angles are supported through `CalculationParameters.fajrAngle` and `ishaAngle`.
- Hanafi and Shafi'i Asr are supported through `Madhab.HANAFI` and `Madhab.SHAFI`.
- High-latitude rules are supported through `HighLatitudeRule`.
- The provider does not apply Adhan method adjustments or city-specific offsets.

## Calculation Responsibility Map

| Responsibility | Owner | Status |
|---|---|---|
| Solar position/transit/prayer calculation | Adhan 1.2.1 via `AstronomicalPrayerProvider` | PRESENT AND VERIFIED |
| Fajr/Isha angles | `PrayerCalculationProfile` | PRESENT AND VERIFIED |
| Asr convention | `PrayerCalculationProfile` + provider | PRESENT AND VERIFIED |
| Imsak | Provider, fixed interval | PRESENT WITH LIMITATIONS |
| Timezone conversion | `SimpleDateFormat` with `TimeZone` | PRESENT AND VERIFIED |
| DST handling | IANA `ZoneId`/`TimeZone` | PRESENT WITH LIMITATIONS (not independently tested) |
| High-latitude policy | Profile + provider | PRESENT AND VERIFIED |
| Rounding | `HH:mm` formatting | PRESENT AND VERIFIED |
| Kosovo city offsets/Temkin | Metadata only, not applied | PRESENT WITH LIMITATIONS |
| Dataset lookup | `PrayerRepository` / location settings | PRESENT AND VERIFIED |

## Kosovo-Specific Parameter Inventory

See `KOSOVO_PROFILE_AUDIT.md`. The project contains provisional Kosovo values (18° Fajr, 16.5° Isha, Hanafi Asr) and city offsets, but these are not officially verified by BIK.

## Timezone and DST Findings

- Kosovo and Serbia default to `Europe/Belgrade`.
- Albania defaults to `Europe/Tirane`.
- North Macedonia defaults to `Europe/Skopje`.
- Montenegro defaults to `Europe/Podgorica`.
- The implementation uses IANA timezone identifiers.
- No fixed UTC offset was found in the calculation provider.
- DST behavior is delegated to Java time APIs and was not independently tested in this audit.

## Existing Test Coverage

See `TEST_COVERAGE_AUDIT.md`. Tests cover deterministic calculation, Imsak/Fajr separation, Hanafi/Shafi Asr ordering, coordinate effects, prayer order, multi-year support, metadata, and Kosovo profile identity. They do not cover official BIK comparison, DST transitions, high-latitude edge cases, or city offsets.

## Risks and Technical Limitations

1. Kosovo parameters are provisional and not officially verified.
2. The current Imsak interval is 10 minutes, while BIK documents 20 minutes.
3. City offsets and Temkin are metadata-only and are not applied by the provider.
4. Dataset files are 2026-only and classified as astronomical.
5. No official BIK dataset is bundled or used.
6. Tests do not validate against official BIK values.

## Overall Suitability Decision

**SUITABLE WITH REFACTORING**

The existing architecture can support an independent astronomical engine, but Kosovo-specific parameters and Imsak handling must be clearly labeled as provisional and separated from official BIK methodology. No implementation is authorized by this audit.