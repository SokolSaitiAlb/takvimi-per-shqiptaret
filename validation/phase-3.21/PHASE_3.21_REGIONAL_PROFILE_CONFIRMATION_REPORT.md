# Phase 3.21 Regional Profile Confirmation Integration Report

Date: 2026-12-02
Scope: integrate the Phase 3.17 `RegionalPrayerConfigurationResolver` into the UI and persistence
flow as a **proposal + explicit-confirmation mechanism only**. No new prayer calculation parameters
are activated, no methodology is changed, and no unverified profile is treated as official.

Classification legend: **VERIFIED BY AUTOMATED TEST** · **VERIFIED ON PHYSICAL DEVICE** ·
**NOT TESTED** · **BLOCKED**.

---

## 1. Continuity Inspection (performed before editing)

- `validation/phase-3.17/…RESOLVER_REPORT.md`: resolver exists, `propose()` returns
  `RegionalProfileProposal(requiresConfirmation)`, nothing applied automatically, **all profiles
  UNVERIFIED**, no persistence of confirmation, no UI integration. Confirmed still true in code.
- `validation/phase-3.20/…RECOVERY_REPORT.md`: location readiness state machine
  (`Loading/Ready/Unavailable`), write guards, recovery surface. Preserved unchanged (§8).
- `engine/profiles/RegionalPrayerProfile.kt`: contains `RegionalProfileVerificationStatus`
  `{VERIFIED, APPROXIMATION_ONLY, UNVERIFIED, UNAVAILABLE}`, `RegionalPrayerProfile` (nullable
  `fajrAngle/ishaAngle/asrMadhab/imsakOffsetMinutes`, all null in resolver output),
  `RegionalProfileProposal`, and the `RegionalPrayerConfigurationResolver` object.
  **How detection works:** `classify(country, locality, municipality, lat, lng)` maps to a neutral
  regional profile (Kosovo / Presheva / Albania / North Macedonia / Montenegro / Diaspora), always
  `UNVERIFIED` with **no parameters**. `propose(..., currentProfileId)` sets
  `requiresConfirmation = detected.id != currentProfileId`. **How unverified is represented:** the
  `verificationStatus` field; no parameter is ever fabricated.
- Distinct from the **protected** `KosovoRegionalPrayerProfile` / `KosovoRegionalProfileResolver`
  (the `APPROXIMATION_ONLY` regional-reference methodology). Those were **not** modified.
- `ui/screens/setup/CalculationMethodScreen.kt`: onboarding step; left untouched (no new onboarding).
- `data/preferences/PrayerPreferencesManager.kt`: `prayer_settings` store with exactly three keys
  (`calculationMethod`, `asrMadhab`, `highLatitudeRule`). Fajr/Isha angles, Imsak offset and manual
  corrections are **not** independently persisted keys; they are derived from the method/profile or
  held in onboarding `SetupState`. Therefore "preserve angles/Imsak/corrections" = never write new
  parameter keys and never change the method/profile that derives them.
- `data/repository/LocationRepository.kt` + `LocationInitializationState.kt`: readiness gate and
  `currentSnapshot`; used read-only by the new coordinator.
- Persistence contracts: `location_settings` (frozen, 11 keys) and `prayer_settings` (3 keys)
  inspected; **neither modified**. Localization: `values/` (Albanian default), `values-en/`,
  `values-sq/` inspected; new strings added to all three.

**Safe storage for confirmation state:** none of the existing stores had a compatible unused field,
and `location_settings` is frozen. A **new, additive** preferences store was chosen (§5), which
changes no existing key or schema.

---

## 2. Resolver Integration & Detection

New `data/repository/RegionalProfileConfirmationCoordinator.kt`:

- `evaluate(existingPending)` reads **only** a validated `Ready` snapshot
  (`locationRepository.isReady` + `currentSnapshot`); `Loading`/`Unavailable` ⇒ `null` (never bypasses
  Phase 3.20 readiness, never proposes from invalid data).
- Calls `RegionalPrayerConfigurationResolver.propose(country, locality ?: city, municipality, lat,
  lng, currentProfileId = settings.selectedProfileId)`.
- Region identity: `regionKey(profile) = "${profile.id}|${profile.countryCode}"`.
- Suppression: a region already in `decidedRegionKeys`, or equal to `presentedRegionKey` (shown
  earlier), produces **no** proposal. A currently-displayed pending proposal is kept until decided.
