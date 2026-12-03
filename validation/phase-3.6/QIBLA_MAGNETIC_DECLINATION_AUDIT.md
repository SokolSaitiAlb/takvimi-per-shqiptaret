# Qibla and Magnetic Declination Audit — Phase 3.6

## Scope
Investigate Qibla and magnetic declination fields.

## Findings
- Prishtina: True North 138°, Compass North 133°, declination 5.2°.
- The relationship True - declination = Compass holds (138 - 5.2 ≈ 132.8 → 133).
- Magnetic declination is specified for 2026.
- The application should retain true bearing, declination, and reference year.

## Conclusion
Qibla data is internally consistent. Magnetic declination must not be treated as permanent.