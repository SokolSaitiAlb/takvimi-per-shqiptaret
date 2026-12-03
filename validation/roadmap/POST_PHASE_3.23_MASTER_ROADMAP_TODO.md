# Takvimi për Shqiptarët — Master Development Roadmap & TODO

## Document purpose

This document is the authoritative post-Phase 3.23 development roadmap and TODO list. It consolidates the
remaining Phase 3 work, prayer methodology and source verification, authorized prayer-engine
integration, prayer accuracy and device validation, Phase 4.0 release readiness, and proposed
improvements into a single evidence-based checklist toward production readiness and eventual Google
Play publication.

It is written for future AI coding agents and human developers. It is **documentation only**; it does
not authorize implementation, change any code, or modify any existing report.

## Creation date

2026-12-03

## Repository and branch

- Repository path: `/home/alb/Projects/Takvimi-Import-P3`
- Git repository: **not a Git repository** (no branch, commit history, or working-tree diff is
  available; status below is based on the filesystem and validation reports only).
- Latest confirmed phase based on repository evidence: **Phase 3.23** (report present, P36D resolved,
  full suite 501 tests / 0 failures / 0 errors / 0 skipped, `assembleDebug` successful).

## Overall project status

The application is **technically stable** in its location, regional-proposal, and test infrastructure:
location initialization recovery, regional profile proposal/confirmation, and the full test suite are
green. It is **not yet methodologically verified** (Fajr/Isha angles, Asr convention, Imsak interval
remain undocumented by BIK) and **not yet legally authorized** (BIK/NamazVakti redistribution rights
unverified). It is **not production-ready** and **not published**.

## Evidence sources used

- `validation/phase-3.17/PHASE_3.17_REGIONAL_PRAYER_CONFIGURATION_RESOLVER_REPORT.md`
- `validation/phase-3.18/PHASE_3.18_QIBLA_EXPERIENCE_REDESIGN_REPORT.md`
- `validation/phase-3.19/PHASE_3.19_QIBLA_REAL_DEVICE_VALIDATION_REPORT.md`
- `validation/phase-3.20/PHASE_3.20_LOCATION_INITIALIZATION_RECOVERY_REPORT.md`
- `validation/phase-3.21/PHASE_3.21_REGIONAL_PROFILE_CONFIRMATION_REPORT.md`
- `validation/phase-3.22/PHASE_3.22_REGIONAL_RUNTIME_VALIDATION_REPORT.md`
- `validation/phase-3.23/PHASE_3.23_P36D_TEST_RESOLUTION_REPORT.md`
- `validation/prayer-methodology-audit/FINAL_REPORT.md` and `phase-2`, `phase-2.1`, `phase-2.2`
- `docs/DATA_PROVENANCE.md`, `docs/ASSET_PROVENANCE.md`, `docs/PRAYER_CALCULATION_SPEC.md`,
  `docs/LICENSE_REVIEW.md`, `PRODUCTION_README.md`, `THIRD_PARTY_NOTICES.md`
- Source tree: `app/src/main/java/com/example/engine/profiles/`, `data/preferences/`,
  `data/repository/`, `ui/screens/`, `ui/viewmodels/`, `engine/`
- Test tree: `app/src/test/...` (501 tests, 0 failures)
- Build evidence: `assembleDebug` BUILD SUCCESSFUL (final)

## Important limitations of the investigation

- No Git repository is present, so branch, commit history, and working-tree diff could not be
  inspected. Pre-existing user changes (if any) cannot be distinguished from agent work via Git.
- Phase statuses are inferred from report existence + test/build evidence, not from Git history.
- No new build or test suite was run for this document; the latest verified counts come from Phase
  3.23 (501 tests / 0 failures / 0 errors / 0 skipped; `assembleDebug` successful).
- Legal/licensing conclusions are **not** verified; they remain open pending explicit authorization.
- No deadlines, effort estimates, or legal approvals are invented.

---

## SECTION 1 — Current Project Status

| Phase / Workstream | Status | Evidence | Remaining Work |
|---|---|---|---|
| Phase 3.21 — Regional Profile Confirmation | COMPLETED | `validation/phase-3.21/…REPORT.md`; 15 regional tests; device evidence (Pixel 8a) | Verified-acceptance on device not testable (no VERIFIED profile ships) |
| Phase 3.22 — Regional Runtime Validation | COMPLETED WITH LIMITATIONS | `validation/phase-3.22/…REPORT.md`; 10 runtime tests; partial device (A, G, invariants) | Region-change/accept/reject/defer/unverified on device = NOT TESTED this phase (automated + 3.21 evidence cited) |
| Phase 3.23 — P36D Test Resolution & Full Suite | COMPLETED | `validation/phase-3.23/…REPORT.md`; P36D 4 tests green; full suite 501/0/0; assembleDebug success | None blocking |
| Phase 3.24 — Prayer Calculation Methodology & Transparency Audit | COMPLETED (READ-ONLY AUDIT) | `validation/phase-3.24/…REPORT.md`; methodology audit + source/licensing audit; transparency gaps T1–T5; no implementation | Imsak 10 vs 20 min reconciliation; Temkin/city-offset application decision; source-provenance UI; BIK authorization |
| Phase 3.25 — Prayer Methodology Transparency UI | COMPLETED WITH LIMITATIONS | `validation/phase-3.25/…REPORT.md`; new transparency section + 14 Compose UI tests (en+sq); full suite 515/0/0; assembleDebug success | Device validation NOT TESTED (device disconnected); Imsak/Temkin reconciliation still open |
| Phase 3.26 — Transparency Physical Device Validation | COMPLETED WITH LIMITATIONS | `validation/phase-3.26/…REPORT.md`; Pixel 8a en-US validation (17 fields match runtime); preference invariants unchanged | Albanian/TalkBack/Reduced Motion NOT TESTED; D1 recorded |
| Phase 3.26.1 — Regional Confirmation Persistence Investigation | INVESTIGATED (NOT RESOLVED) | `validation/phase-3.26.1/…REPORT.md`; code trace + device store; root cause not established | Separate authorized implementation phase required |
| Phase 3.26.2 — Regional Confirmation Persistence Hardening | COMPLETED WITH LIMITATIONS | `validation/phase-3.26.2/…REPORT.md`; logging + corruption handler + 9 tests; full suite 524/0/0; assembleDebug success | D1 NOT RESOLVED (root cause unknown); physical validation NOT TESTED |
| Prayer Methodology & Source Verification | IN PROGRESS | `validation/prayer-methodology-audit/FINAL_REPORT.md` + `validation/phase-3.24/…REPORT.md` + `validation/phase-3.27/…REPORT.md` (BIK official, NamazVakti secondary, Adhan MWL); Fajr/Isha angles, Asr convention, Imsak 20 vs 10 still unresolved; Phase 3.27 decision matrix complete | Full methodology verification + licensing + product-owner decisions (§11 of 3.27 report) |
| Phase 3.27 — Regional Prayer Methodology Decision & Specification | COMPLETED (READ-ONLY) | `validation/phase-3.27/…REPORT.md`; region-by-region matrix (6 regions); BIK/NamazVakti/Adhan assessments; unresolved params; D1 carried forward | Product-owner approval of the 10 decisions in §11 before any engine integration |
| Phase 3.28 — Regional Prayer Engine Implementation | BLOCKED (approval gate not satisfied) | `validation/phase-3.28/…REPORT.md`; no source modified; no approved methodology; BIK/NamazVakti blocked | Product-owner approval of Phase 3.27 §11 decisions + BIK authorization before any implementation |
| Phase 3.29 — Prayer Engine Accuracy, Regression & Device Validation | COMPLETED WITH LIMITATIONS | `validation/phase-3.29/…REPORT.md`; existing engine validated; full suite 524/0/0; assembleDebug success; Pixel 8a en-US evidence; D1 unresolved; methodology/licensing still open | Phase 3.30 completed with limitations |
| Phase 3.30 — Supporter Subscription, Google Play Billing & Onboarding Integration | COMPLETED WITH LIMITATIONS | `validation/phase-3.30/…REPORT.md`; existing billing reused; entry card localized; disclaimer corrected; full suite 524/0/0; assembleDebug success; Pixel 8a (entry card + supporter screen + unavailable state verified) | Play Console product config BLOCKED; server-side verification NOT IMPLEMENTED; supporter screen EN localization incomplete |
| Phase 3.30.1 — Supporter Billing Production Readiness & Localization Completion | COMPLETED WITH LIMITATIONS | `validation/phase-3.30.1/…REPORT.md`; 50 supporter strings added to values-en/values-sq (missing 50→0); Play Console NOT VERIFIED; server-side spec produced; full suite 524/0/0; assembleDebug success | Play Console config BLOCKED; server-side verification NOT IMPLEMENTED; supporter screen EN not device-verified |
| Phase 3.31 — Google Play Developer API Server-Side Integration | COMPLETED WITH LIMITATIONS | `validation/phase-3.31/…REPORT.md` + 3 architecture docs; backend source exists (functions/) and builds (8 tests pass); backend package-name fix applied; Android client NOT wired | Deep audit: no google-services.json, no google-services plugin, no .firebaserc, firebase CLI broken (node mismatch), no firebase-functions SDK (offline), no App Check, no Play Console access, no Pub/Sub config, no deployment evidence — all BLOCKED |
| Phase 3.32B — Google Play Developer Service Hardening | COMPLETED WITH LIMITATIONS | `validation/phase-3.32/PHASE_3.32B_GOOGLE_PLAY_SERVICE_HARDENING_REPORT.md`; googlePlayService.ts hardened; 38 new backend tests (46 total, 0 fail); npm build success; no Android/out-of-scope changes | Product matching in entitlementAuthority not wired (scope boundary); no integration tests for full verify flow; no deployment; Android integration still BLOCKED |
| Phase 3.32B.1 — Google Play Service Security Verification & Minimal Corrections | COMPLETED WITH LIMITATIONS | `validation/phase-3.32/PHASE_3.32B_1_SECURITY_HARDENING_REPORT.md`; safe logging (classifyError), strict package allowlist, RFC 3339 expiry, typed DI, linkedPurchaseToken removed, getClient retry, acknowledgement propagation; 46 backend tests pass; npm build success | entitlementAuthority.ts still logs raw error.message (out of scope); product matching deferred to 3.32C; debug package not selectable (no test-environment marker); no deployment |
| Phase 3.32C — End-to-End Google Play Product Identity Binding | COMPLETED WITH LIMITATIONS | `validation/phase-3.32/PHASE_3.32C_PRODUCT_IDENTITY_BINDING_REPORT.md`; requested product validated + passed to Google Play; verified line-item productId exposed (googlePlayService) + compared exactly; authoritative productId in registry/entitlement/audit; 28 new tests (74 total, 0 fail); npm build success; no Android/out-of-scope changes | RTDN not updated (out of scope); entitlementAuthority.ts raw logging remains (out of scope); ALLOWED_PRODUCT_IDS asymmetry documented; no deployment |
| Phase 3.32D — Backend Safe Logging Hardening | COMPLETED WITH LIMITATIONS | `validation/phase-3.32/PHASE_3.32D_SAFE_LOGGING_HARDENING_REPORT.md`; safeLog module with allowlisted categories; 13 entitlementAuthority + 2 index log sites migrated; no raw messages/tokens/hashes/order IDs/payloads; 20 new tests (94 total, 0 fail); npm build success | googlePlayService logging unchanged (already safe); RTDN business logic unchanged; no deployment |
| Phase 3.32E — Google Play RTDN Security Hardening | COMPLETED WITH LIMITATIONS | `validation/phase-3.32/PHASE_3.32E_RTDN_SECURITY_HARDENING_REPORT.md`; package validation; product identity binding (subscriptionId vs verified productId); dedup via context.eventId + rtdnProcessedMessages (PROCESSING/PROCESSED/FAILED); notification validation; safe logging; 31 new tests (125 total, 0 fail); npm build success | Cloud Functions/Pub/Sub envelope boundary not integration-tested; concurrency relies on Firestore transactions; new collection not in rules yet (server-written); no deployment |
| Phase 3.32F — Backend Test Coverage & Evidence Correction | COMPLETED WITH LIMITATIONS | `validation/phase-3.32/PHASE_3.32F_TEST_COVERAGE_AND_EVIDENCE_CORRECTION_REPORT.md`; RFC3339 matrix (19), classifyError matrix (32), client init/retry (6), safe-logging output assertions (28); consolidated evidence table; 2 defects documented (not fixed); 77 new tests (202 total, 0 fail); npm build success | RFC3339 .9999 rounding defect (documented); classifyError ordering quirk (documented); no emulator/real API; no deployment |
| Authorized Prayer Engine Integration | CONDITIONAL | Depends on methodology + licensing (§4) | Blocked until Section 3 complete |
| Prayer Accuracy & Device Validation | IN PROGRESS | Limited; no documented accuracy comparison against BIK table yet | Full accuracy + device validation (§5) |
| Phase 4.0 — Release Readiness | NOT STARTED | No release-readiness report | 4.0A–4.0D entirely outstanding |

---

## SECTION 2 — Remaining Phase 3 Work

