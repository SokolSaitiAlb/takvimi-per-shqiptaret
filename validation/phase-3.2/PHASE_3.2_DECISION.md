# Phase 3.2 Decision

## Decisions That Can Be Finalized

- Imsak must be semantically separated from Fajr.
- Imsak is defined as `Fajr - configuredImsakOffset`.
- BIK-specific adjustments must not be automatically adopted.
- The existing call flow should be preserved.
- Adhan 1.2.1 is suitable for the independent engine.

## Parameters That Remain Provisional

- Fajr angle: 18.0°
- Isha angle: 16.5°
- Asr convention: Hanafi
- Imsak offset: 10 minutes
- High-latitude rule: middle of the night

## Architectural Changes Required

None are authorized by this phase. Any future changes require explicit authorization.

## Risks and Unresolved Questions

- Kosovo parameters are not officially verified.
- City offsets and Temkin are metadata-only.
- BIK 2027 data is unavailable.
- High-latitude behavior is untested.

## Recommended Next Phase

A future phase may propose implementation details and test execution, but no implementation is authorized by Phase 3.2.