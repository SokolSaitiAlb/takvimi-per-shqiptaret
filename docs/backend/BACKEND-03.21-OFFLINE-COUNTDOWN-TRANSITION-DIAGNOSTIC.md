# BACKEND-03.21 — OFFLINE COUNTDOWN & PRAYER TRANSITION DIAGNOSTIC AUDIT

## 1. Executive summary

- **READ-ONLY diagnostic.** No source, tests, Supabase, or Git state modified. Only this report created.
- **Root cause identified (source-proven):** The observed `DREKA` + `0 sek` while offline is a **hybrid UI state**, not a real zero countdown. When KMSH times are unavailable (cache beyond 2h stale, fetch failed), `AppViewModel.kmshNextPrayerFlow()` emits `Triple("", "", "00:00:00")`. `HomeScreen` then uses the Regional next-prayer name (`DREKA`) because `kmshNextName` is blank, but it uses the KMSH countdown `"00:00:00"` because it is non-blank, parsing it to `0 sek`. The prayer list also falls back to Regional times. Result: Regional prayer list + Regional next name + `0 sek` countdown — misleading.
- **The ticker does not depend on the network.** `kmshNextPrayerFlow()` runs a local `while (true)` loop with `delay(1000)`, recomputing from cached `KmshPrayerTimes` + `ZonedDateTime.now(zone)`. No network call in the loop. But when times is `null`, it emits a constant `"00:00:00"` instead of recomputing.
- **Cached KMSH schedule is retained only within 2h stale age.** Beyond that, `syncToday` fails and `_kmshTodayTimes` becomes `null`. With last sync at 00:44 and observation ~11:xx (~10h), cache was far beyond 2h stale → null → hybrid state. This matches the observation.
- **Recovery on Wi-Fi return** requires re-collection of the KMSH flows (app reopen, source toggle, or city change). There is no network-connectivity observer; `kmshNextPrayerFlow` does not re-fetch. The observed recovery (`3 orë, 12 min, 17 sek`) is consistent with an app reopen/re-collection triggering `syncToday`, which then succeeded and repopulated times.
- **Dhuhr→Ikindia transition logic is correct** in `KmshCountdownCalculator`: `isAfter(now)` is strict, so at exactly 11:42 Dhuhr is skipped and Ikindia (14:02) becomes next with a positive countdown. No stuck-at-`DREKA` from this path. But the hybrid null-branch can mask transitions.
- **Isha→next-day Fajr logic** uses `LocalDate.now(zone).plusDays(1)` with today's Fajr time — a code-level limitation (tomorrow's Fajr not fetched).
- **Confirmed defects: 2 (hybrid display; ambiguous "00:00:00").** Suspected risks: 4. Missing regression tests: 5.
- **RC impact:** The hybrid `0 sek` is a misleading-prayer-data condition (RC acceptance criterion: "KMSH can display incorrect or misleading prayer data"). Recommend fixing in a separate authorized implementation phase before RC. Not a physical-verification gap, but a code defect.

## 2. Repository state and HEAD

- Branch: `main`, HEAD: `4f4f863dde8c7ce405266228c2662a7f35163a55` (unchanged).
- Tracked modifications: 12 files (unchanged). Untracked: kmsh/, tests, docs/backend/, supabase/.
- No commits/pushes. This phase added only `docs/backend/BACKEND-03.21-OFFLINE-COUNTDOWN-TRANSITION-DIAGNOSTIC.md`.

## 3. Files inspected

- `app/src/main/java/com/example/data/kmsh/KmshCountdownCalculator.kt` (L1-60)
- `app/src/main/java/com/example/data/kmsh/KmshPrayerRepository.kt` (L1-140)
- `app/src/main/java/com/example/data/kmsh/KmshCache.kt` (L1-80)
- `app/src/main/java/com/example/data/kmsh/KmshApiClient.kt` (L1-180)
- `app/src/main/java/com/example/data/kmsh/KmshPrayerTimes.kt`
- `app/src/main/java/com/example/data/kmsh/PrayerTimeSource.kt`
- `app/src/main/java/com/example/ui/viewmodels/AppViewModel.kt` (L333-451)
- `app/src/main/java/com/example/ui/screens/HomeScreen.kt` (L190-335)
- `app/src/test/java/com/example/KmshParsingUnitTest.kt`
- `app/src/test/java/com/example/KmshViewModelIntegrationTest.kt`
- `app/src/test/java/com/example/KmshCacheUnitTest.kt`
- `app/src/test/java/com/example/KmshRepositoryCoalescingTest.kt`
- `app/src/test/java/com/example/KmshApiClientContractTest.kt`
- Existing reports: BACKEND-03.13, 03.17, 03.18, 03.19, 03.20.

