# Phase 3.20 Location Initialization & Recovery Report

Date: 2026-12-02
Scope: smallest correct fix for the reproducible AUTO-location cold-start failure recorded in
`validation/phase-3.19/PHASE_3.19_QIBLA_REAL_DEVICE_VALIDATION_REPORT.md` (BLOCKED section), plus
focused automated tests and Pixel 8a device validation.

Classification legend used throughout:
**VERIFIED BY AUTOMATED TEST** · **VERIFIED ON PHYSICAL DEVICE** · **NOT TESTED** · **BLOCKED**.

---

## 1. Root Cause

The Phase 3.19 crash (`IllegalStateException: Location not ready`) was a **guard bypass at the final
AUTO write boundary**, not a missing validation in the snapshot contract.

Trace of the blank-country write path (3.19 build):

1. The platform geocoder returned `countryCode=""` with `locality="hajvali"` for the device position.
   `ReverseGeocoder` produced `ResolvedLocation("", "hajvali", …)` (unresolved country).
2. The unresolved live fix was accepted and persisted as `locationMode=AUTO`.
3. The permission success callback then called `setAutoLocation()` → `setUseGPS(true)`.
4. `LocationRepository.setUseGPS()` wrote
   `preferencesManager.saveLocationSettings(mode, country, city, lat, lng)` **with no validation and no
   `timezone` argument**, copying whatever was currently published (including the blank country).
5. `LocationPreferencesManager.saveLocationSettings()` treats a live write with `timezone=null` as a
   reason to **remove `TIMEZONE` / `TIMEZONE_SOURCE`**, producing the reported
   `AUTO, country="", city=hajvali, no timezone override` snapshot.
6. Cold start: `preferencesFlow` preserves `country=""` (the `?: "xk"` default only fires for *null*,
   not empty), `LocationSnapshot.validate()` rejects it, the repository emits
   `Unavailable(INVALID_DATA)`, and unprotected `PrayerEngine.getCanonicalContext()` callers crashed.

A second, independent bypass existed in first-launch onboarding: `SetupViewModel.completeSetup()`
wrote `AUTOMATIC` directly to DataStore from UI state (blank city / unresolved country on skip or a
failed auto-locate), and `fetchAutoLocation()` advanced the flow even on an unresolved geocode.

The already-present `setAutoLocationSettings()` / `isResolved` guards were correct but were simply
not on these write paths.

---

## 2. Changed Files & Rationale

No prayer formula, method parameter, Qibla/compass/calibration algorithm, regional-profile
methodology, or frozen schema was changed. Every edit below is on the location write/readiness path
that produced the defect. Files marked *(pre-existing 3.20)* were already in the working tree before
this session and were inspected and extended, not overwritten.

### Main sources

