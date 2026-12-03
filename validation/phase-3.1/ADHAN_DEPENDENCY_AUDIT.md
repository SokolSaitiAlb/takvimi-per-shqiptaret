# Adhan Dependency Audit — Phase 3.1

## Installed Version

- Library: `com.batoulapps.adhan:adhan`
- Version: `1.2.1`
- Declared in: `gradle/libs.versions.toml:2,50`
- Used in: `app/build.gradle.kts:103`

## Actual API Usage

Files importing Adhan:

- `app/src/main/java/com/example/engine/AstronomicalPrayerProvider.kt`
- `app/src/main/java/com/example/engine/AdhanExtensions.kt`

Classes used:

- `CalculationMethod`
- `CalculationParameters`
- `Coordinates`
- `HighLatitudeRule`
- `Madhab`
- `PrayerTimes`
- `DateComponents`

## Supported Capabilities Verified in Installed Version 1.2.1

- Custom Fajr/Isha angles: yes, via `CalculationParameters.fajrAngle` and `ishaAngle`.
- Hanafi Asr: yes, via `Madhab.HANAFI`.
- Shafi'i/Standard Asr: yes, via `Madhab.SHAFI`.
- High-latitude rules: yes, via `HighLatitudeRule`.
- Coordinates and date input: yes.
- Timezone conversion: handled by the app using `TimeZone` and `ZoneId`.

## Limitations

- Adhan's built-in method adjustments are not used by the provider.
- City-specific offsets and Temkin are not applied by the provider.
- The provider does not implement BIK methodology.
- The installed version is 1.2.1; capabilities were verified against the locally cached jar, not the latest documentation.

## Integration Risks

- `CalculationMethod.OTHER.parameters` is accessed via `getParameters()` in Adhan 1.2.1.
- `parameters.madhab` is overwritten after profile selection, which is intentional but must be reviewed for future profiles.
- High-latitude behavior depends on the selected rule and must be tested.
- No official BIK comparison tests exist.

## Suitability for Future Independent Engine

**SUITABLE WITH LIMITATIONS**

Adhan 1.2.1 provides the necessary astronomical calculations and configurable parameters. It does not provide BIK-specific adjustments or official BIK compliance.