# Phase 3.26.1 — Regional Profile Confirmation Persistence Investigation Report

Date: 2026-12-03
Type: **READ-ONLY INVESTIGATION**. No source code, test, configuration, schema, build, or existing
report was modified. No device data was modified.

Scope: determine whether regional confirmation decisions are actually persisted, restored, and respected
across process death, restart, and location changes; identify the exact cause of the Phase 3.26
observation D1 (decided-region keys apparently lost).

Classification legend: **VERIFIED BY AUTOMATED TEST** · **VERIFIED ON PHYSICAL DEVICE** ·
**NOT TESTED** · **BLOCKED** · **NOT ESTABLISHED**.

---

## 1. Investigation Summary

- **Reproduction status:** NOT REPRODUCED in a controlled environment. The automated tests that
  exercise the exact persistence path (`RegionalProfileConfirmationTest.process death and restart
  preserves the recorded decision`, `RegionalRuntimeValidationTest` restart scenarios) pass and
  verify that `recordDecision` survives a new manager instance over the same DataStore.
- **Root cause:** **NOT ESTABLISHED** by static inspection. No production code path removes or
  overwrites `decidedRegionKeys`; `recordDecision` only ever **adds** to the set. The device file
  is a valid, complete single-key store (`presentedRegionKey` only), which is consistent with either
  an OS/install-level reset of the `decidedRegionKeys`/`lastDecision`/`decidedAtMillis` keys or an
  app-level state in which those keys were never successfully committed for the lost regions. The
  available evidence does not distinguish these.
- **D1 is NOT marked resolved.** A separate authorized implementation phase is recommended.

---

## 2. Source-Code Paths and Line References

### Write path
- `RegionalProfileConfirmationManager.recordDecision(regionKey, decision, acceptedProfileId)` —
  `data/preferences/RegionalProfileConfirmationManager.kt:73-87`:
  ```
  preferences[DECIDED_REGION_KEYS] = (preferences[DECIDED_REGION_KEYS] ?: emptySet()) + regionKey
  preferences[LAST_DECISION] = decision.name
  preferences[DECIDED_AT_MILLIS] = System.currentTimeMillis()
  if (decision == ACCEPTED && acceptedProfileId != null) preferences[ACCEPTED_PROFILE_ID] = acceptedProfileId
  ```
  Only writer of `decidedRegionKeys`; merges, never removes.
- `RegionalProfileConfirmationCoordinator.accept/reject/defer` —
  `data/repository/RegionalProfileConfirmationCoordinator.kt:71-95` — call `recordDecision`.
- `AppViewModel.acceptRegionalProposal/rejectRegionalProposal/deferRegionalProposal` —
  `ui/viewmodels/AppViewModel.kt:54-75` — launch on `viewModelScope`, call coordinator, then clear
  `_regionalProposal`.
- UI entry points: `RegionalProfileProposalCard` accept/reject/defer buttons wired in
  `SettingsScreen` and `CalculationMethodBottomSheet` (HomeScreen) to the ViewModel functions.

### Read path
- `RegionalProfileConfirmationManager.stateFlow` — `…Manager.kt:49-60` maps the DataStore to
  `RegionalProfileConfirmationState` (presentedRegionKey, decidedRegionKeys, lastDecision,
  acceptedProfileId, decidedAtMillis).
- `RegionalProfileConfirmationCoordinator.evaluate(existingPending)` — `…Coordinator.kt:36-60`:
  gates on `locationRepository.isReady` + `currentSnapshot`; calls `resolver.propose(...)`; returns
  `null` if `key in state.decidedRegionKeys` or `key == state.presentedRegionKey`.
- `AppViewModel` collector — `ui/viewmodels/AppViewModel.kt:388-403`: on `Ready`, evaluates and
  publishes `_regionalProposal`; calls `markPresented` only for a **new** region's proposal.
- `markPresented` — `…Manager.kt:62-67`: writes **only** `PRESENTED_REGION_KEY` (does not touch
  `decidedRegionKeys`).

