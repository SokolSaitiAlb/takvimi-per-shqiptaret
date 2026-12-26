# APP.VAL.01-B — Project Structure Audit

Audit date: 2026-12-13
Repository: https://github.com/SokolSaitiAlb/takvimi-per-shqiptaret
Baseline main SHA: 793b1f0e915f3343add12b75a4f75b064a7d95fa

## Gradle structure

- Single module: `:app` (settings.gradle.kts includes only `:app`).
- Top-level `data/` directory contains raw data files (mosques, cities), not a Gradle module.
- Gradle 9.3.1, JDK 21 (Android Studio JBR).

## Source sets

- `app/src/main/` — main source (Java/Kotlin + resources + assets).
- `app/src/test/` — unit tests (Robolectric-based).
- `app/src/main/assets/` — bundled data (Quran, datasets, events, etc.).
- No androidTest source set with instrumented tests found (connectedDebugAndroidTest not configured).

## AndroidManifest

- Single manifest at `app/src/main/AndroidManifest.xml`.
- 9 permissions declared: POST_NOTIFICATIONS, FOREGROUND_SERVICE, FOREGROUND_SERVICE_MEDIA_PLAYBACK, RECEIVE_BOOT_COMPLETED, SCHEDULE_EXACT_ALARM, VIBRATE, INTERNET, ACCESS_FINE_LOCATION, ACCESS_COARSE_LOCATION.
- Components: MainActivity (launcher), NotificationPublisherReceiver (BOOT_COMPLETED), 6 prayer widgets, QuranAudioService (media playback).

## Build types

- release: minify + shrink, ProGuard, signingConfig = release (if storeFile != null, else unsigned).
- beta: initWith release, applicationIdSuffix ".beta".
- internal: initWith debug, applicationIdSuffix ".internal", versionNameSuffix "-internal".
- debug: default.

No product flavors.

## Source structure

- `com.example` namespace root.
- Subpackages: data (models, repositories, preferences, notifications, database, hijri), engine (prayer, moon phase), ui (screens, components, viewmodels, theme), learning, widgets, shortcuts, tiles.
- Assets: qul/, Quran/, datasets/, islamic_content/, library/, Events/, etc.

## Findings

- F-STR-01 (INFO): Single-module project; all code in `:app`. No multi-module separation. Status: VERIFIED (not a defect, but limits scalability).
- F-STR-02 (INFO): No instrumented test source set configured. Physical device testing relies on manual ADB. Status: VERIFIED.
- F-STR-03 (INFO): `data/` directory at repo root is not a Gradle module; contains raw JSON data files. Status: VERIFIED.
- F-STR-04 (LOW): 9 permissions declared; location permissions (FINE/COARSE) used for Qibla/prayer. Status: VERIFIED.

## Conclusion
Project structure is coherent and functional. Single-module Android app with standard Gradle setup. No structural defects identified. No changes made.
