# Imsak Offset Source Verification — Phase 3.13A

## Scope
Verify Imsak offset source.

## Findings
- Imsak is calculated as Fajr - 10 minutes (`AstronomicalPrayerProvider.kt:93-95`).
- The offset is defined in `CanonicalPrayerCalculator.IMSAK_INTERVAL_MINUTES = 10` (`CanonicalPrayerCalculator.kt:58`).
- The offset is applied before display rounding.
- Imsak is displayed as "Imsaku" in HomeScreen.

## Conclusion
Imsak offset is verified as 10 minutes, applied before rounding. It is a product convention and should be disclosed.