- Therefore: first eligible detection proposes; same-region restart does not; a later **different**
  region proposes again; returning to an already-decided region does not re-nag.

`AppViewModel` collects `initializationState`; on `Ready` it evaluates and publishes
`regionalProposal: StateFlow<RegionalProfileProposal?>`, marking presented only when a new region's
proposal first appears. On `Loading`/`Unavailable` it clears the proposal.

---

## 3. UI Behavior & Localization

New `ui/components/RegionalProfileProposalCard.kt` (Material 3, `surfaceVariant` card, semantic
headings, `testTag`s for accessibility/automation). Integrated into the **existing** calculation
method / settings experience — **no new onboarding flow**:

- `SettingsScreen`: card rendered above the Location card when a proposal is pending.
- `HomeScreen.CalculationMethodBottomSheet` (the ℹ️ calculation-method sheet): card rendered at top.

Card content clearly separates **active method** from **proposed profile**:
- Title + reason ("Your location is now in %1$s … differs from your current selection").
- Proposed profile `displayName` + verification badge (`VERIFIED` / `UNVERIFIED`).
- Verification note: UNVERIFIED ⇒ "has not been verified and cannot be activated as an official
  regional calculation profile. Your current method stays active."
- A separate "Current calculation method" row showing the live active method (never replaced).
- Actions: **Accept** shown **only** for `VERIFIED`; **Keep current method** (reject); **Later**
  (defer). UNVERIFIED offers **no acceptance action**.

Localization: new strings added to `values/` (sq), `values-sq/`, `values-en/`
(`regional_proposal_*`). Device (en-US) rendered the English strings; Albanian resources present.

---

## 4. Accept / Reject / Defer State Transitions

| Action | Guard | Recorded state | Effect on preferences |
|---|---|---|---|
| Accept | only `VERIFIED`; else returns `false`, records nothing | `lastDecision=ACCEPTED`, `acceptedProfileId`, region key → `decidedRegionKeys` | **None** — records confirmation only; resolver ships no verified parameters and this phase authorizes no parameter activation |
| Reject | any | `lastDecision=REJECTED`, region key → `decidedRegionKeys` | None; active method + all parameters preserved |
| Defer / navigate away / restart | any | `lastDecision=DEFERRED` (explicit) or presented-but-undecided | None; never interpreted as acceptance; never silently applied later |

Pending = `presentedRegionKey` set and not in `decidedRegionKeys`. Decided regions never auto-re-propose.
A different region creates a new pending proposal without erasing prior decisions or preferences.

---

## 5. Persistence Mechanism & Compatibility

New `data/preferences/RegionalProfileConfirmationManager.kt`, store
`regional_profile_confirmation` (DataStore Preferences — same mechanism as existing stores):

| Key | Type | Purpose |
|---|---|---|
| `presentedRegionKey` | string | region of the proposal last shown (pending if undecided) |
| `decidedRegionKeys` | string set | regions already decided; never auto-proposed again |
| `lastDecision` | string | ACCEPTED / REJECTED / DEFERRED |
| `acceptedProfileId` | string | profile id recorded on explicit verified acceptance |
| `decidedAtMillis` | long | decision timestamp |

- **Additive only:** no existing store/key renamed, removed, or reinterpreted; **no migration**;
  `location_settings` (frozen) and `prayer_settings` untouched (key counts verified unchanged: 11 / 3).
- Survives process death / restart (DataStore), preventing repeated proposals and unintended
  activation. A different region yields a new proposal while historical decisions/preferences persist.
- No frozen-schema change was required; therefore no separate authorization was needed.

---

## 6. Preference Protection & Unverified Safeguards

- Detection and every decision write **only** the new confirmation store. They never write
  `prayer_settings`, `location_settings`, angles, Asr, Imsak, corrections, or location mode.
- Manual method / Asr / high-lat rule preserved (automated + device byte-identical `prayer_settings`).
- Angles / Imsak / corrections: no independent keys exist; preservation proven by unchanged method /
  profile and by asserting **no new parameter keys** are introduced.
- Location mode never switched MANUAL↔AUTO by proposal/confirmation (automated + device).
- **UNVERIFIED remains UNVERIFIED:** `accept()` refuses non-VERIFIED; acceptance never mutates
  `verificationStatus`; resolver output stays UNVERIFIED; no parameter is fabricated or activated;
  no BIK/NamazVakti dataset bundled or relicensed; astronomical approximation never labelled official.
- User decision and source verification are independent: acceptance records a decision, never confers
  verification.

