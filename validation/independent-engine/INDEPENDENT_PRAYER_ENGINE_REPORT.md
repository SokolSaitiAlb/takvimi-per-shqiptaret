# Independent Prayer Engine Report — Independent Engine

## Scope
Document the existing independent prayer engine.

## Findings
- PrayerEngine → CanonicalPrayerCalculator → AstronomicalPrayerProvider → Adhan 1.2.1.
- Calculation is coordinate-based and deterministic.
- Imsak is Fajr minus 10 minutes.
- Asr supports Hanafi and Shafi'i.
- High-latitude rules are supported.
- Timezone uses IANA identifiers.

## Conclusion
The existing engine provides a sound independent astronomical foundation. Kosovo parameters are provisional and must not be presented as official BIK values.