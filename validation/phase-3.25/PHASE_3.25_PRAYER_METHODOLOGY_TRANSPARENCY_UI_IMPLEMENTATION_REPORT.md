# Phase 3.25 — Prayer Methodology Transparency UI Implementation Report

Date: 2026-12-03
Type: **CONTROLLED IMPLEMENTATION** (UI + localized strings + tests only). No calculation formula,
angle, Asr, Imsak offset, high-latitude rule, regional resolver, preference, or schema change.

Classification legend: **VERIFIED BY AUTOMATED TEST** · **VERIFIED ON PHYSICAL DEVICE** ·
**NOT TESTED** · **BLOCKED**.

---

## 1. Implementation Summary

Implemented a read-only Prayer Methodology Transparency section surfaced inside the existing Settings
experience (no new onboarding flow, no new navigation route). It describes the **actual runtime**
configuration and clearly separates verified/approximate/unverified information, per the Phase 3.24
audit (gaps T1–T5).

New component: `ui/components/PrayerMethodologyTransparencySection.kt`, rendered as a card in
`SettingsScreen` (between the location card and the Qibla style card). It consumes the live
`PrayerPreferencesManager` flow (method, Asr, high-lat) and `LocationSettings`, and derives angles
via the engine's own `PrayerCalculationProfile.fromSettingsName(method)` factory — no hardcoded
values, no preference writes.

---

## 2. Changed Files

| File | Change |
|---|---|
| `ui/components/PrayerMethodologyTransparencySection.kt` (new) | Read-only M3 transparency section: active config, astronomical parameters, per-prayer explanations, location/time, sources/provenance. TestTags for automation. |
| `ui/screens/SettingsScreen.kt` | Collects prayer prefs; renders the transparency card (read-only). |
| `res/values/strings.xml`, `values-sq/`, `values-en/` | ~45 new `methodology_*` / `prayer_*` / `explain_*` strings (Shqip + English). |
| `test/…/PrayerMethodologyTransparencyUiTest.kt` (new) | 13 Compose UI tests (en). |
| `test/…/PrayerMethodologyTransparencyUiSqTest.kt` (new) | 1 Compose UI test (sq). |

**Not modified:** `PrayerEngine`, `CanonicalPrayerCalculator`, `AstronomicalPrayerProvider`,
`PrayerCalculationProfile`, regional resolvers/profiles, `PrayerPreferencesManager`,
`LocationRepository`/`LocationPreferencesManager` (frozen schema), `CalculationMethodScreen`,
navigation routes, any existing report.

---

## 3. New UI Components

`PrayerMethodologyTransparencySection(method, asrMadhab, highLatitudeRule, locationSettings)`:
- Card 1 **Active configuration**: active method, active regional profile (from
  `KosovoRegionalProfileResolver` or "Astronomical (Adhan)"), verification status
  (APPROXIMATION (NOT OFFICIAL) / UNVERIFIED), approximation disclaimer (T3/T4).
- Card 2 **Astronomical parameters**: Fajr angle, Isha angle, Asr convention, high-latitude rule,
  Imsak offset (10 min, with BIK 20-min note), Temkin (6 min, documented-not-applied), city offset
  (documented-not-applied) — each with a short explanation.
- Card 3 **Per-prayer explanations**: Imsak, Fajr, Sunrise, Dhuhr, Asr, Maghrib, Isha.
- Card 4 **Location & time**: mode, place, coordinates, timezone (T5 partially; respects unavailable
  state — renders without crash on blank/NaN location).
- Card 5 **Sources & provenance**: Adhan 1.2.1 (Apache 2.0), BIK (reference, not bundled/authorized),
  NamazVakti (secondary), timezone resolver.

The section is read-only: no buttons mutate preferences; no proposal accept/reject/defer.

---

## 4. Runtime Data Sources for Every Displayed Field

| Displayed field | Runtime source | Hardcoded? |
|---|---|---|
| Active method | `PrayerPreferencesManager.preferencesFlow.calculationMethod` | No |
| Fajr/Isha angles | `PrayerCalculationProfile.fromSettingsName(method).fajrAngle/ishaAngle` | No (engine factory) |
| Asr convention | `PrayerPreferencesManager.preferencesFlow.asrMadhab` | No |
| High-latitude rule | `PrayerPreferencesManager.preferencesFlow.highLatitudeRule` | No |
| Imsak offset | engine default 10 min (displayed with BIK 20-min note) | Constant sourced from engine default, labelled as app convention |
| Temkin / city offsets | `KosovoRegionalPrayerProfile.temkinMinutes` / `regionalOffsetMinutes` metadata | No (metadata, displayed as not applied) |
| Regional profile + status | `KosovoRegionalProfileResolver.resolve(locationSettings…)` | No |
| Verification status | profile presence → APPROXIMATION (Kosovo) / UNVERIFIED (other) | No |
| Location mode/place/coords/timezone | `LocationSettings` (country, city, lat, lng, timezone, isLiveLocation) | No |
| Sources/provenance | Static verified-source statements (Adhan Apache 2.0, BIK reference, NamazVakti secondary, timezone resolver) | Text only; no fabricated license claims |