### 3.21 — Regional Profile Confirmation Integration

Track (already implemented; retain/regression):
- P321-001 Regional profile proposal UI — COMPLETED — `ui/components/RegionalProfileProposalCard.kt`, Settings + calculation-method bottom sheet.
- P321-002 Explicit user acceptance and rejection — COMPLETED — `RegionalProfileConfirmationCoordinator.accept/reject/defer`.
- P321-003 Persistence of confirmation decisions — COMPLETED — additive `regional_profile_confirmation` store.
- P321-004 Protection of manual calculation preferences — COMPLETED — no writes to `prayer_settings`/location by detection.
- P321-005 UNVERIFIED profile restrictions — COMPLETED — no accept action for UNVERIFIED; `accept()` refuses non-VERIFIED.
- P321-006 Regression testing — COMPLETED — 15 tests + 3.20 regressions.

Acceptance criteria:
- No silent calculation-method changes.
- No silent changes to Fajr/Isha angles, Asr, Imsak, or corrections.
- Ignoring a proposal never implicitly accepts it.
- Unverified profiles never activated as verified/official.
- Existing location initialization and PrayerEngine protections remain intact.

### 3.22 — Regional Runtime Validation

Track:
- P322-001 Same-region restart — COMPLETED (automated + device).
- P322-002 Region change detection — COMPLETED (automated; device NOT TESTED this phase).
- P322-003 Proposal generation (single, eligible) — COMPLETED (automated).
- P322-004 Accept/reject behavior — COMPLETED (automated; device reject verified).
- P322-005 Ignore/defer behavior — COMPLETED (automated; device defer verified in 3.21).
- P322-006 Travel between regions and return — COMPLETED (automated simulation).
- P322-007 Location failure and recovery — COMPLETED (automated + device revoke/re-grant).
- P322-008 Persistence across process death — COMPLETED (automated + device).
- P322-009 Pixel 8a regression — COMPLETED WITH LIMITATIONS (partial device).

Acceptance criteria:
- No duplicate proposals for the same region/decision.
- No unexpected preference modifications.
- No proposal from an invalid location snapshot.
- Returning to a previous region respects prior decisions.

### 3.23 — P36D Test Resolution & Full Suite Validation

Track:
- P323-001 Reproduce P36D hang — COMPLETED (thread dump + persisted tz/source captured).
- P323-002 StateFlow collector investigation — COMPLETED (scope-less repo, unbounded `first`).
- P323-003 Timezone provenance semantics — COMPLETED (preserve on unchanged; remove stale on changed; manual precedence).
- P323-004 Country fallback correctness (gb → London) — COMPLETED.
- P323-005 Test fixture correctness (bounded wait + provenance assertions) — COMPLETED.
- P323-006 Standalone P36D test — COMPLETED (4 tests, 0 fail, 6.755 s).
- P323-007 Timezone regression tests — COMPLETED (12 new).
- P323-008 Location recovery regression tests — COMPLETED (retained green).
- P323-009 Full `testDebugUnitTest` — COMPLETED (75 classes, 501 tests, 0 fail/err/skip).
- P323-010 `assembleDebug` — COMPLETED (BUILD SUCCESSFUL).

Acceptance criteria:
- Original test completes without hanging. ✓
- No tests deleted/skipped/weakened. ✓
- Full suite completes successfully. ✓
- No location/timezone regression. ✓

### 3.24 — Prayer Calculation Methodology & User-Facing Transparency Audit (COMPLETED — READ-ONLY AUDIT)

Track (read-only audit; no implementation):
- P324-001 Methodology audit vs Phase 3.5 + code — COMPLETED — Evidence: `validation/phase-3.24/…REPORT.md` §2
- P324-002 User-facing transparency audit — COMPLETED — Evidence: report §3 (gaps T1–T5)
- P324-003 Source/licensing audit — COMPLETED — Evidence: report §4 (BIK/NamazVakti/Adhan status classified)
- P324-004 Regional profile status audit — COMPLETED — Evidence: report §5 (all UNVERIFIED confirmed)
- P324-005 Gap summary + recommendations — COMPLETED — Evidence: report §6/§8 (actionable, no implementation)

Acceptance criteria:
- No source-code modification, build, or test performed.
- All mismatches (Imsak 10 vs 20 min; Temkin/city offsets not applied; Maghrib without 12-min longer day) documented.
- All transparency gaps (T1–T5) documented.
- Licensing gaps (L1–L3) documented.
- No unverified profile represented as official.

### 3.25 — Prayer Methodology Transparency UI Implementation (COMPLETED WITH LIMITATIONS)

Track:
- P325-001 Transparency section (active config, params, prayers, location, sources) — COMPLETED — `ui/components/PrayerMethodologyTransparencySection.kt`
- P325-002 Settings integration — COMPLETED — `SettingsScreen.kt`
- P325-003 SQ/EN localization — COMPLETED — `values/`, `values-sq/`, `values-en/`
- P325-004 Compose UI tests — COMPLETED — 14 tests, 0 fail
- P325-005 Preference/schema preservation — COMPLETED — full suite 515/0/0
- P325-006 Device validation — COMPLETED WITH LIMITATIONS — device unavailable (NOT TESTED)

Acceptance criteria:
- Read-only UI, runtime-sourced values, no hardcoded angles.
- Unverified methodology clearly labelled.
- No unsupported official-source claims.
- SQ/EN localization complete.
- Targeted tests pass; full regression passes; debug build succeeds.
- Device validation documented (NOT TESTED due to device unavailability).

### 3.26 — Prayer Methodology Transparency Physical Device Validation (COMPLETED WITH LIMITATIONS)

Track:
- P326-001 Preflight (device + persisted state) — COMPLETED — Evidence: report §2
- P326-002 Physical UI validation (17 fields) — COMPLETED — Evidence: report §3
- P326-003 Albanian localization on device — COMPLETED WITH LIMITATIONS — Evidence: report §4 (NOT TESTED)
- P326-004 Accessibility (TalkBack/Reduced Motion/contrast/scroll) — COMPLETED WITH LIMITATIONS — Evidence: report §5
- P326-005 Runtime/persistence invariants — COMPLETED WITH LIMITATIONS — Evidence: report §6 (D1 noted)
- P326-006 Defect handling — COMPLETED — Evidence: report §7
- P326-007 Report creation — COMPLETED — Evidence: `validation/phase-3.26/…REPORT.md`

Acceptance criteria:
- No source-code modification, build, or test performed.
- All displayed values verified against runtime sources on device (en).
- Preference invariants verified (prayer/location/method/Asr/Imsak/tz unchanged).
- Defects and limitations documented.

### 3.26.1 — Regional Confirmation Persistence Investigation (INVESTIGATED, NOT RESOLVED)

Track (read-only investigation; no implementation):
- P326.1-001 Investigate confirmation-store persistence loss (D1) — INVESTIGATED (NOT RESOLVED) — Evidence: `validation/phase-3.26.1/…REPORT.md`
- P326.1-002 Add DataStore corruption handling + logging — NOT STARTED (authorized implementation phase required)
- P326.1-003 On-device persistence test (force-stop + restart) — NOT STARTED
- P326.1-004 Verify decided-key retention across app update — NOT STARTED

Acceptance criteria:
- Root cause established with reproducible evidence, OR explicitly documented as not established.
- No D1 resolution claimed without evidence.
- No source/schema/test change in this phase.

### 3.26.2 — Regional Confirmation Persistence Hardening (COMPLETED WITH LIMITATIONS)

Track:
- P326.2-001 Add diagnostic logging to confirmation store/coordinator/AppViewModel — COMPLETED — Evidence: `RegionalProfileConfirmationManager`, coordinator, `AppViewModel`
- P326.2-002 Add explicit corruption handler (log + recover to empty) — COMPLETED — Evidence: `ReplaceFileCorruptionHandler` in manager
- P326.2-003 Persistence regression tests (9 new) — COMPLETED — Evidence: `RegionalConfirmationPersistenceHardeningTest` (9/0)
- P326.2-004 Full suite + build — COMPLETED — Evidence: 524 tests / 0 fail; assembleDebug success
- P326.2-005 Pixel 8a validation — COMPLETED WITH LIMITATIONS — Evidence: device unavailable (NOT TESTED)

Acceptance criteria:
- No prayer calculation formula/methodology change.
- No preference/schema change.
- No regional resolver behavior change.
- No automatic acceptance of profiles.
- D1 NOT marked resolved (root cause unknown).

### 3.27 — Regional Prayer Methodology Decision & Specification (COMPLETED — READ-ONLY)

Track:
- P327-001 Region-by-region methodology matrix (6 regions) — COMPLETED — Evidence: `validation/phase-3.27/…REPORT.md` §2
- P327-002 Evidence and source register — COMPLETED — Evidence: report §3
- P327-003 BIK documentation and licensing assessment — COMPLETED — Evidence: report §4
- P327-004 NamazVakti API and licensing assessment — COMPLETED — Evidence: report §5
- P327-005 Adhan fallback assessment — COMPLETED — Evidence: report §6
- P327-006 Explicitly unresolved parameters — COMPLETED — Evidence: report §7
- P327-007 Recommended implementation specification — COMPLETED — Evidence: report §8
- P327-008 Risks and transparency requirements — COMPLETED — Evidence: report §9
- P327-009 D1 persistence risk carried forward — COMPLETED — Evidence: report §10
- P327-010 Decisions requiring product-owner approval — COMPLETED — Evidence: report §11 (10 decisions)

Acceptance criteria:
- Every regional parameter has an evidence-backed decision OR an explicit UNVERIFIED/UNAVAILABLE status.
- No undocumented value fabricated.
- No profile labelled official.
- No implementation authorized.

### 3.28 — Regional Prayer Engine Implementation (BLOCKED — approval gate not satisfied)

Track:
- P328-001 Approval gate evaluation (extract decisions, identify approved/unresolved/licensing blockers) — COMPLETED — Evidence: `validation/phase-3.28/…REPORT.md` §1–§2
- P328-002 Regional profiles implemented — NOT STARTED (blocked) — Depends: P327 §11 product-owner approval
- P328-003 Formula/parameter provenance — NOT STARTED (blocked)
- P328-004 Licensing compliance — NOT STARTED (blocked)
- P328-005 Tests and exact results — NOT STARTED (blocked)
- P328-006 Preference/DataStore invariants — NOT STARTED (blocked)
- P328-007 Remaining limitations & Phase 3.29 requirements — COMPLETED — Evidence: report §10–§11

Acceptance criteria:
- No source code modified (gate blocked).
- No unverified parameter activated.
- No unlicensed dataset bundled.
- Full suite remains green (baseline 524/0/0).

### 3.29 — Prayer Engine Accuracy, Regression & Physical Device Validation (COMPLETED WITH LIMITATIONS)

Track:
- P329-001 Calculation accuracy vs documented behavior — COMPLETED — Evidence: `validation/phase-3.29/…REPORT.md` §2
- P329-002 Regional coverage (6 regions) — COMPLETED — Evidence: report §3
- P329-003 Regression (prefs/location/region/proposals/persistence/widgets/notifications) — COMPLETED — Evidence: report §4
- P329-004 Physical-device validation (Pixel 8a, en) — COMPLETED WITH LIMITATIONS — Evidence: report §5
- P329-005 D1 revisit — COMPLETED (NOT RESOLVED) — Evidence: report §6
- P329-006 Performance/reliability observations — COMPLETED — Evidence: report §7
- P329-007 Full regression suite + build — COMPLETED — Evidence: 524 tests/0 fail; assembleDebug success
- P329-008 Report creation — COMPLETED — Evidence: `validation/phase-3.29/…REPORT.md`

Acceptance criteria:
- No source-code modification, build-for-implementation, or test weakening.
- All validation items classified (VERIFIED / NOT TESTED / BLOCKED).
- D1 not claimed resolved without reproducible evidence.
- No Phase 3.30 started.

### 3.30 — Supporter Subscription, Google Play Billing & Onboarding Integration (COMPLETED WITH LIMITATIONS)

Track:
- P330-001 Existing billing architecture audit — COMPLETED — Evidence: `validation/phase-3.30/…REPORT.md` §1
- P330-002 HomeScreen supporter entry (localized, accessible) — COMPLETED — Evidence: report §6, `HomeScreen.kt`
- P330-003 Onboarding integration (optional, skip/continue) — COMPLETED (pre-existing) — Evidence: report §5, `SetupNavHost.kt`
- P330-004 Subscription dialog content (required text, renewal disclosure) — COMPLETED WITH LIMITATIONS — Evidence: report §7
- P330-005 Purchase lifecycle (reuse existing BillingManager) — COMPLETED (pre-existing) — Evidence: `BillingManager.kt`
- P330-006 Error handling & accessibility — COMPLETED WITH LIMITATIONS — Evidence: report §6/§11
- P330-007 Tests — COMPLETED (existing) — Evidence: supporter tests (full suite green)
- P330-008 Physical-device validation — COMPLETED WITH LIMITATIONS — Evidence: report §11
- P330-009 Play Console product config verification — BLOCKED — Evidence: unavailable on sideloaded debug
- P330-010 Server-side purchase verification — BLOCKED — Evidence: not implemented (client-side only)

