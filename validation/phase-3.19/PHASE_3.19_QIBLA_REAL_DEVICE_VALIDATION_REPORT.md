# Phase 3.19 Qibla Real-Device Validation Report

Date: 2026-12-01
Validation type: physical-device runtime validation of the Phase 3.18 Qibla onboarding and compass flow.

## Device and Build Under Test

| Item | Value |
|---|---|
| Device | Google Pixel 8a (`akita`) |
| Android | 17 / API 37 |
| Build | `CP4A.261105.040.A1` |
| Package | `com.aistudio.takvimi.kwtp` |
| Version | `1.0` (`versionCode=1`, `minSdk=26`, `targetSdk=36`) |
| Build type | debug APK, installed with `adb install -r` |
| App data | preserved throughout; no `pm clear`, no uninstall |
| System animation scales | animator `0.0`, transition `0.0`, window `0.0` |
| Device locale | `en-US`; app locale override cleared at the end |
| TalkBack | installed; enabled for the accessibility check, then disabled |

The installed APK was rebuilt after the one Phase 3.19 code correction (back navigation) and reinstalled over the existing installation. All app data, including the Qibla onboarding flag, location DataStore, and database, was retained.

## Phase 3.18 Continuity Review

- Inspected `validation/phase-3.18/PHASE_3.18_QIBLA_EXPERIENCE_REDESIGN_REPORT.md`.
- Confirmed the Phase 3.18 four-page onboarding implementation, one-time SharedPreferences gate, manual city fallback, calibration guidance card, camera note, and `values` / `values-en` / `values-sq` resources are present.
- Confirmed the Phase 3.18 protected-boundary statement: Qibla calculations, compass engine, calibration assistant, location provider/repository, regional resolver, and persistence schemas were not changed by Phase 3.18.
- Phase 3.19 changed only `QiblaOnboardingScreen.kt` (back handling). No protected component was edited.

## Validation Matrix