### Storage
- `val Context.regionalProfileConfirmationDataStore` — `…Manager.kt:23-25`, `preferencesDataStore(
  name = "regional_profile_confirmation")`. No `corruptionHandler` configured (default null).
- Keys — `…Manager.kt:41-47`: `presentedRegionKey`, `decidedRegionKeys`, `lastDecision`,
  `acceptedProfileId`, `decidedAtMillis`.

### App lifecycle
- `AppViewModel` is created once per activity (`ViewModelProvider(this)[AppViewModel::class.java]`
  in `MainActivity.onCreate`). `regionalProfileConfirmationManager` and `regionalProfileCoordinator`
  are constructed at ViewModel creation. The regional collector is launched in `init`.

---

## 3. Expected vs Actual Behavior

### Expected (per code contract + Phase 3.21/3.22)
- `recordDecision` atomically adds the region key to `decidedRegionKeys` and sets `lastDecision` /
  `decidedAtMillis`; `acceptedProfileId` is stored on ACCEPTED.
- Decisions survive process death and restart (DataStore persistence).
- A decided region never auto-proposes again; an undecided/new region can.

### Actual (device, Phase 3.26)
- Store file `regional_profile_confirmation.preferences_pb` is a valid 47-byte single-key store
  containing only `presentedRegionKey = kosovo_independent|xk`.
- `decidedRegionKeys`, `lastDecision`, `acceptedProfileId`, `decidedAtMillis` are **absent**.
- Consequently: the xk proposal stays suppressed (via `presentedRegionKey`), but the decision
  history is gone — a later return to a previously decided region (al, mk) would re-propose, and a
  new region's acceptance/rejection would be the only recorded decision.

### Automated vs device discrepancy
- Automated tests (`RegionalProfileConfirmationTest.process death and restart preserves the recorded
  decision`, `RegionalRuntimeValidationTest` travel/return) pass and verify persistence across a new
  manager instance over the same DataStore.
- Device shows loss. The available evidence does not reproduce the loss in a controlled environment.

---

## 4. Write/Read Trace and Cancellation Analysis

- `recordDecision` uses `context.regionalProfileConfirmationDataStore.edit { ... }`, which is a single
  atomic DataStore transaction. Partial commits are not possible through this API.
- `AppViewModel.rejectRegionalProposal/acceptRegionalProposal/deferRegionalProposal` launch on
  `viewModelScope` and call `coordinator.reject/accept/defer` (suspend) before clearing
  `_regionalProposal`. If the ViewModel is cleared mid-write, the coroutine is cancelled; DataStore
  `edit` is cancellation-aware and a cancelled edit does not commit. However, the Phase 3.22 device
  validation verified no-repeat-after-restart immediately after reject, so commits did occur then.
- No production code clears the store (`grep` found no `clear()` on `regionalProfileConfirmationDataStore`
  in `app/src/main`). `markPresented` writes only `PRESENTED_REGION_KEY` and never removes decided keys.
- No `corruptionHandler` is configured on the store. Default DataStore behavior on a
  `CorruptionException` is to **throw** (not silently recover); a thrown read would surface as an
  error in `stateFlow`, not a silent partial loss. The observed file is a complete, valid single-key
  store, not a truncated/corrupt one.
- Therefore the loss cannot be explained by an in-app code path that removes keys, nor by a partial
  DataStore transaction, nor by default corruption recovery (which deletes the whole file).

### Hypotheses (not confirmed)
1. **OS/install-level reset:** an `adb install -r` or app update triggered storage cleanup or a
   DataStore file replacement on this device, dropping all but the first key written after recovery.
2. **DataStore file recreation:** the store file was deleted/recreated (by the OS or a prior interrupted
   write) and only `presentedRegionKey` was re-written on the next launch (because `markPresented` is
   called only when a new proposal is presented, and a fresh store makes the xk proposal eligible again).
3. **A write path that was never durable:** `recordDecision` edits may have been issued but not
   flushed before a process death (DataStore writes are durable on `edit` completion, but an
   interrupted `edit` is cancelled, not committed). Phase 3.22's immediate restart test passed, making
   this less likely for the originally recorded decisions, but cannot be ruled out for later ones.

