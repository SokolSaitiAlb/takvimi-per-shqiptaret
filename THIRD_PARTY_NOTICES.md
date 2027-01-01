# Third-Party Notices & Open-Source Licenses

Takvimi për Shqiptarët incorporates or depends on the third-party open-source software libraries, frameworks, and datasets listed below. This document provides formal attribution and license notices as required by their respective licenses.

---

## 1. Astronomical Calculation Engine

### Adhan Java (com.batoulapps.adhan:adhan:1.2.1)
* **Author / Copyright**: Copyright © 2015-2023 Batoul Apps (https://github.com/batoulapps/adhan-java)
* **License**: Apache License, Version 2.0
* **Coordinates**: `com.batoulapps.adhan:adhan:1.2.1`
* **Role**: Provides underlying Jean Meeus astronomical calculations (solar declination, equation of time, solar altitude, twilight angles) executed on-device for deterministic prayer-time evaluation.
* **License Notice**:
```
Licensed under the Apache License, Version 2.0 (the "License");
you may not use this file except in compliance with the License.
You may obtain a copy of the License at

    http://www.apache.org/licenses/LICENSE-2.0

Unless required by applicable law or agreed to in writing, software
distributed under the License is distributed on an "AS IS" BASIS,
WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
See the License for the specific language governing permissions and
limitations under the License.
```

---

## 2. Geospatial & Map Infrastructure

### MapLibre Native for Android (org.maplibre.gl:android-sdk:13.3.1)
* **Author / Copyright**: Copyright © 2021-2024 MapLibre contributors, Mapbox
* **License**: BSD 2-Clause "Simplified" License
* **Coordinates**: `org.maplibre.gl:android-sdk:13.3.1`
* **Role**: Vector map rendering for Qibla compass and mosque locator.
* **License Notice**:
```
Redistribution and use in source and binary forms, with or without modification,
are permitted provided that the following conditions are met:

1. Redistributions of source code must retain the above copyright notice, this
   list of conditions and the following disclaimer.

2. Redistributions in binary form must reproduce the above copyright notice,
   this list of conditions and the following disclaimer in the documentation
   and/or other materials provided with the distribution.

THIS SOFTWARE IS PROVIDED BY THE COPYRIGHT HOLDERS AND CONTRIBUTORS "AS IS" AND
ANY EXPRESS OR IMPLIED WARRANTIES, INCLUDING, BUT NOT LIMITED TO, THE IMPLIED
WARRANTIES OF MERCHANTABILITY AND FITNESS FOR A PARTICULAR PURPOSE ARE DISCLAIMED.
IN NO EVENT SHALL THE COPYRIGHT OWNER OR CONTRIBUTORS BE LIABLE FOR ANY DIRECT,
INDIRECT, INCIDENTAL, SPECIAL, EXEMPLARY, OR CONSEQUENTIAL DAMAGES (INCLUDING,
BUT NOT LIMITED TO, PROCUREMENT OF SUBSTITUTE GOODS OR SERVICES; LOSS OF USE,
DATA, OR PROFITS; OR BUSINESS INTERRUPTION) HOWEVER CAUSED AND ON ANY THEORY OF
LIABILITY, WHETHER IN CONTRACT, STRICT LIABILITY, OR TORT (INCLUDING NEGLIGENCE
OR OTHERWISE) ARISING IN ANY WAY OUT OF THE USE OF THIS SOFTWARE, EVEN IF ADVISED
OF THE POSSIBILITY OF SUCH DAMAGE.
```

### OpenStreetMap Geographic Data
* **Source**: OpenStreetMap Foundation (https://www.openstreetmap.org)
* **License**: Open Database License (ODbL) 1.0 (https://opendatacommons.org/licenses/odbl/)
* **Attribution**: © OpenStreetMap contributors
* **Role**: Geographic place names, mosque coordinates, and halal facility point-of-interest datasets.

---

## 3. Kotlin, AndroidX & Jetpack Libraries

### Kotlin Standard Library & Coroutines
* **Author / Copyright**: Copyright © 2010-2025 JetBrains s.r.o. and Kotlin Programming Language contributors
* **Libraries**:
  - `org.jetbrains.kotlin:kotlin-stdlib:2.2.10`
  - `org.jetbrains.kotlinx:kotlinx-coroutines-core:1.10.2`
  - `org.jetbrains.kotlinx:kotlinx-coroutines-android:1.10.2`
  - `org.jetbrains.kotlinx:kotlinx-serialization-json:1.7.3`
* **License**: Apache License, Version 2.0

### AndroidX & Jetpack Compose Framework
* **Author / Copyright**: Copyright © 2018-2025 The Android Open Source Project (Google LLC)
* **Libraries**:
  - `androidx.core:core-ktx:1.18.0`
  - `androidx.activity:activity-compose:1.10.1`
  - `androidx.compose.ui:*`, `androidx.compose.material3:*` (BOM 2026.06.01)
  - `androidx.lifecycle:lifecycle-runtime-compose:2.8.7`
  - `androidx.lifecycle:lifecycle-viewmodel-compose:2.8.7`
  - `androidx.navigation:navigation-compose:2.8.9`
  - `androidx.room:room-runtime:2.8.4` & `room-ktx:2.8.4`
  - `androidx.datastore:datastore-preferences:1.2.1`
  - `androidx.work:work-runtime-ktx:2.9.1`
* **License**: Apache License, Version 2.0

### Coil Compose (io.coil-kt:coil-compose:2.7.0)
* **Author / Copyright**: Copyright © 2024 Coil Contributors
* **License**: Apache License, Version 2.0
* **Coordinates**: `io.coil-kt:coil-compose:2.7.0`
* **Role**: Asynchronous image loading and caching in Compose.

### Square Retrofit, OkHttp & Moshi
* **Author / Copyright**: Copyright © Square, Inc.
* **Libraries**:
  - `com.squareup.retrofit2:retrofit:2.12.0`
  - `com.squareup.retrofit2:converter-moshi:2.12.0`
  - `com.squareup.okhttp3:okhttp:4.10.0`
  - `com.squareup.okhttp3:logging-interceptor:4.10.0`
  - `com.squareup.moshi:moshi-kotlin:1.15.2`
* **License**: Apache License, Version 2.0

---

## 4. Google Play Services and Server-Side Integrations

* **Google Play Services Location**: `com.google.android.gms:play-services-location:21.3.0` — included in the Android application module for location-related functionality.
* **Firebase Admin SDK**: `firebase-admin ^12.0.0` — used only by the separate Node.js server-side Functions source under `functions/`; it is not an Android application dependency.
* **Firebase Cloud Functions SDK**: `firebase-functions ^5.0.0` — used only by the separate Node.js server-side Functions source under `functions/`; it is not an Android application dependency.
* **Google APIs client**: `googleapis ^140.0.0` — used by the server-side Functions source for Google Play Developer API integration.
* **Deployment note**: the presence of server-side source and dependencies in this repository does not establish that a Firebase project is configured or that those functions are deployed. The current Android app module does not include Firebase Android SDK dependencies.

## 5. Audit Compliance Statement

All open-source dependencies have been verified for license compatibility with mobile application distribution. No copyleft GPL/AGPL dependencies are linked into the application binary.

---

## 6. Quranic Universal Library (QUL) & Legacy Quran Resources

**Source:** Quranic Universal Library (QUL) — https://qul.tarteel.ai — plus legacy local Quran assets formerly under `app/src/main/assets/Quran/`.
**Status:** **NOT CLEARED FOR REDISTRIBUTION — excluded from APK/AAB packaging.**
**Packaging decision:** All 29 Quran/QUL asset files (23 QUL files and 6 legacy Quran files) are excluded from the Android application package. Recoverable byte-identical source copies are preserved outside packaged assets at `docs/licensing/quarantine/quran-assets/`, with SHA-256, size, provenance, evidence references, conditions, and attribution metadata recorded in `app/src/main/assets/licensing/quran_resource_clearance_registry.json`. Runtime loaders fail closed for every unregistered or non-cleared resource.

**Resource groups excluded from the package:**
- QUL metadata (ayah, hizb, juz, rub, sajda, surah names)
- Uthmani word-by-word and QPC V2 glyph word-by-word script data
- KFGQPC V4 Mushaf layout database
- Hasan Efendi Nahi, Sherif Ahmeti, generic Albanian, Ruwwad Center Albanian, and Saheeh International translations
- Tafsir As-Saadi (Albanian)
- As-Sudais, Al-Husary, and Al-Afasy recitation metadata/segments
- Legacy local Quran assets (surah metadata, details, inline-footnotes translation, tafsir, asbab, word-by-word sample)

**License evidence status:** The 2026-12-13 audits record every QUL resource group as `UNCONFIRMED - NOT CLEARED FOR REDISTRIBUTION` / `HOLD_PENDING_EVIDENCE`; 0 resources are approved. No written permission or resource-specific license covering mobile application inclusion, Google Play distribution, offline bundling, modification, or commercial use is documented in the repository. The QUL repository MIT license covers QUL Rails CMS source code only, not datasets. Evidence: `validation/audits/QUL_LICENSE_STATUS.md`, `validation/audits/QUL_LIC_10_LICENSING_DECISION_MATRIX.md`, `validation/audits/QUL_LIC_10_DISTRIBUTION_BLOCKERS.md`.

**Owner declaration:** `OWNER.DECISION.RELIGIOUS.QUL.01` (2026-12-26, `docs/decisions/OWNER_DECISION_RELIGIOUS_QUL_01.md`) is an owner-provided policy declaration only. It is not independent resource-specific license evidence and does not clear any resource. Technical distribution gating remains fail closed until written permission or a verified replacement is documented and the registry record is explicitly marked `CLEARED` / `ALLOWED_IN_PACKAGE`.

**Attribution (evidence-backed, not a license):** Only Saheeh International has verified rights-holder and attribution requirements:
- **Rights holder:** Noor International / Noor Al-Kitab & Partner.
- **Required attribution:** `"Translation of the meanings of the Holy Quran: Noor International."`
- **Required copyright notice:** `"Copyright c Noor Al-Kitab & Partner for Educational and Pedagogical Consulting (Noor International). All rights reserved."`
- **Authorization status:** NOT AUTHORIZED. The existing QUL/QuranEnc copy is not authorized; use requires approval through the Noor International Developer Services portal and direct acquisition from Noor International. Attribution is not a license and does not clear redistribution.
- **Evidence:** `validation/audits/QUL_TRANSPARENCY_01_ATTRIBUTION_REGISTER.md`, `validation/audits/QUL_LIC_09_NOOR_INTERNATIONAL_FOLLOWUP.md`, `docs/licensing/communications/10-noor-international-saheeh-2026-12-11.md`, `validation/audits/QUL_LIC_10_LICENSING_DECISION_MATRIX.md`.

**Other resources:** Attribution requirements for all other QUL/legacy Quran resources are unknown or unverified; no attribution text is fabricated. KFGQPC correspondence for layout/script/fonts is procedural guidance only and is not authorization. Quran Foundation is not the rights holder for audio recordings.

**Provenance note (PROVENANCE_UNRESOLVED):** Legacy `Quran/al-hasan-efendi-inline-footnotes Kurani.json` (SHA-256 `69A2F051D508428B78D362B785FEBA62329FAAD73E3A31B7A4931BF77CCC1677`) is byte-identical to QUL `qul/translation/hasan-efendi-nahi/al-hasan-efendi-inline-footnotes.json` (same hash). The filename/provenance discrepancy with historical references to "Sherif Ahmeti / Feti Mehdiu" remains unresolved; the filename alone does not establish authorship, licensing, or redistribution rights. No authorship or rights claim is made.

**Historical context:** This section previously stated that QUL resources were "owner-confirmed permitted for use and redistribution" and that the 2026-12-26 owner decision "supersedes" the historical `UNCONFIRMED` audit for release-gating. That claim was not backed by independent resource-specific license evidence and is corrected here. Historical audit findings remain preserved as records in `validation/audits/QUL_LICENSE_STATUS.md` and `validation/audits/QUL_LIC_10_*.md`; they remain `NOT CLEARED` for distribution.
