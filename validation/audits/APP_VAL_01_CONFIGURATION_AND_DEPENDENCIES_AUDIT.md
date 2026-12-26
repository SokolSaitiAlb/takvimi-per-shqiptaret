# APP.VAL.01-C — Configuration & Dependencies Audit

Audit date: 2026-12-13
Repository: https://github.com/SokolSaitiAlb/takvimi-per-shqiptaret
Baseline main SHA: 793b1f0e915f3343add12b75a4f75b064a7d95fa

## Gradle configuration

- Gradle 9.3.1, JDK 21 (temurin/Android Studio JBR).
- Plugin management: google (filtered), mavenCentral, gradlePluginPortal.
- Dependency resolution: FAIL_ON_PROJECT_REPOS.
- secrets plugin configured for .env/.env.example.
- KSP for Room and Moshi codegen.

## Dependencies

Key dependencies (from app/build.gradle.kts):
- Compose BOM 2026.06.01, Material3.
- Room runtime + ktx + compiler (KSP).
- DataStore preferences.
- Media3 (exoplayer, session, common).
- MapLibre Android SDK.
- Retrofit, OkHttp, Moshi.
- Play Services Location.
- Kotlinx coroutines, serialization.
- Robolectric, JUnit, Compose UI test, Roborazzi.
- Firebase dependencies removed (permanently free build).
- googleapis NOT a production dependency.

## Potential issues

- F-CFG-01 (INFO): `compileSdk { version = release(36) { minorApiLevel = 1 } }` — uses release block syntax. Status: VERIFIED.
- F-CFG-02 (INFO): `isCrunchPngs = false` in release — disables PNG crunching (may increase size). Status: VERIFIED (intentional).
- F-CFG-03 (INFO): `abortOnError = false` for lint — lint errors don't fail build. Status: VERIFIED (intentional for CI).
- F-CFG-04 (LOW): `org.gradle.internal.repository.max.retries` not configured; transient network failures possible in CI. Mitigated by workflow design. Status: VERIFIED.
- F-CFG-05 (INFO): No product flavors; only build types. Status: VERIFIED.

## Network/security configuration

- INTERNET permission declared.
- Location permissions for Qibla/prayer.
- No Firebase cloud resources configured (firebase.json: firestore + storage rules only; no functions target).
- No analytics/telemetry dependencies.
- No ads or billing dependencies (removed per PR #30).

## Firebase/backend references

- Firebase dependencies removed from app/build.gradle.kts.
- firebase.json declares only firestore rules and storage rules.
- functions/ directory contains only compiled artifacts (lib/, node_modules/), gitignored; source removed.
- Firestore rules and storage rules present.

## Permissions audit

All 9 permissions justified by features (notifications, foreground service media, boot completed, exact alarm, vibrate, internet, location). No excessive permissions identified.

## Findings

- F-CFG-06 (INFO): All dependencies are from google() and mavenCentral(). No arbitrary mirrors. Status: VERIFIED.
- F-CFG-07 (INFO): No billing, ads, or analytics dependencies. Status: VERIFIED (permanently free).
- F-CFG-08 (LOW): `checkReleaseBuilds = false` — release lint checks skipped. Status: VERIFIED (intentional).

## Conclusion
Configuration is coherent and consistent with the permanently-free, local-first architecture. No dependency conflicts identified during build. No security misconfigurations found.
No changes made.
