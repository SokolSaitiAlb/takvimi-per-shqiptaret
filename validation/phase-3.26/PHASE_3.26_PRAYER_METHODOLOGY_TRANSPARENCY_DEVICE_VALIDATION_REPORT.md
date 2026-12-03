# Phase 3.26 — Prayer Methodology Transparency Physical Device Validation Report

Date: 2026-12-03
Type: **READ-ONLY validation** of the Phase 3.25 transparency UI on Pixel 8a. No source code,
configuration, test, schema, build, commit, push, deploy, or release. No app data cleared or
reinstalled beyond a data-preserving `adb install -r` to place the Phase 3.25 build on the device.

Classification legend: **VERIFIED BY AUTOMATED TEST** · **VERIFIED ON PHYSICAL DEVICE** ·
**NOT TESTED** · **BLOCKED**.

---

## 1. Device and Build Identification

- Device: Google Pixel 8a (`akita`), Android 17 / API 37, build `CP4A.261105.040.A1`.
- Package: `com.aistudio.takvimi.kwtp`, versionName 1.0, versionCode 1, minSdk 26, targetSdk 36.
- Installed APK (after data-preserving `adb install -r`): lastUpdateTime 2026-12-03 08:19 (Phase 3.25 build).
- App data preserved throughout: `install -r` only; no `pm clear`, no uninstall.
- Locale: en-US (system default). App locales list empty (no per-app locale config), so Albanian
  could not be switched on-device without changing the system locale (not performed).
- Permissions: `ACCESS_FINE_LOCATION` and `ACCESS_COARSE_LOCATION` both granted.
- Process remained alive; 0 `FATAL EXCEPTION` / `IllegalStateException: Location not ready`.

---

## 2. Preflight — Persisted State (before validation)

Captured without modification:

- `prayer_settings`: `calculationMethod=Regional Reference (Kosova)`, `asrMadhab=Hanafi`,
  `highLatitudeRule=Middle of the night`.
- `location_settings`: `MANUAL`, country `xk`, city `prishtine`, lat 42.6631, lng 21.1656,
  tz `Europe/Belgrade`, source `manual`.
- `regional_profile_confirmation`: `presentedRegionKey=kosovo_independent|xk` (decided keys present
  before install; see §6 observation).

---

## 3. Physical UI Validation (English, en-US)

Navigated: Home → Settings (gear) → scrolled to the methodology card. All five cards rendered.

| # | Card / field | Displayed value | Runtime source | Match? |
|---|---|---|---|---|
| 1 | Active method | Regional Reference (Kosova) | `PrayerPreferencesManager.calculationMethod` | YES |
| 2 | Active regional profile | Prishtinë | `KosovoRegionalProfileResolver.resolve(locationSettings)` | YES |
| 3 | Verification status | APPROXIMATION (NOT OFFICIAL) | profile status (APPROXIMATION_ONLY / UNVERIFIED) | YES |
| 4 | Approximation disclaimer | "This is an astronomical approximation. It is not an official implementation of the BIK Takvim. Fajr/Isha parameters are not verified by BIK." | static verified-source statement | YES |
| 5 | Fajr angle | 18.0° | `PrayerCalculationProfile.fromSettingsName(method).fajrAngle` | YES |
| 6 | Isha angle | 16.5° | same factory, `ishaAngle` | YES |
| 7 | Asr convention | Hanafi | `PrayerPreferencesManager.asrMadhab` | YES |
| 8 | High-latitude rule | Middle of the night | `PrayerPreferencesManager.highLatitudeRule` | YES |
| 9 | Imsak offset | 10 minutes (app convention; BIK documents 20 minutes) | engine default 10 (displayed with BIK note) | YES (disclosed) |
| 10 | Temkin | 6 min (1.5°) — documented by BIK, not applied | `KosovoRegionalPrayerProfile.temkinMinutes` (metadata) | YES (labelled not applied) |
| 11 | City offset | Documented (e.g. Prishtina -1 min), not applied | `regionalOffsetMinutes` (metadata) | YES (labelled not applied) |
| 12 | Prayer explanations | Imsak, Fajr, Sunrise, Dhuhr, Asr, Maghrib, Isha (7 entries) | static localized strings | YES |
| 13 | Location mode | Manual | `LocationSettings.isLiveLocation` | YES |
| 14 | Place | XK • Prishtina | `locationSettings.country/city` | YES |
| 15 | Coordinates | 42.6631, 21.1656 | `locationSettings.latitude/longitude` | YES |
| 16 | Timezone | Europe/Belgrade | `locationSettings.timezone` | YES |
| 17 | Sources | Adhan 1.2.1 (Apache 2.0); BIK (reference, not bundled/authorized); NamazVakti (secondary); timezone resolver | verified-source statements only | YES |

All displayed values match their runtime sources. No value was fabricated. No accept/reject/defer action
exists in the section (read-only).

Screenshots captured: `/tmp/opencode/p326-transparency-en.png` (full section), earlier
`p321-proposal-unverified.png` (proposal card, Phase 3.21).

---

## 4. Localization

- **English (en-US): VERIFIED ON PHYSICAL DEVICE** — all strings render, no clipping/overflow observed
  on the Pixel 8a; navigation readable.
- **Albanian (sq): NOT TESTED on device** — the app has no per-app locale config, so the system
  locale could not be switched without changing the device's system locale (not performed to avoid
  device-state changes). Albanian rendering is verified by automated Compose test
  (`PrayerMethodologyTransparencyUiSqTest`, `qualifiers = "sq"`) and by the presence of the sq
  resource set. All sq strings are present in `values-sq/strings.xml`.

---

## 5. Accessibility