| Area | Result | Evidence |
|---|---|---|
| Four-page onboarding content and order | **VERIFIED ON PHYSICAL DEVICE** | Pages A–D rendered in order: intro, location, compass/calibration, ready. Both English (system locale) and Albanian (app locale `sq`) strings rendered correctly. |
| Onboarding shown once before compass | **VERIFIED ON PHYSICAL DEVICE** | After completion, force-stop/relaunch went directly to the Qibla compass on the `Kibla` tab; onboarding did not reappear. |
| `qibla_onboarding/completed` flag | **VERIFIED ON PHYSICAL DEVICE** | `run-as ... cat shared_prefs/qibla_onboarding.xml` returned `<boolean name="completed" value="true" />` after Start, and again after later relaunches. |
| Approximate location grant | **VERIFIED ON PHYSICAL DEVICE** | Selected “Approximate” + “While using the app”. `ACCESS_COARSE_LOCATION` granted, `ACCESS_FINE_LOCATION` denied. UI showed “Location allowed.”; DataStore changed to `AUTO` and city `hajvali`; compass showed “Pozita ime (GPS)” / “Hajvali” / Qibla `137°`. Stable for more than 12 seconds. |
| Precise location grant | **VERIFIED ON PHYSICAL DEVICE** | Selected “Precise” + “While using the app”. Both fine and coarse permissions granted; compass showed GPS Hajvali and Qibla `137°`; no crash during the session. |
| Permission denial and permanent-denial UI | **VERIFIED ON PHYSICAL DEVICE** | Tapped “Allow location”, then “Don’t allow”. UI showed “Location permission is blocked permanently. You can enable it in app settings.”, an “Open settings” shortcut, and the manual-city fallback. System permission flags became `USER_FIXED`. |
| Manual city fallback after denial | **VERIFIED ON PHYSICAL DEVICE** | Selected Skopje from the city dialog. Page showed “Skopje”; after Start, compass showed “Lokacioni manual” / “Skopje” / Qibla `137°`. Earlier Tirana showed Qibla `133°`, and Prishtina `137°`. |
| First (soft) denial message | **NOT TESTED** | The tested denial was the permanent-denial state. The soft-denial string/path was inspected in code but not separately exercised on the device. |
| One-time location permission | **VERIFIED ON PHYSICAL DEVICE** | Selected “Only this time”. Both permissions were granted with `ONE_TIME`; onboarding completed and compass showed GPS Hajvali / Qibla `137°`. After force-stop, both one-time grants were revoked. |
| Permission revocation after one-time grant | **BLOCKED** | After the one-time grant was revoked by force-stop, the app cold-start path crashed with `IllegalStateException: Location not ready`. Reproduced separately with `pm revoke`. See the blocked section below. |
| Compass rendering and live heading | **VERIFIED ON PHYSICAL DEVICE** | Compass rendered with rotating needle; heading changed across captures (`255°`, `257°`, `258°`, `259°`, `260°`) while the Qibla bearing stayed `137°` for Hajvali/Prishtina/Skopje. Sensor accuracy showed “E Lartë” (High). |
| Calibration assistant / reset | **VERIFIED ON PHYSICAL DEVICE** | “Rifillo” reset calibration progress to `0%` and displayed the figure-eight instruction. The calibration assistant panel and progress UI rendered. |
| Dismissible calibration guidance card | **NOT TESTED** | Sensor accuracy remained High, so the low/unreliable/needs-rotation condition never occurred on the device. Only the code path was inspected; the guidance card and its Dismiss button were not shown during this run. |
| Reduced Motion | **VERIFIED ON PHYSICAL DEVICE** (system-level) | Animator, transition, and window animation scales were all `0.0`. All four onboarding pages and the compass flow completed without frozen or blank transitions. Static inspection note: `reducedMotion` currently selects the same fade transition as the normal path, so no separate app-level animation difference could be observed. |
| TalkBack | **PARTIALLY VERIFIED ON PHYSICAL DEVICE** | TalkBack service enabled; green accessibility-focus highlight observed on the Qibla title and onboarding title; labels/content descriptions were present in the accessibility tree (`Busulla e Kiblës`, `Zgjedh qytetin`, `Drejtimi i Telefonit`, nav destinations). Spoken audio was not captured, and the full TalkBack traversal/tutorial was not completed, so full TalkBack usability is not claimed. |
| Camera not required | **VERIFIED ON PHYSICAL DEVICE** | `AndroidManifest.xml` declares no `CAMERA` permission; `appops get ... CAMERA` returned `ignore`; onboarding text states the camera is optional. No camera prompt or activation occurred. |
| Localization (Shqip / English) | **VERIFIED ON PHYSICAL DEVICE** | Device locale English produced English onboarding. Per-app locale `sq` produced Albanian onboarding across all four pages; `cmd locale get-app-locales` confirmed `sq`. App locale was reset to empty afterward. Resource counts: 26 Qibla strings in each of `values`, `values-en`, `values-sq`. |
| Back navigation during onboarding | **VERIFIED ON PHYSICAL DEVICE** (after correction) | Before the correction, Back from page B exited onboarding to the Qibla/home screen and the flag stayed unset. After the rebuild, Back from page B returned to page A while remaining in the app. |

## Confirmed Defect and Correction

### Back exited the onboarding flow while the flag was unset

- Reproduction on the installed pre-correction build: from page B (“Your location”), press the system Back button. The app returned to the main screen; `shared_prefs/qibla_onboarding.xml` remained absent. Re-entering Qibla restarted onboarding at page A.
- Correction: added `BackHandler(enabled = currentPage > 0)` in `QiblaOnboardingScreen.kt` to move to the previous page instead of leaving the flow.
- Post-correction verification: Back from page B returned to page A; the app remained focused; the flow could continue to completion.
- This is the only Phase 3.19 code change.

## BLOCKED: AUTO location cold-start crash (`Location not ready`)

This is an app-wide, pre-existing/protected-layer failure observed while validating revocation. It is not a Qibla onboarding UI defect, and it was **not fixed** in Phase 3.19 because the failing stack is inside protected code.

### Reproduction

1. Grant location from the Qibla onboarding flow (observed with approximate, precise, and one-time grants).
2. The permission callback/reverse-geocoded GPS update persists an AUTO location snapshot. On this device/area the persisted snapshot contained `locationMode=AUTO`, `country=""`, `city=hajvali`, and the Hajvali coordinates, without a timezone override.
3. Force-stop the app (this also revoked the one-time grant), or revoke the location permissions with `pm revoke`.
4. Relaunch the app and wait for the location initialization watchdog.

### Observed result

The app crashes with:

```text
E AndroidRuntime: FATAL EXCEPTION: DefaultDispatcher-worker-4
E AndroidRuntime: Process: com.aistudio.takvimi.kwtp
E AndroidRuntime: java.lang.IllegalStateException: Location not ready
E AndroidRuntime: 	at com.example.engine.PrayerEngine.getCanonicalContext(PrayerEngine.kt:144)
E AndroidRuntime: 	at com.example.engine.PrayerEngine.getEffectiveZoneId(PrayerEngine.kt:126)
...
```

