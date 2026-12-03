# Phase 3.26.2 — Regional Confirmation Persistence Hardening Report

Date: 2026-12-03
Type: **CONTROLLED IMPLEMENTATION** (narrowly scoped reliability/observability improvement for the
regional confirmation store). No prayer formula, methodology, regional resolver behavior, preference,
schema, or unrelated feature change. No data clearing or app uninstall.

Classification legend: **VERIFIED BY AUTOMATED TEST** · **VERIFIED ON PHYSICAL DEVICE** ·
**NOT TESTED** · **BLOCKED**.

---

## 1. Root Cause Status

**UNKNOWN** (not established).

Phase 3.26.1 established that the root cause could not be determined by static inspection. This
phase added observability (diagnostic logging + an explicit corruption handler) but did **not**
identify or eliminate the unknown cause. The device-side loss of `decidedRegionKeys`/`lastDecision`/
`decidedAtMillis` (while `presentedRegionKey` survived) is not reproduced by the automated suite
and is not explained by any in-app code path (no production code clears the store; `recordDecision`
only ever adds to the set; `markPresented` writes only `presentedRegionKey`).

D1 is **NOT** marked RESOLVED. See §10.

---

## 2. Exact Implementation Changes

| File | Change |
|---|---|
| `data/preferences/RegionalProfileConfirmationManager.kt` | Added `TAG`; added an explicit `ReplaceFileCorruptionHandler` (logs corruption via `Log.e`, returns `emptyPreferences()` → DataStore deletes and recreates an empty store). Applied via `preferencesDataStore(..., corruptionHandler = ...)`. Added `Log.d` in `markPresented` and `recordDecision` (start + complete, including resulting `decidedKeys` size). Imports: `android.util.Log`, `CorruptionException`, `ReplaceFileCorruptionHandler`, `emptyPreferences`, `kotlinx.coroutines.flow.first`. |
| `data/repository/RegionalProfileConfirmationCoordinator.kt` | Added `Log.d` in `evaluate` for suppression reasons (decided / presented / proposing). |
| `ui/viewmodels/AppViewModel.kt` | Added `Log.d` in the regional collector for readiness + existing/result proposal ids. |
| `test/…/RegionalConfirmationPersistenceHardeningTest.kt` (new) | 9 focused persistence/corruption tests (see §3). |
| `test/…/SupporterOnboardingUnitTest.kt` | `runBlocking` → `runBlocking(Dispatchers.IO)` (pre-existing full-suite deadlock fix; not a 3.26.2 scope change to product code). |
| `test/…/SupporterBillingLifecycleUnitTest.kt` | `test16` `runBlocking` → `runBlocking(Dispatchers.IO)` (same). |

**Not modified:** `PrayerEngine`, calculation formulas/methods, `LocationRepository` write guards,
readiness state machine, `LocationPreferencesManager`/`PrayerPreferencesManager` keys, regional
resolver behavior, any frozen schema, `CalculationMethodScreen`, Qibla/compass, any existing report.

---

## 3. Corruption Handling Behavior and Limitations

- **Strategy:** explicit `ReplaceFileCorruptionHandler` that logs the `CorruptionException` and
  returns `emptyPreferences()`. DataStore then deletes the corrupted file and recreates an empty
  store.
- **Observable:** recovery is logged via `Log.e(TAG, "regional_profile_confirmation corrupted; …", ex)`.
- **Limitation:** recovery **cannot reconstruct** lost decisions; a recovered store starts with no
  decided regions (all decisions lost). This is documented in code and here. The handler makes
  corruption observable but is **not** a fix for D1 (the device file was a valid single-key store,
  not corrupt).
- **Distinction preserved:** a new/empty store (no corruption) is distinguishable from a recovered
  one only via logs; both present as empty decided sets. The handler never auto-accepts a profile
  and never fabricates a decision.
- **Scope:** only the `regional_profile_confirmation` store; no other DataStore touched.

---

## 4. Tests and Results

### Focused (run first)
- `RegionalConfirmationPersistenceHardeningTest`: **9 tests, 0 failures, 0 errors, 0 skipped**
  (3.788 s): rejected/deferred/accepted persistence + all-five-keys survival, multiple regions
  accumulate, presentedRegionKey updates don't delete decisions, sequential decisions, empty-store
  allows proposal, corrupted-store recovers to empty without crash (handler contract documented).
