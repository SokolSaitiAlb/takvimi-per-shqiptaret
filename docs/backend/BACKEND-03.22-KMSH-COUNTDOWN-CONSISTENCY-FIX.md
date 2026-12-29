# BACKEND-03.22 — KMSH COUNTDOWN CONSISTENCY FIX

## 1. Original root cause

BACKEND-03.21 identified a misleading hybrid UI state:
- When KMSH prayer times are unavailable (`_kmshTodayTimes == null`), `AppViewModel.kmshNextPrayerFlow()` emitted `Triple("", "", "00:00:00")`.
- `HomeScreen` fell back to the Regional next-prayer name (e.g. `DREKA`) because `kmshNextName` was blank, but it still used the KMSH countdown because `"00:00:00"` is non-blank, parsing it to `0 sek`.
- Prayer list also fell back to Regional times.
- Result: Regional next prayer + "0 sek" countdown — misleading.

Root cause confirmed in source: `AppViewModel.kt` L396 (`emit(Triple("", "", "00:00:00"))`) and `HomeScreen.kt` L302 (`kmshCountdown.isNotBlank()` without checking `kmshNextName`).

## 2. Minimal implementation changes

### 2.1 AppViewModel.kt

- `kmshNextPrayerFlow()` null branch (L395-400): now emits `Triple("", "", "")` (empty) instead of `"00:00:00"`, consistent with the invalid/malformed branch. Comment updated.
- `nextPrayerCountdown` StateFlow initial value (L429): changed from `"00:00:00"` to `""` to avoid a transient "0 sek" hybrid before first computation.
- Preserved: cancellation propagation (flatMapLatest), flow lifecycle (while/delay), valid KMSH countdown calculation, timezone handling, date rollover, Regional behavior. No connectivity observer or retry added (out of scope).

### 2.2 HomeScreen.kt

- Countdown source selection (L302-308): now requires `kmshNextName.isNotBlank()` in addition to `kmshCountdown.isNotBlank()`. When KMSH next-prayer state is unavailable, countdown falls back to Regional (`prayerState.remaining*`), consistent with next name/time/list.

### 2.3 KmshCountdownCalculator.kt

- Added optional `now: ZonedDateTime? = null` parameter to `computeNext()` (default null → `ZonedDateTime.now(zone)`). Production behavior unchanged (default preserves original). Enables deterministic Dhuhr-boundary regression testing. No logic change.

### 2.4 New test file

- `app/src/test/java/com/example/KmshCountdownConsistencyTest.kt` (8 tests): Dhuhr boundary (at 11:42 → Ikindia 14:02, 8400s), before Dhuhr (Dreka 11:42, 60s), non-negative countdown, malformed → null, missing → null, valid schedule not "00:00:00" sentinel, Isha rollover → next-day Fajri positive.

## 3. Regression tests and results

- New: `KmshCountdownConsistencyTest` — 8 tests, all pass.
- Existing KMSH tests (7 files) — all pass.
- Full suite: 704 tests, 0 failed, 0 skipped, 0 errors, 89 test classes (was 697/88; +7 net new tests).

## 4. Build verification

- `:app:compileDebugKotlin`: BUILD SUCCESSFUL.
- `:app:testDebugUnitTest`: BUILD SUCCESSFUL (704/704).
- `:app:assembleDebug`: BUILD SUCCESSFUL.
- Warnings only: deprecation, opt-in (pre-existing).

## 5. Git preservation evidence

- Branch: `main`, HEAD: `4f4f863dde8c7ce405266228c2662a7f35163a55` (unchanged — no commit).
- Tracked modifications: 12 pre-existing + 3 modified source files (AppViewModel, HomeScreen, KmshCountdownCalculator).
- Untracked: pre-existing + new test file + docs/backend/ (this report).
- Staged: none. No commits/pushes. No destructive Git operations.

### SHA-256 of modified/created files

- `app/src/main/java/com/example/ui/viewmodels/AppViewModel.kt`: `091112C5AB547EEEA77E36A5AF6C91FD7F16B64CAB5F328D66EAED5982D8A94F`
- `app/src/main/java/com/example/ui/screens/HomeScreen.kt`: `2B3211F576306F33F6A2724A22F05C826E5FC20108566FC97B0CB02B03433E4C`
- `app/src/main/java/com/example/data/kmsh/KmshCountdownCalculator.kt`: `2999DD46EC7AE7FFD55493D9FFDC35A2730F11D3552FFB99CED811708D557FCE`
- `app/src/test/java/com/example/KmshCountdownConsistencyTest.kt`: `01C179DC629A6146B291CC2655F6F1E711C0C7C73BD7EC0D0D2686BC7F4357FE`

## 6. Remaining risks

- CD-3 (no network-recovery trigger): not addressed (out of scope). Recovery still requires app reopen/source/city change.
- CD-4 (tomorrow's Fajr reuse): not addressed (out of scope).
- CD-5 (no staleness indicator): not addressed (out of scope).
- D1/D2/offline physical verification: still pending (code defect fixed, but physical gates unchanged).
- R5 Edge Function parity: still open.
- Application ID, QUL licensing, backup/PITR, Auth reconciliation: unchanged.

## 7. RC gate impact

- CD-1 (misleading hybrid "0 sek") is now fixed at the source level. The hybrid state can no longer occur: unavailable KMSH data now yields an empty countdown, which HomeScreen treats as invalid → Regional countdown is used consistently with Regional next name/time/list.
- CD-2 (ambiguous sentinel) fixed: no "00:00:00" emitted as unavailable.
- This removes a code-level RC blocker ("KMSH can display misleading prayer data") for the countdown path.
- Physical gates (D1 real boundary, D2 rollover, offline) remain the primary RC blockers. CD-1 fix does not constitute physical verification.
- RC readiness: still NOT READY (physical gates pending). Production: still NOT READY.

## 8. Explicit statement that no production deployment occurred

No Supabase deployment, no Edge Function change, no database migration, no configuration change, no commit, no push, no release. All changes are local source/test files only. No production deployment occurred.

---

STOP. No further phases initiated. Report path: `docs/backend/BACKEND-03.22-KMSH-COUNTDOWN-CONSISTENCY-FIX.md`. All existing work preserved. HEAD `4f4f863d` unchanged. Tests 704/704. Build SUCCESSFUL.