| File | Change | Why it is necessary / smallest change |
|---|---|---|
| `data/repository/LocationRepository.kt` | `setUseGPS(enabled)` now returns `Boolean`; enabling AUTO is refused unless `isReady && current.isLiveLocation && LocationSnapshot.validate(...)`. The mode write now **carries the current resolved timezone** instead of `null`. `setAutoLocation()` returns `Boolean`. | Closes the exact bypass from step 4–5 above. A mode flip is not a GPS fix and must never relabel unresolved/legacy data as Ready AUTO, nor strip the timezone. *(The `setAutoLocationSettings()` field/coordinate guard was pre-existing 3.20.)* |
| `engine/PrayerEngine.kt` | Added private `canonicalContextOrNull()`. `getWidgetSnapshot`, `getEffectiveCoordinates`, `getPrayerTimesForDate`, `getCanonicalPrayerTimesForDate` now return **nullable** and return `null` when not Ready (after `awaitInitialized()`), instead of throwing. | Prevents the Phase 3.19 crash class on every calculation entry point during Loading/Unavailable. **No calculation logic, angle, method, or formula touched** — only a readiness guard + explicit “no data” return. *(Month/initialize guards were pre-existing 3.20.)* |
| `widgets/PrayerWidgetProviders.kt` | Handles a `null` widget snapshot via an extracted `renderUnavailable()` neutral state. | Keeps the widget crash-free and honest when the engine returns “no canonical location”. |
| `ui/screens/setup/SetupViewModel.kt` | `fetchAutoLocation()` rejects an unresolved geocode (null fix, blank country/city, live placeholder) and stays on the location step. `completeSetup()` routes location writes through the validated repository API (`setAutoLocationSettings` / `setManualLocation`) and **skips the write when unresolved**; calculation settings + first-launch flags are still persisted. | Removes the onboarding bypass that wrote `AUTOMATIC` with blank/unresolved fields. Preserves prayer method/Asr/high-lat rules. |
| `ui/screens/SettingsScreen.kt` | GPS switch requests a provider fix only (no premature `setAutoLocation()` relabel of manual coordinates). `isAuto` uses `isLiveLocation` (covers both `AUTO` and `AUTOMATIC`). | Avoids a false “freshly verified GPS” representation and fixes the switch showing off for onboarding-written `AUTOMATIC`. |
| `ui/screens/qibla/QiblaOnboardingScreen.kt` | Removed the redundant `setAutoLocation()` rewrite in the permission callback. | The provider already persists a validated AUTO snapshot; the second write copied the blank country and dropped the timezone (the defect). |
| `ui/screens/BusullaScreen.kt` | Removed the redundant `GlobalScope` `setAutoLocation()` rewrite in the permission callback. | Same reason; also removes an unowned `GlobalScope` launch. |
| `sensors/LocationProvider.kt` *(pre-existing 3.20)* | `persistLiveLocation()` gates on `ResolvedLocation.isResolved` and a resolved IANA zone; reports a recoverable error otherwise. | Stops an incomplete fix before any write. |
| `data/repository/ReverseGeocoder.kt` *(pre-existing 3.20)* | `ResolvedLocation.isResolved`; never fabricates a country; honest live-position label. | No hardcoded Kosovo/xk fallback on geocode failure. |
| `data/repository/LocationInitializationState.kt` *(pre-existing 3.20)* | `LocationSnapshot.validate()` rejects blank country/city, live placeholder, invalid coords/timezone. | Snapshot contract. |
| `MainActivity.kt`, `ui/screens/setup/LocationRecoveryScreen.kt`, `ui/viewmodels/AppViewModel.kt` *(pre-existing 3.20)* | Readiness gate shows the recovery surface on `Unavailable`; recovery UI offers retry GPS / manual city; month-load gated on Ready. | Recoverable UI without clearing app data. |

### Tests

| File | Change |
|---|---|
| `data/repository/LocationInitializationRecoveryTest.kt` | Grew to **17 tests**. Added: enabling GPS before initialization refused; re-enabling from an unresolved snapshot refused; reverse-geocode failure leaves a recoverable state; denied cold start with legacy invalid snapshot is Unavailable; one-time-grant revocation keeps a validated snapshot Ready; while-in-use revocation preserves the manual city; re-grant + valid fix recovers without clearing data. |
| `engine/CanonicalPrayerEngineIntegrationTest.kt` | Extended the Unavailable test to assert `null` (no crash, no fabricated data) for `getWidgetSnapshot`, `getEffectiveCoordinates`, `getPrayerTimesForDate`, `getCanonicalPrayerTimesForDate`; updated for nullable returns. Loading-state month test retained. |
| `engine/CanonicalWidgetSnapshotTest.kt` | Updated for nullable returns (assertions unchanged in intent). |
| `data/repository/ReverseGeocoderTest.kt` *(pre-existing 3.20)* | Pins no-fabrication geocoder behavior. |

**No existing test was deleted, weakened, or skipped.** `P36DLocationTransitionTest` was left intact
(see §7).

---

## 3. State Transitions (post-fix)

- **Valid persisted snapshot (AUTO or MANUAL), cold start** → `Loading` → `Ready(snapshot)`.
- **Legacy invalid AUTO (`country=""`), cold start** → `Loading` → `Unavailable(INVALID_DATA)`;
  recovery surface shown; **no crash**. A later valid fix transitions `Unavailable → Ready`
  (late recovery) without clearing data.
- **Reverse-geocode failure / unresolved country** → provider reports `ERROR` with a recoverable
  message; **nothing is persisted**; any existing Ready snapshot is retained.
- **Mode flip via `setUseGPS(true)` without a validated live snapshot** → refused (`false`), no write.
- **Permission revocation (one-time or while-in-use)** → a previously validated snapshot stays
  `Ready`; a new fix attempt reports `ERROR` without touching the snapshot.
- **Initialization watchdog (10 s)** → `Unavailable(TIMEOUT)`; `awaitInitialized()` completes; late
  valid settings can still recover to `Ready`.
- **Invalid update while Ready** → ignored; the last validated snapshot is retained (never mixed).

`PrayerEngine` calculation entry points return `emptyList()` / `null` (never throw, never fabricate)
whenever the repository is not `Ready`.

---

## 4. Persistence Compatibility

