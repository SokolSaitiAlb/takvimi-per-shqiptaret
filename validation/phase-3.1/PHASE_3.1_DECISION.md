# Phase 3.1 Decision

## Decision

**SUITABLE WITH REFACTORING**

## Rationale

The existing architecture provides a sound astronomical calculation foundation:

- Adhan 1.2.1 supports custom angles, Hanafi/Shafi'i Asr, and high-latitude rules.
- Calculation is coordinate-based and deterministic.
- Timezone handling uses IANA identifiers.
- Metadata is transparent.
- The provider does not apply BIK-specific adjustments, which is appropriate for an independent engine.

However, refactoring or clarification is required before implementation:

1. Kosovo parameters (18°/16.5°, Hanafi) are provisional and must not be presented as official BIK values.
2. The Imsak interval (10 minutes) differs from BIK's documented interval (20 minutes).
3. City offsets and Temkin are metadata-only and must not be silently applied.
4. Tests do not validate against official BIK values or DST/high-latitude edge cases.
5. The "Regional Reference" profile must be clearly labeled as approximation.

## Recommended Next Phase

A future phase may propose a clearly labeled independent calculation profile and test plan, but implementation is not authorized by this audit.