Acceptance criteria:
- No payment required for core app usage.
- No silent purchase; no fake entitlement.
- No prayer/location/preference changes.
- No unrelated onboarding redesign.
- No schema migration.
- Play Console products verified or blocker documented.

---

## SECTION 3 — Prayer Methodology & Source Verification

Status: **OPEN UNTIL EVIDENCE CONFIRMS OTHERWISE** (critical prerequisite for authoritative regional
configuration).

### 3.1 Geographic coverage (TODO groups)

- METH-GEO-001 Kosovo — source strategy, parameters, verification.
- METH-GEO-002 Albania — source strategy, parameters, verification.
- METH-GEO-003 North Macedonia — source strategy, parameters, verification.
- METH-GEO-004 Montenegro — source strategy, parameters, verification.
- METH-GEO-005 Presheva — source strategy, parameters, verification.
- METH-GEO-006 Albanian diaspora — source strategy, parameters, verification.

### 3.2 Methodology verification (TODOs)

- METH-001 Fajr calculation parameters (depression angle) — unresolved; BIK does not document.
- METH-002 Isha calculation parameters (depression angle / precaution margin) — unresolved.
- METH-003 Asr: Hanafi vs Standard — BIK does not document; provisional Hanafi must stay provisional.
- METH-004 Imsak definition and offset — BIK documents 20 min; app currently uses 10 min; revisit.
- METH-005 Maghrib calculation (Temkin 1.5°/6 min, mountain horizon) — documented in BIK.
- METH-006 High-latitude handling — not addressed by BIK; must be defined/tested.
- METH-007 Temkin and regional adjustments — documented (Sharri +2, Ferizaj -1, Gjilan -1, Prishtina -1, Podujeva -1, Vushtrri -1, Presheva -2, base 0).
- METH-008 Timezone and DST behavior — verify `Europe/Belgrade`/`Europe/Tirane`/`Europe/Skopje` DST.
- METH-009 Rounding rules — document and test.
- METH-010 City-specific offsets — stored as documented BIK offsets, not recalculated.
- METH-011 Official methodology documentation — obtain/quote BIK annual Takvim text.

### 3.3 Source and licensing verification (TODOs)

**BIK annual Takvim**
- METH-SRC-001 Verify the official source and exact annual document (2026 Takvim PDF).
- METH-SRC-002 Determine whether integration, reproduction, storage, redistribution are permitted.
- METH-SRC-003 Obtain written authorization where required.
- METH-SRC-004 Document permitted usage and attribution.
- METH-SRC-005 Do not bundle BIK-derived datasets without authorization.

**NamazVakti**
- METH-SRC-006 Verify API and dataset provenance (`cityID=20888`).
- METH-SRC-007 Verify redistribution and commercial-use rights.
- METH-SRC-008 Verify offline storage and APK bundling permission.
- METH-SRC-009 Document usage restrictions; access to an endpoint ≠ redistribution rights.

**Adhan 1.2.1**
- METH-SRC-010 Verify Apache 2.0 license and attribution requirements.
- METH-SRC-011 Document suitability as astronomical calculation engine.
- METH-SRC-012 Define role as diaspora/fallback engine where appropriate.

### 3.4 Source-of-truth matrix

| Region | Primary Source | Secondary/Fallback | Methodology Verified | License Verified | Status |
|---|---|---|---|---|---|
| Kosovo | BIK annual Takvim (official) | NamazVakti (comparison) | No (angles undocumented) | No (authorization pending) | IN PROGRESS |
| Albania | KMSH calendar (if available) | Astronomical (Adhan) | No | No | IN PROGRESS |
| North Macedonia | BFI daily times (if annual available) | Astronomical (Adhan) | No | No | IN PROGRESS |
| Montenegro | MonteIslam / BIK? | Astronomical (Adhan) | No | No | NOT STARTED |
| Presheva | BIK (official, city offset -2) | Astronomical (Adhan) | Partial (offset documented) | No | IN PROGRESS |
| Diaspora | Astronomical (Adhan) | — | N/A (calculated) | Apache 2.0 (Adhan) | IN PROGRESS |

Acceptance criteria:
- Each region has a documented source strategy.
- Parameters traceable to documented evidence.
- Licensing verified before data integration.
- UNVERIFIED profiles never represented as official.
- No unauthorized dataset bundled.

---

## SECTION 4 — Authorized Prayer Engine Integration

Status: **CONDITIONAL — depends on Section 3 (methodology + licensing).**

Track (do not start until Section 3 complete):
- ENGINE-001 Integration of verified regional profiles (conditional).
- ENGINE-002 Exact calculation parameter configuration (conditional).
- ENGINE-003 Appropriate Adhan fallback configuration.
- ENGINE-004 Source provenance metadata in calculation output.
- ENGINE-005 Methodology transparency in UI (links to §7.1).
- ENGINE-006 Manual preference preservation (already enforced; regression required).
- ENGINE-007 Regional proposal/confirmation integration with verified profiles.
- ENGINE-008 Regression tests for all calculation methods.
- ENGINE-009 Offline behavior (no network dependency for calculation).
- ENGINE-010 Migration compatibility (preference + dataset).

Explicitly protect:
- `PrayerEngine` formulas; existing calculation preferences; user-selected Asr madhhab; Fajr/Isha angles; Imsak offsets; high-latitude settings; user corrections; existing persistence contracts.

Rules:
1. No unverified parameters may be activated.
2. No unauthorized source data may be bundled.
3. No silent changes to user preferences.
4. No profile labelled official without verified evidence.
5. Any implementation separately authorized after methodology + licensing verification.

Acceptance: a regional profile becomes production-eligible only when both methodology and licensing requirements are satisfied.

---

## SECTION 5 — Prayer Accuracy & Device Validation

### 5.1 Accuracy (TODOs)
- ACCURACY-001 Compare app results with verified reference sources (all five prayers).
- ACCURACY-002 Verify Imsak separately (BIK 20-min interval).
- ACCURACY-003 Verify city-specific adjustments (BIK offsets).
- ACCURACY-004 Verify DST transitions.
- ACCURACY-005 Verify month/year boundaries.
- ACCURACY-006 Verify leap years.
- ACCURACY-007 Verify timezone transitions.
- ACCURACY-008 Verify rounding and Temkin behavior.
- ACCURACY-009 Document acceptable tolerances and justification.

### 5.2 Runtime behavior (TODOs)
- ACCURACY-010 Offline mode.
- ACCURACY-011 Internet restoration.
- ACCURACY-012 GPS permission revocation (approximate + precise).
- ACCURACY-013 Manual location selection.
- ACCURACY-014 Invalid location recovery.
- ACCURACY-015 Travel between regions.
- ACCURACY-016 Device reboot.
- ACCURACY-017 Process death.
- ACCURACY-018 Date and timezone changes.

### 5.3 Android device validation
- Primary: Google Pixel 8a, Android 17 / API 37.
- Additional devices by availability.

### 5.4 Notifications and alarms (TODOs)
- ACCURACY-019 Exact prayer-time scheduling.
- ACCURACY-020 Doze and battery optimization.
- ACCURACY-021 Reboot rescheduling.
- ACCURACY-022 Permission revocation.
- ACCURACY-023 Timezone changes.
- ACCURACY-024 Date changes.
- ACCURACY-025 Duplicate notification prevention.
- ACCURACY-026 Notification delivery under offline conditions.

Acceptance: all important calculations and runtime scenarios have reproducible evidence; known deviations documented.

---

## SECTION 6 — Phase 4.0: Release Readiness

### 4.0A — Privacy & Compliance (TODOs)
- REL-4A-001 Privacy Policy review.
- REL-4A-002 Support page review.
- REL-4A-003 Google Play Data Safety declaration.
- REL-4A-004 Location permission declaration.
- REL-4A-005 Runtime permission review.
- REL-4A-006 Data collection audit.
- REL-4A-007 Third-party SDK audit.
- REL-4A-008 Network traffic / privacy review.
- REL-4A-009 Privacy behavior validation.

### 4.0B — Quality & Stability (TODOs)
- REL-4B-001 Crash audit.
- REL-4B-002 ANR audit.
- REL-4B-003 Full unit test suite (now 501 tests green — baseline).
- REL-4B-004 Integration tests.
- REL-4B-005 UI tests.
- REL-4B-006 Accessibility audit.
- REL-4B-007 Full TalkBack traversal.
- REL-4B-008 Reduced Motion validation.
- REL-4B-009 Onboarding validation.
- REL-4B-010 Install/update/upgrade tests.
- REL-4B-011 Persistence and migration validation.
- REL-4B-012 Offline validation.
- REL-4B-013 Pixel 8a final device testing.

### 4.0C — Legal & Licensing (TODOs)
- REL-4C-001 Third-party library license inventory.
- REL-4C-002 Copyright attribution review.
- REL-4C-003 Prayer data licensing (BIK, NamazVakti).
- REL-4C-004 Quran translation licensing.
- REL-4C-005 Audio/recitation licensing (if applicable).
- REL-4C-006 Icon and image licensing.
- REL-4C-007 Font licensing.
- REL-4C-008 Privacy and policy consistency.
- REL-4C-009 Required notices and attributions.

### 4.0D — Google Play Release (TODOs)
- REL-4D-001 Final release version.
- REL-4D-002 Version code and version name verification.
- REL-4D-003 Production AAB build.
- REL-4D-004 Release signing verification.
- REL-4D-005 Closed testing.
- REL-4D-006 Google Play tester requirements.
- REL-4D-007 12 active testers for 14 days (subject to current Play Console requirements — verify against official docs before execution).
- REL-4D-008 Store listing.
- REL-4D-009 Screenshots.
- REL-4D-010 App description in Albanian and English.
- REL-4D-011 Content rating.
- REL-4D-012 Target audience and app declarations.
- REL-4D-013 Final production readiness review.
- REL-4D-014 Production access request.

Do not assume Play Console requirements are unchanged; verify against current official documentation before execution.

---

## SECTION 7 — Additional Proposed Improvements

Status: **PROPOSED** — pending product prioritization. Not confirmed mandatory; must not block release
unless promoted.

### 7.1 Prayer Time Transparency (PROPOSED)
- PROP-001 Show the calculation method.
- PROP-002 Show the active regional profile.
- PROP-003 Show source provenance.
- PROP-004 Explain Fajr/Isha parameters where verified.
- PROP-005 Explain Asr madhhab.
- PROP-006 Explain Imsak offset.
- PROP-007 Distinguish verified official data from astronomical approximations.
- PROP-008 Explain why prayer times can differ between sources.

### 7.2 Offline Reliability & Regional Profile History (PROPOSED)
- PROP-009 Reliable offline prayer calculations.
- PROP-010 Cached verified regional configuration where legally permitted.
- PROP-011 Regional profile change history.
- PROP-012 Accepted/rejected proposal history.
- PROP-013 Clear source and verification status.
- PROP-014 Safe restoration after location loss.
- PROP-015 No unwanted network dependency.

---

## SECTION 8 — Dependencies & Execution Order

```mermaid
graph TD
    A[Phase 3.21 — Regional Confirmation] --> B[Phase 3.22 — Regional Runtime Validation]
    B --> C[Phase 3.23 — P36D Resolution + Full Suite]
    C --> D[Prayer Methodology & Source Verification]
    D --> E[Licensing & Authorization]
    E --> F[Regional Source-of-Truth Approval]
    F --> G[Authorized Prayer Engine Integration]
    G --> H[Prayer Accuracy & Device Validation]
    H --> I[Phase 4.0A Privacy & Compliance]
    H --> J[Phase 4.0B Quality & Stability]
    I --> K[Phase 4.0C Legal & Licensing]
    J --> K
    K --> L[Phase 4.0D Google Play Release]
    M[Proposed Improvements 7.1/7.2] -.->|optional, must not block release| L
```

Recommended sequence:
1. Finish Phase 3.21 (done).
2. Execute Phase 3.22 (done, with limitations).
3. Execute Phase 3.23 (done — full suite green).
4. Complete Prayer Methodology & Source Verification.
5. Resolve licensing and authorization questions.
6. Approve the regional source-of-truth strategy.
7. Authorize Prayer Engine integration.
8. Execute Prayer Accuracy & Device Validation.
9. Complete Phase 4.0A–4.0C.
10. Complete Phase 4.0D and production readiness review.

Important:
- Do not start authorized source integration before legal and methodology verification.
- Do not bypass blocked dependencies.
- Do not classify a conditional task as ready for implementation.
- Proposed improvements must not block release unless explicitly promoted to mandatory.

---

## SECTION 9 — Master TODO Checklist

Status values: `NOT STARTED`, `IN PROGRESS`, `COMPLETED`, `COMPLETED WITH LIMITATIONS`,
`BLOCKED`, `AWAITING EVIDENCE`, `CONDITIONAL`. Priority: P0 critical blocker, P1 required before
production, P2 important improvement, P3 optional enhancement.