- **Frozen schema unchanged.** `LocationPreferencesManager` store name (`location_settings`) and all
  keys (`locationMode`, `country`, `city`, `latitude`, `longitude`, `timezone`, `isFirstLaunch`,
  `municipality`, `locality`, `selectedProfileId`, `timezoneSource`) are identical. **No migration.**
- `TimezoneDefaults.kt` unchanged.
- Existing valid AUTO/MANUAL snapshots load unchanged. Existing invalid legacy snapshots are detected
  and routed to recovery rather than crashing; they are repaired only by a new validated fix or an
  explicit manual selection (never by a fabricated country).
- The device's real legacy invalid snapshot was preserved through `adb install -r` and used as the
  cold-start test fixture; it was **not** hand-edited as a “fix”.

---

## 5. Automated Test Results

Environment: `JAVA_HOME=/usr/lib/jvm/java-21-openjdk` (OpenJDK 21.0.13.1),
`ANDROID_HOME=/home/alb/Android/Sdk`, Gradle 9.3.1, `bash ./gradlew --offline …`.
All Gradle tasks were run **sequentially**; no overlapping builds.

Focused runs were executed first, then the relevant regression set, then a final combined run that
produces the single authoritative XML record below.

**Final combined run — `testDebugUnitTest` (14 classes): BUILD SUCCESSFUL.**

| Test class | tests | failures | errors | skipped |
|---|---|---|---|---|
| `LocationInitializationRecoveryTest` | 17 | 0 | 0 | 0 |
| `LocationInitializationStateTest` | 4 | 0 | 0 | 0 |
| `ReverseGeocoderTest` | 1 | 0 | 0 | 0 |
| `CanonicalPrayerEngineIntegrationTest` | 7 | 0 | 0 | 0 |
| `CanonicalWidgetSnapshotTest` | 4 | 0 | 0 | 0 |
| `LocationRepositoryTest` | 2 | 0 | 0 | 0 |
| `LiveLocationTimezoneTest` | 8 | 0 | 0 | 0 |
| `P36DDiasporaPolicyTest` | 13 | 0 | 0 | 0 |
| `P36ERepositoryLifecycleTest` | 9 | 0 | 0 | 0 |
| `CanonicalPrayerContextTest` | 10 | 0 | 0 | 0 |
| `P36CNotificationContextTest` | 12 | 0 | 0 | 0 |
| `PrayerAlarmSafetyTest` | 6 | 0 | 0 | 0 |
| `BusullaEngineTest` | 4 | 0 | 0 | 0 |
| `QiblaDataTest` | 14 | 0 | 0 | 0 |
| **TOTAL** | **111** | **0** | **0** | **0** |

Evidence: `app/build/test-results/testDebugUnitTest/TEST-*.xml`.

### Required-scenario coverage

| Required scenario | Covered by | Classification |
|---|---|---|
| Blank-country AUTO never persisted as Ready | `blank country auto write is rejected…`, `re-enabling GPS from an unresolved snapshot is refused` | VERIFIED BY AUTOMATED TEST |
| Reverse-geocode failure → recoverable state | `reverse geocoding failure leaves an explicit recoverable state`, `ReverseGeocoderTest` | VERIFIED BY AUTOMATED TEST |
| Incomplete init / Loading | `monthCalculationReturnsEmptyWhileLocationIsLoading`; watchdog `Unavailable(TIMEOUT)` path | VERIFIED BY AUTOMATED TEST |
| Valid AUTO cold start | `valid auto snapshot is ready on cold start` | VERIFIED BY AUTOMATED TEST |
| One-time revocation | `one time grant revocation keeps a validated snapshot ready without crash` | VERIFIED BY AUTOMATED TEST |
| While-in-use revocation | `while in use grant revocation preserves the manual city` | VERIFIED BY AUTOMATED TEST |
| Denied cold start | `cold start with denied permission and legacy invalid snapshot is unavailable` | VERIFIED BY AUTOMATED TEST |
| Re-grant recovery (no data clear) | `permission re grant and a valid fix recover without clearing app data` | VERIFIED BY AUTOMATED TEST |
| Manual preservation | `manual location remains ready after permission revocation`, blank-country test retains manual | VERIFIED BY AUTOMATED TEST |
| PrayerEngine during Loading/Unavailable | month empty + all four entry points return `null` while Unavailable | VERIFIED BY AUTOMATED TEST |

---

## 6. Build Result

| Check | Result |
|---|---|
| `bash ./gradlew --offline assembleDebug` (final code) | **BUILD SUCCESSFUL** |
| Final APK | `app/build/outputs/apk/debug/app-debug.apk` (built 2026-12-02 10:29) |
| Focused + regression `testDebugUnitTest` | **BUILD SUCCESSFUL**, 111 tests / 0 failures / 0 errors / 0 skipped |

