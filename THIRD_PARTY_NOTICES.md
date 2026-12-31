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

## 6. Quranic Universal Library (QUL) Resources

**Source:** Quranic Universal Library (QUL) — https://qul.tarteel.ai
**Owner decision:** OWNER.DECISION.RELIGIOUS.QUL.01 (2026-12-26)
**Status:** Owner-confirmed permitted for use and redistribution, subject to attribution.

The application incorporates Quranic content resources sourced from QUL, including:

- Uthmani Arabic Quran text (word-by-word)
- Quran metadata (surah names, ayah, juz, hizb, rub, sajda)
- Word morphology and root data
- Quranic audio recitation segments
- Albanian translations (Hasan Efendi Nahi, Sherif Ahmeti, and other sources)

**Provenance note (PROVENANCE_UNRESOLVED):** The asset-loading path references `Quran/al-hasan-efendi-inline-footnotes Kurani.json` (Hasan Efendi Nahi), while historical documentation references "Sherif Ahmeti / Feti Mehdiu." This discrepancy remains unresolved. The asset filename alone does not establish definitive authorship, licensing, or redistribution rights. The source must not be presented as independently verified until provenance evidence is obtained.

**Attribution requirement:** QUL resources must be attributed at the relevant point of use in the application and in this document. Specific attribution text for each resource must be established from the actual resource inventory and license evidence.

**Important:** The owner's confirmation of QUL use permission is an owner-provided declaration, not an independent legal audit. Resource-specific license verification has not been performed. The owner's declaration covers intended use, not individual resource verification.

**Saheeh International (English translation):** Rights holder is Noor International. Attribution strings are known but redistribution permission has not yet been obtained. Status remains HOLD_PENDING_EVIDENCE for this specific resource.

**QUL licensing status:** Owner-confirmed as permitted with attribution required. Historical audit (QUL.LIC.01, 2026-12-13) recorded UNCONFIRMED — NOT CLEARED FOR REDISTRIBUTION. The owner decision (2026-12-26) supersedes this for release-gating purposes. Attribution implementation is pending.
