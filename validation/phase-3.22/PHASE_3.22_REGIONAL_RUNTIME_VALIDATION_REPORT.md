# Phase 3.22 Regional Runtime Validation Report

Date: 2026-12-02
Type: **runtime validation** of the Phase 3.21 regional proposal/confirmation flow under realistic
location transitions. Not a methodology implementation phase. No prayer formula, parameter,
algorithm, or frozen schema was changed.

Classification legend: **VERIFIED BY AUTOMATED TEST** · **VERIFIED ON PHYSICAL DEVICE** ·
**NOT TESTED** · **BLOCKED**.

Simulation vs physical travel: all multi-region transitions (B, C, F, and the invalid-snapshot part
of G) were exercised with **controlled Robolectric fixtures over the real DataStore** — automated
simulation, **not** physical travel. On the Pixel 8a only same-region restart, permission
revoke/re-grant, and preference invariants were exercised; **production location data was never
altered to simulate travel**, and no data was cleared or app uninstalled.

---

## 1. Continuity Inspection

- **Phase 3.17** resolver (`engine/profiles/RegionalPrayerProfile.kt`): `classify()` → neutral
  regional profiles, always `UNVERIFIED`, all parameter fields null; `propose()` sets
  `requiresConfirmation = detected.id != currentProfileId`. Report confirms no auto-apply, no
  persistence, no UI (pre-3.21). Re-inspected in code; unchanged.
- **Phase 3.20** recovery: `LocationRepository` readiness (`Loading/Ready/Unavailable`),
  `currentSnapshot`, write guards; report re-read. Unchanged this phase.
- **Phase 3.21** implementation re-inspected: `RegionalProfileConfirmationCoordinator`
  (readiness-gated `evaluate`, region-key suppression, VERIFIED-only `accept`, `reject`, `defer`),
  `RegionalProfileConfirmationManager` (additive `regional_profile_confirmation` store),
  `RegionalProfileProposalCard`, `AppViewModel.regionalProposal`, Settings + calculation-method
  bottom-sheet integration. Final 3.21 report re-read (186 tests green; device evidence).
- **Current persistence state (device):** `decidedRegionKeys = {kosovo_independent|xk,
  albania_independent|al, north_macedonia_independent|mk}`, `lastDecision=REJECTED`,
  `presentedRegionKey=north_macedonia_independent|mk`; location `MANUAL xk/prishtina`,
  `timezone=Europe/Belgrade`, `timezoneSource=manual`; prayer `Regional Reference (Kosova) /
  Hanafi / Middle of the night`.
- **Calculation preferences / active profile:** `prayer_settings` = 3 keys; active regional reference
  profile = Prishtina (`APPROXIMATION_ONLY`); Fajr 18.0° / Isha 16.5° / Asr Hanafi / Imsak 10 min are
  **derived** from the active method/profile (not independent persisted keys); manual corrections
  exist only in onboarding `SetupState` (defaults 0). Timezone provenance `manual`.
- **Existing tests:** regional resolver (8), 3.21 confirmation (15), location recovery (17+4+1),
  engine/widget/context, Qibla, notification tests inspected and retained.

---

## 2. Scenario-by-Scenario Evidence

New focused suite `RegionalRuntimeValidationTest` (10 tests) + retained 3.21/3.20 suites.

### A. Same-region restart
- **Automated:** `A same-region restart shows no duplicate proposal and preserves preferences` —
  after present+reject, a fresh coordinator over the same store returns `null`; prayer+location
  store maps identical. **VERIFIED BY AUTOMATED TEST.**
- **Device:** force-stop + relaunch in xk; Settings shows the Location card and **no** proposal
  (`Independent Astronomical` count 0); preferences unchanged; 0 crashes.
  **VERIFIED ON PHYSICAL DEVICE.**

### B. Region change
- **Automated:** `B region change requires readiness and yields exactly one proposal` — Loading
  repository ⇒ `null`; after `refreshSettings()` (Ready) exactly one `albania_independent` proposal;
  re-evaluate with pending returns the same instance; fresh evaluate ⇒ `null` (no second proposal);
  active method unchanged before any action. **VERIFIED BY AUTOMATED TEST.**
- **Device:** **NOT TESTED** this phase (would require altering production location). Region-change
  proposal display was device-verified in Phase 3.21 (Albania, North Macedonia); cited, not re-run.

