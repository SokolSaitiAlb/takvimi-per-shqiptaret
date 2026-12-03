# Qibla Mathematical Validation — Independent Engine

## Scope
Document Qibla calculation.

## Findings
- Qibla uses Adhan's `Qibla(coordinates).direction`.
- QiblaCompass util provides true/magnetic heading conversion and smoothing.
- Tests verify normalization, declination, and relative bearing.

## Conclusion
Qibla calculation is implemented and tested. Independent mathematical verification should be added for the Kaaba bearing formula.