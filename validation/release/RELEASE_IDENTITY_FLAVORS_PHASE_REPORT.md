# Release Identity & Build Variants — Phase Report

**Date:** 2026-12-29  
**Base:** `main` at `4f4f863dde8c7ce405266228c2662a7f35163a55`  
**Working branch:** `release/app-id-product-flavors`  
**Scope:** Android application identity separation and CI variant selection.

## 1. Baseline audit

- `app/build.gradle.kts` had `applicationId = com.aistudio.takvimi.kwtp` in `defaultConfig`.
- Android namespace is `com.example`; Kotlin sources and relative manifest component names use that namespace. It remains unchanged.
- Existing build types are `debug`, `release`, `beta` and `internal`. Beta/internal suffixes are retained.
- The single app manifest has no `package` attribute. Launcher activity is relative to the Gradle namespace.
- Existing release signing remains fail-closed when `KEYSTORE_PATH` is explicitly supplied and unsigned when CI has no signing credentials.
- Existing workflow used aggregate `lintDebug`, `testDebugUnitTest`, `assembleDebug` and `bundleRelease` tasks. These are no longer sufficiently explicit once multiple product flavors exist.

## 2. Owner-approved identity mapping

| Variant | Application ID | Purpose |
|---|---|---|
| `devDebug` | `com.aistudio.takvimi.kwtp` | Local development, Android Studio, Pixel 8a, development CI |
| `playRelease` | `com.albkestrel.takvimi_per_shqiptaret` | Existing Google Play listing, Closed Testing, production AAB |

The production Application ID is set to the exact identifier supplied and confirmed by the project owner for the existing Play listing.

## 3. Changes on this branch

1. Added `distribution` flavor dimension.
2. Added `dev` flavor with the existing development Application ID.
3. Added `play` flavor with the existing Google Play Application ID.
4. Kept `namespace = com.example` unchanged.
5. Kept existing signing configuration and build types unchanged.
6. Updated GitHub Actions to lint and test `devDebug` and `playRelease`, build the `devDebug` APK, and build only the `playRelease` AAB.
7. Updated JUnit report collection to include both selected variants.

## 4. Validation status

- Repository source/configuration audit: **PASS**.
- Gradle and CI edits committed to the isolated feature branch: **DONE**.
- Local Gradle execution in this environment: **NOT AVAILABLE**.
- GitHub Actions validation: **PENDING PR CI**.
- APK/AAB package metadata inspection: **PENDING CI artifact/build evidence**.
- Upload certificate fingerprint and signed Play AAB: **NOT VERIFIED**; deliberately outside this change.
- Pixel 8a installation/side-by-side verification: **PENDING**.

## 5. Safety boundaries

- No change to `main`.
- No signing key, password, keystore, or GitHub secret was read or modified.
- No Play upload, publishing, rollout, or production deployment was performed.
- No app data was cleared and no existing install was uninstalled.
- This change does not authorize merging or publishing before CI and package identity evidence are reviewed.

## 6. Acceptance criteria

- `devDebug` builds with `com.aistudio.takvimi.kwtp`.
- `playRelease` builds with `com.albkestrel.takvimi_per_shqiptaret`.
- Both selected variant unit-test and lint tasks pass.
- CI produces a development APK and an unsigned Play Release AAB.
- The Play Release AAB package identity is independently inspected before it is considered suitable for upload.
- Signing certificate identity is verified separately against the existing Play upload key before any signed upload is attempted.
