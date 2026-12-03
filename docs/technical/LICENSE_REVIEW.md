# License Review & Compliance Audit

**Project:** Takvimi për Shqiptarët  
**Phase:** P3 — Independent Prayer Engine, Asset Provenance & Licensing Audit  
**Status:** AUDITED & VERIFIED  

---

## 1. Executive Summary

This document establishes the official license audit for the "Takvimi për Shqiptarët" application. In accordance with strict software provenance standards, every dependency, bundled dataset, vector drawable, raster graphic, audio asset, and external code path has been inventoried and evaluated for commercial mobile distribution rights, modification rights, attribution requirements, and compatibility.

### Key Audit Findings:
1. **Core Prayer Engine Independence:**
   - The application relies on on-device mathematical calculations using the Jean Meeus solar ephemeris algorithms via the open-source Apache 2.0 licensed `adhan-java` library.
   - The engine does not rely on scraped or institutional proprietary prayer timetables as its runtime source of truth.
2. **Third-Party Open Source Libraries:**
   - All Gradle dependencies are permissively licensed under Apache 2.0 or BSD-2-Clause.
   - No Copyleft (GPL / AGPL / LGPL without dynamic linking exceptions) libraries exist in the production runtime path.
3. **Geographic Datasets:**
   - Mosque points of interest and geographic references are derived from OpenStreetMap data, governed by the Open Database License (ODbL) 1.0. Attribution is formally provided in `THIRD_PARTY_NOTICES.md` and in-app settings.
4. **Media and Audio Asset Quarantine:**
   - Bundled audio file `Rabeh Ibn Darah Al Jazairi - Adan Al Jazaer.mp3` has been flagged as `UNVERIFIED_LEGACY_ASSET` due to lack of a written open-source license grant, and quarantined from production deployment.
   - Vector drawables and illustrations are original project assets created specifically for this application under project copyright.

---

## 2. Dependency Audit Inventory

| Maven Coordinate / Dependency | Declared License | Redistribution | Modification | Attribution Required | Audit Verdict |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `com.batoulapps.adhan:adhan:1.2.1` | Apache 2.0 | Allowed | Allowed | Yes (Notice included) | **VERIFIED - APPROVED** |
| `org.maplibre.gl:android-sdk:13.3.1` | BSD-2-Clause | Allowed | Allowed | Yes (Notice included) | **VERIFIED - APPROVED** |
| `org.jetbrains.kotlin:kotlin-stdlib:2.2.10` | Apache 2.0 | Allowed | Allowed | Yes | **VERIFIED - APPROVED** |
| `org.jetbrains.kotlinx:kotlinx-coroutines-*` | Apache 2.0 | Allowed | Allowed | Yes | **VERIFIED - APPROVED** |
| `org.jetbrains.kotlinx:kotlinx-serialization-json:1.7.3` | Apache 2.0 | Allowed | Allowed | Yes | **VERIFIED - APPROVED** |
| `androidx.compose.*` (BOM 2026.06.01) | Apache 2.0 | Allowed | Allowed | Yes | **VERIFIED - APPROVED** |
| `androidx.core:core-ktx:1.18.0` | Apache 2.0 | Allowed | Allowed | Yes | **VERIFIED - APPROVED** |
| `androidx.room:*` (2.8.4) | Apache 2.0 | Allowed | Allowed | Yes | **VERIFIED - APPROVED** |
| `androidx.datastore:*` (1.2.1) | Apache 2.0 | Allowed | Allowed | Yes | **VERIFIED - APPROVED** |
| `androidx.work:work-runtime-ktx:2.9.1` | Apache 2.0 | Allowed | Allowed | Yes | **VERIFIED - APPROVED** |
| `io.coil-kt:coil-compose:2.7.0` | Apache 2.0 | Allowed | Allowed | Yes | **VERIFIED - APPROVED** |
| `com.squareup.retrofit2:*` (2.12.0) | Apache 2.0 | Allowed | Allowed | Yes | **VERIFIED - APPROVED** |
| `com.squareup.okhttp3:*` (4.10.0) | Apache 2.0 | Allowed | Allowed | Yes | **VERIFIED - APPROVED** |
| `com.squareup.moshi:*` (1.15.2) | Apache 2.0 | Allowed | Allowed | Yes | **VERIFIED - APPROVED** |
| `com.google.android.gms:play-services-location:21.3.0` | Google Play SDK Terms | Allowed (store) | Restricted | Yes | **VERIFIED - APPROVED** |
| `com.android.billingclient:billing-ktx:9.1.0` | Google Play SDK Terms | Allowed (store) | Restricted | Yes | **VERIFIED - APPROVED** |
| `com.google.firebase:*` (BOM 34.17.0) | Apache 2.0 / Google Terms | Allowed | Restricted | Yes | **VERIFIED - APPROVED** |

---

## 3. License Compatibility Matrix

* **Mobile App Distribution (APK / AAB):** Compatible. All licenses allow binary distribution with required notices.
* **No Viral Licensing:** Apache 2.0 and BSD-2-Clause do not require the application's proprietary Kotlin source code to be published under a copyleft license.
* **Attribution Obligations:** Fully satisfied by `THIRD_PARTY_NOTICES.md` bundled within the distribution package and exposed via the application settings screen.

---

## 4. Policy for Future Dependencies

1. Any new library added to `gradle/libs.versions.toml` must be evaluated against this policy.
2. GPL, AGPL, or CC-BY-NC (Non-Commercial) licensed libraries are strictly prohibited from inclusion in release builds.
3. Every new asset or dataset must be registered in `docs/DATA_PROVENANCE.md` or `docs/ASSET_PROVENANCE.md` before merging.