The available evidence does not distinguish these.

---

## 5. Impact on Regional Confirmation

- The xk proposal stays suppressed on this device (via `presentedRegionKey`), so no immediate
  re-prompt occurs.
- Decision history (REJECTED for xk/al/mk) is lost: a future return to a previously decided region
  (e.g., Tirana, Skopje) **will re-propose**, violating the "no repeated proposal for a dismissed
  region" expectation.
- `acceptedProfileId` / `lastDecision` are lost, so any future "accepted" profile cannot be relied
  upon on this device.
- Prayer and location preferences are **not** affected (method, Asr, angles, Imsak, location mode,
  timezone, coordinates all unchanged) — confirmed by before/after snapshots in Phase 3.26.
- No calculation or location behavior is corrupted; only the proposal-suppression history.

---

## 6. Whether Existing Decisions Can Be Lost

**Yes, they can be lost** — the device evidence shows they were (decided keys for al and mk plus
lastDecision/decidedAt are absent; only presentedRegionKey survives). Whether this is deterministic
or environment-specific is **not established**. Automated tests prove the code path persists decisions
across process death in controlled conditions, so the loss is not reproducible in the test environment
with current evidence.

---

## 7. Recommended Minimal Correction

**Do not implement now** (separate authorization required). Recommended for a future phase:

1. Add a `corruptionHandler` to `regionalProfileConfirmationDataStore` that logs and, if recovery is
   chosen, preserves as much state as possible (or at minimum logs the corruption) instead of
   silently recreating an empty store.
2. Add an instrumented/on-device persistence test that writes a decision, force-stops, and verifies
   all five keys survive (reproducing the D1 environment).
3. Add defensive logging in `recordDecision` and `markPresented` (write start/complete + resulting
   state) to capture whether edits complete on device.
4. Consider whether `decidedRegionKeys` should be re-derived from `lastDecision`+region on read, or
   whether a single consolidated record (all keys in one edit, already the case) is sufficient; the
   edit is already atomic, so the issue is at the file/OS level, not transaction level.
5. Do **not** change the frozen `location_settings`/`prayer_settings` schemas; the confirmation store
   is additive and may be hardened independently.

---

## 8. Regression Test Requirements (for the future implementation phase)

- Persist a decision, force-stop, restart, and assert all five keys survive (on-device/instrumented).
- Repeat for accept/reject/defer and for multiple regions; assert decided keys accumulate.
- Verify a return to a decided region does not re-propose after restart.
- Verify an undecided/new region still proposes.
- Verify no preference mutation (prayer/location store maps identical) across the whole flow.
- Keep the existing 15 `RegionalProfileConfirmationTest` + 10 `RegionalRuntimeValidationTest` tests
  (do not weaken).

---

## 9. Whether a Separate Implementation Phase Is Necessary

**Yes.** The root cause is not established by static inspection, and the loss is not reproducible in
the automated environment. A separate authorized implementation phase is required to add logging,
corruption handling, and an on-device persistence test, and to determine whether the loss is a
DataStore file-lifecycle issue or an app-level state issue. Until then, D1 remains unresolved and the
master roadmap must reflect that decisions may not be durable on all devices.

---

## 10. Update to Master Roadmap

The roadmap is updated (see §11) to record D1 as **INVESTIGATED — root cause not established;
recommended separate implementation phase** (not resolved), with the investigation evidence and the
new task IDs below. D1 is not marked resolved.

New/updated task entries:
- `P326.1-001` Investigate confirmation-store persistence loss (D1) — P1 — INVESTIGATED (not resolved) — evidence: this report.
- `P326.1-002` Add DataStore corruption handling + logging to confirmation store — P1 — NOT STARTED (authorized implementation phase required).
- `P326.1-003` On-device persistence test (force-stop + restart) — P1 — NOT STARTED.
- `P326.1-004` Verify decided-key retention across app update — P2 — NOT STARTED.