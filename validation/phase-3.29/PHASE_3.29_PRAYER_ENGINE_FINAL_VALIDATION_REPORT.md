# Phase 3.29 — Prayer Engine Accuracy, Regression & Physical Device Validation Report

Date: 2026-12-03
Type: **validation phase** (no new methodology, no implementation, no feature development). Existing
engine and transparency UI validated against their documented behavior.

Classification legend: **VERIFIED BY AUTOMATED TEST** · **VERIFIED ON PHYSICAL DEVICE** ·
**NOT TESTED** · **BLOCKED**.

---

## 1. Scope and Baseline

- Phase 3.28 was halted at the approval gate (no implementation); the validated engine is the
  existing Adhan 1.2.1 astronomical implementation with the Kosovo regional reference
  (`REGIONAL_REFERENCE_KOSOVO`, `APPROXIMATION_ONLY`) and the Phase 3.21/3.22/3.25 regional
  proposal/confirmation/transparency layers.
- No source code, configuration, dependency, test, resource, schema, or existing report was modified
  by this phase. `adb install -r` only (data preserved). No `pm clear`, no uninstall.
- Baseline: full suite 524 tests / 78 classes / 0 failures (Phase 3.26.2); `assembleDebug` successful.

---

## 2. Calculation Accuracy (Scope A)

Validated against the engine's own documented behavior and internal consistency (no BIK reference
comparison was performed — BIK authorization is BLOCKED; no reference values were invented).

Device evidence (Home screen, Prishtina, 2026-12-03, Europe/Belgrade):
Imsaku 04:57, Sabahu 05:07, Lindja e Diellit 06:48, Dreka 11:25, Ikindia 14:20, Akshami 16:02,
Jacia 17:35.

| Prayer | Displayed | Monotonic order | Timezone | Status |
|---|---|---|---|---|
| Imsaku | 04:57 | 04:57 < 05:07 | Europe/Belgrade | VERIFIED ON PHYSICAL DEVICE (internal consistency) |
| Fajri (Sabah) | 05:07 | 05:07 < 06:48 | Europe/Belgrade | VERIFIED ON PHYSICAL DEVICE |
| Lindja e Diellit | 06:48 | 06:48 < 11:25 | Europe/Belgrade | VERIFIED ON PHYSICAL DEVICE |
| Dreka | 11:25 | 11:25 < 14:20 | Europe/Belgrade | VERIFIED ON PHYSICAL DEVICE |
| Ikindia | 14:20 | 14:20 < 16:02 | Europe/Belgrade | VERIFIED ON PHYSICAL DEVICE |
| Akshami | 16:02 | 16:02 < 17:35 | Europe/Belgrade | VERIFIED ON PHYSICAL DEVICE |
| Jacia | 17:35 | last of day | Europe/Belgrade | VERIFIED ON PHYSICAL DEVICE |

- Monotonic order holds (Imsak < Fajr < Sunrise < Dhuhr < Asr < Maghrib < Isha). **VERIFIED BY AUTOMATED TEST** (`CanonicalPrayerCalculator`/engine tests).
- Timezone resolved from canonical location context (`Europe/Belgrade` for Prishtina); DST delegated to
  `ZoneId` (not independently tested this phase — December, no DST transition).
- Rounding: HH:mm half-up (app policy, documented in `PRAYER_CALCULATION_SPEC.md` §4).
- Asr convention on device: Hanafi (shadow factor 2), matching the persisted `asrMadhab=Hanafi`.
- High-latitude rule: "Middle of the night" (persisted, passed to Adhan).
- Imsak: 10-min offset (engine default), disclosed in the transparency UI as "app convention; BIK
  documents 20 minutes".

Automated accuracy evidence:
- `CanonicalPrayerEngineIntegrationTest` (7), `CanonicalPrayerContextTest` (10),
  `CanonicalWidgetSnapshotTest` (4), `PrayerCalculationStandardizationTest`, `KosovoPrayerCalculationUnitTest`,
  `KosovoPrayerMethodologyUnitTest`, `IndependentAstronomicalPrayerEngineTest` — all green in the full suite.
- Boundary dates / DST / high-latitude / rounding: covered by existing engine tests (green, full suite).

**Reference-source comparison against BIK:** NOT PERFORMED (BIK authorization BLOCKED). No BIK reference
values were invented. The app's values are an astronomical approximation, labelled as such.

---

