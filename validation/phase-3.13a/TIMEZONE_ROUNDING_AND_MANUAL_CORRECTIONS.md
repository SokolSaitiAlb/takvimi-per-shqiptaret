# Timezone, Rounding and Manual Corrections — Phase 3.13A

## Scope
Trace timezone, rounding, and manual corrections.

## Findings
- Timezone: IANA identifiers used; Kosovo defaults to Europe/Belgrade.
- Rounding: `HH:mm` format via `SimpleDateFormat` (`AstronomicalPrayerProvider.kt:84-86`).
- Manual corrections: `manualCorrections: List<Int> = listOf(0, 0, 0, 0, 0)` in `SetupState.kt:21`. They are not applied by the calculation provider.

## Conclusion
Timezone and rounding are correctly implemented. Manual corrections are metadata-only and are not applied to prayer times.