### C. Accept
- **Automated:** `C verified accept changes only authorized fields and persists across restart` —
  VERIFIED fixture accepted ⇒ `true`; prayer+location maps identical (resolver authorizes recording
  the confirmation only); a new manager instance reads `ACCEPTED` + `acceptedProfileId` (process-death
  persistence). **VERIFIED BY AUTOMATED TEST.**
- **Device:** **NOT TESTED** (no VERIFIED profile ships; accept path is mechanism-only).

### D. Reject
- **Automated:** `D reject preserves every preference and does not repeat after restart` — maps
  identical; restarted coordinator ⇒ `null`. **VERIFIED BY AUTOMATED TEST.**
- **Device:** **NOT TESTED** this phase (all reachable regions already decided; no new pending
  proposal without altering location). Reject behavior + preference preservation were device-verified
  in Phase 3.21; cited.

### E. Ignore / defer
- **Automated:** `E ignored proposal never becomes acceptance across navigate-away and restart` —
  present then drop pending + restart ⇒ `null`, `lastDecision != ACCEPTED`, `acceptedProfileId null`,
  method unchanged; explicit defer records `DEFERRED`, method unchanged.
  **VERIFIED BY AUTOMATED TEST.**
- **Device:** **NOT TESTED** this phase (no pending proposal available without altering location).
  Defer + same-region no-repeat were device-verified in Phase 3.21; cited.

### F. Travel and return
- **Automated:** `F travel across regions and return respects decisions without duplicates` —
  xk→al→mk each detected with correct profile id and decided; **return to xk ⇒ no re-proposal**;
  a genuinely new region (me) ⇒ new `montenegro_independent` proposal.
  **VERIFIED BY AUTOMATED TEST** (controlled simulation, not physical travel).
- **Device:** **NOT TESTED** (physical travel not performed; altering production location prohibited).

### G. Location failure and recovery
- **Automated (invalid snapshot):** `G invalid snapshot yields no proposal and resolver resumes only
  after recovery` — blank-country AUTO ⇒ Unavailable ⇒ `null`; after a valid fix ⇒ Ready ⇒ proposal.
  **VERIFIED BY AUTOMATED TEST.**
- **Automated (permission):** `G permission revocation keeps Ready and does not fabricate a proposal`
  — revoke keeps validated Ready; eligibility unchanged; no invalid proposal.
  **VERIFIED BY AUTOMATED TEST.**
- **Device (revoke/re-grant):** `pm revoke` both + cold start ⇒ Home renders ("KOSOVO • PRISHTINA",
  prayer times, countdown), **no** recovery screen, 0 `FATAL`/`Location not ready`, scheduler not
  gated; `pm grant` restores. **VERIFIED ON PHYSICAL DEVICE** (Ready retention + recovery).
- **Device (invalid-snapshot Unavailable):** **NOT TESTED** this phase (inducing it would require
  altering production location data); covered by automated test and Phase 3.20 device evidence.

---

## 3. Preference Invariants (before / after)

Device snapshots (byte-identical before vs after all device scenarios):

| Preference | Before | After | Change |
|---|---|---|---|
| Calculation method | Regional Reference (Kosova) | Regional Reference (Kosova) | none |
| Fajr angle | 18.0° (derived, active Kosovo reference) | 18.0° | none (no angle key written) |
| Isha angle | 16.5° (derived) | 16.5° | none |
| Asr convention | Hanafi | Hanafi | none |
| Imsak offset | 10 min (engine metadata default) | 10 min | none (no imsak key written) |
| High-latitude rule | Middle of the night | Middle of the night | none |
| Manual corrections | not persisted (SetupState defaults 0) | unchanged | none (no writes) |
| Location mode | MANUAL | MANUAL | none |
| Timezone | Europe/Belgrade | Europe/Belgrade | none |
| Timezone provenance | manual | manual | none |

Automated: `preference invariants hold across detection and decision` asserts the **full**
`prayer_settings` and `location_settings` preference maps are identical across detection + decision,
the settings objects equal, and the calculation key set is exactly
`{calculationMethod, asrMadhab, highLatitudeRule}` (no angle/Imsak/correction keys introduced).
**VERIFIED BY AUTOMATED TEST** + **VERIFIED ON PHYSICAL DEVICE** (stored fields).

User acceptance never confers source verification: `accept()` refuses non-VERIFIED and never mutates
`verificationStatus` (automated, all-profiles test).

---

## 4. Unverified Profiles (every relevant region)

