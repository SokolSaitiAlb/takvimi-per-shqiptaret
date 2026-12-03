# Phase 3.28 — Regional Prayer Engine Implementation Report

Date: 2026-12-03
Type: **implementation phase halted at the mandatory approval gate**. No source code, configuration,
dependency, test, resource, database, or DataStore change was made. No build, test, commit, push,
deploy, publish, or release was performed. No Phase 3.29 was started.

Classification legend: **VERIFIED** · **UNVERIFIED** · **UNAVAILABLE** · **APPROXIMATION_ONLY** ·
**BLOCKED** · **NOT TESTED**.

---

## 1. Approved Phase 3.27 Decisions Used

Phase 3.27 (`validation/phase-3.27/PHASE_3.27_REGIONAL_PRAYER_METHODOLOGY_DECISION_REPORT.md`) was
read in full. Its §1 executive summary and §7 explicitly unresolved parameters and §11 list of 10
decisions requiring product-owner approval were extracted.

**Result: no essential methodology decision is approved for implementation.**

| Phase 3.27 item | Status | Implementable? |
|---|---|---|
| Kosovo Fajr/Isha angles (18.0° / 16.5°) | UNVERIFIED (BIK does not document) | No |
| Kosovo Asr convention (Hanafi) | UNVERIFIED (BIK does not document) | No |
| Imsak interval (app 10 min vs BIK 20 min) | MISMATCH / UNVERIFIED | No (product decision open) |
| Maghrib (BIK 12-min longer day + Temkin) | Documented by BIK, not applied | No (authorization + decision open) |
| Temkin 1.5° / 6 min | Documented by BIK, metadata only | No (not applied; authorization open) |
| City offsets (Sharri +2, …) | Documented by BIK, metadata only | No (not applied; authorization open) |
| High-latitude rule | UNVERIFIED (low confidence) | No |
| Albania / N. Macedonia / Montenegro / Presheva / Diaspora Fajr/Isha/Asr | UNVERIFIED | No |
| BIK redistribution/integration authorization | BLOCKED | No (hard blocker) |
| NamazVakti redistribution rights | BLOCKED | No |
| No machine-readable BIK dataset | UNAVAILABLE | No |

The only items that are VERIFIED are non-methodology: Adhan 1.2.1 (Apache 2.0), timezone-boundary
data (ODbL 1.0), OSM (ODbL 1.0), Quran content licensing, original assets, and the documented BIK
facts (reference coordinate, Temkin, Imsak 20 min, city offsets, 12-min longer day) as **reference
documentation** — none of which is authorized for implementation as calculation behavior.

---

## 2. Approval Gate Result

**Gate outcome: BLOCKED — no essential methodology decision is approved.**

Checks performed before any source modification:

1. Extracted all methodology decisions from Phase 3.27 — done (§1 above).
2. Identified every VERIFIED / APPROXIMATION_ONLY parameter — none beyond the existing astronomical
   fallback; no new approved parameter exists.
3. Identified all UNVERIFIED / UNAVAILABLE parameters — 13 unresolved items (Phase 3.27 §7).
4. Identified licensing blockers — BIK redistribution (BLOCKED), NamazVakti rights (BLOCKED).
5. Confirmed which regional profiles are explicitly approved for implementation — **none**. All
   neutral resolver profiles are `UNVERIFIED`; the Kosovo regional reference profile is
   `APPROXIMATION_ONLY` (metadata, already implemented in prior phases and unchanged).
6. Identified decisions requiring additional product-owner approval — all 10 in Phase 3.27 §11.

**Per the phase instruction "If any essential methodology decision remains ambiguous, STOP and report
the blocker before modifying source code", implementation was stopped before any source modification.**

No source file, Compose file, XML resource, Gradle file, dependency, test, persistence schema, or
regional profile was modified.

---

## 3. Exact Files Modified

**None.** This phase produced documentation only:
- `validation/phase-3.28/PHASE_3.28_REGIONAL_PRAYER_ENGINE_IMPLEMENTATION_REPORT.md` (this file)
- `validation/roadmap/POST_PHASE_3.23_MASTER_ROADMAP_TODO.md` (updated with Phase 3.28 status)

No Kotlin, Compose, XML, Gradle, database, DataStore, or test file was touched.

---

## 4. Calculation Architecture Changes

None. The existing architecture (Adhan 1.2.1 astronomical engine, `CanonicalPrayerCalculator`,
`PrayerEngine`, `CanonicalPrayerContextResolver`, regional profile resolver as proposal-only) is
unchanged. No new calculation path, parameter, or profile was added.

---

## 5. Regional Profiles Implemented