### Phase 3.21 — Regional Profile Confirmation (COMPLETED)
- [x] P321-001 Regional profile proposal UI — P2 — COMPLETED — Evidence: `ui/components/RegionalProfileProposalCard.kt`, Settings + bottom sheet — Acceptance: proposal shown only on eligible region change
- [x] P321-002 Explicit accept/reject/defer — P2 — COMPLETED — Evidence: `RegionalProfileConfirmationCoordinator` — Acceptance: explicit user action required
- [x] P321-003 Persistence of confirmation decisions — P2 — COMPLETED — Evidence: additive `regional_profile_confirmation` store — Acceptance: survives process death
- [x] P321-004 Manual preference protection — P1 — COMPLETED — Evidence: tests + device prayer prefs unchanged — Acceptance: no silent method/angle/Asr/Imsak/correction change
- [x] P321-005 UNVERIFIED restrictions — P1 — COMPLETED — Evidence: no accept action for UNVERIFIED — Acceptance: UNVERIFIED never activated/labelled official
- [x] P321-006 Regression testing — P2 — COMPLETED — Evidence: 15 tests + 3.20 regressions — Acceptance: all green

### Phase 3.22 — Regional Runtime Validation (COMPLETED WITH LIMITATIONS)
- [x] P322-001 Same-region restart — P2 — COMPLETED — Evidence: automated + device — Acceptance: no duplicate proposal
- [x] P322-002 Region change detection — P2 — COMPLETED — Evidence: automated (10 tests) — Acceptance: exactly one proposal on eligible change
- [x] P322-003 Accept/reject behavior — P2 — COMPLETED — Evidence: automated — Acceptance: authorized fields only
- [x] P322-004 Ignore/defer behavior — P2 — COMPLETED — Evidence: automated — Acceptance: no implicit acceptance
- [x] P322-005 Travel and return — P2 — COMPLETED — Evidence: automated simulation — Acceptance: decisions respected, new region proposes
- [x] P322-006 Location failure and recovery — P1 — COMPLETED — Evidence: automated + device revoke/re-grant — Acceptance: no proposal from invalid snapshot
- [x] P322-007 Persistence across process death — P2 — COMPLETED — Evidence: automated + device — Acceptance: decisions survive restart
- [x] P322-008 Pixel 8a regression — P2 — COMPLETED WITH LIMITATIONS — Evidence: partial device — Acceptance: validated scenarios documented

### Phase 3.23 — P36D Test Resolution & Full Suite (COMPLETED)
- [x] P323-001 Reproduce P36D hang — P1 — COMPLETED — Evidence: thread dump + persisted tz/source — Acceptance: hang reproduced
- [x] P323-002 StateFlow collector investigation — P1 — COMPLETED — Evidence: scope-less repo, unbounded `first` — Acceptance: root cause documented
- [x] P323-003 Timezone provenance semantics — P1 — COMPLETED — Evidence: `LocationPreferencesManager` edit — Acceptance: preserve on unchanged, drop stale on changed
- [x] P323-004 Country fallback (gb → London) — P2 — COMPLETED — Evidence: `TimezoneDefaults`, `CanonicalPrayerContext` — Acceptance: coherent country default
- [x] P323-005 Test fixture correctness — P2 — COMPLETED — Evidence: bounded wait + provenance assertions — Acceptance: deterministic, diagnostic
- [x] P323-006 Standalone P36D test — P1 — COMPLETED — Evidence: 4 tests, 0 fail, 6.755 s — Acceptance: completes
- [x] P323-007 Timezone regression tests — P2 — COMPLETED — Evidence: 12 new tests — Acceptance: all green
- [x] P323-008 Location recovery regression — P1 — COMPLETED — Evidence: retained green — Acceptance: no regression
- [x] P323-009 Full `testDebugUnitTest` — P0 — COMPLETED — Evidence: 75 classes, 501 tests, 0 fail/err/skip — Acceptance: full suite completes
- [x] P323-010 `assembleDebug` — P0 — COMPLETED — Evidence: BUILD SUCCESSFUL — Acceptance: build succeeds

### 3.24 — Prayer Calculation Methodology & User-Facing Transparency Audit (COMPLETED — READ-ONLY AUDIT)
- [x] P324-001 Methodology audit vs Phase 3.5 + code — P2 — COMPLETED — Evidence: `validation/phase-3.24/…REPORT.md` §2 — Acceptance: documented
- [x] P324-002 User-facing transparency audit — P2 — COMPLETED — Evidence: report §3 — Acceptance: gaps T1–T5 documented
- [x] P324-003 Source/licensing audit — P1 — COMPLETED — Evidence: report §4 — Acceptance: BIK/NamazVakti/Adhan status classified
- [x] P324-004 Regional profile status audit — P2 — COMPLETED — Evidence: report §5 — Acceptance: all UNVERIFIED confirmed
- [x] P324-005 Gap summary + recommendations — P2 — COMPLETED — Evidence: report §6/§8 — Acceptance: actionable, no implementation

### 3.25 — Prayer Methodology Transparency UI Implementation (COMPLETED WITH LIMITATIONS)
- [x] P325-001 Transparency section (active config, params, prayers, location, sources) — P1 — COMPLETED — Evidence: `ui/components/PrayerMethodologyTransparencySection.kt` — Acceptance: read-only, runtime-sourced
- [x] P325-002 Settings integration (discoverable section) — P2 — COMPLETED — Evidence: `SettingsScreen.kt` — Acceptance: discoverable
- [x] P325-003 SQ/EN localization — P2 — COMPLETED — Evidence: values/values-sq/values-en strings — Acceptance: all strings localized
- [x] P325-004 Compose UI tests (en + sq) — P2 — COMPLETED — Evidence: 14 tests, 0 fail — Acceptance: render + values + unavailable location
- [x] P325-005 Preference/schema preservation — P1 — COMPLETED — Evidence: full suite green, no writes — Acceptance: no mutation
- [x] P325-006 Device validation — P1 — COMPLETED WITH LIMITATIONS — Evidence: device disconnected (NOT TESTED) — Acceptance: documented

### 3.26 — Prayer Methodology Transparency Physical Device Validation (COMPLETED WITH LIMITATIONS)

Track:
- P326-001 Preflight (device + persisted state) — COMPLETED — Evidence: report §2 — Acceptance: documented
- P326-002 Physical UI validation (17 fields) — COMPLETED — Evidence: report §3 — Acceptance: all match runtime
- P326-003 Albanian localization on device — COMPLETED WITH LIMITATIONS — Evidence: report §4 — Acceptance: NOT TESTED (no per-app locale); automated sq evidence
- P326-004 Accessibility (TalkBack/Reduced Motion/contrast/scroll) — COMPLETED WITH LIMITATIONS — Evidence: report §5 — Acceptance: partial
- P326-005 Runtime/persistence invariants — COMPLETED WITH LIMITATIONS — Evidence: report §6 — Acceptance: prayer/location unchanged; confirmation store observation D1
- P326-006 Defect handling — COMPLETED — Evidence: report §7 — Acceptance: 6 items documented
- P326-007 Report creation — COMPLETED — Evidence: `validation/phase-3.26/…REPORT.md`

Acceptance criteria:
- No source-code modification, build, or test performed.
- All displayed values verified against runtime sources on device (en).
- Preference invariants verified (prayer/location/method/Asr/Imsak/tz unchanged).
- Defects and limitations documented (D1 confirmation store, sq/TalkBack/Reduced Motion not tested).

### Phase 3.26.1 — Regional Confirmation Persistence Investigation (INVESTIGATED, NOT RESOLVED)
- [ ] P326.1-001 Investigate confirmation-store persistence loss (D1) — P1 — INVESTIGATED (NOT RESOLVED) — Evidence: `validation/phase-3.26.1/…REPORT.md` — Acceptance: root cause established or explicitly not established
- [ ] P326.1-002 Add DataStore corruption handling + logging — P1 — NOT STARTED — Depends: P326.1-001 — Acceptance: authorized implementation phase
- [ ] P326.1-003 On-device persistence test (force-stop + restart) — P1 — NOT STARTED — Depends: P326.1-002 — Acceptance: reproducible evidence
- [ ] P326.1-004 Verify decided-key retention across app update — P2 — NOT STARTED — Depends: P326.1-002 — Acceptance: verified

### Phase 3.26.2 — Regional Confirmation Persistence Hardening (COMPLETED WITH LIMITATIONS)
- [x] P326.2-001 Add diagnostic logging — P2 — COMPLETED — Evidence: manager, coordinator, AppViewModel — Acceptance: observable writes
- [x] P326.2-002 Add explicit corruption handler (log + recover to empty) — P1 — COMPLETED — Evidence: ReplaceFileCorruptionHandler — Acceptance: observable recovery, no reconstruction
- [x] P326.2-003 Persistence regression tests (9 new) — P2 — COMPLETED — Evidence: RegionalConfirmationPersistenceHardeningTest (9/0) — Acceptance: all green
- [x] P326.2-004 Full suite + build — P0 — COMPLETED — Evidence: 524 tests / 0 fail; assembleDebug success — Acceptance: full suite completes
- [x] P326.2-005 Pixel 8a validation — P1 — COMPLETED WITH LIMITATIONS — Evidence: device unavailable (NOT TESTED) — Acceptance: documented

### Phase 3.27 — Regional Prayer Methodology Decision & Specification (COMPLETED — READ-ONLY)
- [x] P327-001 Region-by-region methodology matrix (6 regions) — P1 — COMPLETED — Evidence: `validation/phase-3.27/…REPORT.md` §2 — Acceptance: documented
- [x] P327-002 Evidence and source register — P2 — COMPLETED — Evidence: report §3 — Acceptance: documented
- [x] P327-003 BIK documentation and licensing assessment — P0 — COMPLETED — Evidence: report §4 — Acceptance: documented
- [x] P327-004 NamazVakti API and licensing assessment — P1 — COMPLETED — Evidence: report §5 — Acceptance: documented
- [x] P327-005 Adhan fallback assessment — P2 — COMPLETED — Evidence: report §6 — Acceptance: documented
- [x] P327-006 Explicitly unresolved parameters — P0 — COMPLETED — Evidence: report §7 — Acceptance: documented
- [x] P327-007 Recommended implementation specification — P1 — COMPLETED — Evidence: report §8 — Acceptance: documented
- [x] P327-008 Risks and transparency requirements — P2 — COMPLETED — Evidence: report §9 — Acceptance: documented
- [x] P327-009 D1 persistence risk carried forward — P1 — COMPLETED — Evidence: report §10 — Acceptance: documented
- [x] P327-010 Decisions requiring product-owner approval — P0 — COMPLETED — Evidence: report §11 — Acceptance: documented

### Phase 3.28 — Regional Prayer Engine Implementation (BLOCKED — approval gate not satisfied)
- [ ] P328-001 Approval gate evaluation — P0 — COMPLETED — Evidence: `validation/phase-3.28/…REPORT.md` §1–§2 — Acceptance: blocker documented
- [ ] P328-002 Regional profiles implemented — P0 — BLOCKED — Depends: P327 §11 product-owner approval — Acceptance: authorized only
- [ ] P328-003 Formula/parameter provenance — P0 — BLOCKED — Depends: P328-002 — Acceptance: authorized only
- [ ] P328-004 Licensing compliance — P0 — BLOCKED — Depends: METH-SRC-002/003 — Acceptance: verified
- [ ] P328-005 Tests and exact results — P1 — BLOCKED — Depends: P328-002 — Acceptance: green
- [ ] P328-006 Preference/DataStore invariants — P1 — BLOCKED — Depends: P328-002 — Acceptance: verified
- [ ] P328-007 Remaining limitations & Phase 3.29 requirements — P1 — COMPLETED — Evidence: report §10–§11 — Acceptance: documented

### Phase 3.29 — Prayer Engine Accuracy, Regression & Device Validation (COMPLETED WITH LIMITATIONS)
- [x] P329-001 Calculation accuracy vs documented behavior — P1 — COMPLETED — Evidence: `validation/phase-3.29/…REPORT.md` §2 — Acceptance: documented
- [x] P329-002 Regional coverage (6 regions) — P1 — COMPLETED — Evidence: report §3 — Acceptance: documented
- [x] P329-003 Regression (prefs/location/region/proposals/persistence/widgets/notifications) — P1 — COMPLETED — Evidence: report §4 — Acceptance: documented
- [x] P329-004 Physical-device validation (Pixel 8a, en) — P0 — COMPLETED WITH LIMITATIONS — Evidence: report §5 — Acceptance: documented
- [x] P329-005 D1 revisit — P1 — COMPLETED (NOT RESOLVED) — Evidence: report §6 — Acceptance: documented
- [x] P329-006 Performance/reliability observations — P2 — COMPLETED — Evidence: report §7 — Acceptance: documented
- [x] P329-007 Full regression suite + build — P0 — COMPLETED — Evidence: 524 tests/0 fail; assembleDebug success — Acceptance: documented
- [x] P329-008 Report creation — P2 — COMPLETED — Evidence: `validation/phase-3.29/…REPORT.md` — Acceptance: documented

