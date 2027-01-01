# PHASE 03.4 - OWNER APPROVAL REGISTER & IMPLEMENTATION AUTHORIZATION

**Phase:** 03.4
**Date:** 2027-01-01
**Repository:** `C:\Users\AlbKe\orca\takvimi-per-shqiptaret`
**Branch inspected:** `integration/git-local-integration-04`
**HEAD:** `109fb695`
**Mode:** READ-ONLY. No source, test, config, documentation, or Git mutation was performed. This file is a report only.

---

## 1. Purpose and scope

This phase reconciles the current uncommitted integration state, prior phase findings, owner decisions, licensing state, privacy/backup posture, signing, CI, build identity, database, documentation, expert-review, and integration-scope evidence into a single owner approval register.

It does not authorize implementation, merge, release, or any Git operation. It records what is known, what is blocked, and what owner approval is required before any next implementation or release step.

---

## 2. Baseline verification

| Item | Verified state |
|---|---|
| Branch | `integration/git-local-integration-04` |
| HEAD | `109fb695` |
| Tracked modified files | 46 |
| Tracked deleted files | 29, all under `app/src/main/assets/Quran/` and `app/src/main/assets/qul/` |
| Untracked additions | 12 entries, including licensing code/tests, DB migration tests, persistence tests, DB fixtures, quarantine data, `netlify.toml`, and `PHASE_GIT_03_OWNER_DECISION_MATRIX.md` |
| Room database | `takvimi_app_database`, schema version 23, minimum migratable version 18, explicit migrations 18->19, 19->20, 20->21, 21->22, 22->23 |
| Quran/QUL clearance | 29 registry records; 29 `NOT_CLEARED`; 29 `EXCLUDED_FROM_PACKAGE`; fail-closed policy |
| CI workflow | `.github/workflows/android.yml`; triggers push to `main` and `integration/git-local-integration-04`, pull requests to `main`; JDK 21; Android SDK 36; lint, unit tests, debug APK, unsigned release AAB |
| Build identity | Debug `applicationId = com.aistudio.takvimi.kwtp`; production target documented as `com.albkestrel.takvimi_per_shqiptaret`; beta/internal suffixes present; versionCode 1, versionName 1.0 |
| Android unit suite | Last recorded full run: 524 tests / 0 failures / 0 errors (Phase 3.26.2) |
| Backend suite | Last recorded full run: 202 tests / 0 failures (Phase 3.32F) |
| Owner decision (expert review) | Religious review waived as mandatory release blocker on 2026-12-26; unreviewed content must remain `NOT_VERIFIED`; no certification claims permitted |
| Owner decision (QUL use) | QUL intended use confirmed subject to attribution; owner declaration is provenance only, not independent clearance |

No build, test, lint, or migration command was run in this phase. Counts above are taken from repository evidence and prior phase reports.

---

## 3. Reconciliation of findings and decisions