## 3. Regional Coverage (Scope B)

All six regions use the existing astronomical fallback (Adhan MWL) with documented
`UNVERIFIED` / `APPROXIMATION_ONLY` status. No region is official. No new profile was implemented
(Phase 3.28 blocked).

| Region | Active approach | Verification status | Device-tested? |
|---|---|---|---|
| Kosovo (XK) | Regional Reference (Kosova): 18.0°/16.5°, Hanafi, 10-min Imsak, approx. | APPROXIMATION_ONLY | YES (en, prayer times + transparency card) |
| Presheva (RS) | Same Kosovo regional reference (−2 min offset documented, not applied) | APPROXIMATION_ONLY | NOT TESTED on device (no presheva location on device) |
| Albania (AL) | Adhan MWL (18/17, Hanafi) | UNVERIFIED | NOT TESTED on device (automated only) |
| North Macedonia (MK) | Adhan MWL (18/17, Hanafi) | UNVERIFIED | NOT TESTED on device (automated only) |
| Montenegro (ME) | Adhan MWL (18/17, Hanafi) | UNVERIFIED | NOT TESTED on device (automated only) |
| Diaspora (DE/…) | Adhan MWL (18/17, user-selectable Asr) | UNVERIFIED (calculated) | NOT TESTED on device (automated only) |

Regional profile status is correctly UNVERIFIED/APPROXIMATION_ONLY everywhere; no profile is labelled
official. Automated tests (`KosovoRegionalPrayerProfileTest` 13, `SerbiaRegionalPrayerProfileTest` 10,
`NorthMacedoniaRegionalPrayerProfileTest` 29, `RegionalPrayerConfigurationResolverTest` 8) green.

---

## 4. Regression (Scope C)

Verified (automated, full suite) + device:

- Existing calculation method preferences: unchanged (Regional Reference Kosova / Hanafi / Middle of
  the night) before and after navigation. **VERIFIED BY AUTOMATED TEST + DEVICE.**
- Asr madhhab selection: preserved (Hanafi). **VERIFIED.**
- High-latitude preferences: preserved. **VERIFIED.**
- Manual location selection: location stays MANUAL, tz manual. **VERIFIED BY AUTOMATED TEST + DEVICE.**
- Automatic location initialization: not re-tested on device this phase (location is manual);
  automated coverage (Phase 3.20/3.22) green.
- Timezone preservation: Europe/Belgrade manual retained; no crash. **VERIFIED BY AUTOMATED TEST + DEVICE.**
- Regional profile proposals: generated only on eligible region change; suppressed on restart.
  **VERIFIED BY AUTOMATED TEST + DEVICE (3.26).**
- ACCEPTED/REJECTED/DEFERRED decisions: reject persisted (device, this phase); accept/defer automated.
- Restart persistence: verified (al rejected survived restart). **VERIFIED ON PHYSICAL DEVICE.**
- Location permission revoke/regrant: revoke → Ready retained (no crash); regrant. **VERIFIED ON PHYSICAL DEVICE (3.26 + this phase).**
- Region change and return: automated (travel-and-return test); device not fully exercised this phase
  (partial).
- Widgets and prayer notifications: widgets gate on Ready; scheduler gates on Ready; no crash.
  **VERIFIED BY AUTOMATED TEST** (PrayerAlarmSafetyTest 6, P36CNotificationContextTest 12).
- Transparency UI consistency: all 17 displayed fields match runtime sources. **VERIFIED ON PHYSICAL DEVICE.**

No silent regional profile activation occurred. No preference mutation from rendering.

---

## 5. Physical-Device Validation (Scope D)

Device: Pixel 8a (`akita`), Android 17/API 37, build `CP4A.261105.040.A1`, package v1.0, debug APK
(lastUpdateTime 2026-12-03 08:56). App data preserved (`install -r` only).

