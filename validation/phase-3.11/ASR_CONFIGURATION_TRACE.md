# Asr Configuration Trace — Phase 3.11

## Scope
Trace Asr configuration from source to calculation.

## Findings
- Default Asr madhab: `Standard (Shafi, Maliki, Hanbali)` (`PrayerPreferencesManager.kt:22`).
- Kosovo regional profile forces Hanafi in `CanonicalPrayerCalculator.kt:37`.
- UI displays `asrMadhab` (`HomeScreen.kt:2385`).
- Calculation provider maps Hanafi/Shafi'i to Adhan `Madhab` (`AstronomicalPrayerProvider.kt:70-73`).
- Settings key: `ASR_MADHAB` (`PrayerPreferencesManager.kt:15`).

## Conclusion
Asr configuration is traceable from preferences to provider. The default is Shafi'i/standard, but Kosovo regional profile forces Hanafi. UI displays the configured value. No runtime mismatch was identified.