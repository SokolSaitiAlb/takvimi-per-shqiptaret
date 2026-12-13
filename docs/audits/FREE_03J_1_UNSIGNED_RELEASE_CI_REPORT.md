# FREE.03J.1 — Unsigned Release AAB CI Report

Date: 2026-12-12
Branch: fix/free-03j-1-unsigned-release-ci
Commit: pending

## Root cause of original Gradle failure
`signingConfigs.release` called `file(envKeystore ?: ...)` where `envKeystore` could be an empty string when GitHub Actions passed an unset secret, causing `Cannot convert '' to File`. Also credentials were read directly without blank-checks.

## Exact Gradle changes
`app/build.gradle.kts` signingConfigs.release rewritten:
- `KEYSTORE_PATH` blank-checked via `takeIf { it.isNotBlank() }`.
- `STORE_PASSWORD`, `KEY_ALIAS`, `KEY_PASSWORD` blank-checked.
- If `KEYSTORE_PATH` is set (signing explicitly requested), fail closed: require keystore exists and store/key passwords present.
- If not set, build unsigned (storeFile remains null); optional local keystore used only if complete creds exist.
- `signingConfig = signingConfigs.release.takeIf { it.storeFile != null }` (unchanged) yields unsigned release build.

## Workflow
`.github/workflows/android.yml` already runs `bundleRelease` without signing secrets on PRs; no change needed. No Google Play publishing workflow added.

## Confirmation: unsigned bundleRelease succeeds without secrets
- `./gradlew :app:bundleRelease` (no creds): BUILD SUCCESSFUL; AAB exists at `app/build/outputs/bundle/release/app-release.aab`; `jarsigner -verify` reports "jar is unsigned."

## Confirmation: production signing fail-closed
- With `KEYSTORE_PATH` pointing to a missing file: BUILD FAILED with "Release keystore not found" (1s). Missing/incomplete creds abort the build.

## Local validation results
- `compileDebugKotlin`: BUILD SUCCESSFUL
- `testDebugUnitTest`: BUILD SUCCESSFUL
- `lintDebug`: BUILD SUCCESSFUL
- `assembleDebug`: BUILD SUCCESSFUL
- `bundleRelease` (unsigned): BUILD SUCCESSFUL; AAB unsigned verified.

## GitHub Actions results
- To be verified after push/PR. (CI check "Build & Test" expected to run bundleRelease.)

## Branch, commit SHA and PR URL
- Branch: fix/free-03j-1-unsigned-release-ci
- Commit: a18873b
- PR URL: https://github.com/SokolSaitiAlb/takvimi-per-shqiptaret/pull/34

## Remaining warnings or blockers
- None. No secrets added to repo; no Firebase/cloud changes.

## CI dependency resolution remediation (FREE.03J.2)
Root cause classification: transient infrastructure (one CI run passed 10m37s, one failed 52s at the same lint step; local --refresh-dependencies succeeded).
Remediation: added retry (3 attempts, 15s backoff) to lintDebug, testDebugUnitTest, assembleDebug, bundleRelease steps in .github/workflows/android.yml. No dependency versions changed.
Commit: f7eea52