None new. Existing profiles remain as before:
- `REGIONAL_REFERENCE_KOSOVO` (APPROXIMATION_ONLY, metadata-only offsets/Temkin) — already present,
  unchanged.
- Neutral resolver profiles (Kosovo, Presheva, Albania, North Macedonia, Montenegro, Diaspora) —
  all `UNVERIFIED`, all with null parameters, unchanged.
- No profile is `VERIFIED`. No profile was activated or labelled official.

---

## 6. Formula and Parameter Provenance

Unchanged. The engine continues to use Adhan MWL (18°/17°) with the Kosovo variant (18°/16.5°),
Hanafi Asr, 10-min Imsak, pure astronomical Maghrib/sunrise, and the configurable high-latitude
rule. None of these were altered, and none are claimed as BIK-verified. Provenance remains
`INDEPENDENT_ASTRONOMICAL_CALCULATION` / `APPROXIMATION_ONLY`.

---

## 7. Licensing Compliance

Unchanged from Phase 3.27:
- Adhan 1.2.1 (Apache 2.0) — verified, attributed.
- timezone-boundary-builder (ODbL 1.0 data, MIT tooling) — verified, attributed.
- OSM (ODbL 1.0) — verified, attributed.
- Quran content (Tanzil, Ahmeti/Mehdiu) — verified.
- BIK — **not** bundled; redistribution authorization unverified (BLOCKED).
- NamazVakti — **not** bundled; rights unverified (BLOCKED).
- drilonjaha dataset — not bundled (retired, `SYNTHETIC_TEST_DATA`).

No new dataset was integrated or bundled.

---

## 8. Tests and Exact Results

No tests were added, modified, or run in this phase (no implementation, no build). The last verified
baseline remains:
- Full `testDebugUnitTest`: **78 classes, 524 tests, 0 failures, 0 errors, 0 skipped** (Phase 3.26.2).
- `assembleDebug`: **BUILD SUCCESSFUL**.

No new test failures were introduced (no code changed).

---

## 9. Preference and DataStore Invariants

Unchanged. `prayer_settings` (3 keys), `location_settings` (11 keys, frozen), and
`regional_profile_confirmation` (5 keys) schemas and values are untouched. No preference mutation,
no new keys, no location-mode change. D1 (regional confirmation persistence loss) remains
**NOT RESOLVED** and is carried forward.

---

## 10. Remaining Limitations

- **No approved methodology exists** for any region: Fajr/Isha angles, Asr convention, Imsak interval
  (10 vs 20), Temkin/city-offset application, Maghrib 12-min longer day, and high-latitude handling
  are all unverified/unresolved.
- **BIK redistribution authorization is BLOCKED** — no BIK-derived dataset may be bundled.
- **NamazVakti rights are BLOCKED** — comparison/secondary source only.
- **No regional profile is production-eligible**; all are UNVERIFIED; the Kosovo regional reference
  remains APPROXIMATION_ONLY.
- **D1 remains NOT RESOLVED** — regional decisions may not be durable on all devices.
- **Device validation of the Phase 3.25 transparency UI** remains NOT TESTED on device (device
  unavailable in 3.25; English verified in 3.26).
- **P36D hang resolved** (Phase 3.23); full suite green (524/0/0).

---

## 11. Phase 3.29 Validation Requirements

Phase 3.29 (Prayer Accuracy & Device Validation) **cannot proceed** until at least one region has an
approved, verified methodology and authorization. Until then, Phase 3.29 is **BLOCKED** on:

- Product-owner approval of the 10 decisions in Phase 3.27 §11.
- BIK written authorization (METH-SRC-002/003) or an explicit decision to remain astronomical-only.
- NamazVakti rights verification (METH-SRC-007/008) if NamazVakti is to be used beyond comparison.
- A documented decision on Imsak (10 vs 20 min), Temkin/city offsets, and high-latitude handling.

When (and only when) those are resolved, Phase 3.29 may validate: accuracy against verified
references (5 prayers + Imsak), DST/timezone transitions, month/year/leap boundaries, offline mode,
permission revocation, travel, reboot, process death, notification scheduling (Doze, reboot, timezone/
date changes, duplicates, offline), and Pixel 8a final device testing.

---

## 12. Final Assessment

**Phase 3.28 status: BLOCKED at the approval gate.** No essential methodology decision is approved;
BIK redistribution is blocked; no verified profile exists. Per the phase instruction, implementation
was stopped before any source modification. The application remains on the existing astronomical
approximation (Adhan MWL) with clear `APPROXIMATION_ONLY` / `UNVERIFIED` labelling and the Phase 3.25
transparency UI. No Phase 3.29 or implementation work was started. No commit, push, deploy, publish,
or release was performed. The master roadmap is updated with this status. No source code, test,
configuration, schema, or existing report was modified by this phase.