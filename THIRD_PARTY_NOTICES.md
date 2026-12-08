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

## 4. Google Play Services & Firebase

* **Google Play Services Location**: `com.google.android.gms:play-services-location:21.3.0`
* **Google Play Services Auth**: `com.google.android.gms:play-services-auth:21.2.0`
* **Firebase SDKs**: Firebase BOM 34.17.0 (`firebase-auth`, `firebase-firestore`, `firebase-messaging`)
* **Google Play In-App Billing**: `com.android.billingclient:billing-ktx:9.1.0`
* **Terms & Licenses**: Google Play Services Terms of Service / Apache 2.0 Android client libraries.

---

## 5. Audit Compliance Statement

All open-source dependencies have been verified for license compatibility with mobile application distribution. No copyleft GPL/AGPL dependencies are linked into the application binary.