### Phase 3.30 — Supporter Subscription, Google Play Billing & Onboarding Integration (COMPLETED WITH LIMITATIONS)
- [x] P330-001 Existing billing architecture audit — P2 — COMPLETED — Evidence: `validation/phase-3.30/…REPORT.md` §1 — Acceptance: documented
- [x] P330-002 HomeScreen supporter entry (localized, accessible) — P2 — COMPLETED — Evidence: report §6, `HomeScreen.kt` — Acceptance: localized + accessible
- [x] P330-003 Onboarding integration (optional, skip/continue) — P2 — COMPLETED (pre-existing) — Evidence: report §5, `SetupNavHost.kt` — Acceptance: no payment required
- [x] P330-004 Subscription dialog content — P2 — COMPLETED WITH LIMITATIONS — Evidence: report §7 — Acceptance: required text present; sq-only localization gap
- [x] P330-005 Purchase lifecycle (reuse existing BillingManager) — P1 — COMPLETED (pre-existing) — Evidence: `BillingManager.kt` — Acceptance: reused, not duplicated
- [x] P330-006 Error handling & accessibility — P2 — COMPLETED WITH LIMITATIONS — Evidence: report §6/§11 — Acceptance: unavailable state verified
- [x] P330-007 Tests — P2 — COMPLETED (existing) — Evidence: supporter tests (full suite green) — Acceptance: pass
- [x] P330-008 Physical-device validation — P1 — COMPLETED WITH LIMITATIONS — Evidence: report §11 — Acceptance: entry card + supporter screen + unavailable state verified
- [ ] P330-009 Play Console product config verification — P0 — BLOCKED — Evidence: unavailable on sideloaded debug — Acceptance: verified in Play Console
- [ ] P330-010 Server-side purchase verification — P0 — BLOCKED — Evidence: not implemented (client-side only) — Acceptance: backend endpoint configured

### Phase 3.30.1 — Supporter Billing Production Readiness & Localization Completion (COMPLETED WITH LIMITATIONS)
- [x] P330.1-001 English localization completion (50 strings) — P2 — COMPLETED — Evidence: `validation/phase-3.30.1/…REPORT.md` §1 — Acceptance: missing 50→0
- [x] P330.1-002 Play Console product configuration audit — P0 — COMPLETED (NOT VERIFIED) — Evidence: report §2 — Acceptance: documented, not invented
- [x] P330.1-003 Purchase verification security audit — P1 — COMPLETED — Evidence: report §3 — Acceptance: documented
- [x] P330.1-004 Server-side verification architecture specification — P1 — COMPLETED — Evidence: report §4 — Acceptance: spec produced, no implementation
- [x] P330.1-005 Localization and UI regression — P2 — COMPLETED — Evidence: report §5 (524/0/0) — Acceptance: green
- [x] P330.1-006 Regression and invariants — P2 — COMPLETED — Evidence: report §6 — Acceptance: green

### Phase 3.31 — Google Play Developer API Server-Side Integration (COMPLETED WITH LIMITATIONS)
- [x] P331-001 Roadmap reconciliation — P2 — COMPLETED — Evidence: `validation/roadmap/POST_PHASE_3.23_MASTER_ROADMAP_TODO.md` — Acceptance: reconciled
- [x] P331-002 Read-only infrastructure audit (Android + backend) — P1 — COMPLETED — Evidence: `validation/phase-3.31/…REPORT.md` §1 — Acceptance: documented
- [x] P331-003 Security architecture design — P1 — COMPLETED — Evidence: `GOOGLE_PLAY_SERVER_SIDE_VERIFICATION_ARCHITECTURE.md` — Acceptance: documented
- [x] P331-004 Identity and account-binding gate — P1 — COMPLETED (PASSED) — Evidence: report §3 — Acceptance: Firebase Auth exists
- [x] P331-005 Google Play Developer API mapping — P1 — COMPLETED — Evidence: `GOOGLE_PLAY_SUBSCRIPTION_STATE_MAPPING.md` — Acceptance: documented
- [x] P331-006 Acknowledgement design — P2 — COMPLETED — Evidence: state mapping doc §5 — Acceptance: documented
- [x] P331-007 Backend implementation audit (existing functions/) — P1 — COMPLETED — Evidence: report §6; npm build + 8 tests pass — Acceptance: documented
- [x] P331-008 Backend package-name correctness fix — P0 — COMPLETED — Evidence: `functions/src/googlePlayService.ts` — Acceptance: production default
- [x] P331-009 Firestore authoritative entitlement model — P1 — COMPLETED (audit) — Evidence: report §7 — Acceptance: documented
- [x] P331-010 RTDN design/audit — P2 — COMPLETED — Evidence: report §8 — Acceptance: documented
- [ ] P331-011 Android client integration — P0 — BLOCKED — Evidence: firebase-functions SDK not cached; backend deployment unverified — Acceptance: not implemented
- [x] P331-012 Privacy and security audit — P1 — COMPLETED — Evidence: `GOOGLE_PLAY_SECURITY_AND_THREAT_MODEL.md` — Acceptance: documented
- [x] P331-013 Tests — P2 — COMPLETED — Evidence: backend 8 pass; Android baseline 524/0/0 — Acceptance: documented
- [ ] P331-014 Physical-device validation — P1 — BLOCKED — Evidence: no integration to validate — Acceptance: not tested
- [x] P331-015 Report creation — P2 — COMPLETED — Evidence: `validation/phase-3.31/…REPORT.md` — Acceptance: complete

### Phase 3.32B — Google Play Developer Service Hardening (COMPLETED WITH LIMITATIONS)
- [x] P332B-001 Pre-implementation audit — P1 — COMPLETED — Evidence: `validation/phase-3.32/PHASE_3.32B_GOOGLE_PLAY_SERVICE_HARDENING_REPORT.md` §2 — Acceptance: documented
- [x] P332B-002 Package name enforcement (strict allowlist) — P0 — COMPLETED — Evidence: report §5 (B1) — Acceptance: fail-closed
- [x] P332B-003 Purchase token validation — P0 — COMPLETED — Evidence: report §5 (B2) — Acceptance: no token logged
- [x] P332B-004 Line-item validation (non-empty, allowed, unambiguous) — P0 — COMPLETED — Evidence: report §5 (B3) — Acceptance: no first-item guess
- [x] P332B-005 Expiry validation (fail-closed) — P0 — COMPLETED — Evidence: report §5 (B4) — Acceptance: invalid/missing/zero rejected
- [x] P332B-006 Subscription state validation (typed union, no `as any`) — P0 — COMPLETED — Evidence: report §5 (B5) — Acceptance: unknown invalid
- [x] P332B-007 Auto-renewal from `autoRenewEnabled` — P1 — COMPLETED — Evidence: report §5 (B6) — Acceptance: correct
- [x] P332B-008 Acknowledgement state non-defaulting — P1 — COMPLETED — Evidence: report §5 (B7) — Acceptance: missing not acknowledged
- [x] P332B-009 Order ID preference (latestSuccessfulOrderId) — P2 — COMPLETED — Evidence: report §5 (B8) — Acceptance: verified line item
- [x] P332B-010 Acknowledgement error propagation — P1 — COMPLETED — Evidence: report §5 (B9) — Acceptance: errors propagated
- [x] P332B-011 Logging/sensitive data hardening — P2 — COMPLETED — Evidence: report §5 (B10) — Acceptance: no token in logs
- [x] P332B-012 Unit tests (38 new) — P1 — COMPLETED — Evidence: `googlePlayService.spec.ts`, 46 total, 0 fail — Acceptance: all green
- [x] P332B-013 Backend build verification — P0 — COMPLETED — Evidence: `npm run build` + `npm test` — Acceptance: success
- [x] P332B-014 Compatibility assessment for callers — P1 — COMPLETED — Evidence: report §7 — Acceptance: no caller breakage

### Phase 3.32B.1 — Google Play Service Security Verification & Minimal Corrections (COMPLETED WITH LIMITATIONS)
- [x] P332B.1-001 Pre-change audit — P1 — COMPLETED — Evidence: `validation/phase-3.32/PHASE_3.32B_1_SECURITY_HARDENING_REPORT.md` §2 — Acceptance: documented
- [x] P332B.1-002 Safe structured logging (classifyError) — P0 — COMPLETED — Evidence: report §6 — Acceptance: no raw messages
- [x] P332B.1-003 Production/debug package isolation — P0 — COMPLETED — Evidence: report §5 — Acceptance: fail-closed
- [x] P332B.1-004 Strict RFC 3339 expiry validation — P0 — COMPLETED — Evidence: report §7 — Acceptance: full matrix
- [x] P332B.1-005 Type-safety (DI client, confined cast) — P1 — COMPLETED — Evidence: report §8 — Acceptance: no broad `any`
- [x] P332B.1-006 linkedPurchaseToken removal — P2 — COMPLETED — Evidence: report §9 — Acceptance: not exposed
- [x] P332B.1-007 Subscription state policy documentation — P2 — COMPLETED — Evidence: report §10 — Acceptance: documented
- [x] P332B.1-008 Error propagation audit (entitlementAuthority.ts) — P1 — COMPLETED — Evidence: report §4 — Acceptance: documented (out-of-scope caller logging noted)
- [x] P332B.1-009 Tests (RFC 3339 matrix + safe logging) — P1 — COMPLETED — Evidence: report §11 — Acceptance: 46 total, 0 fail
- [x] P332B.1-010 Backend build verification — P0 — COMPLETED — Evidence: `npm run build` + `npm test` — Acceptance: success
- [x] P332B.1-011 Compatibility assessment — P1 — COMPLETED — Evidence: report §7 — Acceptance: no caller breakage
- [x] P332B.1-012 Report creation — P2 — COMPLETED — Evidence: `validation/phase-3.32/PHASE_3.32B_1_SECURITY_HARDENING_REPORT.md` — Acceptance: complete

### Phase 3.32C — End-to-End Google Play Product Identity Binding (COMPLETED WITH LIMITATIONS)
- [x] P332C-001 Pre-change inspection of request-to-Google-Play product flow — P1 — COMPLETED — Evidence: `validation/phase-3.32/PHASE_3.32C_PRODUCT_IDENTITY_BINDING_REPORT.md` §2 — Acceptance: documented
- [x] P332C-002 Request product ID validation (allowlist, non-empty) — P0 — COMPLETED — Evidence: report §4 — Acceptance: fail-closed
- [x] P332C-003 Pass expected product to Google Play service — P0 — COMPLETED — Evidence: report §3/§4 — Acceptance: signature used
- [x] P332C-004 Expose verified productId from googlePlayService — P1 — COMPLETED — Evidence: report §4 — Acceptance: typed field
- [x] P332C-005 Defense-in-depth product identity check — P0 — COMPLETED — Evidence: report §4/§5 — Acceptance: mismatch rejected before writes
- [x] P332C-006 Authoritative productId in transaction writes — P0 — COMPLETED — Evidence: report §4/§5 — Acceptance: registry/entitlement/audit agree
- [x] P332C-007 No writes on mismatch (cosmetics/audit) — P0 — COMPLETED — Evidence: report §7/§8 — Acceptance: zero writes
- [x] P332C-008 Monthly/yearly product matrix tests — P1 — COMPLETED — Evidence: report §6 — Acceptance: all pass
- [x] P332C-009 Cross-UID and idempotency regression — P1 — COMPLETED — Evidence: report §7 — Acceptance: preserved
- [x] P332C-010 Google API failure fail-closed — P1 — COMPLETED — Evidence: report §7 — Acceptance: preserved
- [x] P332C-011 Expired/non-entitled state regression — P1 — COMPLETED — Evidence: report §7 — Acceptance: preserved
- [x] P332C-012 Backend build verification — P0 — COMPLETED — Evidence: `npm run build` + `npm test` — Acceptance: success (74 tests)
- [x] P332C-013 Report creation — P2 — COMPLETED — Evidence: `validation/phase-3.32/PHASE_3.32C_PRODUCT_IDENTITY_BINDING_REPORT.md` — Acceptance: complete

### Phase 3.32D — Backend Safe Logging Hardening (COMPLETED WITH LIMITATIONS)
- [x] P332D-001 Pre-change logging audit — P1 — COMPLETED — Evidence: `validation/phase-3.32/PHASE_3.32D_SAFE_LOGGING_HARDENING_REPORT.md` §2 — Acceptance: documented
- [x] P332D-002 Introduce safeLogging module (allowlisted categories) — P1 — COMPLETED — Evidence: report §5 — Acceptance: typed
- [x] P332D-003 Migrate entitlementAuthority.ts log sites — P0 — COMPLETED — Evidence: report §4 — Acceptance: no raw/sensitive data
- [x] P332D-004 Migrate index.ts log sites — P0 — COMPLETED — Evidence: report §4 — Acceptance: no raw exception/payload
- [x] P332D-005 Error response safety review — P1 — COMPLETED — Evidence: report §6 — Acceptance: generic only
- [x] P332D-006 Safe-logging unit tests (categories/coercion/classifier) — P1 — COMPLETED — Evidence: report §7 — Acceptance: pass
- [x] P332D-007 Authority logging integration tests (stubbed logger) — P1 — COMPLETED — Evidence: report §7 — Acceptance: pass
- [x] P332D-008 Regression: product identity / behavior unchanged — P1 — COMPLETED — Evidence: report §8 — Acceptance: 94 tests pass
- [x] P332D-009 Backend build verification — P0 — COMPLETED — Evidence: `npm run build` + `npm test` — Acceptance: success
- [x] P332D-010 Report creation — P2 — COMPLETED — Evidence: `validation/phase-3.32/PHASE_3.32D_SAFE_LOGGING_HARDENING_REPORT.md` — Acceptance: complete

