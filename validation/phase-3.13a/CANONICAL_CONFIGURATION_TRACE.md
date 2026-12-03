# Canonical Configuration Trace — Phase 3.13A

## Scope
Trace the canonical configuration from source to UI.

## Findings
- `SetupState` defaults: selectedCalculationMethod "Regional Reference (Kosova)", customAnglesFajr 18.0, customAnglesIsha 16.5, asrMadhab "Hanafi", highLatitudeRule "Middle of the night", manualCorrections [0,0,0,0,0].
- `PrayerPreferencesManager` persists calculationMethod, asrMadhab, highLatitudeRule.
- `PrayerCalculationSettings` is the persisted configuration.
- `CanonicalPrayerCalculator` resolves profile from settings and forces Hanafi for regional reference.
- `AstronomicalPrayerProvider` receives the resolved profile and applies angles, Asr, and high-latitude rule.
- `PrayerEngine` orchestrates and exposes state.
- `HomeScreen` displays "Imsaku", "Sabahu", "Lindja e Diellit", "Dreka", "Ikindia", "Akshami", "Jacia".
- `CalculationMethodScreen` displays method, angles, madhab, manual corrections, and high-latitude rule.

## Conclusion
The canonical configuration is traceable from settings to provider. UI and engine use the same effective configuration. No mismatch was identified.