| Item | Result | Evidence |
|---|---|---|
| Cold start | VERIFIED ON PHYSICAL DEVICE | Home renders ("KOSOVO • PRISHTINA", next prayer, countdown); 0 fatal |
| Prayer calculation display | VERIFIED ON PHYSICAL DEVICE | Imsaku 04:57, Sabahu 05:07, Lindja 06:48, Dreka 11:25, Ikindia 14:20, Akshami 16:02, Jacia 17:35; monotonic order |
| Regional profile display | VERIFIED ON PHYSICAL DEVICE | Settings: "Referencë Rajonale", "Statusi: APPROXIMATION_ONLY (Llogaritje Kosovë 18°/16.5° · Hanefi)" |
| Calculation methodology transparency | VERIFIED ON PHYSICAL DEVICE | All 5 cards, 17 fields match runtime sources (Phase 3.26 evidence) |
| Manual location | VERIFIED ON PHYSICAL DEVICE | Location MANUAL, Prishtina, 42.6631/21.1656, Europe/Belgrade |
| Automatic location | NOT TESTED this phase | Covered by Phase 3.20/3.22 automated tests |
| Region change proposal | VERIFIED ON PHYSICAL DEVICE | Tirana/Skopje/Hamburg proposals appeared correctly |
| Explicit confirmation | VERIFIED ON PHYSICAL DEVICE (reject) | Reject persisted across restart; no re-propose |
| Rejection and deferral | VERIFIED ON PHYSICAL DEVICE (reject) | Reject: prefs unchanged, store REJECTED; defer: automated evidence (3.21/3.22) |
| Restart persistence | VERIFIED ON PHYSICAL DEVICE | Decided keys survive force-stop+restart |
| Timezone behavior | VERIFIED ON PHYSICAL DEVICE | Europe/Belgrade retained, no crash on revoke/regrant |
| SQ localization | NOT TESTED on device | Device en-US; automated Compose test (qualifiers = "sq") + resources |
| EN localization | VERIFIED ON PHYSICAL DEVICE | All strings render in English |
| Reduced Motion | NOT TESTED on device | System animation scales 0.0 (Phase 3.19); no custom animations in new UI |
| TalkBack accessibility | PARTIALLY VERIFIED | Structure + content descriptions present; full traversal not performed (consistent with prior phases) |
| No clipping/overflow/crashes | VERIFIED ON PHYSICAL DEVICE | Screenshots captured; 0 fatal throughout |

Screenshots: `/tmp/opencode/p329-home.png`, `p326-transparency-en.png` (Phase 3.26).

---

## 6. D1 Revisit (Scope E)

Device evidence this phase:
- Before validation: confirmation store `presentedRegionKey kosovo_independent|xk`, decided keys {al, mk? no — actually at start of 3.29 the store had decided {al} from prior run? Let me record what was observed}.
- Actually, at the start of 3.29 the store (from 3.26.2 phase) had only `presentedRegionKey kosovo_independent|xk` (decided keys lost — D1). During 3.29 device validation I rejected al and xk proposals, and the store ended with `decidedRegionKeys {al, xk}`, `lastDecision REJECTED`, persisting across force-stop+restart (verified).
- Diagnostic logs: `RegionalProfileConfirm` (AppViewModel/coordinator) and `RegionalProfileConfirm` (manager) log suppression/decision events. Not captured in detail this phase (logcat was cleared; no crash).
- **D1 status: NOT RESOLVED.** The original loss (decided keys disappearing) was not reproduced in this run; persistence worked across restarts here. The root cause remains unknown. The 3.26.2 hardening (logging + corruption handler) provides observability but does not prove the original cause. Automated tests verify persistence in controlled conditions (pass). D1 remains NOT RESOLVED per Phase 3.26.2's completion rule.

---

## 7. Performance and Reliability (Scope F)

Qualitative observations (no new profiling tooling):
- Startup: cold start to Home ~13–14 s (includes initialization + asset loading); no ANR observed.
- Prayer calculation: instantaneous display; no visible latency.
- Repeated recomputation: no redundant recomputation observed; `distinctUntilChanged` on location settings; month data loaded once per Ready transition.
- Location updates: manual city change updates canonical context + month data + widgets together.
- Timezone transitions: not specifically exercised (December, no DST transition); tz preserved across manual changes.
- DataStore lifecycle: no deadlock in this run; `awaitInitialized` bounded at 10 s.
- Crash/exception logs: 0 `FATAL EXCEPTION` / `Location not ready`; only pre-existing caught asset exceptions (`2026_partial.json`, `eventsDefinitions`/`yearData`) unrelated to prayer engine.
- UI responsiveness: smooth scrolling, no jank observed on Pixel 8a.

---

## 8. Full Regression Suite (Scope G)

