# GIT.18 — Firebase Identity & Android Configuration Implementation Report

**Project:** Takvimi për Shqiptarët
**Repository:** `SokolSaitiAlb/takvimi-per-shqiptaret`
**Branch:** `agent/git-18-firebase-identity`
**Base commit:** `d28997223bd56ff3db8b7049ba13e332db2834e3` (GIT.17B final pushed head)
**Implementation commits:** `34afabe` (`feat(build): add google services gradle plugin via version catalog`), `4eb5aa7` (`ci(android): materialize and validate google services config from secret` — also carried the application ID correction)
**Final commit at authoring time:** `4eb5aa78d6c95a047bca02dfc78f7770ef82739c`
**Date:** 2026-12-06
**Scope:** Backend-adjacent Android Firebase configuration and identity wiring (GIT.18 phase 1–7 implementation slice).

---

## 1. Executive Summary

GIT.18 authorizes the Firebase Identity & Android Configuration implementation. This report covers the
repository/build configuration slice implemented on branch `agent/git-18-firebase-identity` from the
GIT.17B final head `d28997223bd56ff3db8b7049ba13e332db2834e3`.

Implemented in this slice:

1. **Phase 2 — Google Services Gradle plugin:** added version catalog entry
   `googleServices = "4.4.2"`, plugin alias `google-services = { id = "com.google.gms.google-services", version.ref = "googleServices" }`,
   root declaration `alias(libs.plugins.google.services) apply false`, app declaration
   `alias(libs.plugins.google.services)`.
2. **Phase 3 — Production application ID:** corrected production `applicationId` to
   `com.albkestrel.takvimi_per_shqiptaret`; beta suffix `.beta` retained;
   internal suffix `.internal` retained.
3. **Phase 4 — GitHub Actions secret integration:** build job materializes `app/google-services.json`
   from secret `GOOGLE_SERVICES_JSON` (via environment variable, never by echoing the secret);
   fails with a clear, non-sensitive `::error::` message if the secret is missing; cleanup step
   (`if: always()`) removes the materialized file; new `Firebase Production Configuration Validation`
   job verifies secret presence, materializes the file, validates JSON syntax plus expected package
   identifiers (`com.albkestrel.takvimi_per_shqiptaret`) plus API key presence without printing values,
   runs `./gradlew :app:processDebugGoogleServices`, and cleans up.
4. **Phase 5 — Firebase initialization assessment:** no explicit `FirebaseApp.initializeApp` exists in
   app source; initialization is expected via Firebase Android SDK auto-init (`FirebaseInitProvider`) fed
   by Google Services resources once `app/google-services.json` is materialized; Firebase Auth/Firestore/
   Messaging SDKs are declared via Firebase BoM `34.17.0`.

Not implemented in this slice (deferred / documented): runtime Firebase initialization verification on
device/emulator, Firebase Functions Android SDK integration, App Check, backend callable integration, and
any purchase/billing/RTDN/backend deployment changes. Those remain in later phases or documented blockers.

## 2. Phase-by-Phase Implementation Detail

### Phase 1 — Repository and branch validation

- Branch: `agent/git-18-firebase-identity` created at `d28997223bd56ff3db8b7049ba13e332db2834e3`.
- Working tree clean at branch creation.
- Inspected: `settings.gradle.kts`, root `build.gradle.kts`, `gradle/libs.versions.toml`,
  `app/build.gradle.kts`, `app/src/main/AndroidManifest.xml`, Firebase-related sources, `.gitignore`,
  `.github/workflows/android.yml`, validation docs.
- Searches performed for `com.aistudio.takvimi.kwtp`, `com.example`, `FirebaseApp`, `FirebaseAuth`,
  `google-services`, `GOOGLE_SERVICES_JSON` (via `git grep`).
- Evidence: production package strings `com.albkestrel.takvimi_per_shqiptaret` (PRODUCTION_README,
  source packages); debug package `com.aistudio.takvimi.kwtp` in `app/build.gradle.kts`; namespace
  `com.example` in `app/build.gradle.kts`.

### Phase 2 — Google Services Gradle plugin

- Version catalog: added `googleServices = "4.4.2"`.
- Plugin alias added; root `apply false`; app module applied.
- Gradle configuration validated locally: `./gradlew help` → `BUILD SUCCESSFUL` (Gradle 9.3.1).

### Phase 3 — Production application ID

- `applicationId` changed from `com.aistudio.takvimi.kwtp` to `com.albkestrel.takvimi_per_shqiptaret`.
- Beta (`create("beta")`) keeps `applicationIdSuffix = ".beta"`.
- Internal (`create("internal")`) keeps `applicationIdSuffix = ".internal"`.
- **Namespace decision:** namespace retained as `com.example` in this slice; changing it would require a
  mechanical package-declaration/import migration across the large existing codebase and was therefore
  deliberately not done blindly in GIT.18. Production application ID (the Firebase-facing identifier) is
  corrected; full namespace migration is tracked as follow-up work.

### Phase 4 — GitHub Actions secret integration

- Secret: `GOOGLE_SERVICES_JSON` (existing repository secret; not created/modified by scripts).
- Build job: materializes `app/google-services.json` from the secret (env-var indirection), fails clearly
  if missing, cleans up with `if: always()`.
- New job `firebase-config` (`Firebase Production Configuration Validation`): verifies secret presence,
  materializes, validates JSON syntax + expected package + API key presence (no values printed), runs
  `:app:processDebugGoogleServices`, cleans up with `if: always()`.
- No secret/JSON content in logs; no artifact upload; dedicated job (no exposure to unrelated jobs).

### Phase 5 — Firebase initialization

