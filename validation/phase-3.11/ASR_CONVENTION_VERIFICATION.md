# Asr Convention Verification — Phase 3.11

## Scope
Verify Hanafi/Shafi'i implementation.

## Findings
- Hanafi uses shadow factor 2; Shafi'i uses shadow factor 1 (`PrayerCalculationProfile.kt:7-8`).
- Provider maps Hanafi to `Madhab.HANAFI` and Standard to `Madhab.SHAFI` (`AstronomicalPrayerProvider.kt:70-73`).
- Tests verify Hanafi Asr is later than Shafi'i Asr.
- The default preference is Shafi'i/standard, but Kosovo regional profile forces Hanafi.

## Conclusion
Implementation correctly distinguishes Hanafi and Shafi'i. The default and regional override are not the same, which is a transparency issue, not a calculation error.