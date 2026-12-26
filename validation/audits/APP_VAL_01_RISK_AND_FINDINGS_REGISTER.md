# APP.VAL.01-F — Risk & Findings Register

Audit date: 2026-12-13
Repository: https://github.com/SokolSaitiAlb/takvimi-per-shqiptaret
Baseline main SHA: 793b1f0e915f3343add12b75a4f75b064a7d95fa

## Findings

| ID | Severity | File/Path | Description | Impact | Recommendation | Status |
|---|---|---|---|---|---|---|
| F-ID-01 | MEDIUM | app/build.gradle.kts:15 | applicationId `com.aistudio.takvimi.kwtp` differs from expected `com.albkestrel.takvimi_per_shqiptaret` | Store listing / deep-link consistency | Owner decision on application ID | OPEN |
| F-ID-02 | INFO | app/build.gradle.kts:11 | namespace `com.example` differs from applicationId | Common pattern; not a defect | None | VERIFIED |
| F-ID-03 | INFO | AndroidManifest.xml | Single launcher activity; no deep-link entry points | Limited deep-linking capability | None required | VERIFIED |
| F-ID-04 | LOW | app/build.gradle.kts:18-19 | versionCode=1, versionName="1.0" | Initial release versioning | Increment before release | VERIFIED |
| F-STR-01 | INFO | settings.gradle.kts | Single module `:app` | Limits scalability | Consider modularization later | VERIFIED |
| F-STR-02 | INFO | app/src/ | No instrumented test source set | Physical device testing is manual | Add instrumentation tests if needed | VERIFIED |
| F-STR-03 | INFO | data/ | Top-level data/ not a Gradle module | Data files stored outside app module | None required | VERIFIED |
| F-STR-04 | LOW | AndroidManifest.xml | 9 permissions declared | Location permissions for Qibla/prayer | Review if needed | VERIFIED |
| F-CFG-01 | INFO | app/build.gradle.kts | compileSdk release(36) with minorApiLevel=1 | Uses preview SDK syntax | None | VERIFIED |
| F-CFG-02 | INFO | app/build.gradle.kts | isCrunchPngs=false in release | Larger APK size | Intentional | VERIFIED |
| F-CFG-03 | INFO | app/build.gradle.kts | abortOnError=false for lint | Lint errors don't fail build | Intentional for CI | VERIFIED |
| F-CFG-04 | LOW | .github/workflows/android.yml | No retry for transient network failures (removed in PR #34) | Potential CI flakiness | Monitor | VERIFIED |
| F-CFG-05 | INFO | app/build.gradle.kts | No product flavors | Only build types | None required | VERIFIED |
| F-CFG-06 | INFO | app/build.gradle.kts | Dependencies from google() and mavenCentral() only | No arbitrary mirrors | None | VERIFIED |
| F-CFG-07 | INFO | app/build.gradle.kts | No billing, ads, or analytics dependencies | Permanently free | None | VERIFIED |
| F-CFG-08 | LOW | app/build.gradle.kts | checkReleaseBuilds=false | Release lint skipped | Intentional | VERIFIED |
| F-BLD-01 | INFO | — | All 4 Gradle commands pass on main HEAD | Build integrity intact | None | VERIFIED |
| F-BLD-02 | INFO | — | No test failures | Test integrity intact | None | VERIFIED |
| F-BLD-03 | LOW | — | Instrumentation tests not executed | Physical device testing manual | Run when device available | NOT_TESTED |
| F-BLD-04 | INFO | — | Configuration cache stored | Build performance | None | VERIFIED |
| F-BEH-01 | INFO | MainActivity.kt | Compose Navigation with type-safe routes | Coherent navigation | None | VERIFIED |
| F-BEH-02 | INFO | Prayer engine | Regional profiles with Kosovo defaults | Correct prayer times | None | VERIFIED |
| F-BEH-03 | MEDIUM | Quran module | Quran content licensing unconfirmed | Release blocker | Resolve QUL licensing | OPEN |
| F-BEH-04 | LOW | Backup/restore | Backup scope not full database | User expectations | Document scope | VERIFIED |
| F-BEH-05 | INFO | Community navigation | Restored and validated on Pixel 8a (PR #36) | Navigation works | None | VERIFIED |

## Summary
- Total findings: 25
- CRITICAL: 0
- HIGH: 0
- MEDIUM: 2 (F-ID-01 application ID mismatch, F-BEH-03 Quran licensing)
- LOW: 6
- INFO: 17
- OPEN: 2 (F-ID-01, F-BEH-03)
- VERIFIED: 22
- NOT_TESTED: 1 (F-BLD-03)

No code or configuration changes made. No secrets exposed.