---

## 7. Files Changed & Rationale

| File | Change | Rationale |
|---|---|---|
| `data/preferences/RegionalProfileConfirmationManager.kt` (new) | additive confirmation store | persist pending/accepted/rejected/deferred without touching frozen schemas |
| `data/repository/RegionalProfileConfirmationCoordinator.kt` (new) | readiness-gated detection + suppression + explicit decisions | integrate resolver without activating parameters |
| `ui/components/RegionalProfileProposalCard.kt` (new) | M3 localized proposal card | display proposal/status/active method; explicit actions; no accept for UNVERIFIED |
| `ui/viewmodels/AppViewModel.kt` | proposal StateFlow + collector + accept/reject/defer | surface proposal only on Ready eligible change; clear otherwise |
| `ui/screens/SettingsScreen.kt` | render card | integrate into settings experience |
| `ui/screens/HomeScreen.kt` | bottom-sheet params + render card | integrate into calculation-method experience |
| `res/values/`, `values-sq/`, `values-en/strings.xml` | `regional_proposal_*` strings | Shqip + English |
| `test/…/RegionalProfileConfirmationTest.kt` (new) | 15 focused tests | required regional behaviors + regression assertions |

**Not modified:** `RegionalPrayerProfile.kt` / resolver, `KosovoRegionalProfileResolver`,
`PrayerEngine`, `CanonicalPrayerCalculator`, `LocationRepository` write guards / readiness machine,
`LocationPreferencesManager`, `PrayerPreferencesManager`, `CalculationMethodScreen`, Qibla/compass
algorithms, any frozen schema, any historical report.

---

## 8. Phase 3.20 Regression Protection

Phase 3.20 location write guards and readiness state machine were **not altered** (no integration
defect required an exception). Regression evidence (all pass, unchanged):

- Valid AUTO stays Ready; invalid AUTO never Ready; geocode failure fabricates no country;
  revocation preserves valid snapshot; re-grant recovers without clearing data
  (`LocationInitializationRecoveryTest` 17, `LocationInitializationStateTest` 4, `ReverseGeocoderTest` 1).
- `PrayerEngine` returns safe empty/null while Loading/Unavailable
  (`CanonicalPrayerEngineIntegrationTest` 7, `CanonicalWidgetSnapshotTest` 4).
- New: proposal generation gated on Ready (no proposal from invalid/loading location);
  confirmation never changes location mode; manual location preserved
  (`RegionalProfileConfirmationTest`).

---

## 9. Test Results (exact counts)

Environment: OpenJDK 21.0.13.1, Gradle 9.3.1, `ANDROID_HOME=/home/alb/Android/Sdk`,
`bash ./gradlew --offline …`. Tasks run **sequentially**; no overlapping builds; no active Gradle
process terminated. Focused regional tests run first, then regression, then a final combined run.

**Final combined `testDebugUnitTest`: BUILD SUCCESSFUL — 19 classes, 186 tests, 0 failures, 0 errors, 0 skipped.**

| Class | tests |
|---|---|
| RegionalProfileConfirmationTest (new) | 15 |
| RegionalPrayerConfigurationResolverTest | 8 |
| LocationInitializationRecoveryTest | 17 |
| LocationInitializationStateTest | 4 |
| ReverseGeocoderTest | 1 |
| LocationRepositoryTest | 2 |
| LiveLocationTimezoneTest | 8 |
| P36DDiasporaPolicyTest | 13 |
| P36ERepositoryLifecycleTest | 9 |
| CanonicalPrayerEngineIntegrationTest | 7 |
| CanonicalWidgetSnapshotTest | 4 |
| CanonicalPrayerContextTest | 10 |
| KosovoRegionalPrayerProfileTest | 13 |
| SerbiaRegionalPrayerProfileTest | 10 |
| NorthMacedoniaRegionalPrayerProfileTest | 29 |
| BusullaEngineTest | 4 |
| QiblaDataTest | 14 |
| P36CNotificationContextTest | 12 |
| PrayerAlarmSafetyTest | 6 |
| **TOTAL** | **186** |

Required regional scenarios 1–14 all covered by `RegionalProfileConfirmationTest` (15 tests incl. an
extra location-mode-preservation test). No existing test deleted, weakened, or skipped.

**`P36DLocationTransitionTest` hang:** remains a separately documented pre-existing issue (see Phase
3.20 report §7). It was **not** silently excluded nor fixed here; the **full** suite was therefore
**not** run to completion. **Classification: BLOCKED.** The 186-test combined run above is the
authoritative green record.

