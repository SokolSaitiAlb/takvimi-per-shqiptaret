# Mathematical Specification — Phase 3.2

## 1. Solar Position
- Responsibility: Adhan 1.2.1 internal astronomical model.
- Inputs: latitude, longitude, date, timezone.
- Outputs: solar position used internally for prayer calculations.
- Adhan API: not directly exposed as a public solar-position API in the inspected code.
- Configurable parameters: none directly.
- Edge cases: high latitudes, polar conditions.
- Validation: deterministic output tests and coordinate-shift tests.

## 2. Solar Transit (Dhuhr)
- Mathematical definition: Adhan computes Dhuhr from solar transit.
- Inputs: coordinates, date, timezone.
- Output: Dhuhr time.
- Configurable parameters: none in current implementation.
- Edge cases: longitude, timezone, DST.
- Validation: compare against independent astronomical references.

## 3. Fajr
- Mathematical definition: Adhan computes Fajr using the configured fajr angle.
- Inputs: coordinates, date, timezone, fajr angle.
- Output: Fajr time.
- Configurable parameters: `fajrAngle`.
- Edge cases: high latitudes, missing twilight.
- Validation: angle sensitivity tests and independent reference comparison.

## 4. Sunrise
- Mathematical definition: Adhan computes sunrise.
- Inputs: coordinates, date, timezone.
- Output: Sunrise time.
- Configurable parameters: none in current implementation.
- Edge cases: high latitudes, polar sunrise/sunset.
- Validation: independent reference comparison.

## 5. Dhuhr
- Mathematical definition: Adhan computes Dhuhr from solar transit.
- Inputs: coordinates, date, timezone.
- Output: Dhuhr time.
- Configurable parameters: none in current implementation.
- Edge cases: timezone and DST.
- Validation: independent reference comparison.

## 6. Asr
- Mathematical definition: Adhan computes Asr using the selected Madhab shadow factor.
- Inputs: coordinates, date, timezone, madhab.
- Output: Asr time.
- Configurable parameters: `Madhab.HANAFI` or `Madhab.SHAFI`.
- Edge cases: shadow factor differences, high latitudes.
- Validation: Hanafi vs Shafi'i ordering tests.

## 7. Sunset / Maghrib
- Mathematical definition: Adhan computes Maghrib from sunset.
- Inputs: coordinates, date, timezone.
- Output: Maghrib time.
- Configurable parameters: none in current implementation.
- Edge cases: high latitudes, polar sunset.
- Validation: independent reference comparison.

## 8. Isha
- Mathematical definition: Adhan computes Isha using the configured isha angle.
- Inputs: coordinates, date, timezone, isha angle.
- Output: Isha time.
- Configurable parameters: `ishaAngle`.
- Edge cases: high latitudes, missing twilight.
- Validation: angle sensitivity tests and independent reference comparison.

## 9. Timezone Conversion
- Mathematical definition: Adhan returns `Date` objects; the app formats them using `TimeZone.getTimeZone(zoneId)`.
- Inputs: `ZoneId`, computed `Date`.
- Output: local civil time string.
- Configurable parameters: IANA timezone identifier.
- Edge cases: DST transitions, historical dates.
- Validation: timezone and DST transition tests.

## 10. High-Latitude Handling
- Mathematical definition: Adhan applies the selected `HighLatitudeRule`.
- Inputs: coordinates, date, rule.
- Output: adjusted prayer times.
- Configurable parameters: middle of the night, seventh of the night, twilight angle.
- Edge cases: missing twilight, extreme latitudes.
- Validation: high-latitude rule tests.

## 11. Rounding
- Mathematical definition: times are formatted as `HH:mm` using `SimpleDateFormat`.
- Inputs: computed `Date`.
- Output: minute-level string.
- Configurable parameters: none in current implementation.
- Edge cases: rounding boundaries at 30 seconds.
- Validation: rounding boundary tests.