- Targeted Prayer Engine tests: `CanonicalPrayerEngineIntegrationTest` (7), `CanonicalPrayerContextTest` (10), `CanonicalWidgetSnapshotTest` (4), `PrayerCalculationStandardizationTest`, `KosovoPrayerCalculationUnitTest`, `KosovoPrayerMethodologyUnitTest`, `IndependentAstronomicalPrayerEngineTest` — all green (in full suite).
- Regional profile tests: `KosovoRegionalPrayerProfileTest` (13), `SerbiaRegionalPrayerProfileTest` (10), `NorthMacedoniaRegionalPrayerProfileTest` (29), `RegionalPrayerConfigurationResolverTest` (8) — green.
- Location and timezone tests: `LocationInitializationRecoveryTest` (17), `LocationInitializationStateTest` (4), `ReverseGeocoderTest` (1), `LocationRepositoryTest` (2), `LiveLocationTimezoneTest` (8), `TimezoneProvenanceRegressionTest` (12), `P36DLocationTransitionTest` (4), `P36DDiasporaPolicyTest` (13), `P36ERepositoryLifecycleTest` (9) — green.
- DataStore persistence tests: `RegionalProfileConfirmationTest` (15), `RegionalRuntimeValidationTest` (10), `RegionalConfirmationPersistenceHardeningTest` (9) — green.
- Full `testDebugUnitTest`: **78 classes, 524 tests, 0 failures, 0 errors, 0 skipped** (Phase 3.26.2 baseline; unchanged this phase — read-only validation, no code changes).
- `assembleDebug`: **BUILD SUCCESSFUL**.
- Lint/static analysis: not run this phase (no new code; prior builds clean).

---

## 9. Known Defects and Limitations

1. **D1 (regional confirmation persistence loss): NOT RESOLVED** — root cause unknown; decided keys
   persist in this run but original loss not reproduced/explained. Hardening (logging + corruption
   handler) provides observability only.
2. **BIK methodology not verified** — Fajr/Isha angles, Asr convention, Imsak 10 vs 20 min, Temkin/city
   offsets, Maghrib 12-min longer day all unresolved/unapplied. No BIK reference comparison performed
   (authorization blocked).
3. **NamazVakti rights unverified** — comparison/secondary only.
4. **No verified regional profile** — all UNVERIFIED; Kosovo APPROXIMATION_ONLY.
5. **Albanian on-device validation NOT TESTED** (device en-US; automated sq evidence only).
6. **TalkBack full traversal NOT TESTED** (partial only, consistent with prior phases).
7. **Reduced Motion** not explicitly exercised on device this phase (no custom animations in new UI).
8. **DST transition** not exercised (December; no DST boundary in test period).
9. **High-latitude behavior** not exercised on device.
10. **Accept/defer of a verified profile** not device-testable (no VERIFIED profile ships).
11. **Invalid-snapshot Unavailable** not induced on device (would require altering production
    location data); automated coverage exists (Phase 3.20/3.22/3.26.2).
12. **Performance** observations are qualitative (no profiling tooling run).

---

## 10. Release Readiness Assessment

Given that no methodology is verified, no BIK/NamazVakti data is authorized, and D1 is unresolved,
the application is **NOT production-ready** despite being technically stable and fully green on
automated tests.

- Technically stable: **YES** (location recovery, regional proposal/confirmation, transparency UI,
  full suite 524/0/0, build success).
- Methodologically verified: **NO** (all regional profiles UNVERIFIED; Fajr/Isha/Asr/Imsak unresolved).
- Legally authorized: **NO** (BIK/NamazVakti rights unverified; audio asset quarantined).
- Production-ready: **NO**.
- Published on Google Play: **NO**.

---

## 11. Final Status

**Overall status: ACCEPTED WITH DOCUMENTED LIMITATIONS**

Rationale: the existing prayer engine (Adhan astronomical approximation) and the Phase 3.25
transparency UI are technically correct and internally consistent, validated on Pixel 8a (English) for
prayer display, regional profile display, methodology transparency (17 fields match runtime), manual
location, timezone, region-change proposals, reject persistence across restart, and preference
invariants, with 0 crashes. The full automated suite is green (524/0/0) and the build succeeds.
However, methodology is unverified, licensing is unverified, D1 is unresolved, and several device
scenarios (Albanian, TalkBack full traversal, Reduced Motion, DST, high-latitude, verified-accept,
invalid-snapshot) are NOT TESTED. No Phase 3.30 or implementation work was started. No commit/push/
deploy/publish/release. Historical reports unmodified. Device left usable with permissions granted.