---

## 10. Build Result

`bash ./gradlew --offline assembleDebug` → **BUILD SUCCESSFUL** (final code).
APK: `app/build/outputs/apk/debug/app-debug.apk`.

---

## 11. Physical-Device Validation (Pixel 8a, data preserved)

Device: Pixel 8a (`akita`), Android 17 / API 37, `com.aistudio.takvimi.kwtp` v1.0.
`adb install -r` only; **no `pm clear`, no uninstall**. Device locale en-US (English strings shown).

| Scenario | Result | Evidence |
|---|---|---|
| First eligible region (xk) proposal | **VERIFIED ON PHYSICAL DEVICE** | Settings card: "Kosovo Independent Astronomical", UNVERIFIED, note, active method "Regional Reference (Kosova)", only Keep/Later (no accept). |
| Unverified presentation (no accept action) | **VERIFIED ON PHYSICAL DEVICE** | UNVERIFIED badge + "cannot be activated as an official regional calculation profile"; no accept button. |
| Defer dismisses; same-region restart no repeat | **VERIFIED ON PHYSICAL DEVICE** | After "Later": store `DEFERRED`, card gone; force-stop+relaunch → no card (location header present). |
| Region change → new proposal (Albania) | **VERIFIED ON PHYSICAL DEVICE** | Manual city → Tiranë; card "Albania Independent Astronomical", UNVERIFIED; active method unchanged. |
| Reject preserves preferences | **VERIFIED ON PHYSICAL DEVICE** | `prayer_settings` byte-identical before/after; store `REJECTED`; card gone; MANUAL mode preserved. |
| Restart after reject no repeat | **VERIFIED ON PHYSICAL DEVICE** | force-stop+relaunch → no Albania card. |
| Later different region → new proposal (N. Macedonia) | **VERIFIED ON PHYSICAL DEVICE** | Manual city → Skopje; card "North Macedonia Independent Astronomical". |
| Process-restart persistence of decisions | **VERIFIED ON PHYSICAL DEVICE** | `decidedRegionKeys` = {xk, al, mk} survive force-stop. |
| Manual preference preservation | **VERIFIED ON PHYSICAL DEVICE** | `prayer_settings` unchanged throughout; location MANUAL retained; restored to Prishtina at end. |
| No location crash | **VERIFIED ON PHYSICAL DEVICE** | 0 `FATAL EXCEPTION` / `Location not ready`. |
| Verified-profile accept on device | **NOT TESTED** | No VERIFIED profile ships; accept path covered by automated test only. |
| Location-unavailable on device | **NOT TESTED** | Covered by automated test; not re-induced on device this phase. |
| Shqip card on device | **NOT TESTED** | Device en-US; Shqip resources present and compile; English verified on device. |

Screenshots: `/tmp/opencode/p321-proposal-unverified.png`, `p321-proposal-albania.png`,
`p321-proposal-macedonia.png`, `p321-settings1.png`.

---

## 12. Remaining Limitations

- Full unit suite not run to completion (pre-existing `P36DLocationTransitionTest` hang) — BLOCKED.
- Verified-acceptance is mechanism-only: no VERIFIED profile exists, so no parameter activation occurs
  or is authorized; applying verified parameters would need separate authorization.
- Angles/Imsak/corrections are not independent persisted keys; preservation is evidenced by unchanged
  method/profile and absence of new parameter keys, not by direct key comparison.
- Shqip proposal UI not exercised on-device (English verified); Albanian strings present.
- Region granularity follows the resolver (country/region level); moving within one classified region
  does not re-propose.

---

## 13. Protected-Boundary Confirmation

- No change to prayer formulas, angles, methodology, Asr/Imsak/high-latitude algorithms.
- No change to Qibla bearing / compass / calibration algorithms.
- No change to frozen persistence schemas (`location_settings`, `prayer_settings`); new store additive.
- No BIK/NamazVakti dataset bundling or licensing claim; no unverified profile activated or labelled
  official; no verification inferred from acceptance.
- Phase 3.20 location write guards / readiness state machine unchanged.
- No commit, push, deploy, publish, or release; historical reports unmodified; Phase 3.22 not started.

**Outcome:** the Phase 3.17 resolver is now integrated as a safe proposal + explicit-confirmation
mechanism with additive persistence, full preference protection, and unverified-profile safeguards,
validated by 186 green automated tests and Pixel 8a device evidence.