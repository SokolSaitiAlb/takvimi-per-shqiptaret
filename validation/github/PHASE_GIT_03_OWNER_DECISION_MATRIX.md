# Phase GIT.03 — Owner Decision Matrix (Read-Only)

Date: 2027-01-01
Repository: C:\Users\AlbKe\orca\takvimi-per-shqiptaret
Branch inspected: integration/git-local-integration-04
HEAD: 109fb695
Audit mode: READ-ONLY. No repository files were modified, staged, committed, or pushed.

## 1. Executive summary

Phase GIT.01 established integration readiness and Phase GIT.02 performed a controlled integration without commit/push. The current working branch now contains a larger uncommitted integration state: 46 modified tracked files, 29 deleted Quran/QUL asset files, and 11 untracked files, including fail-closed Quran licensing code/tests, DB migration tests, and licensing quarantine data.

This report reconciles that evidence into an owner decision matrix. It does not authorize implementation, merge, release, or any Git mutation. The main release posture is: **local-first and fail-closed for Quran/QUL content**, with no cleared Quran/QUL assets and no App-operated cloud account/backup. Several owner decisions and verification gates remain open before a release candidate can be approved.

## 2. Current repository evidence baseline

- Branch: `integration/git-local-integration-04`
- HEAD: `109fb695`
- Tracked modifications: 46
- Tracked deletions: 29 (all under `app/src/main/assets/Quran/` and `app/src/main/assets/qul/`)
- Untracked additions: 11, including:
  - `app/src/main/assets/licensing/`
  - `app/src/main/java/com/example/data/licensing/`
  - `app/src/test/java/com/example/data/licensing/`
  - `app/src/test/java/com/example/data/database/RoomMigrationEndToEndTest.kt`
  - `app/src/test/java/com/example/data/repository/PersistenceRegressionTest.kt`
  - `app/src/test/java/com/example/data/repository/PreferencesAndNotesPersistenceTest.kt`
  - `app/src/test/resources/databases/21.json`, `22.json`, `23.json`
  - `docs/licensing/quarantine/`
  - `netlify.toml`
- CI workflow targets `main` and `integration/git-local-integration-04`.
- Room database version: 23; minimum migratable schema version: 18.
- Quran/QUL clearance registry: 29 resources, all `NOT_CLEARED`, all `EXCLUDED_FROM_PACKAGE`.

## 3. Owner decision matrix

| ID | Decision area | Evidence | Options | Recommendation | Status |
|---|---|---|---|---|---|
| ODM-01 | Integration scope | Phase GIT.01/02 preserved website/history; current branch contains broad uncommitted integration changes | A: commit current state as one integration change; B: split into smaller reviewable changes | Split licensing, DB, CI/docs, and privacy changes into separate reviewable units | Owner decision required |
| ODM-02 | Quran/QUL redistribution | Registry has 29 resources, all fail-closed; quarantine hashes match; no cleared assets | A: keep fail-closed; B: add cleared assets after verified permission | Keep fail-closed until rights-holder permission is verified | Owner + licensing approval required |
| ODM-03 | Protected website/docs | Phase GIT.01/02 preserved `docs/` website and moved technical docs to `docs/technical/` | A: preserve collision resolution; B: change documentation layout | Preserve website `docs/`; keep technical docs under `docs/technical/` | Owner approval required |
| ODM-04 | README/privacy/notices | `README.md`, `PRIVACY_POLICY.md`, `PRODUCTION_README.md`, `THIRD_PARTY_NOTICES.md` are modified | A: merge selectively; B: replace wholesale | Merge selectively and reconcile wording | Owner approval required |
| ODM-05 | Application identity | Debug package `com.aistudio.takvimi.kwtp`; production package expected `com.albkestrel.takvimi_per_shqiptaret` | A: add production flavor; B: remain debug-only | Add a production flavor before release; keep debug fail-closed for backend | Owner approval required |
| ODM-06 | CI toolchain | Workflow uses JDK 21; app compile options target Java 11; compileSdk/targetSdk 36 | A: keep JDK 21 build with Java 11 bytecode; B: raise bytecode target | Keep current compatible configuration and verify CI | Owner approval required |
| ODM-07 | Database upgrades | Versions 18-23 have explicit migrations; pre-v18 databases fail closed; downgrade uses destructive fallback | A: keep fail-closed upgrade policy; B: add recovery/restore flow | Keep fail-closed upgrade policy and document JSON restore | Owner approval required |
| ODM-08 | Android backup | Privacy policy states backup is permitted and no custom exclusions are defined | A: keep OS-managed backup; B: add explicit backup exclusions | Decide privacy posture and document it before release | Owner approval required |
| ODM-09 | Release signing | CI allows unsigned release builds and fails closed when `KEYSTORE_PATH` is supplied | A: keep unsigned CI artifacts; B: require signing for all release builds | Keep unsigned CI builds and require signing only for publication | Owner approval required |
| ODM-10 | Documentation publishing | `netlify.toml` publishes `docs/`, which includes website and technical docs | A: publish `docs/`; B: publish a dedicated site directory | Confirm published documentation set and privacy/legal links | Owner approval required |