1. **Integration state is real but unreviewed.** The working tree contains a broad integration change: 46 modified tracked files, 29 deleted Quran/QUL assets, and 12 untracked additions. Phase GIT.03 correctly identified this as a release-candidate review problem, not an implementation authorization.
2. **Quran/QUL content remains fail-closed.** The clearance registry records 29 resources as `NOT_CLEARED` and `EXCLUDED_FROM_PACKAGE`. The owner decision of 2026-12-26 permits QUL intended use subject to attribution, but it is an owner-provided confirmation, not independent resource-level license verification. Runtime exclusion and quarantine evidence must be preserved until attribution and resource-level verification are implemented.
3. **Expert review is no longer a mandatory release blocker, but verification status remains.** Unreviewed religious content must retain `NOT_VERIFIED`, and the app must not claim scholarly certification or religious approval. Technical acceptance decisions remain separate from religious approval.
4. **Prayer methodology remains open.** Fajr/Isha angles, Asr convention, Imsak interval, Temkin/city offsets, high-latitude handling, and BIK/NamazVakti licensing are not fully verified. Authorized prayer-engine integration remains blocked.
5. **Backend supporter integration is implemented but undeployed.** Backend source builds and tests pass, but Android client integration, deployment, Play Console configuration, App Check, and Pub/Sub configuration remain blocked.
6. **Production identity is not configured.** The app currently ships a debug package ID only. A production flavor and signing process must be approved before release.
7. **Database policy is fail-closed and must stay so.** Versions 18-23 migrate explicitly; pre-v18 databases fail closed; downgrade uses destructive fallback. Schemas v1-v17 were never exported.
8. **Privacy and backup posture is undecided.** Android system backup is permitted and no custom exclusions are defined. The privacy policy documents OS-managed backup, but owner approval is still required.
9. **CI is configured but not verified on the final tree.** The workflow defines lint, tests, debug APK, and unsigned release AAB, but it has not been run against this exact uncommitted state in this phase.
10. **Documentation publishing and protected-file merges are unresolved.** `netlify.toml` publishes `docs/`, which includes website and technical documentation. README, privacy policy, production README, and third-party notices are modified and require selective merge approval.

---

## 4. Owner approval register - 11 decision areas

### OAR-01 - Implementation scopes

- **Evidence:** QUL integration roadmap phases QUL.05A-H; prayer-engine integration conditional on methodology/licensing; supporter integration blocked on deployment; proposed improvements list (PROP-001..015).
- **Current state:** Multiple implementation scopes exist at different maturity levels. No new implementation is authorized by this report.
- **Options:**
  - A: Authorize only retention and review of already implemented fail-closed scopes.
  - B: Defer all implementation and merge decisions until every blocker is closed.
- **Recommendation:** Authorize review and, if approved, merge of already implemented fail-closed scopes as separate reviewable units; defer all new feature implementation.
- **Status:** Owner approval required
- **Owner action:** Approve scope splitting and review units.
- **Related blockers:** RB-01, RB-11

### OAR-02 - Protected impact

- **Evidence:** Phase GIT.01/02 collision resolution; protected website under `docs/`; README, PRIVACY_POLICY, PRODUCTION_README, THIRD_PARTY_NOTICES; MIT License; keystore hygiene; Room schemas; licensing registry and quarantine.
- **Current state:** Protected areas are identified and documented. No protected file has been approved for wholesale replacement.
- **Options:**
  - A: Preserve protected files and merge wording selectively.
  - B: Change documentation layout or replace protected files.
- **Recommendation:** Preserve all protected areas and require selective merge review for any wording change.
- **Status:** Owner approval required
- **Owner action:** Approve protected-file handling and merge policy.
- **Related blockers:** RB-07

### OAR-03 - Licensing

- **Evidence:** `quran_resource_clearance_registry.json` (29 records); quarantine hashes; Phase GIT.03 licensing assessment; owner decision OWNER.DECISION.RELIGIOUS.QUL.01; historical QUL audit reports.
- **Current state:** Fail-closed. No cleared Quran/QUL asset is in the package. Owner confirms QUL intended use subject to attribution, but resource-level verification is not performed.
- **Options:**
  - A: Keep fail-closed until rights-holder/resource-level verification and attribution are complete.
  - B: Reintroduce selected assets after verified permission.
- **Recommendation:** Keep fail-closed. Treat owner confirmation as release-gating permission only, not as resource-level clearance. Implement attribution before any asset can be reintroduced.
- **Status:** Owner approval required
- **Owner action:** Approve fail-closed posture and attribution implementation plan.
- **Related blockers:** RB-02, RB-14

### OAR-04 - Privacy and backup

- **Evidence:** Manifest permits Android system backup; no custom backup exclusions; privacy policy states OS-managed backup is not app-operated cloud sync; persistence/backup round-trip tests exist; third-party services include MapLibre/OpenStreetMap/Overpass, Supabase-hosted prayer backend, and alquran.cloud audio CDN.
- **Current state:** Backup posture is implemented by OS default but not owner-approved.
- **Options:**
  - A: Keep OS-managed backup as documented.
  - B: Add explicit exclusions for sensitive local data.