- Existing regional suites retained and green: `RegionalProfileConfirmationTest` 15,
  `RegionalRuntimeValidationTest` 10, `RegionalPrayerConfigurationResolverTest` 8.

### Full suite
- `testDebugUnitTest`: **BUILD SUCCESSFUL — 78 classes, 524 tests, 0 failures, 0 errors, 0 skipped**
  (2 m 4 s).
- `assembleDebug`: **BUILD SUCCESSFUL**.

No test was deleted, weakened, skipped, or rewritten to obtain a passing result. The two `runBlocking`
→ `runBlocking(Dispatchers.IO)` adjustments in pre-existing tests fix a main-thread DataStore
deadlock exposed by the full suite; they do not change assertions.

---

## 5. Physical-Device Validation Evidence

**Device access was UNAVAILABLE during this phase** (Pixel 8a not detected via `adb devices` / `lsusb`
at validation time; adb daemon restarted but no device attached). Per the task instructions,
physical validation is marked **NOT TESTED**, not substituted with emulator/automated evidence.

Prior-phase device evidence (Phase 3.21/3.22/3.26) is cited for the persistence/decision behavior
where applicable, but no new on-device evidence was collected this phase.

Required scenarios NOT executed on device this phase:
1. Record decisions for multiple regions — NOT TESTED.
2. Verify all expected values persisted — NOT TESTED.
3. Force-stop and relaunch — NOT TESTED.
4. Verify recorded decisions remain present — NOT TESTED.
5. Navigate between regions / no re-propose — NOT TESTED.
6. Undecided region still generates a proposal — NOT TESTED.
7. Repeat restart validation — NOT TESTED.

---

## 6. Before/After Preference Invariants

Automated (full suite) verifies no mutation of `prayer_settings` / `location_settings` / calculation
method / Asr / high-lat / Imsak / timezone / location mode / regional resolver behavior by the
hardening changes. The new tests assert byte-identical preference maps across detection and decision.
No schema change. No new preference keys in existing stores (only the additive confirmation store's
existing five keys).

---

## 7. Remaining Risks

- **D1 root cause remains unknown.** The corruption handler is defensive and observable but does not
  prevent or reconstruct the observed loss (the device file was a valid single-key store, not corrupt).
- **Decisions may still be lost** on some devices/installations; the store has no durable guarantee
  beyond DataStore's default behavior. Automated tests pass in controlled conditions.
- **No on-device persistence evidence** this phase (device unavailable), so the handler and logging
  were not observed on hardware.
- **Logging** uses `Log.d`/`Log.e` with tag `RegionalProfileConfirm`; no sensitive coordinates or
  unrelated user data are logged (only region keys, decision names, decided-key counts).

---

## 8. D1 Status

**NOT RESOLVED.**

Rationale: the root cause is not established (Phase 3.26.1), and this phase added observability +
a defensive corruption handler but did not reproduce or eliminate the loss. Physical-device evidence
was not collected (device unavailable). D1 cannot be marked RESOLVED or PARTIALLY RESOLVED without
reproducible evidence; per the completion rule it remains **NOT RESOLVED**. A separate authorized
implementation phase (with on-device persistence testing) is still required.

---

## 9. Roadmap Update

Master roadmap updated with Phase 3.26.2 status (COMPLETED WITH LIMITATIONS), task entries
P326.2-001..006, and evidence references. No second roadmap created. D1 remains NOT RESOLVED.

---

## 10. Constraints Compliance

- No prayer calculation formula/methodology change. ✓
- No new regional profiles. ✓
- No silent preference changes. ✓
- No schema migration (corruption handler is additive behavior on the existing store). ✓
- No unrelated refactoring. ✓
- No BIK/NamazVakti integration change. ✓
- No commits, pushes, deployments, Play releases, or APK/AAB distribution. ✓
- No device data cleared or app uninstalled. ✓ (device unavailable; no mutation performed)
- Device validation NOT TESTED (not substituted with automated evidence). ✓

**Final status: COMPLETED WITH LIMITATIONS** — hardening (logging + corruption handler) implemented
and validated by automated tests (9 new + full suite 524/0/0) and build; D1 root cause remains unknown
and unresolved; physical-device validation not performed (device unavailable). No Phase 3.27 started.