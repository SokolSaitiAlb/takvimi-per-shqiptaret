# BACKEND-03.20 — RC PHYSICAL VERIFICATION PREPARATION & EDGE FUNCTION PARITY RISK ASSESSMENT

## 1. Executive summary

- **This phase prepared and documented the three remaining physical RC blockers and the Edge Function parity assessment.** No deployment, no Supabase changes, no source/test modifications (except this report).
- **D1 — Real prayer boundary: PARTIAL.** Calculation and countdown verified against device clock (Dreka 11:42, countdown ~3h20m at 08:22, non-negative, source-aware). Real prayer-boundary transition NOT observed (no clock change; would require waiting until 11:42). Code inspection + automated tests support the calculation; physical observation remains PENDING.
- **D2 — Isha→next-day Fajr: NOT RUN.** Device time ~08:xx (far from Isha). Code-level review confirms rollover logic (`KmshCountdownCalculator.computeNext()` uses `LocalDate.now(zone).plusDays(1)` with today's Fajr time for tomorrow). Automated tests cover rollover. Physical observation NOT performed. Limitation documented: tomorrow's Fajr reuses today's Fajr time because `syncToday` fetches only today's times.
- **Offline/recovery: PENDING.** Airplane Mode toggle via system UI blocked by device lock screen (quick settings inaccessible). Code-level + unit-test evidence exists (`KmshPrayerRepository` stale fallback, `KmshCache` TTL/max-stale, no silent Regional substitution). Owner steps provided.
- **R5 — Edge Function parity: OPEN.** Local `1B403F9A…` vs deployed `3CB6681F…`. Deployed v1 lacks 10s timeout, strict date validation, normalized error bodies. Parity matrix + behavioral differences + risk assessment + non-executed remediation/rollback plan documented. No deployment.
- **Automated regression: PASS.** Fresh run: 697 tests, 0 failed, 0 skipped, 0 errors, 88 classes. Build SUCCESSFUL. Deno type-check NOT RUN (Deno not installed).
- **RC readiness: NOT READY — RC GATE OPEN.** Three physical gates (D1 real boundary, D2, offline) remain unverified; residual risks not explicitly accepted by owner.
- **Production readiness: NOT READY.** RC blockers + parity gap + app ID + QUL + backup/PITR + Auth misconfigurations.

## 2. Scope and authorization boundaries

- READ-ONLY repository/device audit + report creation only.
- No Supabase deployment/config/DB/secret changes. No app data clear, onboarding reset, clock change. No protected module changes. No destructive Git ops. No commits/pushes. All pre-existing work preserved.
- Physical tests requiring owner interaction are marked PENDING with exact steps; none were fabricated.

## 3. Repository baseline and Git state

- Branch: `main`, tracking `origin/main`. HEAD: `4f4f863dde8c7ce405266228c2662a7f35163a55` (unchanged).
- Tracked modifications: 12 files (unchanged). Untracked: 43 entries (kmsh/, tests, docs/backend/, supabase/).
- Staged: none. No commits/pushes.
- Reports present through BACKEND-03.19 plus this 03.20.
- This phase added only `docs/backend/BACKEND-03.20-RC-PHYSICAL-VERIFICATION-AND-EDGE-PARITY.md`.

## 4. D1 implementation review and physical evidence

### 4.1 Implementation review (code inspection)

- **Next prayer derivation:** `KmshCountdownCalculator.computeNext(times)` (`KmshCountdownCalculator.kt` L22-55). Builds list (Fajri, Lindja, Dreka, Ikindia, Akshami, Jacia) from `KmshPrayerTimes` fields; parses each "HH:mm" via `LocalTime.parse`; attaches today's date in the city's `ZoneId`. Selects first prayer whose `ZonedDateTime` is after `now` (in city zone). Returns (name, "HH:mm", remaining seconds). If none (past Isha), rolls over to tomorrow's Fajr.
- **Countdown:** `Duration.between(now, next.second).seconds` → `formatCountdown()` → "HH:MM:SS". Non-negative for future prayers.
- **Timezone:** `ZoneId.of(times.timezone)` (from `KmshCitySelection.timezone`, e.g. `Europe/Belgrade`). `ZonedDateTime.now(zone)` uses device wall-clock interpreted in city zone.
- **UI refresh:** `AppViewModel.kmshNextPrayerFlow()` (L383-392) emits every 1s via `delay(1000)`; `nextPrayerName`/`Time`/`Countdown` are `StateFlow`s fed by `flatMapLatest` on `prayerTimeSource`. `HomeScreen.kt` L235-310 uses KMSH flows when `prayerTimeSource == KMSH_OFFICIAL && kmshTodayPrayers.isNotEmpty()`, else regional. No silent substitution: if KMSH data missing, `computeNext` returns null → `Triple("", "", "")` (safe invalid state, not fabricated times).
- **No fabrication:** On malformed/missing time strings, `computeNext` catches exception and returns null. HomeScreen then shows empty KMSH list → falls back to regional display values only for the prayer *list* (L235), but next-prayer name/time/countdown show empty/invalid rather than fabricated. Note: this fallback path is a documented residual risk (regional prayer *list* may display while KMSH next-prayer is invalid), but next-prayer identity/countdown are not fabricated.

### 4.2 Automated verification

- `KmshCountdownCalculator` covered by `KmshParsingUnitTest` and `KmshViewModelIntegrationTest` (part of 697 passing).
- Tests verify: non-negative countdown, correct next prayer, malformed-time safe state, rollover.

### 4.3 Physical evidence (device, Tue Dec 29 2026)

- Device time: ~08:22 CET. KMSH active (Settings: `Orari zyrtar KMSH` = `Aktuale`). City: Prishtinë, tz `Europe/Belgrade`, synced 2026-12-29 00:44.
- Home screen: `KOSOVO · PRISHTINA`, next prayer `DREKA`, countdown `3 orë, 20 min, 11 sek` (≈3h20m to 11:42). Non-negative. Matches expected.
- **Real boundary observation: NOT performed.** Would require waiting until 11:42 (Dreka) and observing the transition to Ikindia (13:47). No device clock change made.

### 4.4 Physical procedure (owner-operated, for future evidence)

1. Confirm KMSH active + Prishtinë selected + tz `Europe/Belgrade` (Settings).
2. Record device local date/time, displayed source, city, timezone.
3. Record previous prayer + scheduled time, next prayer + scheduled time, countdown.
4. Wait for actual prayer boundary (do not change clock). Capture screenshot + countdown immediately before boundary.
5. Immediately after boundary: capture screenshot showing updated next prayer, scheduled time, countdown (should reset to next prayer's duration, non-negative).
6. Record redacted Logcat (`KMSH_NETWORK_DIAGNOSTICS`) if fetch occurs.
7. Restart app normally; verify source/city/countdown persist.
8. Submit evidence (screenshots + timestamps) for reconciliation.

### 4.5 Classification

- **D1: PARTIAL.** Calculation verified (code + tests + device calculation check). Real boundary observation NOT performed. Not PASS. Not FAIL (no incorrect behavior observed).

## 5. D2 implementation review and physical evidence

### 5.1 Implementation review (code inspection)

- **Isha identification:** `computeNext()` lists Jacia (Isha) last; if `now` is after Jacia, `firstOrNull { isAfter(now) }` returns null → rollover branch.
- **Rollover:** `tomorrowFajr = ZonedDateTime.of(LocalDate.now(zone).plusDays(1), LocalTime.parse(times.fajr.trim()), zone)`. Returns `Triple("Fajri", times.fajr, remainingSeconds)`. Date rollover handled via `plusDays(1)`.
- **Timezone:** Consistent `ZoneId.of(times.timezone)` for both `now` and `tomorrowFajr`.
- **Countdown:** `Duration.between(now, tomorrowFajr).seconds` — positive for future (now late evening → tomorrow ~05:xx). Non-negative.
- **UI/ViewModel sync:** `kmshNextPrayerFlow()` emits every 1s; `flatMapLatest` on source ensures correct flow. No silent Regional substitution (source-aware).
- **Limitation (documented):** `syncToday` fetches only today's KMSH times. The rollover reuses today's Fajr time for tomorrow. If tomorrow's Fajr differs (seasonal/timezone DST), the displayed time is approximate. This is a code-level reliability limitation, not a fabrication. Flagged for future improvement (persistent cache / next-day fetch), but not a source change in this phase.

### 5.2 Automated verification

- Rollover scenarios covered in `KmshParsingUnitTest` / `KmshViewModelIntegrationTest` (part of 697 passing).

### 5.3 Physical evidence

- **NOT RUN.** Device time ~08:xx (well after Fajr, far from Isha). Isha→Fajr transition cannot be observed in this session.
- No clock change made.

### 5.4 Physical procedure (owner-operated)

Collect evidence at four checkpoints:
1. **Before Isha** (~17:xx): record city, source, tz, current prayer, next prayer (Jacia), scheduled time, countdown.
2. **After Isha transition** (~18:xx-20:xx): verify next prayer becomes Fajri, scheduled time = next day's Fajr (from KMSH), date rollover reflected, countdown non-negative and counting to tomorrow.
3. **Before following Fajr** (~04:xx-05:xx): record countdown continuity (should be small, non-negative).
4. **After Fajr transition**: verify next prayer becomes Lindja/Dreka, date = new day, countdown resets.
At each: screenshot, local date/time, city, source, next prayer, scheduled time, countdown. Restart app after checkpoint 2 or 4; verify state recovery. Do not change clock/timezone.

### 5.5 Classification

- **D2: NOT RUN.** No valid physical observation. Code-level + automated-test evidence documented separately. Not PASS.

## 6. Offline/recovery implementation review and physical evidence

### 6.1 Implementation review (code inspection)

- **Cache:** `KmshCache` (pure JVM, LRU, country-isolated keys). Today entries: fresh TTL 5min, max stale age 2h. Month: fresh 1h, max stale 24h. Failed/malformed responses never cached.
- **Repository:** `KmshPrayerRepository.syncToday()` (L42-58): returns fresh cache if available; on fetch failure returns stale (if within max stale age) else propagates error. No silent Regional fallback. `cachedTimes()` returns fresh-or-stale.
- **Coalescing:** `KmshRequestCoalescer` deduplicates concurrent fetches.
- **UI:** HomeScreen uses KMSH flows when data available; on null/invalid, shows empty KMSH list (not fabricated regional times as KMSH). Source indicator remains KMSH.

### 6.2 Automated verification

- `KmshCacheUnitTest`, `KmshRepositoryCoalescingTest` (part of 697 passing) cover TTL, stale fallback, coalescing, cancellation.

### 6.3 Physical evidence

- **PENDING.** Airplane Mode toggle via Android system UI blocked by device lock screen (quick settings inaccessible via ADB automation; screen locked). Earlier ADB attempt (`settings put global airplane_mode_on 1`) did not drop connectivity (ping 8.8.8.8 ~70ms); restored to 0. No system setting permanently changed.
- No offline observation performed.

### 6.4 Physical procedure (owner-operated)

1. Unlock device. Confirm KMSH active + Prishtinë saved + recent sync timestamp (Settings).
2. Record displayed prayer data, countdown, source indicator (online baseline). Screenshot.
3. Enable Airplane Mode via Quick Settings (system UI). Confirm no network (status bar airplane icon).
4. Reopen/refresh app (force-stop + start or navigate Home→Settings→Home) without clearing data.
5. Observe: (a) app usable, (b) cached data displayed, (c) stale clearly distinguishable (sync timestamp age), (d) countdown logically valid, (e) error shown if no cache, (f) no silent Regional substitution, (g) no fabricated times.
6. Capture redacted Logcat (`KMSH_NETWORK_DIAGNOSTICS`) if available.
7. Disable Airplane Mode via system UI. Verify network restored.
8. Reopen/refresh app; verify KMSH fetch recovers (sync timestamp updates), source/city unchanged.
9. Report findings (screenshots + timestamps).

### 6.5 Classification

- **Offline/recovery: PENDING.** Not PASS (no physical observation). Not FAIL (no incorrect behavior observed). Code + tests documented.

## 7. R5 local/deployed parity assessment (read-only)

### 7.1 Hash comparison (revalidated)

- Local index.ts SHA-256: `1B403F9ACC7EDAC0C6B5554CC77C054D43A55F92A627552B7199E45F37CF9945`
- Deployed source hash: `3CB6681FFC52F35CC51ABB44E970565A21BCCF24004B55CA14152538AECF6268`
- Deployed bundle ezbr_sha256: `41d12098257c2a107f1943efe22228a5ff846a927e6a2ace8c97a4c73591b59d`
- Deployed status: ACTIVE, version 1, `verify_jwt=true` (reconfirmed via `supabase functions list`).

### 7.2 Parity matrix

| Area | Local (hardened) | Deployed (v1) | Difference | Impact |
|---|---|---|---|---|
| Request method | GET only (+ OPTIONS) | GET only (+ OPTIONS) | None | None |
| Action routing | 6 allowed actions | 6 allowed actions | None | None |
| Country validation | allowlist al/xk/mk | allowlist al/xk/mk | None | None |
| City validation | regex `^[A-Za-z0-9_-]+$`, len 1-64 | same | None | None |
| Date validation | strict calendar (rollover rejected) | format only (rollover accepted) | **Deployed lacks strict validation** | Medium (invalid dates may reach upstream) |
| Month/year validation | present | present | None | None |
| Upstream timeout | 10s AbortController | none | **Deployed lacks timeout** | Medium (potential hang) |
| Network error handling | upstream_unreachable 502 | likely passes error | **Deployed may differ** | Low-Medium |
| Invalid JSON handling | invalid_upstream_json 502 | likely passes | **Deployed may differ** | Low |
| Upstream status propagation | normalized (status + error) | passes through | **Deployed may leak upstream body** | Low (info leak) |
| HTTP 429 + Retry-After | normalized + Retry-After forwarded | likely forwards | Minor | Low |
| Missing API key | upstream_not_configured 503 | same | None | None |
| CORS | present | present | None | None |
| verify_jwt | true (client sends anon JWT) | true | None | None |
| API key location | server-side secret | server-side secret | None | None |

### 7.3 Concrete behavioral differences

1. **Date validation:** Local rejects rollover dates (e.g. `2026-02-30`) via `Date.UTC` round-trip check. Deployed accepts any `\d{4}-\d{2}-\d{2}` string. Risk: invalid dates forwarded to upstream; upstream may error or return wrong data.
2. **Upstream timeout:** Local aborts after 10s and returns `upstream_timeout` 504. Deployed has no timeout; a slow/unresponsive upstream can hang the Edge Function until platform limit.
3. **Error normalization:** Local discards upstream error bodies and returns `{ error: "upstream_error", status }` (+ Retry-After). Deployed (v1) may pass through upstream response bodies, potentially leaking internal details.
4. **No change to request/response contract** for valid requests: same actions, params, JSON shape. Android client compatibility unaffected for success path.

### 7.4 Compatibility assessment

- Android client (`KmshApiClient.kt`) sends `action`, `country`, `city`, `date`, `month`, `year` params; parses JSON responses. Success-path contract unchanged between local and deployed. No client code change needed for parity closure.
- `verify_jwt=true` on both; client sends anon JWT. Compatible.
- Retry-After handling in client (delta-seconds, HTTP-date, 30s cap) works with both versions (deployed forwards Retry-After).

### 7.5 Deployment risk assessment

- **Risk of deploying local version:** Low. Changes are additive hardening (timeout, validation, error normalization). No breaking contract changes. Rollback: redeploy previous bundle (Supabase retains versions? version 1; new deploy creates version 2; can redeploy v1 if needed — owner must confirm rollback procedure).
- **Risk of NOT deploying:** Medium (hangs, invalid date forwarding, minor info leak) — production blocker; acceptable for RC with explicit owner acceptance.

### 7.6 Proposed non-executed remediation plan (future, separately authorized)

1. Owner authorizes `supabase functions deploy kmsh-prayer-times`.
2. Deploy local index.ts (with hardening).
3. Verify deployed hash matches local `1B403F9A…`.
4. Verify `verify_jwt=true` remains.
5. Smoke-test all 6 actions (cities, today, today-all, times, monthly, yearly) with valid + invalid inputs (invalid date → 400; slow upstream → 504; 429 → Retry-After forwarded).
6. Verify Android client still loads Prishtinë and displays times.
7. Rollback plan: if smoke test fails, redeploy previous version (v1) and investigate; no client changes needed.

### 7.7 R5 classification

- **R5: OPEN.** Not closed. Requires future authorized deployment + verification, or explicit owner risk acceptance for RC. Risk acceptance ≠ production readiness.

## 8. Automated test results

- Fresh run (this phase):
  - `:app:compileDebugKotlin`: BUILD SUCCESSFUL.
  - `:app:testDebugUnitTest`: BUILD SUCCESSFUL.
  - Total: 697. Passed: 697. Failed: 0. Skipped: 0. Errors: 0. Test classes: 88.
- KMSH-specific (7 files): `KmshApiClientContractTest` (21 @Test), `KmshCacheUnitTest`, `KmshConcurrencyUnitTest`, `KmshFailureClassifierTest`, `KmshParsingUnitTest`, `KmshRepositoryCoalescingTest`, `KmshViewModelIntegrationTest`. All pass.
- Deno type-check: NOT RUN (Deno not installed). Edge Function type-check/test suite could not be executed. No implied validation.

## 9. Build results

- `:app:compileDebugKotlin`: BUILD SUCCESSFUL (warnings only: deprecation, opt-in).
- `:app:assembleDebug`: not re-run this phase (last successful build: 03.17, APK SHA-256 `5715B49C…`, 116,031,740 bytes). No source changes since.

## 10. Evidence references and timestamps

- Device: Pixel 8a, Android 17/API 37, serial 48031JEKB09019. Time during verification: Tue Dec 29 2026 ~08:22 CET.
- Home screen dump: `KOSOVO · PRISHTINA`, next `DREKA`, countdown `3 orë, 20 min, 11 sek`. Settings: KMSH `Aktuale`, Prishtinë, synced 00:44.
- Supabase: project `wlqfyzhmrgccaqxzxqqo`, ACTIVE_HEALTHY, eu-west-1, Postgres 17.12. Edge Function ACTIVE v1 verify_jwt=true.
- SQL revalidation (03.17): 0 public tables/views/triggers/policies, 0 migrations, 5 extensions, rls_auto_enable SECURITY DEFINER PUBLIC EXECUTE, 0 buckets, 0 storage policies, 0 auth users/identities.
- Owner-confirmed Dashboard (03.19): Auth config, attack protection, email security, MFA, SMTP, backups (Free, no scheduled backups, no PITR).
- Git: HEAD `4f4f863d`, branch main, 12 tracked mods + untracked (unchanged).

## 11. Open risks and limitations

1. D1 real prayer boundary not observed (R1, PARTIAL).
2. D2 Isha→Fajr rollover not observed (R2, NOT RUN); tomorrow's Fajr reuses today's time (code limitation).
3. Offline/recovery not physically verified (R9, PENDING; lock screen blocked system-UI toggle).
4. GPS auto-resolution not physically verified (R10, PENDING).
5. Edge Function parity gap open (R5, OPEN).
6. Application ID mismatch (R7, OPEN; owner decision).
7. QUL licensing unconfirmed (R8, OPEN).
8. Auth misconfigurations for production (site URL localhost, no redirect URLs, CAPTCHA disabled, leaked password unavailable) (R13-R15, VERIFIED current, residual risk).
9. Free plan: no backups, no PITR (R4, VERIFIED current, residual risk).
10. Anonymous sign-ins ON but unused (R13, VERIFIED current).
11. Persistent on-disk cache absent (R11, not impl; reliability consideration).
12. Mocked upstream HTTP tests absent (R12, not impl; coverage consideration).
13. SF-01 rls_auto_enable PUBLIC EXECUTE (R6, low practical risk).

## 12. RC gate decision

**RC: NOT READY — RC GATE OPEN.**

Mandatory gates status:
- D1 real prayer boundary: PARTIAL (not verified).
- D2 Isha→Fajr rollover: NOT RUN.
- Offline/recovery: PENDING.
- Automated regression: PASS (697/697).
- Android build: PASS.
- Edge Function parity: OPEN (medium RC risk; owner acceptance required).

RC may become READY only if owner explicitly accepts R1, R2, R9 (and R5) in writing. Risk acceptance ≠ physical verification. No automatic readiness granted. Do not force READY.

## 13. Production readiness decision

**Production: NOT READY.**

Requires (in addition to RC gates): Edge Function parity closure (deployment), final application ID, QUL redistribution permission, backup/recovery controls, Auth operational security reconciliation, reliability/monitoring risks.

No production deployment authorized.

## 14. Exact next actions and owner-operated steps

1. **D1:** Follow procedure in Sec. 4.4. Wait for real prayer boundary; capture screenshots + timestamps. Submit evidence.
2. **D2:** Follow procedure in Sec. 5.4. Observe Isha→Fajr transition across four checkpoints. Submit evidence.
3. **Offline:** Follow procedure in Sec. 6.4. Toggle Airplane Mode via system UI (unlock device first). Submit screenshots + Logcat.
4. **GPS (optional):** Grant location permission; observe auto-resolution; verify manual selection respected.
5. **Edge Function:** Authorize deployment (`supabase functions deploy kmsh-prayer-times`) per Sec. 7.6 plan; verify hash match + smoke tests.
6. **Auth production reconciliation:** Update site URL to production domain, add redirect URLs, enable CAPTCHA, or document acceptance (owner).
7. **Backup/PITR:** Upgrade plan or accept Free-plan risk (owner).
8. **Application ID + QUL licensing:** Owner decision.
9. **Persistent cache + MockWebServer tests:** Owner approval for schema/dependency.

---

## Decision table

| Gate | Result | Evidence | Remaining action |
|---|---|---|---|
| D1 — Real prayer boundary | PARTIAL | Code + tests + device calc check (countdown 3h20m, non-negative); real boundary NOT observed | Owner observes real boundary or accepts residual risk |
| D2 — Isha → Fajr | NOT RUN | Code review + automated tests (rollover logic); physical NOT observed | Owner observes transition or accepts residual risk |
| Offline/recovery | PENDING | Code + unit tests (stale fallback, no silent substitution); lock screen blocked system-UI toggle | Owner toggles Airplane Mode via system UI |
| R5 — Edge Function parity | OPEN | Hash mismatch confirmed (local 1B403F9A vs deployed 3CB6681F); deployed lacks timeout/strict-date/error-normalization | Owner authorizes deployment + verification |
| Automated regression | PASS | Fresh run: 697/697, 0 fail/skip/err, 88 classes | None |
| Android build | PASS | compileDebugKotlin BUILD SUCCESSFUL | None |

---

STOP. No further phases initiated. No deployment. No Supabase changes. No commits. No pushes. Preserve all existing work. Report path: `docs/backend/BACKEND-03.20-RC-PHYSICAL-VERIFICATION-AND-EDGE-PARITY.md`.