## 4. Scope register

In scope for release-candidate review:
- Android application source and resources
- Room database schema, migrations, and migration tests
- Fail-closed Quran/QUL licensing registry and runtime gates
- Licensing quarantine copies and hashes
- CI workflow and unsigned release artifact generation
- Privacy policy, README, production README, and third-party notices
- Persistence/backup round-trip tests
- Documentation collision resolution under `docs/`

Out of scope for this phase:
- Any cleared Quran/QUL redistribution
- Expert-reviewed Arabic/Quran reading content
- Firebase/cloud account or cloud synchronization
- Production signing secret management
- New feature implementation
- Git commit, merge, push, or release publication

## 5. Protected impact assessment

Protected areas and required handling:
- GitHub Pages website under `docs/`: preserve; do not overwrite.
- `README.md`, `PRIVACY_POLICY.md`, `PRODUCTION_README.md`, `THIRD_PARTY_NOTICES.md`: merge, not replace.
- `MIT License`: preserve.
- Signing configuration and `debug.keystore` hygiene: no keystore may be committed; CI generates an ephemeral debug keystore.
- Room database file and schemas: protect user data; no destructive upgrade path for v18+.
- Exported schemas in `app/schemas/`: preserve as migration evidence.
- Licensing registry and quarantine: preserve hash/size evidence; no test may create a cleared real resource.

## 6. Licensing assessment

- Registry: `app/src/main/assets/licensing/quran_resource_clearance_registry.json`
- Records: 29
- Clearance status: 29 `NOT_CLEARED`
- Distribution decision: 29 `EXCLUDED_FROM_PACKAGE`
- Policy: fail-closed
- Quarantine: `docs/licensing/quarantine/quran-assets/`
- Test coverage: `QuranLicensingPackagingTest.kt` verifies registry loading, exclusion from packaged assets, quarantine hash/size match, parser fail-closed behavior, runtime unavailable states, and absence of hardcoded fallback content.
- Owner declaration is provenance only and is explicitly not clearance evidence.
- Conclusion: Quran/QUL content remains unavailable in the app. No asset may be reintroduced without verified rights-holder permission and owner approval.

## 7. Privacy and backup assessment

- The app is local-first: no Firebase Authentication, Firestore, Analytics, Cloud Messaging, or Google Play Billing in the current Android app.
- Third-party services include MapLibre/OpenStreetMap/Overpass, Supabase-hosted prayer-time backend, and alquran.cloud audio CDN.
- Android system backup is permitted by the manifest, and backup-rule files do not define custom exclusions.
- The privacy policy documents this OS-managed backup behavior and states that it is not App-operated cloud sync.
- Persistence/backup round-trip tests exist, but owner approval is still needed for the final backup/privacy posture.
- Required decision: whether to keep OS-managed backup as-is or add explicit exclusions for sensitive local data.

## 8. DB and migration assessment

- Database: `takvimi_app_database`
- Current schema version: 23
- Minimum migratable version: 18
- Explicit migrations: 18→19, 19→20, 20→21, 21→22, 22→23
- Pre-v18 databases fail closed with `UnsupportedDatabaseVersionException`; original DB file is left untouched.
- Downgrade uses `fallbackToDestructiveMigrationOnDowngrade()`.
- Schema export is enabled and schemas v18-v23 are present.
- Migration test resources v21-v23 are present, along with `RoomMigrationEndToEndTest.kt`.
- Risk: schemas v1-v17 were never exported and cannot be safely migrated.
- Required acceptance: migration tests must pass for v21→23 and v22→23, and the JSON backup/restore flow must be documented and verified.