and, in another reproduction:

```text
E AndroidRuntime: java.lang.IllegalStateException: Location not ready
E AndroidRuntime: 	at com.example.engine.PrayerEngine.getCanonicalContext(PrayerEngine.kt:144)
E AndroidRuntime: 	at com.example.engine.PrayerEngine.getPrayerTimesForMonth(PrayerEngine.kt:216)
E AndroidRuntime: 	at com.example.ui.viewmodels.AppViewModel$loadMonthData$1.invokeSuspend(AppViewModel.kt:398)
```

### Assessment

- `LocationSnapshot.validate()` rejects a blank country. The AUTO snapshot written after the GPS grant had `country=""`, so a cold start could not produce a valid `Ready` snapshot.
- During a warm session, an existing `Ready` snapshot is deliberately not replaced by invalid data, which masks the problem until the next process start.
- The crash is triggered when the app loads month/prayer data while `LocationRepository` is not `Ready`; `PrayerEngine.getCanonicalContext()` uses `check(locationRepository.isReady)`.
- Protected boundaries apply: `PrayerEngine`, `LocationRepository`, `LocationProvider`, reverse geocoding, permission orchestration, and the frozen location schema were not modified.

### Recovery performed for the test device

To leave the app usable and preserve the original AUTO mode, the test harness rewrote only the existing `files/datastore/location_settings.preferences_pb` snapshot with a valid AUTO snapshot: `country=xk`, `city=hajvali`, the captured Hajvali coordinates, `timezone=Europe/Belgrade`, `timezoneSource=auto`. No app data was cleared. The app then started successfully and remained stable across two cold starts, showing GPS Hajvali and Qibla `137°`.

This recovery is a test-environment workaround, not a product fix. The underlying blank-country AUTO write and the `Location not ready` crash remain unresolved.

## Build and Automated Test Evidence

| Check | Result |
|---|---|
| `bash ./gradlew --offline assembleDebug` after back-navigation fix | **BUILD SUCCESSFUL** |
| `BusullaEngineTest` | **4 tests, 0 failures, 0 errors** |
| `QiblaDataTest` | **14 tests, 0 failures, 0 errors** |
| Full `testDebugUnitTest` | Not run to completion; `P36DLocationTransitionTest` is a known pre-existing hang in this environment and was excluded. |
| Dedicated Qibla onboarding UI tests | None exist; device validation was used instead. |

Automated tests were run with `JAVA_HOME=/usr/lib/jvm/java-21-openjdk` and `ANDROID_HOME=/home/alb/Android/Sdk`.

## Protected Boundary Confirmation

- No changes to `QiblaEngine`, `CompassEngine`, `CalibrationAssistant`, `LocationProvider`, `LocationRepository`, `PrayerEngine`, `RegionalPrayerConfigurationResolver`, regional profile models, notification scheduling, or any frozen schema.
- Only `app/src/main/java/com/example/ui/screens/qibla/QiblaOnboardingScreen.kt` was edited in Phase 3.19 (import of `BackHandler` plus the handler).
- Phase 3.17 resolver implementation remains untouched.

## Final Device State

| Item | Final value |
|---|---|
| App focus | `com.aistudio.takvimi.kwtp/com.example.MainActivity` |
| Location mode | `AUTO` |
| Location | `country=xk`, `city=hajvali`, `timezone=Europe/Belgrade`, source `auto` |
| Qibla onboarding | `completed=true` |
| Fine location | granted |
| Coarse location | granted |
| Camera AppOp | `ignore` |
| App locale | system default (override empty) |
| TalkBack | disabled; KDE Connect accessibility service restored |
| Animation scales | unchanged at `0.0` / `0.0` / `0.0` |
| App data | preserved; no clear/uninstall |

## Remaining Limitations

- The calibration guidance card was not exercised because sensor accuracy stayed High.
- TalkBack speech output and full traversal were not verified; only focus highlighting and accessibility-tree labels were observed.
- A first/soft denial was not separately exercised; permanent denial and manual fallback were verified.
- The AUTO blank-country cold-start crash is unresolved and blocks a clean revocation result. It requires a separate protected-layer fix.
- No camera/AR entry point exists; the UI keeps the camera optional/not requested.
