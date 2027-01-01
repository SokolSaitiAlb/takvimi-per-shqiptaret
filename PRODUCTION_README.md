# Takvimi për Shqiptarët - Production Readiness Report

Last updated: 2027-01-01
Audited branch/SHA: integration/git-local-integration-04 @ 109fb6958f6827f2a1cebf4eddd593b68cb372e4 (read-only Phase 01 audit; Phase 02 reconciliation commits may be newer)
Source: actual checked-out `integration/git-local-integration-04` branch.

## 1. Application Identity (verified)

- applicationId: `com.aistudio.takvimi.kwtp`
- namespace: `com.example`
- versionName: `1.0`
- versionCode: `1`
- minSdk: `26`
- targetSdk: `36`
- compileSdk: `36` (release 36, minorApiLevel 1)
- Room database version: `23` (AppDatabase.kt); exported schemas 18-23 in `app/schemas/`; explicit migrations 18→19→20→21→22→23; pre-v18 databases fail closed (`UnsupportedDatabaseVersionException`)
- Manifest: single `app/src/main/AndroidManifest.xml`, no package attribute (namespace set in Gradle)
- Launcher activity: `.MainActivity` (com.example.MainActivity), MAIN/LAUNCHER
- allowBackup: `true` (manifest line 23)
- Backup rules: `app/src/main/res/xml/backup_rules.xml` and `data_extraction_rules.xml` use include-only rules covering the Room database `takvimi_app_database` (DataStore preferences are not included in backup).

Note: The intended Play package ID is reportedly `com.albkestrel.takvimi_per_shqiptaret`, but Gradle currently uses `com.aistudio.takvimi.kwtp`. This discrepancy is documented but NOT changed (requires owner verification of actual Play Console application identity).

## 2. Architecture

- Single Gradle module `:app`. No multi-module separation.
- Jetpack Compose, Material3, Room, DataStore, Media3, MapLibre.
- Permanently free, open source, local-first. No billing, ads, analytics, or telemetry.
- No Firebase cloud functions; firebase.json declares only firestore rules and storage rules.
- `functions/` contains only compiled artifacts (gitignored); source removed.

## 3. Prayer Engine & Regional Profiles

- CanonicalPrayerCalculator with regional profiles (Kosovo, Albania, North Macedonia, Montenegro, Presevo Valley, Diaspora).
- Kosovo (XK): Fajr 18.0°, Isha 16.5°, Asr Hanafi (shadow factor 2.0).
- Prayer times use Albanian names: Sabahu, Dreka, Ikindia, Akshami, Jacia.

## 4. Security & Backend

- Room schema version 23, schema export enabled, destructive migrations disabled (destructive fallback retained only on downgrade).
- Firestore/Storage rules present but Android client does not use Firebase (dependencies removed per PR #30).
- No billing, subscription, purchase-token, or premium-entitlement system.
- App is free to use; no in-app purchases, subscriptions, or paid feature gates.

## 5. Build & Release Configuration

- R8/ProGuard: minify + shrink enabled in release.
- Release signing: fail-closed when KEYSTORE_PATH is explicitly set; unsigned AAB produced otherwise.
- CI (GitHub Actions): produces unsigned Release AAB via `bundleRelease`. No signing secrets in PR workflows. No private keystore committed.
- Verified: unsigned AAB exists and jarsigner reports "jar is unsigned."
- Signed production AAB: NOT verified (no signing certificate checked). Requires separate owner-authorized signing process.

## 6. CI Status

- Latest main CI run: 49623324187 — SUCCESS (8m45s), 2026-12-15.
- Unit tests, lint, and debug APK build pass on main.
- Unsigned Release AAB builds successfully in CI.

## 7. Privacy & Backup

- `android:allowBackup="true"` in manifest.
- Backup rules (`backup_rules.xml`, `data_extraction_rules.xml`) use include-only rules covering the Room database `takvimi_app_database`; DataStore preferences are excluded from Android backup.
- JSON backup/restore implemented (PR #20) for Quran bookmarks, favorites, notes, dhikr sessions, prayer progress, fasting logs.
- Privacy policy: local-first; no third-party trackers; no sensitive personal data logging.
- Note: Android Auto-backup and data-extraction rules need concrete exclusions for production (privacy consolidation pending — PR #19/#37).

## 8. Licensing

- All QUL Quran resources: UNCONFIRMED — NOT CLEARED FOR REDISTRIBUTION.
- Noor International confirmed as rights holder for Saheeh International (approval pending via Developer Services portal).
- KFGQPC procedural guidance only (not a license).
- Quran Foundation confirmed NOT rights holder for individual audio recordings.
- Production/Public Release BLOCKED until written permissions obtained or verified replacements identified.
- Closed Testing may continue with existing assets preserved (owner decision 2026-12-13).

## 9. Validation Status

- Automated: compileDebugKotlin, testDebugUnitTest, lintDebug, assembleDebug — all PASS on main.
- Physical device (Pixel 8a): partial validation performed (Community Hub, About Us, Quran Learning navigation, 18 lessons).
- Android Auto: BLOCKED (no DHU host available; licensing unconfirmed).
- Instrumentation tests: BLOCKED (device OOM).

## 10. Release Readiness

- Debug build: PASS.
- Release (unsigned AAB): PASS (CI produces unsigned AAB).
- Signed release AAB: NOT verified.
- Google Play-ready AAB: NOT available (signing + licensing blockers).
- Overall: NOT ready for production release. Release blockers: QUL licensing, privacy/backup policy, release signing.