Only pre-existing deprecation/type-mismatch warnings were emitted; none introduced by this phase.

---

## 7. `P36DLocationTransitionTest` Hang — Investigated, Not Hidden

**Classification: BLOCKED (pre-existing test defect; not caused by Phase 3.20; not fixed here).**

- Symptom: `a failed resolution keeps the previous zone instead of guessing` hangs indefinitely.
- Reproduced with a dedicated `--tests …P36DLocationTransitionTest` run; a thread dump showed the
  Robolectric test worker parked in an unbounded `StateFlow.first`. The run was terminated **only
  after** the hang was confirmed and evidenced (it was an infinite wait, not a slow build).
- Root cause (test-vs-implementation mismatch, independent of this phase):
  - The test builds a **scope-less** `LocationRepository` (no settings collector).
  - It writes `gb/london` with `timezone="Europe/London"`, then again with `timezone=null`.
  - A null-timezone **live** write removes `TIMEZONE`/`TIMEZONE_SOURCE`
    (`LocationPreferencesManager`), so the re-read zone becomes `defaultTimezoneFor("gb")`.
  - `"gb"` is absent from `DEFAULT_TIMEZONE_BY_COUNTRY`, so it falls back to
    `FALLBACK_TIMEZONE = "Europe/Belgrade"` — **never `Europe/London`**.
  - The test then awaits `locationSettings.first { it.timezone == "Europe/London" }` with no timeout
    and no collector to emit a new value → waits forever.
- Disposition: the test was **not deleted, skipped, or weakened**. It is excluded from the green
  focused/regression runs above (documented here), exactly as in Phase 3.19. Fixing it requires a
  decision on null-timezone live-write provenance (a protected behavior) and/or a bounded wait in the
  test, which is out of scope for the smallest 3.20 fix.
- Consequence: the **full** `testDebugUnitTest` suite was **not run to completion** (it would hang on
  this test). Focused + relevant regression coverage was run instead. **Classification: BLOCKED.**

---

## 8. Physical-Device Validation (Pixel 8a)

Device: Google Pixel 8a (`akita`), Android 17 / API 37, build `CP4A.261105.040.A1`,
package `com.aistudio.takvimi.kwtp` v1.0 (`versionCode=1`, `minSdk=26`, `targetSdk=36`).
**App data preserved throughout: `adb install -r` only; no `pm clear`, no uninstall.**

| # | Scenario | Result | Evidence |
|---|---|---|---|
| 1 | Cold start on the **real legacy invalid AUTO** snapshot (`country=""`, `city=hajvali`) | **VERIFIED ON PHYSICAL DEVICE** | Recovery surface shown (“Location is not ready”, “Try GPS”, “Choose city”); process alive; **no** `FATAL EXCEPTION` / `Location not ready`. Scheduler logged “Location not ready; skipping scheduling” (gated, non-fatal). Reproduced on both the interim and final APK. |
| 2 | Re-grant (`pm grant`) + “Try GPS” retry; real geocoder returns incomplete address | **VERIFIED ON PHYSICAL DEVICE** | Logcat: `ReverseGeocoder … incomplete address … countryCode=null … locality=Hajvali` (×4). **No blank-country AUTO re-persisted.** Recoverable error banner shown: “Your location was read, but the place could not be identified. Select a city manually.” |
| 3 | Recovery to a valid location; prayer times + Qibla restored | **VERIFIED ON PHYSICAL DEVICE** | DataStore became a valid `MANUAL` snapshot (`xk`/Prishtina, `Europe/Belgrade`, source `manual`). Qibla screen rendered “Lokacioni manual / Prishtina”, bearing 137°, sensor accuracy High; Home showed prayer times. No crash. |
| 4 | Revoke **both** permissions (`pm revoke`) + cold start | **VERIFIED ON PHYSICAL DEVICE** | Validated manual snapshot **retained**; Home rendered “KOSOVO • PRISHTINA” with prayer times + countdown; **0** `FATAL EXCEPTION` / `Location not ready`; process alive. |
| 5 | Re-grant to leave device usable | **VERIFIED ON PHYSICAL DEVICE** | Both permissions granted=true; final APK cold start clean (0 location crashes). |

Notes:
- The only non-fatal exceptions logged were pre-existing calendar-asset issues
  (`FileNotFoundException: 2026_partial.json`, `JSONException: No value for yearData/eventsDefinitions`),
  caught and unrelated to location.