### Phase 3.32E — Google Play RTDN Security Hardening (COMPLETED WITH LIMITATIONS)
- [x] P332E-001 Pre-change RTDN audit — P1 — COMPLETED — Evidence: `validation/phase-3.32/PHASE_3.32E_RTDN_SECURITY_HARDENING_REPORT.md` §2 — Acceptance: documented
- [x] P332E-002 Package-name validation — P0 — COMPLETED — Evidence: report §3 — Acceptance: fail-closed
- [x] P332E-003 Subscription/product identity validation — P0 — COMPLETED — Evidence: report §4 — Acceptance: invariant enforced
- [x] P332E-004 Deduplication design (context.eventId) — P0 — COMPLETED — Evidence: report §5 — Acceptance: claim/finalize states
- [x] P332E-005 Retry/concurrency behavior — P1 — COMPLETED — Evidence: report §6 — Acceptance: documented
- [x] P332E-006 Notification validation — P1 — COMPLETED — Evidence: report §7 — Acceptance: lifecycle preserved
- [x] P332E-007 Safe logging (RTDN) — P1 — COMPLETED — Evidence: report §8 — Acceptance: no leaks
- [x] P332E-008 RTDN test suite (31 tests) — P1 — COMPLETED — Evidence: report §10 — Acceptance: pass
- [x] P332E-009 Backend build verification — P0 — COMPLETED — Evidence: `npm run build` + `npm test` (125 tests) — Acceptance: success
- [x] P332E-010 Report creation — P2 — COMPLETED — Evidence: `validation/phase-3.32/PHASE_3.32E_RTDN_SECURITY_HARDENING_REPORT.md` — Acceptance: complete

### Phase 3.32F — Backend Test Coverage & Evidence Correction (COMPLETED WITH LIMITATIONS)
- [x] P332F-001 Pre-change test baseline (125) — P1 — COMPLETED — Evidence: report §2 — Acceptance: documented
- [x] P332F-002 Gap matrix (F1–F7) — P1 — COMPLETED — Evidence: report §3 — Acceptance: documented
- [x] P332F-003 F1 RFC3339 parser matrix (19 tests) — P0 — COMPLETED — Evidence: report §5 — Acceptance: pass
- [x] P332F-004 F2 classifyError matrix (32 tests) — P0 — COMPLETED — Evidence: report §5 — Acceptance: pass
- [x] P332F-005 F3 client init/retry (6 tests) — P1 — COMPLETED — Evidence: report §5 — Acceptance: pass
- [x] P332F-006 F4 safe-logging output assertions (28 tests) — P1 — COMPLETED — Evidence: report §5 — Acceptance: pass
- [x] P332F-007 F5 product identity regression (preserved) — P1 — COMPLETED — Evidence: report §5 — Acceptance: preserved
- [x] P332F-008 F6 RTDN regression (preserved) — P1 — COMPLETED — Evidence: report §5 — Acceptance: preserved
- [x] P332F-009 F7 transaction invariants (preserved) — P1 — COMPLETED — Evidence: report §5 — Acceptance: preserved
- [x] P332F-010 Report-accuracy corrections (consolidated evidence table) — P2 — COMPLETED — Evidence: report §8 — Acceptance: documented
- [x] P332F-011 Discovered defects documented (D1, D2) — P2 — COMPLETED — Evidence: report §10 — Acceptance: documented
- [x] P332F-012 Backend build verification — P0 — COMPLETED — Evidence: `npm run build` + `npm test` (202 tests) — Acceptance: success
- [x] P332F-013 Report creation — P2 — COMPLETED — Evidence: `validation/phase-3.32/PHASE_3.32F_TEST_COVERAGE_AND_EVIDENCE_CORRECTION_REPORT.md` — Acceptance: complete

### 3.30.1 — Supporter Billing Production Readiness & Localization Completion (COMPLETED WITH LIMITATIONS)

Track:

Track:
- P330.1-001 English localization completion (50 strings) — COMPLETED — Evidence: `validation/phase-3.30.1/…REPORT.md` §1
- P330.1-002 Play Console product configuration audit — COMPLETED (NOT VERIFIED) — Evidence: report §2
- P330.1-003 Purchase verification security audit — COMPLETED — Evidence: report §3
- P330.1-004 Server-side verification architecture specification — COMPLETED — Evidence: report §4
- P330.1-005 Localization and UI regression — COMPLETED — Evidence: report §5 (524/0/0)
- P330.1-006 Regression and invariants — COMPLETED — Evidence: report §6

Acceptance criteria:
- English localization complete (missing 50 → 0).
- Play Console configuration accurately assessed (NOT VERIFIED, not invented).
- Security gaps documented (client-side only; server-side spec produced).
- No real purchase, no Play Console modification, no backend deployment, no production rule change.
- Full suite green; assembleDebug success.

### 3.31 — Google Play Developer API Server-Side Integration (COMPLETED WITH LIMITATIONS)

Track:
- P331-001 Roadmap reconciliation — COMPLETED — Evidence: `validation/roadmap/POST_PHASE_3.23_MASTER_ROADMAP_TODO.md`
- P331-002 Read-only infrastructure audit (Android + backend) — COMPLETED — Evidence: `validation/phase-3.31/…REPORT.md` §1
- P331-003 Security architecture design — COMPLETED — Evidence: `GOOGLE_PLAY_SERVER_SIDE_VERIFICATION_ARCHITECTURE.md`
- P331-004 Identity and account-binding gate — COMPLETED (PASSED) — Evidence: report §3 (Firebase Auth exists)
- P331-005 Google Play Developer API mapping — COMPLETED — Evidence: `GOOGLE_PLAY_SUBSCRIPTION_STATE_MAPPING.md`
- P331-006 Acknowledgement design — COMPLETED — Evidence: state mapping doc §5
- P331-007 Backend implementation audit (existing functions/) — COMPLETED — Evidence: report §6; `npm run build` + `npm test` (8 pass)
- P331-008 Backend package-name correctness fix — COMPLETED — Evidence: `functions/src/googlePlayService.ts` (debug → production default)
- P331-009 Firestore authoritative entitlement model — COMPLETED (audit) — Evidence: report §7
- P331-010 RTDN design/audit — COMPLETED — Evidence: report §8 (handler exists; config unverified)
- P331-011 Android client integration — BLOCKED — Evidence: firebase-functions SDK not cached; backend deployment unverified
- P331-012 Privacy and security audit — COMPLETED — Evidence: `GOOGLE_PLAY_SECURITY_AND_THREAT_MODEL.md`
- P331-013 Tests — COMPLETED (backend 8; Android baseline 524/0/0) — Evidence: report §12
- P331-014 Physical-device validation — NOT TESTED — Evidence: report §13
- P331-015 Report creation — COMPLETED — Evidence: `validation/phase-3.31/…REPORT.md`

Acceptance criteria:
- Do not claim integration complete (backend source exists but Android client does not invoke it).
- Backend package name fixed to production default.
- Architecture docs produced.
- Blockers documented (Play Console, service account, Pub/Sub, App Check, firebase-functions SDK, deployment).

### 3.32B — Google Play Developer Service Hardening (COMPLETED WITH LIMITATIONS)

Track:
- P332B-001 Pre-implementation audit of googlePlayService.ts — COMPLETED — Evidence: `validation/phase-3.32/PHASE_3.32B_GOOGLE_PLAY_SERVICE_HARDENING_REPORT.md` §2
- P332B-002 Package name enforcement (strict allowlist) — COMPLETED — Evidence: report §5 (B1)
- P332B-003 Purchase token validation — COMPLETED — Evidence: report §5 (B2)
- P332B-004 Line-item validation (non-empty, allowed, unambiguous) — COMPLETED — Evidence: report §5 (B3)
- P332B-005 Expiry validation (fail-closed) — COMPLETED — Evidence: report §5 (B4)
- P332B-006 Subscription state validation (typed union, no `as any`) — COMPLETED — Evidence: report §5 (B5)
- P332B-007 Auto-renewal from `autoRenewEnabled` — COMPLETED — Evidence: report §5 (B6)
- P332B-008 Acknowledgement state non-defaulting — COMPLETED — Evidence: report §5 (B7)
- P332B-009 Order ID preference (latestSuccessfulOrderId) — COMPLETED — Evidence: report §5 (B8)
- P332B-010 Acknowledgement error propagation — COMPLETED — Evidence: report §5 (B9)
- P332B-011 Logging/sensitive data hardening — COMPLETED — Evidence: report §5 (B10)
- P332B-012 Unit tests (38 new) — COMPLETED — Evidence: `googlePlayService.spec.ts`, 46 total, 0 fail
- P332B-013 Backend build verification — COMPLETED — Evidence: `npm run build` success
- P332B-014 Compatibility assessment for callers — COMPLETED — Evidence: report §7

Acceptance criteria:
- No `as any` casts on subscription/acknowledgement states.
- Package name allowlist enforced (fail-closed).
- Token/line-item/expiry validation fail-closed.
- Auto-renewal from `autoRenewEnabled`.
- Missing acknowledgement not treated as acknowledged.
- Acknowledgement errors propagated.
- No Android/source-outside-scope changes.
- Backend tests (46) and build pass.

### 3.32B.1 — Google Play Service Security Verification & Minimal Corrections (COMPLETED WITH LIMITATIONS)

Track:
- P332B.1-001 Pre-change audit of googlePlayService + callers — COMPLETED — Evidence: `validation/phase-3.32/PHASE_3.32B_1_SECURITY_HARDENING_REPORT.md` §2
- P332B.1-002 Safe structured logging (classifyError) — COMPLETED — Evidence: report §6
- P332B.1-003 Production/debug package isolation (fail-closed) — COMPLETED — Evidence: report §5
- P332B.1-004 Strict RFC 3339 expiry validation — COMPLETED — Evidence: report §7 (test matrix)
- P332B.1-005 Type-safety (DI client interface, confined cast) — COMPLETED — Evidence: report §8
- P332B.1-006 linkedPurchaseToken removal — COMPLETED — Evidence: report §9
- P332B.1-007 Subscription state policy documentation — COMPLETED — Evidence: report §10
- P332B.1-008 Error propagation audit (entitlementAuthority.ts) — COMPLETED — Evidence: report §4 (out-of-scope caller logging noted)
- P332B.1-009 Tests (RFC 3339 matrix + safe logging) — COMPLETED — Evidence: 46 backend tests, 0 fail
- P332B.1-010 Backend build verification — COMPLETED — Evidence: `npm run build` success
- P332B.1-011 Compatibility assessment — COMPLETED — Evidence: report §7
- P332B.1-012 Report creation — COMPLETED — Evidence: `validation/phase-3.32/PHASE_3.32B_1_SECURITY_HARDENING_REPORT.md`

Acceptance criteria:
- Raw error messages never logged by this service.
- Sensitive tokens cannot enter service logs.
- Production cannot select debug package.
- Expiry parsing strict and fully tested.
- DI no longer uses broad `any` (except confined adapter).
- Client init failures propagate safely.
- Existing 46 backend tests pass; all new tests pass.
- TypeScript build succeeds.
- Only permitted files changed.

### 3.32C — End-to-End Google Play Product Identity Binding (COMPLETED WITH LIMITATIONS)

Track:
- P332C-001 Pre-change inspection of request-to-Google-Play product flow — COMPLETED — Evidence: `validation/phase-3.32/PHASE_3.32C_PRODUCT_IDENTITY_BINDING_REPORT.md` §2
- P332C-002 Request product ID validation (allowlist, non-empty) — COMPLETED — Evidence: report §4
- P332C-003 Pass expected product to Google Play service — COMPLETED — Evidence: report §3/§4
- P332C-004 Expose verified productId from googlePlayService — COMPLETED — Evidence: report §4
- P332C-005 Defense-in-depth product identity check — COMPLETED — Evidence: report §4/§5
- P332C-006 Authoritative productId in transaction writes — COMPLETED — Evidence: report §4/§5
- P332C-007 No writes on mismatch (cosmetics/audit) — COMPLETED — Evidence: report §7/§8
- P332C-008 Monthly/yearly product matrix tests — COMPLETED — Evidence: report §6
- P332C-009 Cross-UID and idempotency regression — COMPLETED — Evidence: report §7
- P332C-010 Google API failure fail-closed — COMPLETED — Evidence: report §7
- P332C-011 Expired/non-entitled state regression — COMPLETED — Evidence: report §7
- P332C-012 Backend build verification — COMPLETED — Evidence: `npm run build` + `npm test` (74 tests)
- P332C-013 Report creation — COMPLETED — Evidence: `validation/phase-3.32/PHASE_3.32C_PRODUCT_IDENTITY_BINDING_REPORT.md`