- **Recommendation:** Owner must choose and document the final posture before release. If Option A is chosen, privacy wording must exactly match runtime behavior.
- **Status:** Owner approval required
- **Owner action:** Approve backup policy and privacy wording.
- **Related blockers:** RB-06

### OAR-05 - Signing

- **Evidence:** `app/build.gradle.kts` release signing config; CI generates an ephemeral debug keystore; `KEYSTORE_PATH` triggers fail-closed signing; release build is unsigned unless credentials are supplied; versionCode 1 / versionName 1.0.
- **Current state:** Unsigned CI artifacts are allowed. Production signing process is not configured.
- **Options:**
  - A: Keep unsigned CI artifacts and require signing only for publication.
  - B: Require signed release builds for all CI runs.
- **Recommendation:** Keep unsigned CI artifacts for integration validation, but establish and approve a production keystore process before any publication attempt.
- **Status:** Owner approval required
- **Owner action:** Approve signing policy and production keystore handling.
- **Related blockers:** RB-04, RB-05

### OAR-06 - Documentation publishing

- **Evidence:** `netlify.toml` publishes `docs/`; `docs/` contains website, support, privacy policy, technical docs, audits, licensing, decisions, roadmaps.
- **Current state:** Published documentation set is not explicitly approved. Internal technical docs may be published unintentionally.
- **Options:**
  - A: Publish `docs/` as currently configured.
  - B: Publish a dedicated site directory containing only approved public content.
- **Recommendation:** Confirm the exact published set and verify privacy/legal links before release. Prefer a dedicated public site directory if internal reports should not be published.
- **Status:** Owner approval required
- **Owner action:** Approve documentation publishing scope.
- **Related blockers:** RB-07

### OAR-07 - Expert review

- **Evidence:** Owner decision OWNER.DECISION.RELIGIOUS.QUL.01 (2026-12-26); Group 2 Quran Ayah Serializer technical acceptance; QUL integration roadmap; historical QUL unconfirmed status.
- **Current state:** Religious review is waived as a mandatory technical release gate. Unreviewed content must remain `NOT_VERIFIED`. QUL use is permitted subject to attribution.
- **Options:**
  - A: Retain waived status with strict `NOT_VERIFIED` and no certification claims.
  - B: Reinstate religious review as a mandatory release gate.
- **Recommendation:** Retain the owner-approved waived status, but enforce `NOT_VERIFIED` labeling, source transparency, and mandatory attribution. Do not represent technical acceptance as religious approval.
- **Status:** Owner-approved on 2026-12-26; registered here for reconciliation
- **Owner action:** Confirm no change to the 2026-12-26 decision.
- **Related blockers:** RB-03

### OAR-08 - CI

- **Evidence:** `.github/workflows/android.yml`; JDK 21; Android SDK 36; Robolectric prepopulation; lint; unit tests; debug APK; unsigned release AAB; missing AAB fails job.
- **Current state:** CI is configured and targets the integration branch, but it has not been verified on this exact uncommitted tree in this phase.
- **Options:**
  - A: Use CI as the primary release gate.
  - B: Require additional manual or device verification beyond CI.
- **Recommendation:** CI must pass on the final integrated tree before merge or release. Device-only behavior must be recorded separately where automation cannot cover it.
- **Status:** Owner approval required
- **Owner action:** Approve CI as release gate and required manual verification set.
- **Related blockers:** RB-08

### OAR-09 - Build identity

- **Evidence:** `app/build.gradle.kts` defaultConfig and build types; debug package `com.aistudio.takvimi.kwtp`; beta/internal suffixes; no production flavor.
- **Current state:** Only a debug application ID is configured. Production identity is not configured.
- **Options:**
  - A: Add a production flavor before release.
  - B: Remain debug-only until production readiness.