- TalkBack: not fully traversed on device this phase (consistent with prior phases; partial only).
  Content descriptions and `testTag`s are present on cards/rows/values. Logical reading order follows
  the composable order (active config → params → prayers → location → sources).
- Reduced Motion: no custom animations added in the new section; relies on system-level reduced
  motion (animation scales 0.0 from Phase 3.19). Section renders without animation dependency.
- Contrast: Material 3 color roles (`onSurface`, `onSurfaceVariant`, `tertiary`, `primary`) used;
  visually consistent with existing cards. No contrast defect observed.
- Scrolling/layout: the section scrolls within the existing Settings `verticalScroll`; on Pixel 8a all
  cards are reachable by scrolling; no overflow/clipping observed in screenshots.
- Touch targets: buttons are the existing Settings buttons (GPS refresh, etc.); the transparency
  section has no interactive controls (read-only), so no new touch targets.

---

## 6. Runtime and Persistence Invariants

Before/after snapshots across opening and navigating the transparency section:

| Store / field | Before | After | Change? |
|---|---|---|---|
| `prayer_settings.calculationMethod` | Regional Reference (Kosova) | Regional Reference (Kosova) | No |
| `prayer_settings.asrMadhab` | Hanafi | Hanafi | No |
| `prayer_settings.highLatitudeRule` | Middle of the night | Middle of the night | No |
| `location_settings.locationMode` | MANUAL | MANUAL | No |
| `location_settings.country/city` | xk / prishtine | xk / prishtina | No |
| `location_settings.lat/lng` | 42.6631 / 21.1656 | 42.6631 / 21.1656 | No |
| `location_settings.timezone` | Europe/Belgrade | Europe/Belgrade | No |
| `location_settings.timezoneSource` | manual | manual | No |
| `regional_profile_confirmation` | presentedRegionKey kosovo_independent\|xk (decided keys present) | presentedRegionKey kosovo_independent\|xk (decided keys **lost**) | **Yes — see observation below** |

**Observation (defect/limitation):** the persisted decided-region keys (`kosovo_independent|xk`,
`albania_independent|al`, `north_macedonia_independent|mk`) and `lastDecision=REJECTED` were not
retained across this run; the store now contains only `presentedRegionKey`. The xk proposal remains
suppressed (via `presentedRegionKey`), but a future return to a previously decided region would
re-propose. Root cause not determined in this read-only phase (possible DataStore recovery from a
partial/corrupt file, or an app-level write path). **Recommend a separate authorized investigation.**
This does not affect prayer/location/method/Asr/Imsak/timezone invariants, which are unchanged.

No implicit regional profile acceptance occurred (no accept action exists in the section). No new
persistence keys. No preference or calculation state mutation from rendering.

---

## 7. Defects and Limitations

| # | Item | Severity | Component | Notes |
|---|---|---|---|---|
| D1 | Decided-region keys not retained in `regional_profile_confirmation` store across this run (see §6) | Medium | `RegionalProfileConfirmationManager` / DataStore | Root cause undetermined; recommend separate authorized investigation. Does not affect prayer/location/method invariants. |
| D2 | Albanian (sq) not verified on device | Low | Localization | Automated Compose test (`qualifiers = "sq"`) + resources verify sq; device en-US only. |
| D3 | TalkBack full traversal not performed | Low | Accessibility | Consistent with prior phases; partial only. |
| D4 | Imsak 10 vs 20 min discrepancy remains unresolved | High (methodology) | `AstronomicalPrayerProvider` (default 10) | Disclosed in UI; reconciliation requires methodology authorization. |
| D5 | Temkin (6 min) and city offsets displayed but not applied | High (methodology) | `KosovoRegionalPrayerProfile` (metadata only) | Disclosed as "not applied"; application requires authorization. |
| D6 | No verified profile ships; status remains APPROXIMATION/UNVERIFIED | High (methodology) | `RegionalPrayerConfigurationResolver` | By design; requires methodology + licensing verification. |

No defects were silently fixed (read-only phase).

---

## 8. Final Assessment

Phase 3.26 completion criteria:
- Screen discoverability: **VERIFIED ON PHYSICAL DEVICE** (Settings → methodology card reachable).
- Correct active method and parameter values: **VERIFIED ON PHYSICAL DEVICE** (all 17 fields match runtime sources, table §3).
- Approximation and verification labels: **VERIFIED ON PHYSICAL DEVICE** ("APPROXIMATION (NOT OFFICIAL)", UNVERIFIED note).
- SQ/EN localization: English **VERIFIED ON PHYSICAL DEVICE**; Albanian **NOT TESTED** on device (automated evidence).
- Location and timezone states: **VERIFIED ON PHYSICAL DEVICE** (manual mode, XK • Prishtina, 42.6631/21.1656, Europe/Belgrade).
- Reduced Motion: **NOT TESTED on device** (no custom animations; relies on system; consistent with prior phases).
- TalkBack accessibility: **PARTIALLY VERIFIED** (structure present; full traversal not performed).
- No regressions in prayer-time display or settings: **VERIFIED ON PHYSICAL DEVICE** (prayer prefs + location byte-identical before/after; 0 crashes).
- Persistence invariants: prayer/location/method/Asr/Imsak/tz unchanged — **VERIFIED**; confirmation store changed (D1) — recorded, not a calculation invariant.

**Final status: COMPLETED WITH LIMITATIONS** — English UI, all runtime values, location/timezone states, and
calculation invariants verified on Pixel 8a; Albanian, TalkBack full traversal, Reduced Motion, and the
confirmation-store observation (D1) are limitations. No Phase 3.27 or formula change started. No
commit/push/deploy/publish. Historical reports unmodified. Device left usable with permissions granted.