- No manual `FirebaseApp.initializeApp` in app source; relies on Firebase Android SDK auto-init.
- Firebase Auth/Firestore/Messaging declared via BoM 34.17.0; `FirebaseAuth.getInstance()` /
  `FirebaseFirestore.getInstance()` used by repositories/services.
- Local fallback in `FirebaseAuthRepositoryImpl` fabricates local anonymous UIDs (`local_anonymous_user`,
  `local_anon_<ts>`) — assessed and documented as a remaining blocker (no unreviewed workaround introduced).

### Phase 6 — Testing

- Gradle configuration validation: `./gradlew help` → `BUILD SUCCESSFUL` (exit 0).
- `:app:assembleDebug` → FAILED at `:app:processDebugGoogleServices`: `File google-services.json is
  missing. The Google Services Plugin cannot function without it.` (exit 1) — expected local state; CI
  materializes the file from the secret.
- `:app:lintDebug :app:testDebugUnitTest` → FAILED at `:app:processDebugGoogleServices` (missing file)
  (exit 1) — same expected local gate.

### Phase 7 — Validation report

- Reports created under `validation/GIT_18/`: `GIT_18_IMPLEMENTATION_REPORT.md` (this file),
  `GIT_18_TEST_RESULTS.md`, `GIT_18_SECURITY_REVIEW.md`, `GIT_18_REMAINING_BLOCKERS.md`.

## 3. Files Changed and Reasons

| File | Change | Reason |
|---|---|---|
| `gradle/libs.versions.toml` | +`googleServices = "4.4.2"`, +plugin alias | Phase 2 version catalog wiring |
| `build.gradle.kts` | +`alias(libs.plugins.google.services) apply false` | Phase 2 root declaration |
| `app/build.gradle.kts` | +`alias(libs.plugins.google.services)`, applicationId → `com.albkestrel.takvimi_per_shqiptaret` | Phases 2/3 |
| `.github/workflows/android.yml` | +materialize/cleanup in build; new `firebase-config` job | Phase 4 |
| `.gitignore` | +`app/google-services.json` + variant paths | Phase 4 exclusion |
| `validation/GIT_18/*` | +4 reports | Phase 7 |

## 4. Application ID Verification

- Production: `com.albkestrel.takvimi_per_shqiptaret` (was `com.aistudio.takvimi.kwtp`).
- Beta: `com.albkestrel.takvimi_per_shqiptaret.beta` (suffix policy preserved).
- Internal: `com.albkestrel.takvimi_per_shqiptaret.internal` (suffix policy preserved).
- Namespace: `com.example` retained (decision documented; migration deferred).

## 5. Google Services Plugin Version

- `com.google.gms.google-services` version `4.4.2` (stable release compatible with AGP 9.1.1 era; BoM
  `firebase-bom 34.17.0` retained).

## 6. Secret Integration Design

- Secret name: `GOOGLE_SERVICES_JSON` (pre-existing).
- Materialization: CI only (`app/google-services.json`), via env-var secret indirection.
- Validation: JSON parse + package identifiers + API key presence; no secret values printed.
- Cleanup: `if: always()` steps.
- No artifact upload; dedicated job; no unrelated-job exposure.

## 7. Firebase Initialization Results

- Local: plugin wired; no local `app/google-services.json`; init not runnable locally; `assembleDebug`
  fails closed at `processDebugGoogleServices` (missing file).
- Expected CI: file materialized → `processDebugGoogleServices` validates package `com.albkestrel.takvimi_per_shqiptaret`.

## 8. Remaining Blockers / Risks (summary)

See `GIT_18_REMAINING_BLOCKERS.md` and `GIT_18_SECURITY_REVIEW.md`.

## 9. GIT.18A — Package ID Verification Outcome

- Approved production application ID verified against the pre-existing canonical production package
  (`PRODUCTION_README.md`, backend allowlist, phase audits, and canonical source packages).
- The GIT.18 slice used a mistyped production application identifier during the implementation;
  during the GIT.18A final implementation review it was corrected.
- Corrections applied consistently across `app/build.gradle.kts` (`applicationId`), the
  `.github/workflows/android.yml` expected package check, and the `validation/GIT_18/` reports.
- Verified that the corrected production `applicationId`, beta/internal suffixed IDs, and CI expected
  package now resolve to the approved production package; no occurrences of the mistyped identifier
  remain in tracked repository files.
- Namespace retention (`com.example`) and unrelated package namespaces were not modified.
- Full runtime Firebase initialization validation and identity fail-closed work remain tracked in
  `GIT_18_REMAINING_BLOCKERS.md`.


## 10. PR #10 review corrections — 2026-12-06

The independent review identified fork-secret handling, incomplete Firebase project identity checks, stale validation reports, and a missing beta config ignore entry. The corrective commit addresses these items:

- Fork pull requests use a disposable, non-production Google Services fixture for Android build/test steps. Production Firebase validation is gated to pushes and same-repository pull requests only. Untrusted fork code is never run through `pull_request_target` with secrets.
- The trusted Firebase validator now asserts project ID `takvimi-per-shqiptaret-a3b7b`, project number `57994900462`, Android App ID `1:57994900462:android:31c8074b6523ae2c7654ff`, expected package, and API-key presence.
- `.gitignore` now excludes `app/src/beta/google-services.json`.
- Test results and blocker reports were reconciled with the prior CI run `47619418845` and explicitly distinguish CI checks from pending device/runtime authentication verification.

The corrections are source changes only until the new head completes CI. The earlier CI run does not validate these changes. Firebase runtime authentication, anonymous UID architecture, beta/internal app registration, and deployment remain out of scope. No production deployment, billing activation, migration, backfill, or merge is authorized by this correction itself.
