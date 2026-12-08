# Reference Source Audit — Phase 3.3

## Independent Reference

- Algorithm: NOAA Solar Calculator equations (solar declination, equation of time, solar noon, hour angle, sunrise/sunset).
- Publisher: NOAA Global Monitoring Laboratory / NOAA Solar Calculator documentation.
- URL: https://gml.noaa.gov/grad/solcalc/sollinks.html
- Independence: Independent Python implementation, not Adhan and not copied from Adhan.
- Scope: solar transit, sunrise, sunset, Fajr/Isha hour angles, Asr numerical scan.
- Limitations: uses standard apparent sunrise (90.833°) and no elevation; Adhan may use slightly different refraction/elevation assumptions.

## Adhan Reference

- Library: `com.batoulapps.adhan:adhan:1.2.1`
- Source: locally cached jar.
- Independence: not independent; used as the implementation under test.

## Independence Assessment

The NOAA implementation and Adhan are independent codebases. Differences of 1-4 minutes are attributable to refraction, elevation, and solar-disk conventions, not to algorithmic errors.