## 9. CI assessment

- Workflow: `.github/workflows/android.yml`
- Triggers: push to `main` and `integration/git-local-integration-04`; pull requests to `main`
- JDK: 21 (Temurin)
- Android SDK: 36
- Steps: lint, unit tests, Robolectric SDK prepopulation, debug APK build, release bundle build
- Release bundle build is unsigned unless signing environment variables are provided; missing artifact fails the job.
- Debug keystore is generated ephemerally in CI and is not committed.
- Required acceptance: CI must pass on the final integrated tree before merge or release.

## 10. Docs and configuration assessment

- `.gitignore` excludes keystores, environment files, build outputs, Python artifacts, Firebase Functions build outputs, and Supabase temp files.
- Root `.env.example` contains placeholder values only.
- No `app/.env.example` is present in the current tree.
- `netlify.toml` publishes `docs/`.
- Documentation collision resolution from Phase GIT.02 keeps website files under `docs/` and technical docs under `docs/technical/`.
- Required decisions: final published documentation set, README merge, privacy-policy reconciliation, and third-party notice accuracy.

## 11. Test acceptance criteria

Release-candidate acceptance requires:
- `QuranLicensingPackagingTest` passes.
- `RoomMigrationEndToEndTest` passes for supported v21/v22/v23 paths.
- `PersistenceRegressionTest` and `PreferencesAndNotesPersistenceTest` pass.
- Existing unit tests for halal discovery, notification semantics, and onboarding pass.
- No excluded Quran/QUL asset is present in packaged assets.
- Quarantine hash/size verification passes.
- CI workflow completes lint, tests, debug APK, and release bundle.
- Manual/physical-device verification is recorded where automated tests cannot cover hardware behavior.

## 12. Dependency sequence

1. Freeze and review the current uncommitted integration state.
2. Complete licensing fail-closed verification and rights-holder outreach status.
3. Verify DB migration and backup/restore tests.
4. Reconcile privacy policy and backup posture.
5. Finalize CI on the integrated tree.
6. Resolve docs/config protected-file merges.
7. Complete owner and expert reviews.
8. Approve release candidate.

## 13. Release blocker register

| ID | Blocker | Evidence | Severity | Owner action |
|---|---|---|---|---|
| RB-01 | Working tree is uncommitted/unreviewed | 46 modified + 29 deleted + 11 untracked | High | Approve integration scope and split changes |
| RB-02 | No cleared Quran/QUL assets | 29/29 `NOT_CLEARED` | High | Keep fail-closed; continue rights-holder outreach |
| RB-03 | Expert-reviewed Quran reading content remains open | Phase 01/02 reports; OD-11 open | High | Obtain qualified reviewer and progression standard |
| RB-04 | Production application identity not configured | Debug package only | High | Approve production flavor |
| RB-05 | Physical-device verification incomplete | CI/device reports pending | Medium | Complete device verification |
| RB-06 | Backup/privacy posture undecided | Backup permitted, no exclusions | Medium | Approve backup policy |
| RB-07 | Documentation protected files need merge | README/privacy/notices modified | Medium | Approve merged wording |
| RB-08 | CI not yet verified on final tree | Workflow configured but not run in this phase | Medium | Run CI and review results |

## 14. Unresolved questions

1. Should Quran/QUL assets remain excluded indefinitely, or is rights-holder outreach expected to clear some assets later?
2. Should the app expose only a debug package until a production flavor and signing process are approved?
3. Should Android system backup include Quran notes, reading progress, and preferences, or should explicit exclusions be added?
4. Is JSON backup/restore the supported user-facing recovery path for pre-v18 databases?
5. Should CI require a signed release build before merge, or only before publication?
6. Which documentation files are intended to be published by Netlify?
7. Are third-party notice changes accurate for all currently bundled dependencies?
8. What is the minimum acceptable test set for release: unit tests only, or physical-device verification as well?

## 15. Owner approval summary

Owner approval is required before any next implementation or release step. Specifically, the owner must approve:
- Integration scope and change splitting
- Fail-closed Quran/QUL licensing posture
- Protected documentation merges
- Production application identity strategy
- Database upgrade and backup/recovery policy
- Privacy and backup posture
- CI as the release gate
- Final release candidate after all blockers are closed

No implementation, commit, merge, push, or release is authorized by this report.

STOP. Awaiting owner review. No implementation began. No Git mutations performed.