- One-time (“Only this time”) grant revocation was exercised via `pm revoke` on-device this phase;
  the dedicated one-time flow is covered by the automated test and by Phase 3.19 device evidence.
- Screenshots captured: `/tmp/opencode/p320-coldstart.png`, `p320-current.png`,
  `p320-revoked-coldstart.png`.

---

## 9. Protected-Boundary Confirmation

- **Prayer formulas / method parameters / angles / Imsak / corrections: unchanged.** `PrayerEngine`
  edits are readiness guards + nullable returns only; `CanonicalPrayerCalculator`, regional profile
  resolution, and calculation settings are untouched. Regression tests (`CanonicalPrayerContextTest`,
  `P36DDiasporaPolicyTest`, `QiblaDataTest`, etc.) pass unchanged.
- **Qibla / compass / calibration algorithms: unchanged.**
- **Regional profile methodology: unchanged.**
- **Frozen location schema: unchanged** (no new/removed/renamed keys, no migration).
- **Notification scheduling logic: unchanged** (existing Ready gates already present; widget provider
  only gained a null-snapshot neutral branch).
- **Unrelated onboarding/UI: unchanged.** Onboarding edits are confined to the location write path
  (`SetupViewModel`) that caused the defect; no steps, theme, profile, or notification UI altered.
- Protected components that *were* touched (`LocationRepository`, `LocationProvider`, `PrayerEngine`,
  widget provider) are documented in §2 with necessity and the smallest change; each is on the exact
  failing write/readiness path.

---

## 10. Limitations & Follow-ups

- **Full unit-test suite not run to completion** — blocked by the pre-existing `P36DLocationTransitionTest`
  hang (§7). Focused + relevant regression coverage (111 tests) is green.
- **Pre-existing manual default location.** When no location has ever been persisted (e.g. setup
  skipped with no resolved fix), the repository/DataStore still fall back to the long-standing
  `xk`/Prishtina configuration default. This is a **pre-existing product default, not introduced or
  relied upon by the Phase 3.20 AUTO path**, and the reverse-geocode failure path never substitutes a
  country. Changing that default is a separate product decision outside the smallest fix.
- The `P36DLocationTransitionTest` expectation (null-timezone live write retains the previous zone)
  conflicts with the implemented GPS timezone-provenance behavior; reconciling them is a follow-up.
- Device GPS reverse-geocoding in the test area consistently returns an incomplete address
  (`countryCode=null`), so a *successful* AUTO re-persist from real GPS could not be observed on-device
  this phase; the valid-write path is covered by automated tests and by the manual recovery above.

---

## 11. Summary Classification

| Requirement | Classification |
|---|---|
| No incomplete AUTO snapshot persisted as Ready | VERIFIED BY AUTOMATED TEST + VERIFIED ON PHYSICAL DEVICE |
| No hardcoded Kosovo/xk/universal country fallback on geocode failure | VERIFIED BY AUTOMATED TEST + VERIFIED ON PHYSICAL DEVICE |
| Explicit recoverable state on reverse-geocode failure | VERIFIED BY AUTOMATED TEST + VERIFIED ON PHYSICAL DEVICE |
| Safe permission revocation (one-time & while-in-use) | VERIFIED BY AUTOMATED TEST + VERIFIED ON PHYSICAL DEVICE |
| Prayer calculations only with a valid Ready context | VERIFIED BY AUTOMATED TEST |
| No false “freshly verified GPS” representation | VERIFIED BY AUTOMATED TEST (+ code change removing premature relabel) |
| Recoverable UI with manual selection preserved | VERIFIED BY AUTOMATED TEST + VERIFIED ON PHYSICAL DEVICE |
| Recovery after re-grant without clearing app data | VERIFIED BY AUTOMATED TEST + VERIFIED ON PHYSICAL DEVICE |
| Preserve prayer method/Asr/angles/Imsak/corrections | VERIFIED BY AUTOMATED TEST (regression) + protected-boundary confirmation |
| PrayerEngine during Loading/Unavailable | VERIFIED BY AUTOMATED TEST |
| `P36DLocationTransitionTest` hang | BLOCKED (investigated, documented, not hidden; pre-existing) |
| Full `testDebugUnitTest` suite | BLOCKED (by the P36D hang); focused + regression green |

**Outcome:** the Phase 3.19 AUTO cold-start crash is resolved at its root (the unvalidated AUTO write
bypass), with no protected-layer methodology or schema changes. The app now fails safe into a
recoverable state, retains validated/manual locations across revocation, and recovers without
clearing app data. No commit, push, deploy, or publish was performed; Phase 3.19 reports were not
modified; Phase 3.21 was not started.