`all UNVERIFIED profiles remain unverified and never activate` iterates **xk, rs(Presheva), al, mk,
me, de(Diaspora)**. For each: status `UNVERIFIED`; `fajrAngle/ishaAngle/asrMadhab/imsakOffsetMinutes`
all null (no fabricated methodology); `accept()` ⇒ `false`; status stays `UNVERIFIED`;
`acceptedProfileId` null; active method and prayer map unchanged (no silent replacement, no official
label). **VERIFIED BY AUTOMATED TEST.** Device presentation of the UNVERIFIED badge/note/no-accept
was verified in Phase 3.21; not re-run on device this phase (**NOT TESTED** here).

---

## 5. Physical-Device Details

- Device: Google Pixel 8a (`akita`), Android 17 / API 37, build `CP4A.261105.040.A1`.
- Package `com.aistudio.takvimi.kwtp` v1.0 (`versionCode=1`, `minSdk=26`, `targetSdk=36`), debug APK.
- **Data preserved:** `adb install -r` only (no reinstall needed this phase; APK unchanged from 3.21);
  **no `pm clear`, no uninstall**; production location/prayer/confirmation stores never edited.
- Permission revoke/re-grant via `pm revoke`/`pm grant` (system permission state, not location data).
- Locale en-US. Screenshots: `/tmp/opencode/p322-revoked-ready.png`.
- Final state: permissions granted, location MANUAL xk/Prishtina, app usable, 0 location crashes.

---

## 6. Regression & Exact Test Results

Environment: OpenJDK 21.0.13.1, Gradle 9.3.1, `ANDROID_HOME=/home/alb/Android/Sdk`,
`bash ./gradlew --offline …`. Sequential tasks; no overlapping builds; no active Gradle terminated.
Focused 3.22 runtime tests run first, then the combined regression record.

**Combined `testDebugUnitTest`: BUILD SUCCESSFUL — 20 classes, 196 tests, 0 failures, 0 errors, 0 skipped.**

| Class | tests |
|---|---|
| RegionalRuntimeValidationTest (new, 3.22) | 10 |
| RegionalProfileConfirmationTest (3.21) | 15 |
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
| **TOTAL** | **196** |

Covers regional resolver, proposal persistence, location readiness/recovery, PrayerEngine,
calculation preferences, Qibla, and notifications/scheduling. No existing test deleted/weakened/skipped.
No protected calculation algorithm modified.

**Build:** `bash ./gradlew --offline assembleDebug` → **BUILD SUCCESSFUL** (no main-source change this
phase; APK identical to the validated 3.21 build).

**`P36DLocationTransitionTest` hang:** remains a documented pre-existing issue; **not** resolved here
(resolution belongs to Phase 3.23). The **full** suite was therefore **not** run to completion.
**Classification: BLOCKED.** The 196-test combined run is the authoritative green record.

---

## 7. Limitations

- Multi-region travel, verified-accept, and invalid-snapshot Unavailable were validated by **controlled
  automated simulation**, not physical travel / not on-device this phase (altering production location
  or data is prohibited). Device cells for B/C/D/E/F and invalid-G are **NOT TESTED** here; Phase 3.21
  device evidence is cited where it exists.
- No VERIFIED profile ships, so on-device verified acceptance is impossible; accept is mechanism-only.
- Fajr/Isha/Imsak/corrections are not independent persisted keys; invariance is evidenced by unchanged
  method/profile + absence of new parameter keys, not direct key comparison.
- Shqip proposal UI not exercised on-device (English verified in 3.21); Albanian resources present.
- Full unit suite blocked by the pre-existing P36D hang (Phase 3.23).

---

## 8. Protected-Boundary Confirmation

- No prayer formula, angle, methodology, Asr/Imsak/high-latitude algorithm change.
- No new regional calculation parameters; no UNVERIFIED activation; no verification inferred from
  acceptance; no BIK/NamazVakti bundling/licensing change.
- No frozen schema change (`location_settings`, `prayer_settings` untouched); confirmation store additive.
- Phase 3.20 write guards / readiness state machine unchanged; Phase 3.21 implementation unchanged.
- No data clearing / uninstall; no commit, push, deploy, publish, release; historical reports unmodified.
- Phase 3.23 **not** started.

**Outcome:** the Phase 3.21 regional proposal/confirmation flow behaves correctly under same-region
restart, region change, accept/reject/defer, travel-and-return, and location failure/recovery, with
all preference invariants held and every UNVERIFIED profile protected — validated by 196 green
automated tests (10 new runtime tests) plus Pixel 8a device evidence for restart, revocation/recovery,
and preference preservation.