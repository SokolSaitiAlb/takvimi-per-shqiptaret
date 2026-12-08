# Prayer Data Flow Audit — Phase 3.10

## Scope
Trace prayer-time values from origin to UI.

## Flow
Source / Calculation → Domain Model → Repository → ViewModel → UI → User

- `AstronomicalPrayerProvider` calculates times.
- `CanonicalPrayerCalculator` wraps calculation.
- `PrayerEngine` orchestrates and exposes state.
- `HomeScreen` displays labels and values.

## Conclusion
The data flow is clear and consistent. No imported datasets are used at runtime.