### 3.32D — Backend Safe Logging Hardening (COMPLETED WITH LIMITATIONS)

Track:
- P332D-001 Pre-change logging audit — COMPLETED — Evidence: `validation/phase-3.32/PHASE_3.32D_SAFE_LOGGING_HARDENING_REPORT.md` §2
- P332D-002 Introduce safeLogging module — COMPLETED — Evidence: report §5
- P332D-003 Migrate entitlementAuthority.ts log sites — COMPLETED — Evidence: report §4
- P332D-004 Migrate index.ts log sites — COMPLETED — Evidence: report §4
- P332D-005 Error response safety review — COMPLETED — Evidence: report §6
- P332D-006 Safe-logging unit tests — COMPLETED — Evidence: report §7
- P332D-007 Authority logging integration tests — COMPLETED — Evidence: report §7
- P332D-008 Regression verification — COMPLETED — Evidence: report §8
- P332D-009 Backend build verification — COMPLETED — Evidence: `npm run build` + `npm test` (94 tests)
- P332D-010 Report creation — COMPLETED — Evidence: `validation/phase-3.32/PHASE_3.32D_SAFE_LOGGING_HARDENING_REPORT.md`

### 3.32E — Google Play RTDN Security Hardening (COMPLETED WITH LIMITATIONS)

Track:
- P332E-001 Pre-change RTDN audit — COMPLETED — Evidence: `validation/phase-3.32/PHASE_3.32E_RTDN_SECURITY_HARDENING_REPORT.md` §2
- P332E-002 Package-name validation — COMPLETED — Evidence: report §3
- P332E-003 Subscription/product identity validation — COMPLETED — Evidence: report §4
- P332E-004 Deduplication design (context.eventId) — COMPLETED — Evidence: report §5
- P332E-005 Retry/concurrency behavior — COMPLETED — Evidence: report §6
- P332E-006 Notification validation — COMPLETED — Evidence: report §7
- P332E-007 Safe logging (RTDN) — COMPLETED — Evidence: report §8
- P332E-008 RTDN test suite (31 tests) — COMPLETED — Evidence: report §10
- P332E-009 Backend build verification — COMPLETED — Evidence: `npm run build` + `npm test` (125 tests)
- P332E-010 Report creation — COMPLETED — Evidence: `validation/phase-3.32/PHASE_3.32E_RTDN_SECURITY_HARDENING_REPORT.md`

### 3.32F — Backend Test Coverage & Evidence Correction (COMPLETED WITH LIMITATIONS)

Track:
- P332F-001 Pre-change test baseline (125) — COMPLETED — Evidence: `validation/phase-3.32/PHASE_3.32F_TEST_COVERAGE_AND_EVIDENCE_CORRECTION_REPORT.md` §2
- P332F-002 Gap matrix (F1–F7) — COMPLETED — Evidence: report §3
- P332F-003 F1 RFC3339 parser matrix (19 tests) — COMPLETED — Evidence: report §5
- P332F-004 F2 classifyError matrix (32 tests) — COMPLETED — Evidence: report §5
- P332F-005 F3 client init/retry (6 tests) — COMPLETED — Evidence: report §5
- P332F-006 F4 safe-logging output assertions (28 tests) — COMPLETED — Evidence: report §5
- P332F-007 F5 product identity regression (preserved) — COMPLETED — Evidence: report §5
- P332F-008 F6 RTDN regression (preserved) — COMPLETED — Evidence: report §5
- P332F-009 F7 transaction invariants (preserved) — COMPLETED — Evidence: report §5
- P332F-010 Report-accuracy corrections (consolidated evidence table) — COMPLETED — Evidence: report §8
- P332F-011 Discovered defects documented (D1, D2) — COMPLETED — Evidence: report §10
- P332F-012 Backend build verification — COMPLETED — Evidence: `npm run build` + `npm test` (202 tests)
- P332F-013 Report creation — COMPLETED — Evidence: `validation/phase-3.32/PHASE_3.32F_TEST_COVERAGE_AND_EVIDENCE_CORRECTION_REPORT.md`

Acceptance criteria:
- Requested product ID validated against existing allowlist.
- Expected product ID passed to Google Play verification.
- Google Play verified line-item product ID compared exactly.
- Mismatch rejected before authoritative writes.
- All persisted product identity fields agree on success.
- Monthly/yearly matching and mismatch tests pass.
- Existing 46 tests continue to pass; 28 new tests pass (74 total).
- TypeScript build succeeds.
- No prohibited files changed.

---

## SECTION 3 — Prayer Methodology & Source Verification
- [ ] METH-GEO-001 Kosovo source strategy — P0 — IN PROGRESS — Evidence: audit §C — Acceptance: documented source + parameters + license
- [ ] METH-GEO-002 Albania — P1 — IN PROGRESS — Evidence: audit §C/D — Acceptance: documented
- [ ] METH-GEO-003 North Macedonia — P1 — IN PROGRESS — Evidence: audit §C/D — Acceptance: documented
- [ ] METH-GEO-004 Montenegro — P2 — NOT STARTED — Evidence: none — Acceptance: documented
- [ ] METH-GEO-005 Presheva — P1 — IN PROGRESS — Evidence: audit §C (offset -2) — Acceptance: documented
- [ ] METH-GEO-006 Diaspora — P2 — IN PROGRESS — Evidence: audit §G — Acceptance: documented
- [ ] METH-001 Fajr angle verification — P0 — IN PROGRESS — Evidence: audit §E (undocumented) — Acceptance: documented or explicitly unresolved
- [ ] METH-002 Isha angle verification — P0 — IN PROGRESS — Evidence: audit §E (undocumented) — Acceptance: documented or explicitly unresolved
- [ ] METH-003 Asr convention verification — P0 — IN PROGRESS — Evidence: audit §E (undocumented) — Acceptance: documented or explicitly unresolved
- [ ] METH-004 Imsak interval (20 vs 10 min) — P1 — IN PROGRESS — Evidence: audit §C (BIK 20 min) — Acceptance: documented decision
- [ ] METH-005 Maghrib Temkin — P1 — IN PROGRESS — Evidence: audit §C — Acceptance: documented
- [ ] METH-006 High-latitude handling — P2 — NOT STARTED — Evidence: none — Acceptance: defined and tested
- [ ] METH-007 Temkin/regional adjustments — P1 — IN PROGRESS — Evidence: audit §C — Acceptance: documented
- [ ] METH-008 Timezone/DST behavior — P1 — IN PROGRESS — Evidence: `TimezoneDefaults`, `BundledTimezoneResolver` — Acceptance: verified
- [ ] METH-009 Rounding rules — P2 — NOT STARTED — Evidence: none — Acceptance: documented
- [ ] METH-010 City-specific offsets stored — P2 — NOT STARTED — Evidence: none — Acceptance: implemented as documented BIK offsets
- [ ] METH-011 Official methodology documentation — P0 — IN PROGRESS — Evidence: BIK 2026 PDF — Acceptance: cited and quoted
- [ ] METH-SRC-001 BIK source verification — P0 — IN PROGRESS — Evidence: audit §C — Acceptance: source identified
- [ ] METH-SRC-002 BIK integration/redistribution permission — P0 — BLOCKED (AWAITING EVIDENCE) — Evidence: none — Acceptance: written authorization or documented permission
- [ ] METH-SRC-003 BIK written authorization — P0 — BLOCKED (AWAITING EVIDENCE) — Evidence: none — Acceptance: obtained or explicitly denied
- [ ] METH-SRC-004 BIK permitted usage/attribution — P1 — IN PROGRESS — Evidence: audit §C — Acceptance: documented
- [ ] METH-SRC-005 No bundling without authorization — P0 — IN PROGRESS — Evidence: current code bundles no BIK dataset — Acceptance: enforced
- [ ] METH-SRC-006 NamazVakti provenance — P1 — IN PROGRESS — Evidence: audit §D — Acceptance: documented
- [ ] METH-SRC-007 NamazVakti redistribution rights — P1 — BLOCKED (AWAITING EVIDENCE) — Evidence: none — Acceptance: verified
- [ ] METH-SRC-008 NamazVakti offline/APK bundling permission — P1 — BLOCKED (AWAITING EVIDENCE) — Evidence: none — Acceptance: verified
- [ ] METH-SRC-009 NamazVakti restrictions documented — P1 — IN PROGRESS — Evidence: audit §D — Acceptance: documented
- [ ] METH-SRC-010 Adhan Apache 2.0 verification — P2 — IN PROGRESS — Evidence: `THIRD_PARTY_NOTICES.md` — Acceptance: verified
- [ ] METH-SRC-011 Adhan suitability — P2 — IN PROGRESS — Evidence: audit §G — Acceptance: documented
- [ ] METH-SRC-012 Adhan diaspora/fallback role — P2 — IN PROGRESS — Evidence: audit §G — Acceptance: defined

### Authorized Prayer Engine Integration (CONDITIONAL)
- [ ] ENGINE-001 Verified regional profile integration — P0 — CONDITIONAL — Depends: METH-* + METH-SRC-* — Acceptance: authorized only
- [ ] ENGINE-002 Exact parameter configuration — P0 — CONDITIONAL — Depends: ENGINE-001 — Acceptance: authorized only
- [ ] ENGINE-003 Adhan fallback configuration — P1 — CONDITIONAL — Depends: ENGINE-001 — Acceptance: documented
- [ ] ENGINE-004 Source provenance metadata — P1 — CONDITIONAL — Depends: ENGINE-001 — Acceptance: in calculation output
- [ ] ENGINE-005 Methodology transparency in UI — P2 — CONDITIONAL — Depends: ENGINE-001 — Acceptance: user-visible
- [ ] ENGINE-006 Manual preference preservation — P1 — COMPLETED (mechanism) — Evidence: 3.21/3.22 — Acceptance: regression green
- [ ] ENGINE-007 Proposal/confirmation with verified profiles — P1 — CONDITIONAL — Depends: ENGINE-001 — Acceptance: integrated
- [ ] ENGINE-008 Regression tests for all methods — P1 — CONDITIONAL — Depends: ENGINE-001 — Acceptance: green
- [ ] ENGINE-009 Offline behavior — P1 — CONDITIONAL — Depends: ENGINE-001 — Acceptance: no network dependency
- [ ] ENGINE-010 Migration compatibility — P1 — CONDITIONAL — Depends: ENGINE-001 — Acceptance: verified

### Prayer Accuracy & Device Validation (IN PROGRESS)
- [ ] ACCURACY-001 Compare with verified references (5 prayers) — P0 — NOT STARTED — Depends: METH-001..003 — Acceptance: documented comparison
- [ ] ACCURACY-002 Imsak verification (20-min) — P1 — NOT STARTED — Depends: METH-004 — Acceptance: documented
- [ ] ACCURACY-003 City-specific adjustments — P1 — NOT STARTED — Depends: METH-007/METH-010 — Acceptance: documented
- [ ] ACCURACY-004 DST transitions — P1 — NOT STARTED — Depends: METH-008 — Acceptance: documented
- [ ] ACCURACY-005 Month/year boundaries — P2 — NOT STARTED — Acceptance: documented
- [ ] ACCURACY-006 Leap years — P2 — NOT STARTED — Acceptance: documented
- [ ] ACCURACY-007 Timezone transitions — P1 — NOT STARTED — Depends: METH-008 — Acceptance: documented
- [ ] ACCURACY-008 Rounding/Temkin — P1 — NOT STARTED — Depends: METH-007/METH-009 — Acceptance: documented
- [ ] ACCURACY-009 Acceptable tolerances — P1 — NOT STARTED — Acceptance: documented + justified
- [ ] ACCURACY-010 Offline mode — P1 — NOT STARTED — Acceptance: verified
- [ ] ACCURACY-011 Internet restoration — P2 — NOT STARTED — Acceptance: verified
- [ ] ACCURACY-012 GPS permission revocation (approx/precise) — P1 — NOT STARTED — Acceptance: verified
- [ ] ACCURACY-013 Manual location selection — P1 — NOT STARTED — Acceptance: verified
- [ ] ACCURACY-014 Invalid location recovery — P1 — NOT STARTED — Acceptance: verified
- [ ] ACCURACY-015 Travel between regions — P2 — NOT STARTED — Acceptance: verified
- [ ] ACCURACY-016 Device reboot — P2 — NOT STARTED — Acceptance: verified
- [ ] ACCURACY-017 Process death — P2 — NOT STARTED — Acceptance: verified
- [ ] ACCURACY-018 Date/timezone changes — P1 — NOT STARTED — Acceptance: verified
- [ ] ACCURACY-019 Exact prayer scheduling — P0 — NOT STARTED — Acceptance: verified
- [ ] ACCURACY-020 Doze/battery optimization — P1 — NOT STARTED — Acceptance: verified
- [ ] ACCURACY-021 Reboot rescheduling — P1 — NOT STARTED — Acceptance: verified
- [ ] ACCURACY-022 Permission revocation (notifications) — P1 — NOT STARTED — Acceptance: verified
- [ ] ACCURACY-023 Timezone changes (notifications) — P1 — NOT STARTED — Acceptance: verified
- [ ] ACCURACY-024 Date changes (notifications) — P1 — NOT STARTED — Acceptance: verified
- [ ] ACCURACY-025 Duplicate notification prevention — P1 — NOT STARTED — Acceptance: verified
- [ ] ACCURACY-026 Offline notification delivery — P2 — NOT STARTED — Acceptance: verified