- **Recommendation:** Add a production flavor and production build identity before release. Keep debug backend behavior fail-closed.
- **Status:** Owner approval required
- **Owner action:** Approve production identity strategy.
- **Related blockers:** RB-04

### OAR-10 - Database

- **Evidence:** `AppDatabase.kt` version 23, minimum migratable version 18, migrations 18-23; pre-v18 fail-closed; downgrade destructive fallback; exported schemas v18-v23; migration test resources v21-v23; `RoomMigrationEndToEndTest.kt`.
- **Current state:** Database upgrade policy is fail-closed and documented. Pre-v18 databases cannot be migrated safely.
- **Options:**
  - A: Keep fail-closed upgrade policy and document JSON restore.
  - B: Add recovery or restore flow for pre-v18 databases.
- **Recommendation:** Keep fail-closed. Document and verify JSON backup/restore as the supported recovery path. Do not add destructive migration for v18+.
- **Status:** Owner approval required
- **Owner action:** Approve database upgrade and recovery policy.
- **Related blockers:** RB-09

### OAR-11 - Integration scope

- **Evidence:** Git status: 46 modified, 29 deleted, 12 untracked; Phase GIT.03 scope register and dependency sequence.
- **Current state:** The integration is broad and uncommitted. It includes licensing, database, CI, documentation, and privacy-sensitive changes.
- **Options:**
  - A: Commit current state as one integration change.
  - B: Split into smaller reviewable changes.
- **Recommendation:** Split into reviewable units: licensing fail-closed code/tests, database migrations/tests, CI/docs configuration, and privacy/backup wording.
- **Status:** Owner approval required
- **Owner action:** Approve integration scope and split.
- **Related blockers:** RB-01

---

## 5. Cross-reference to prior decision matrix

| Phase 03.4 area | Phase GIT.03 ODM item |
|---|---|
| OAR-01 Implementation scopes | ODM-01 Integration scope |
| OAR-02 Protected impact | ODM-03 Protected website/docs, ODM-07 DB upgrades |
| OAR-03 Licensing | ODM-02 Quran/QUL redistribution |
| OAR-04 Privacy/backup | ODM-08 Android backup |
| OAR-05 Signing | ODM-09 Release signing |
| OAR-06 Docs publishing | ODM-10 Documentation publishing |
| OAR-07 Expert review | Owner decision OWNER.DECISION.RELIGIOUS.QUL.01 |
| OAR-08 CI | ODM-06 CI toolchain |
| OAR-09 Build identity | ODM-05 Application identity |
| OAR-10 DB | ODM-07 Database upgrades |
| OAR-11 Integration scope | ODM-01 Integration scope |

---

## 6. Approval rules

1. This register is read-only. It does not authorize implementation, commit, merge, push, release, or publication.
2. Any implementation requires a separate authorized phase with explicit owner approval and a scoped file list.
3. Protected areas remain protected unless an owner-approved merge plan says otherwise.
4. Fail-closed licensing, database, and signing behavior must not be weakened by any future change without owner approval.
5. No unverified religious content may be presented as verified or officially approved.
6. No QUL asset may be reintroduced without verified rights-holder permission and owner approval.

---

## 7. Conclusion

Phase 03.4 reconciles the current integration evidence and prior decisions into 11 owner decision areas. The repository is technically organized around fail-closed licensing, fail-closed database upgrades, unsigned CI release artifacts, and owner-approved waiver of mandatory expert review, but several release-critical decisions remain open. No implementation is authorized by this report.

**Next required action:** Owner review and approval of the 11 decision areas, followed by the Phase 04 execution plan in `PHASE_03.4_PHASE_04_EXECUTION_PLAN.md` and blocker closure in `PHASE_03.4_RELEASE_BLOCKER_BASELINE.md`.
