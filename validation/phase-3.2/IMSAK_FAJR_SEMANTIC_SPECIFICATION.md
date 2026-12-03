# Imsak / Fajr Semantic Specification — Phase 3.2

## Definitions

- Astronomical Fajr (Sabah): the time when the sun reaches the configured Fajr depression angle.
- Imsak: a fasting precaution/display convention, defined as `Fajr - configuredImsakOffset`.
- Sunrise: the end of the Fajr prayer interval.

## Semantic Separation

- Imsak is not the Fajr prayer start.
- Fajr is the actual prayer start.
- Sunrise ends the Fajr prayer time.
- UI must clearly distinguish Imsak from Fajr.

## Proposed Imsak Policy

`Imsak = Fajr - configuredImsakOffset`

- The offset is configurable.
- The offset can be disabled by setting it to 0.
- The offset is applied to the computed Fajr time before display rounding.
- The UI must explain that Imsak is a fasting precaution time, not the Fajr prayer start.
- Different regional profiles may use different offsets.
- The policy must be versioned.

## Existing Values

- Current app default: 10 minutes.
- BIK 2025/2026: 20 minutes between Imsak and Sabah.
- BIK 2024: 18 minutes between Imsak and Sabah.

These values must not be conflated. The BIK value is documented for the published Takvim; the app value is an independent product convention. Adoption of the BIK value requires explicit authorization.

## Versioning

- Imsak policy must be part of the calculation profile metadata.
- Changes to the offset must increment the profile version.