### Phase 4.0 — Release Readiness (NOT STARTED)
- [ ] REL-4A-001 Privacy Policy review — P0 — NOT STARTED — Acceptance: reviewed
- [ ] REL-4A-002 Support page review — P1 — NOT STARTED — Acceptance: reviewed
- [ ] REL-4A-003 Data Safety declaration — P0 — NOT STARTED — Acceptance: submitted
- [ ] REL-4A-004 Location permission declaration — P0 — NOT STARTED — Acceptance: submitted
- [ ] REL-4A-005 Runtime permission review — P1 — NOT STARTED — Acceptance: reviewed
- [ ] REL-4A-006 Data collection audit — P0 — NOT STARTED — Acceptance: documented
- [ ] REL-4A-007 Third-party SDK audit — P1 — NOT STARTED — Acceptance: documented
- [ ] REL-4A-008 Network traffic/privacy review — P1 — NOT STARTED — Acceptance: documented
- [ ] REL-4A-009 Privacy behavior validation — P1 — NOT STARTED — Acceptance: verified
- [ ] REL-4B-001 Crash audit — P0 — NOT STARTED — Acceptance: documented
- [ ] REL-4B-002 ANR audit — P0 — NOT STARTED — Acceptance: documented
- [ ] REL-4B-003 Full unit test suite — P0 — COMPLETED — Evidence: 501 tests, 0 fail — Acceptance: green
- [ ] REL-4B-004 Integration tests — P1 — NOT STARTED — Acceptance: green
- [ ] REL-4B-005 UI tests — P2 — NOT STARTED — Acceptance: green
- [ ] REL-4B-006 Accessibility audit — P1 — NOT STARTED — Acceptance: documented
- [ ] REL-4B-007 Full TalkBack traversal — P1 — NOT STARTED — Acceptance: verified
- [ ] REL-4B-008 Reduced Motion validation — P2 — NOT STARTED — Acceptance: verified
- [ ] REL-4B-009 Onboarding validation — P1 — NOT STARTED — Acceptance: verified
- [ ] REL-4B-010 Install/update/upgrade tests — P1 — NOT STARTED — Acceptance: verified
- [ ] REL-4B-011 Persistence/migration validation — P1 — NOT STARTED — Acceptance: verified
- [ ] REL-4B-012 Offline validation — P1 — NOT STARTED — Acceptance: verified
- [ ] REL-4B-013 Pixel 8a final device testing — P0 — NOT STARTED — Acceptance: verified
- [ ] REL-4C-001 Third-party license inventory — P0 — NOT STARTED — Acceptance: documented
- [ ] REL-4C-002 Copyright attribution review — P1 — NOT STARTED — Acceptance: documented
- [ ] REL-4C-003 Prayer data licensing — P0 — NOT STARTED — Acceptance: verified
- [ ] REL-4C-004 Quran translation licensing — P1 — NOT STARTED — Acceptance: verified
- [ ] REL-4C-005 Audio/recitation licensing — P2 — NOT STARTED — Acceptance: verified (if applicable)
- [ ] REL-4C-006 Icon/image licensing — P2 — NOT STARTED — Acceptance: verified
- [ ] REL-4C-007 Font licensing — P2 — NOT STARTED — Acceptance: verified
- [ ] REL-4C-008 Privacy/policy consistency — P1 — NOT STARTED — Acceptance: verified
- [ ] REL-4C-009 Required notices/attributions — P1 — NOT STARTED — Acceptance: verified
- [ ] REL-4D-001 Final release version — P0 — NOT STARTED — Acceptance: set
- [ ] REL-4D-002 Version code/name verification — P0 — NOT STARTED — Acceptance: verified
- [ ] REL-4D-003 Production AAB build — P0 — NOT STARTED — Acceptance: built
- [ ] REL-4D-004 Release signing verification — P0 — NOT STARTED — Acceptance: verified
- [ ] REL-4D-005 Closed testing — P1 — NOT STARTED — Acceptance: run
- [ ] REL-4D-006 Play tester requirements — P1 — NOT STARTED — Acceptance: verified (current docs)
- [ ] REL-4D-007 12 testers × 14 days — P0 — NOT STARTED — Acceptance: satisfied per Play Console
- [ ] REL-4D-008 Store listing — P1 — NOT STARTED — Acceptance: published (internal)
- [ ] REL-4D-009 Screenshots — P2 — NOT STARTED — Acceptance: provided
- [ ] REL-4D-010 App description (sq/en) — P1 — NOT STARTED — Acceptance: provided
- [ ] REL-4D-011 Content rating — P1 — NOT STARTED — Acceptance: obtained
- [ ] REL-4D-012 Target audience/declarations — P1 — NOT STARTED — Acceptance: submitted
- [ ] REL-4D-013 Final production readiness review — P0 — NOT STARTED — Acceptance: approved
- [ ] REL-4D-014 Production access request — P0 — NOT STARTED — Acceptance: submitted

### Proposed Improvements (PROPOSED — optional, must not block release)
- [ ] PROP-001 Show calculation method — P3 — PROPOSED — Acceptance: user-visible
- [ ] PROP-002 Show active regional profile — P3 — PROPOSED — Acceptance: user-visible
- [ ] PROP-003 Show source provenance — P3 — PROPOSED — Acceptance: user-visible
- [ ] PROP-004 Explain Fajr/Isha where verified — P3 — PROPOSED — Acceptance: user-visible
- [ ] PROP-005 Explain Asr madhhab — P3 — PROPOSED — Acceptance: user-visible
- [ ] PROP-006 Explain Imsak offset — P3 — PROPOSED — Acceptance: user-visible
- [ ] PROP-007 Distinguish verified vs approximate — P3 — PROPOSED — Acceptance: user-visible
- [ ] PROP-008 Explain prayer-time differences — P3 — PROPOSED — Acceptance: user-visible
- [ ] PROP-009 Reliable offline calculations — P2 — PROPOSED — Acceptance: verified
- [ ] PROP-010 Cached verified regional config — P2 — PROPOSED — Acceptance: verified (legal)
- [ ] PROP-011 Regional profile change history — P3 — PROPOSED — Acceptance: verified
- [ ] PROP-012 Accepted/rejected proposal history — P3 — PROPOSED — Acceptance: verified
- [ ] PROP-013 Clear source/verification status — P3 — PROPOSED — Acceptance: user-visible
- [ ] PROP-014 Safe restoration after location loss — P2 — PROPOSED — Acceptance: verified
- [ ] PROP-015 No unwanted network dependency — P2 — PROPOSED — Acceptance: verified

---

## SECTION 10 — Final Production Readiness Definition

The application may be considered **production-ready** only when ALL of the following are true:

- No unresolved critical location initialization defects.
- No unresolved critical PrayerEngine defects.
- Full test suite completes successfully (baseline: 501 tests / 0 failures / 0 errors / 0 skipped).
- Prayer methodology is documented (including unresolved parameters explicitly marked).
- Source licensing is verified (BIK, NamazVakti, Adhan, Quran, audio, icons, fonts).
- No unauthorized datasets are bundled.
- No unverified profile is represented as official.
- User preferences are protected (method, angles, Asr, Imsak, high-lat, corrections, location mode).
- Prayer accuracy has documented validation against verified references.
- Notifications and alarms are validated (scheduling, Doze, reboot, timezone/date changes).
- Privacy and legal requirements are satisfied (policy, Data Safety, permissions).
- Accessibility and usability checks are complete (TalkBack, Reduced Motion).
- Google Play requirements are verified (current official docs).
- Final release build is reproducible (AAB, signing).

These are **separate milestones** and must not be conflated:

1. **Technically stable** — location recovery, proposal/confirmation, full suite green, build succeeds. *(achieved)*
2. **Methodologically verified** — Fajr/Isha angles, Asr convention, Imsak interval documented/verified. *(open)*
3. **Legally authorized** — BIK/NamazVakti/asset licensing verified and permitted usage documented. *(open)*
4. **Production-ready** — all of the above + Phase 4.0A–4.0C complete. *(not yet)*
5. **Published on Google Play** — Phase 4.0D complete, production access granted. *(not yet)*

---

## Final verification

- Output file: `validation/roadmap/POST_PHASE_3.23_MASTER_ROADMAP_TODO.md` (created).
- Latest confirmed phase based on repository evidence: **Phase 3.23** (report present, P36D resolved,
  full suite 501/0/0, `assembleDebug` successful).
- TODO tasks created: 305 unique task IDs (P321 6 + P322 8 + P323 10 + P324 5 + P325 6 + P326 7 + P326.1 4 + P326.2 5 + P327 10 + P328 7 + P329 8 + P330 10 + P330.1 6 + P331 15 + P332B 14 + P332B.1 12 + P332C 13 + P332D 10 + P332E 10 + P332F 13 + METH-GEO 6 + METH 11 + METH-SRC 12 +
  ENGINE 10 + ACCURACY 26 + REL-4A 9 + REL-4B 13 + REL-4C 9 + REL-4D 14 + PROP 15 = 304 checkboxes;
  one additional ID appears in a track-list entry without a separate checkbox).
- Blocked or conditional tasks: 14 (METH-SRC-002/003/007/008 BLOCKED; ENGINE-001..005/007..010
  CONDITIONAL; REL-4D-007 P0 pending Play Console verification).
- Proposed improvements: 15 (PROP-001..015).
- Missing reports/evidence: Phase 3.23, 3.24, 3.25, 3.26, 3.26.1, 3.26.2, 3.27, 3.28, 3.29, 3.30, 3.30.1,
  3.31, 3.32B, 3.32B.1, 3.32C, 3.32D, 3.32E, and 3.32F reports now created. No Git repository (no branch/commit history). No missing
  phase reports (3.17–3.32F all present). Phase 3.28 stopped at the approval gate (no implementation).
  Phase 3.29 validated the existing engine (COMPLETED WITH LIMITATIONS). Phase 3.30 completed with
  limitations (Play Console BLOCKED; server-side verification NOT IMPLEMENTED). Phase 3.30.1 completed
  with limitations (English localization complete; Play Console NOT VERIFIED; server-side spec
  produced). Phase 3.31 completed with limitations (backend source exists and builds; package-name fix
  applied; Android client NOT wired; deep audit found no google-services.json, no .firebaserc, no
  firebase-functions SDK, no App Check, no Play Console access, no Pub/Sub config, no deployment
  evidence). Phase 3.32B completed with limitations (googlePlayService hardened; 46 backend tests pass;
  npm build success). Phase 3.32B.1 completed with limitations (safe logging, strict package allowlist,
  RFC 3339 expiry, type-safety, linkedPurchaseToken removal, getClient retry, 46 backend tests pass, npm
  build success; entitlementAuthority.ts raw logging remains out of scope). Phase 3.32C completed with
  limitations (product identity binding: requested product validated + passed to Google Play; verified
  productId exposed and compared; authoritative productId in registry/entitlement/audit; 28 new tests
  (74 total, 0 fail); npm build success; RTDN not updated (out of scope); no deployment). Phase 3.32D
  completed with limitations (safe logging: safeLog module with allowlisted categories; 13
  entitlementAuthority + 2 index log sites migrated; no raw messages/tokens/hashes/order IDs/payloads;
  20 new tests (94 total, 0 fail); npm build success; no deployment). Phase 3.32E completed with
  limitations (RTDN security: package validation, product identity binding, dedup via context.eventId +
  rtdnProcessedMessages (PROCESSING/PROCESSED/FAILED), notification validation, safe logging, 31 new
  tests (125 total, 0 fail), npm build success; Cloud Functions/Pub/Sub envelope boundary not
  integration-tested; new collection not in rules yet; no deployment). Phase 3.32F completed with
  limitations (test coverage & evidence correction: RFC3339 matrix 19, classifyError matrix 32, client
  init/retry 6, safe-logging output assertions 28; consolidated evidence table; 2 defects documented
  (RFC3339 .9999 rounding, classifyError ordering); 77 new tests (202 total, 0 fail); npm build
  success; no emulator/real API; no deployment). D1 remains NOT RESOLVED.
- No source code, tests, configuration, or existing reports were modified for this document; the
  only new file is the roadmap Markdown. (Phase 3.23 implementation changes made earlier this session
  are separate and already validated.)
- Final working tree: not a Git repository — status cannot be reported via Git; the filesystem
  contains the new files `validation/phase-3.23/PHASE_3.23_P36D_TEST_RESOLUTION_REPORT.md` and
  `validation/roadmap/POST_PHASE_3.23_MASTER_ROADMAP_TODO.md` in addition to the previously created
  Phase 3.20/3.21/3.22 reports and source/test edits. No other files were created by this
  documentation task. No commit, push, deploy, publish, or release was performed. No Phase 3.24 or
  implementation work was started.