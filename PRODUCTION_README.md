# Takvimi për Shqiptarët - Production Readiness Report 🚀

This document serves as the master blueprint for the Release 8.1 hardening, productionization, and Google Play Store rollout of Takvimi për Shqiptarët (`com.albkestrel.takvimi_per_shqiptaret`), targeting modern Android versions up to SDK 36.

## 1. Modern Android & Architecture Readiness
The app targets SDK 36:
- **Edge-to-Edge Compliance:** The app utilizes `enableEdgeToEdge()` and `WindowInsets` handling at the root `Scaffold`.
- **Background Scheduling:** Prayer scheduling and Ramadan alerts utilize `AlarmManager` with exact/inexact battery-optimized alarm strategies.
- **Notification Permissions:** Handled properly via runtime request targeting `POST_NOTIFICATIONS` on Android 13+.
- **Predictive Back Navigation:** Enabled across Jetpack Navigation Compose with type-safe `@Serializable` routing.
- **Alarm Permissions:** Uses `SCHEDULE_EXACT_ALARM` with runtime verification and graceful fallback.

## 2. Prayer Engine & Regional Profiles
- **Kosovo (XK):** Canonical calculation methodology strictly enforces:
  - Fajr: 18.0°
  - Isha: 16.5°
  - Asr: Hanafi juristic method (shadow factor 2.0)
- **Regional Profiles:** Full coverage for Kosovo (XK), Albania (AL), North Macedonia (MK), Montenegro (ME), Preševo Valley (RS), and Diaspora (DE/CH/AT/etc.) with canonical country code persistence.

## 3. Security & Backend Audit
- **Data Protection:** `AppDatabase` (Room) schema version 18 with schema export enabled and destructive migrations disabled.
- **Firestore Security Rules:** Zero-trust security boundary:
  - Client cannot forge active supporter privileges or entitlements.
  - Rate-limited, range-validated leaderboard submissions (capped scores, authenticated UID matching).
  - Public read with admin-controlled global milestones.
- **Google Play Billing:** Lifecycle-aware, deterministic subscription offer selection with preview fallbacks and graceful handling of missing Play Store services.

## 4. Location & Privacy
- **Dual Location Support:**
  - Automatic Location: GPS-based with fine/coarse location runtime permission flow.
  - Manual Location: Complete database of cities across all Albanian regions and diaspora.
- **Data Safety:** Zero third-party trackers, no sensitive personal data logging.

## 5. Mosque Dataset Integrity
- **Verified Datasets:** Real GeoJSON/OSM datasets for Kosovo, Albania, North Macedonia, Montenegro, and Preševo Valley.
- **Skopje (Shkup) Support:** 38 verified high-precision mosques with proximity search and dual-name matching.
- **Data Fidelity:** No fabricated/synthetic attributes; unverified attributes strictly remain null. Corrupted legacy databases (`mosques.db`, `mosques_tirana.db`) removed.

## 6. Build & Release Configuration
- **Version:** 8.1 (versionCode: 81)
- **R8 / Minification:** Hardened ProGuard rules preserving Room schemas, Serialization, Moshi, and Billing client contracts.
- **Release Signing:** Fail-closed release signing configuration requiring production keystore credentials.

