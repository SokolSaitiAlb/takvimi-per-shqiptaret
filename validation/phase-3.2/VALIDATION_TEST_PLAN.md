# Validation Test Plan — Phase 3.2

## A. Mathematical Tests

- Solar transit.
- Sunrise and sunset.
- Fajr and Isha angle behavior.
- Asr Hanafi/Shafi'i differences.
- Dhuhr behavior.
- Rounding boundaries.

## B. Geographic Tests

- Prishtina (42.6629, 21.1655)
- Prizren (42.2153, 20.7415)
- Peja (42.6592, 20.2883)
- Gjilan (42.4636, 21.4694)
- Mitrovica (42.8914, 20.8661)
- Shkodër (42.0683, 19.5126)
- Tirana (41.3275, 19.8187)
- Skopje (41.9981, 21.4254)
- Ulcinj (41.9294, 19.2228)
- Representative diaspora locations (coordinates to be verified)

## C. Calendar Tests

- Leap years.
- Month boundaries.
- Year boundaries.
- DST spring transition.
- DST autumn transition.
- Historical dates.
- Future dates.

## D. High-Latitude Tests

- Normal mid-latitude conditions.
- Long summer days.
- Short winter days.
- Missing or invalid twilight conditions.
- Every supported high-latitude policy.

## E. Determinism Tests

For identical inputs and profile versions, results must be reproducible.

## F. Regression Tests

Design a method to compare future calculations against:

- Independent astronomical references.
- Previously approved calculation outputs.
- Internal BIK comparison references, subject to legal and licensing boundaries.

Do not use BIK data as the sole mathematical ground truth.