Unavailable location (`country=""`, `NaN` coords) renders the location card without crashing
(`rendersWithUnavailableLocationWithoutCrash`).

---

## 5. Localization Changes

- ~45 new keys added to `values/` (Albanian default), `values-sq/`, `values-en/`
  (`methodology_*`, `prayer_*`, `explain_*`). All visible strings use `stringResource`; no hardcoded
  UI strings in the new section.
- English verified on device in prior phases; Albanian verified by `PrayerMethodologyTransparencyUiSqTest`
  (Compose, `qualifiers = "sq"`) — renders Albanian strings correctly.

---

## 6. Accessibility Changes

- `testTag`s on cards/rows/values for automation and TalkBack targeting.
- Semantic structure: title + labelled value rows; explanations as body-small text.
- Material 3 color roles (`onSurface`, `onSurfaceVariant`, `tertiary`) for contrast.
- Reduced Motion: no custom animations added; relies on existing system-level reduced motion.
- Responsive: `fillMaxWidth`, `Arrangement.spacedBy`, padding consistent with existing cards;
  targets Pixel 8a and smaller screens.

---

## 7. Tests and Results

Targeted (run first):
- `PrayerMethodologyTransparencyUiTest`: **13 tests, 0 failures** (rendering, approximation status,
  dynamic Fajr/Isha for Kosovo and MWL, dynamic Asr, Imsak offset, high-lat rule, location/timezone,
  unavailable-location no crash, prayer explanations, sources card, no accept action, profile factory).
- `PrayerMethodologyTransparencyUiSqTest`: **1 test, 0 failures** (Albanian strings render).

Full regression (run after targeted):
- `testDebugUnitTest`: **BUILD SUCCESSFUL — 77 classes, 515 tests, 0 failures, 0 errors, 0 skipped.**

Test 14 (existing preferences unchanged): the section is structurally read-only (no DataStore writes,
no preference mutations); verified by code review and the absence of any write call in the composable.
No mutation occurs on render.

---

## 8. Build Results

- `assembleDebug`: **BUILD SUCCESSFUL** (final, after transparency changes).
- Targeted tests: BUILD SUCCESSFUL (32 s).

---

## 9. Pixel 8a Validation Evidence

**Device was disconnected during this phase** (no USB device detected; `adb devices` empty). Therefore
Pixel 8a validation of the new transparency UI is **NOT TESTED** this phase.

Automated evidence (Compose, Robolectric, en + sq) covers rendering, values, localization, and
unavailable-location handling. Prior-phase device evidence (Phase 3.21/3.22) covers Settings navigation
and the location card. No data was modified or cleared (no device access this phase).

---

## 10. Preference / Schema Preservation Evidence

- No writes to `prayer_settings` or `location_settings` from the new section (read-only composable).
- No new preference keys; no schema change; no migration.
- Frozen schemas untouched (location 11 keys, prayer 3 keys).
- Existing settings values flow through `PrayerPreferencesManager` and `LocationSettings` unchanged.

---

## 11. Known Limitations

- Device validation of the new UI not performed (device disconnected) — **NOT TESTED**.
- TalkBack full traversal and Reduced Motion of the new section not exercised on device (automated
  only); consistent with prior phases' partial TalkBack status.
- Imsak 10 vs 20 min discrepancy remains unresolved and is now disclosed in the UI.
- Temkin/city offsets remain metadata-only (not applied); disclosed as "not applied".
- No verified profile ships; verification status remains APPROXIMATION (Kosovo) / UNVERIFIED (others).
- BIK/NamazVakti licensing remains BLOCKED; no datasets bundled.

---

## 12. Final Assessment

Phase 3.25 completion criteria:
- UI implemented: **YES**
- Displayed values sourced from real runtime config: **YES** (method, angles via engine factory, Asr,
  high-lat, Imsak default, location, timezone, regional profile)
- Unverified methodology clearly labelled: **YES** ("APPROXIMATION (NOT OFFICIAL)" + disclaimer +
  UNVERIFIED badge + "not applied" notes)
- No unsupported official-source claims: **YES** (BIK/NamazVakti described as reference/secondary only)
- SQ/EN localization complete: **YES** (resources + sq Compose test)
- Targeted tests pass: **YES** (14/0)
- Full regression suite passes: **YES** (515/0/0)
- Debug build succeeds: **YES**
- Device validation documented: **PARTIAL** (NOT TESTED — device unavailable; automated evidence only)

**Classification: COMPLETED WITH LIMITATIONS** (device validation of the new UI not performed due to
device unavailability; all automated and build criteria met). No Phase 3.26 or calculation-formula
change was started. No commit/push/deploy/publish. Historical reports unmodified.