## 4. Exact KMSH countdown data flow

```
KMSH Edge Function (today action)
  → KmshApiClient.fetchToday() [retry, parse KmshPrayerTimes]
  → KmshPrayerRepository.syncToday() [cache check (fresh 5min / stale 2h) → fetch or stale fallback → coalescer]
  → _kmshTodayTimes: MutableStateFlow<KmshPrayerTimes?>  (AppViewModel L55)
  → kmshNextPrayerFlow() [while(true): computeNext(times) or emit sentinel; delay(1000)]  (AppViewModel L383-392)
  → nextPrayerName / nextPrayerTime / nextPrayerCountdown StateFlows (flatMapLatest on prayerTimeSource)  (L402-426)
  → HomeScreen collects (L193-196) → nextName/nextTime/countdown logic (L280-307) → countdownFormatted (L311-331)
```

### State emissions (exact conditions)

| Condition | `_kmshTodayTimes` | `kmshNextPrayerFlow` emits | `nextPrayerName` | `kmshCountdown` | HomeScreen result |
|---|---|---|---|---|---|
| KMSH selected, times loaded, future prayer | times | `(name, time, remaining)` | name | "HH:MM:SS" | KMSH next name + countdown |
| KMSH selected, times loaded, past Isha | times | `("Fajri", fajr, remainingToTomorrow)` | "Fajri" | "HH:MM:SS" | KMSH Fajri + countdown (tomorrow's fajr reused) |
| KMSH selected, times loaded, malformed | times | `("", "", "")` | "" | "" | regional next name + regional countdown |
| KMSH selected, times == null (no cache / fetch failed) | null | `("", "", "00:00:00")` | "" | "00:00:00" | **HYBRID: regional next name + "0 sek"** |
| KMSH selected, times null, before first compute (initial) | null (initial) | initial stateIn "00:00:00" | "Imsaku" (initial) | "00:00:00" | transient hybrid |
| Regional selected | n/a | n/a (flow not collected) | regional | regional | full regional |

### Key code references

- `AppViewModel.kt` L54-57: `_kmshTodayTimes` MutableStateFlow, nullable.
- `AppViewModel.kt` L333-347: `init` combine(prayerTimeSource, citySelectionFlow) → syncToday → `_kmshTodayTimes.value = res.getOrNull()` (null on failure).
- `AppViewModel.kt` L383-392: `kmshNextPrayerFlow()` — null branch emits `Triple("", "", "00:00:00")`.
- `AppViewModel.kt` L402-426: nextPrayerName/Time/Countdown via flatMapLatest, stateIn Lazily with initial "Imsaku"/""/"00:00:00".
- `AppViewModel.kt` L427-446: todayPrayerList — on KMSH failure emits emptyList → HomeScreen falls back to regional prayer list (L235).
- `HomeScreen.kt` L235-239: todayPrayers = KMSH if non-empty else regional.
- `HomeScreen.kt` L280-289: nextName/nextTime = KMSH if non-blank else regional.
- `HomeScreen.kt` L302-307: countdown uses KMSH if `kmshCountdown.isNotBlank()` — "00:00:00" is non-blank → parses to 0,0,0 → "0 sek".
- `KmshCountdownCalculator.kt` L23-52: computeNext, isAfter strict, rollover to tomorrow's Fajr.

## 5. Offline behavior analysis

- **Ticker continues locally.** `kmshNextPrayerFlow` uses `ZonedDateTime.now(zone)` each second; no network. It keeps emitting as long as `_kmshTodayTimes` is non-null.
- **When times becomes null** (cache expired >2h or fetch failed), ticker emits constant "00:00:00" every second. No countdown progression.
- **Cached schedule retained only within 2h stale age** (`KmshCache.TODAY_MAX_STALE_MS = 2h`). Beyond that, `todayStaleAllowed` returns null → `syncToday` returns failure → `_kmshTodayTimes = null`.
- **No distinction in UI:** valid zero, expired, missing, unavailable, and stale are not distinguished. "00:00:00" is ambiguous.
- **No network-connectivity observer.** `AppViewModel` has no connectivity callback. Recovery is not automatic on network return unless flows are re-collected (app reopen, source toggle, city change).
- **No staleness indicator.** Even when stale cache (within 2h) is used, UI shows no "stale" marker.

## 6. Wi-Fi recovery analysis

- **Trigger:** Re-collection of `todayPrayerList` / `kmshNextPrayerFlow` (app reopen or source/city change) → `syncToday` → on success (network restored) → `_kmshTodayTimes` repopulated → `computeNext` recomputes → countdown recovers to "3 orë, 12 min, 17 sek".
- **Not automatic** on network return while app stays in foreground with flows already collected (no connectivity observer, no retry loop). This is a residual risk: a user who stays in the app after network returns may not see recovery until reopening.
- The observed recovery is consistent with the user reopening the app or triggering re-collection. Cannot confirm from source alone (no telemetry). Hypothesis, not proven.

## 7. Dhuhr → Ikindia transition analysis

- `computeNext` (L41): `parsed.firstOrNull { it.second.isAfter(now) }`. `isAfter` is strict. At exactly 11:42:00, Dhuhr's ZonedDateTime is NOT after now → skipped. Next = Ikindia (14:02). Countdown jumps to ~2h20m. No "0 sek" from this path.
- **At 11:41:59:** Dhuhr is next, countdown = 1s → emitted "0 orë, 0 min, 1 sek" → HomeScreen "1 sek". At 11:42:00: Ikindia, ~2h20m. No zero-countdown state from a valid schedule.
- **Conclusion:** The observed "0 sek" cannot come from a valid cached schedule at the Dhuhr boundary. It must come from the null branch (times == null) or initial state. Confirmed.
- **Risk:** If KMSH data is null at the Dhuhr boundary, the hybrid state shows Regional next name (DREKA) + "0 sek" + Regional prayer list, masking the transition. This is the confirmed defect.

## 8. Isha → next-day Fajr analysis

- Rollover branch (L44-47): `LocalDate.now(zone).plusDays(1)` + today's Fajr time. Returns "Fajri" with tomorrow's date.
- **Countdown:** positive (now ~18:00 → tomorrow ~05:19 ≈ 11h). Non-negative.
- **Limitation:** tomorrow's Fajr time = today's Fajr time. If KMSH publishes different Fajr for tomorrow (seasonal/DST), display is approximate. `syncToday` fetches only today. No next-day fetch exists.
- **No silent Regional substitution:** source-aware flows; nextPrayerName returns "Fajri" (KMSH) when times non-null. When times null, nextName "" → regional fallback (could show regional next prayer, e.g., a regional "Fajri" at different time) — hybrid risk again.
- **UI/ViewModel sync:** flatMapLatest on source; while loop 1s. Should stay synchronized. No observed desync in code.

## 9. Timezone and date-rollover analysis

- `ZoneId.of(times.timezone)` — if invalid tz, throws → computeNext returns null → empty Triple. Safe.
- `LocalDate.now(zone)` uses device clock interpreted in city zone. Device timezone is `Europe/Skopje` (CET, same offset as `Europe/Belgrade` currently). If device clock is wrong, `now` is wrong → countdown wrong. But no clock change made.
- `ZonedDateTime.of(LocalDate.now(zone), lt, zone)` attaches today's date to prayer time. Correct for today.
- Date rollover: `plusDays(1)` on LocalDate. Correct for tomorrow. But uses today's fajr time (limitation above).

## 10. HomeScreen source-consistency analysis

- **Prayer list (L235-239):** KMSH if `kmshTodayPrayers.isNotEmpty()` else Regional. So when KMSH unavailable, Regional times shown. Acceptable (no fabrication), but combined with "0 sek" countdown is misleading.
- **Next name/time (L280-289):** KMSH if non-blank else Regional. When KMSH null → regional next name. Consistent with prayer list (both regional).
- **Countdown (L302-307):** KMSH if `kmshCountdown.isNotBlank()`. "00:00:00" is non-blank → uses it → "0 sek". **Inconsistent** with name/time (which fell back to regional). This is the hybrid defect: countdown does not fall back to regional when it is the sentinel "00:00:00".
- **Countdown format (L311-327):** remS > 0... else "$remS sek". For 0,0,0 → "0 sek".
- **hasResolvedNextPrayer (L308-309):** uses regional nextObligatoryName + displayedPrayers (regional). So `hasResolvedNextPrayer` can be true (regional) while countdown is "0 sek" (KMSH sentinel). Inconsistent.

## 11. Confirmed defects

### CD-1: Hybrid countdown display (Medium)
- **File:** `app/src/main/java/com/example/ui/screens/HomeScreen.kt` L280-307.
- **Code behavior:** `nextName`/`nextTime` fall back to Regional when `kmshNextName` is blank, but `countdown` uses `kmshCountdown` whenever non-blank. The null branch emits `"00:00:00"` (non-blank), so countdown becomes "0 sek" while name/time are Regional.
- **Consequence:** Misleading UI: shows Regional next prayer (DREKA) + "0 sek" countdown, implying the prayer is imminent when it is not. Violates "KMSH can display incorrect or misleading prayer data" RC criterion.
- **Severity:** Medium. **Proven by:** source inspection (L280-307, L302-307) + observed device behavior (DREKA + 0 sek).
- **Not a data-corruption defect:** prayer *times* shown are Regional (correct for regional), only the countdown is wrong.

### CD-2: Ambiguous sentinel "00:00:00" (Medium)
- **File:** `app/src/main/java/com/example/ui/viewmodels/AppViewModel.kt` L388 (`Triple("", "", "00:00:00")`) vs L390 (`Triple("", "", "")`).
- **Code behavior:** The null branch and the invalid branch emit different countdown sentinels. "00:00:00" is indistinguishable from a real zero countdown in `formatCountdown` output. The invalid branch emits "" (correctly falls back to regional countdown).
- **Consequence:** Inconsistent fallback; "00:00:00" is treated as valid by HomeScreen's `isNotBlank()` check.
- **Severity:** Medium. **Proven by:** source inspection (L383-392).

### CD-3: No network-recovery trigger (Low-Medium)
- **File:** `app/src/main/java/com/example/ui/viewmodels/AppViewModel.kt` (no connectivity observer; `kmshNextPrayerFlow` L383-392 does not re-fetch).
- **Code behavior:** `_kmshTodayTimes` is only updated by `init` combine (source/city change) and `todayPrayerList` collection. On network return without app reopen, times stays null → hybrid persists.
- **Consequence:** User may see stale/hybrid state after connectivity restored until app reopen.
- **Severity:** Low-Medium. **Proven by:** source inspection (no ConnectivityManager/NetworkCallback usage). Suspected: observed recovery may have involved app reopen (not confirmed).

### CD-4: Tomorrow's Fajr reuse (Low)
- **File:** `KmshCountdownCalculator.kt` L45; `KmshPrayerRepository.syncToday` L42-58.
- **Code behavior:** Rollover reuses today's Fajr time for tomorrow. No next-day fetch.
- **Consequence:** Approximate Fajr time near DST/seasonal changes.
- **Severity:** Low. **Proven by:** source inspection.

### CD-5: No staleness indicator (Low)
- **File:** `HomeScreen.kt` (no stale marker); `KmshCache` (stale age tracked but not exposed to UI).
- **Consequence:** User cannot tell if displayed KMSH data is stale.
- **Severity:** Low. **Proven by:** source inspection.

## 12. Suspected risks requiring runtime verification

1. **Exact timestamp of observed "0 sek"** not independently established. Hypothesis: ~11:xx (cache >2h stale). Consistent with code but not proven by logs.
2. **Whether recovery was automatic or via app reopen.** No connectivity observer in code; hypothesis: reopen. Not proven (no telemetry).
3. **Whether the device's clock was accurate** relative to `Europe/Belgrade`. Assumed correct; no clock change made.
4. **Whether stale cache within 2h would have shown a valid (but stale) countdown** instead of "0 sek". Code says yes (stale fallback returns success → times populated → countdown works). Not runtime-verified offline.
5. **Whether HomeScreen's prayer *list* showed Regional or KMSH times** during the observed offline state. Code says Regional (empty KMSH list → fallback). Not confirmed by screenshots (only countdown/next prayer captured).

## 13. Missing regression tests

1. **Hybrid display test:** When KMSH times is null, HomeScreen must NOT display "0 sek" alongside a Regional next-prayer name. Should fall back to Regional countdown entirely (or show unavailable state).
2. **Sentinel consistency test:** `kmshNextPrayerFlow` null and invalid branches should emit identical sentinel (empty countdown), verified by unit test.
3. **Stale-cache offline test:** When stale cache within 2h, countdown continues using cached times (not "0 sek"). (Partially covered by KmshRepositoryCoalescingTest; UI-level not covered.)
4. **Network recovery test:** After fetch failure, a subsequent successful sync (simulated) repopulates times and countdown recovers without app restart. (Not covered.)
5. **Rollover accuracy test:** Tomorrow's Fajr uses correct next-day time (requires next-day fetch; currently not implemented, so test would document limitation).
6. **Staleness indicator test:** If implemented, verify stale marker shown when data older than TTL.

## 14. Recommended minimal corrective scope (recommendations only; no implementation)

Priority 1 (RC-relevant, misleading data):
- **Fix CD-1/CD-2:** In `kmshNextPrayerFlow`, emit `Triple("", "", "")` (empty) in the null branch (consistent with invalid branch). In `HomeScreen`, treat `kmshCountdown` as valid only when `kmshNextName.isNotBlank()` (i.e., gate countdown on next-name presence). This makes the countdown fall back to Regional when KMSH data is unavailable, eliminating the hybrid "0 sek".
- Estimated scope: 2-4 lines in AppViewModel + 1 condition in HomeScreen. No protected module changes.

Priority 2 (reliability):
- **Fix CD-3:** Add a lightweight retry/re-sync trigger when network returns (e.g., re-run syncToday on a periodic timer or on app foreground). Or document that recovery requires app reopen.
- **Fix CD-4:** Fetch next-day times for rollover, or document the approximation.

Priority 3 (UX):
- **Fix CD-5:** Add a "last synced" staleness indicator in HomeScreen/Settings when KMSH data is older than TTL.

No implementation authorized in this phase.

## 15. RC gate impact

- The hybrid "0 sek" defect (CD-1) is a **misleading-prayer-data condition**, which the RC acceptance criteria explicitly block ("KMSH can display incorrect or misleading prayer data"). Therefore CD-1 is an **RC-relevant finding**, not merely a UX nit.
- However, CD-1 is a code defect, not a physical-verification gap. It can be fixed in a small authorized implementation phase. Until fixed or explicitly accepted by the owner, it contributes to "RC NOT READY."
- D1/D2/offline physical gates (R1, R2, R9) remain the primary RC blockers. CD-1 adds a code-level blocker that should be resolved alongside them.
- Production readiness additionally requires parity gap (R5), app ID (R7), QUL (R8), backup/PITR (R4), Auth reconciliation (R13-R15).

## 16. Final verdict

- **Confirmed defects:** CD-1 (hybrid display, Medium), CD-2 (ambiguous sentinel, Medium), CD-3 (no recovery trigger, Low-Medium), CD-4 (tomorrow Fajr reuse, Low), CD-5 (no staleness indicator, Low).
- **Physical verification:** D1 PARTIAL (calc verified, boundary not observed), D2 NOT RUN, offline PENDING (lock screen blocked).
- **Automated tests:** 697/697 pass (0 fail/skip/err, 88 classes). No new tests added.
- **RC decision:** NOT READY — RC GATE OPEN. Physical gates (D1, D2, offline) + code defect (CD-1) remain.
- **Production decision:** NOT READY.

### Exact next actions
1. Authorize a small implementation phase to fix CD-1/CD-2 (2-4 lines + 1 condition) and add regression tests (missing tests 1-2).
2. Owner performs D1 real boundary observation (procedure in BACKEND-03.20 Sec. 4.4).
3. Owner performs D2 Isha→Fajr observation (procedure in BACKEND-03.20 Sec. 5.4).
4. Owner performs offline verification (procedure in BACKEND-03.20 Sec. 6.4; unlock device first).
5. Owner authorizes Edge Function deployment (R5).
6. Owner decides app ID, QUL licensing, backup/PITR, Auth reconciliation.

---

STOP. No implementation performed. No tests added/modified. No Supabase changes. No deployment. No commits/pushes. All existing work preserved. Report path: `docs/backend/BACKEND-03.21-OFFLINE-COUNTDOWN-TRANSITION-DIAGNOSTIC.md`.