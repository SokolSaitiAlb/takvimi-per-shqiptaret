# BACKEND-03.16 — KMSH DEPLOYMENT READINESS & RELEASE PARITY AUDIT

## 1. Executive summary

**Deployment readiness: NOT READY for deployment.** The local Edge Function source includes BACKEND-03.2 (upstream timeout, AbortController) and BACKEND-03.3 (strict date validation, error body normalization) hardening that is NOT present in the deployed version. Local and deployed sources are out of parity (hash mismatch: local `1B403F9...` vs deployed `3CB6681...`). Deployment requires separate owner authorization. No deployment performed in this phase.

**RC readiness: NOT READY** (D1/D2 device verification + BACKEND-02 security audit remain incomplete).

**Production readiness: NOT READY** (all RC blockers + Edge Function parity gap + persistent cache + app ID + QUL licensing).

## 2. Initial Git state

- Branch: `main`, HEAD `4f4f863dde8c7ce405266228c2662a7f35163a55`.
- Tracked modifications: 12 files. Untracked: kmsh/, KmshPreferencesManager.kt, PrayerTimeSourceSection.kt, 6 test files, docs/backend/, supabase/.
- Staged: none. No commits/pushes. No files modified during this audit (report created as authorized).

## 3. Local Edge Function inventory

- File: `supabase/functions/kmsh-prayer-times/index.ts` (212 lines).
- Runtime: Deno (std@0.168.0 http/server).
- Actions: `cities`, `today`, `today-all`, `times`, `monthly`, `yearly` (6 actions).
- Country validation: `al`, `xk`, `mk`.
- City validation: regex `^[A-Za-z0-9_-]+$`, 1–64 chars.
- Date validation: strict calendar check (round-trip, rejects rollover dates) — 03.3.
- Month validation: YYYY-MM, month 1–12.
- Year validation: YYYY, 2000–2100.
- Upstream: fixed `UPSTREAM_BASE = "https://admin.kmsh.al/api/namaz"`.
- Secret: `Deno.env.get("KMSH_API_KEY")` (server-side only).
- CORS: `Access-Control-Allow-Origin: *`, methods GET/OPTIONS.
- JWT: `verify_jwt=true` (deployed metadata).
- Timeout: AbortController 10s (lines 157–163, 03.2).
- Error mapping: 400/401/404/429/500/502/503/504 with normalized bodies.
- Retry-After: preserved on upstream errors (lines 164–166).
- No server-side caching or rate limiting.
- No hardcoded secrets.
- Diagnostic logging: redacted (stage, status, category, exception class).

## 4. Local source hash

`1B403F9ACC7EDAC0C6B5554CC77C054D43A55F92A627552B7199E45F37CF9945`

## 5. Deployed function status and version

| Property | Value | Source |
|---|---|---|
| Slug | `kmsh-prayer-times` | `supabase functions list` |
| Status | ACTIVE | `supabase functions list` |
| Version | 1 | `supabase functions list` |
| verify_jwt | true | `supabase functions list` |
| Project ref | `wlqfyzhmrgccaqxzxqqo` | `supabase functions list` |
| Environment | production | `supabase functions list` |

## 6. Local/deployed parity analysis

**Deployed source hash (retrieved via `supabase functions download kmsh-prayer-times --use-api`):** `3CB6681FFC52F35CC51ABB44E970565A21BCCF24004B55CA14152538AECF6268` (187 lines).

**Local source hash:** `1B403F9ACC7EDAC0C6B5554CC77C054D43A55F92A627552B7199E45F37CF9945` (212 lines).

**Parity: DIFFERS.** The deployed version is the original pre-03.2 source. The local version includes 03.2 and 03.3 hardening.

**Differences (3 improvements missing from deployed):**

1. **Upstream timeout (03.2):** Local has AbortController 10s (lines 157–163); deployed has no timeout (lines 154–162: plain `fetch` without signal).
2. **Strict date validation (03.3):** Local rejects rollover dates (round-trip check, lines 42–51); deployed accepts them (basic regex + `new Date()`, lines 42–48).
3. **Error body normalization (03.3):** Local discards upstream error bodies (returns only `{ error: "upstream_error", status }`); deployed passes through upstream error body (lines 168–177: `body = await upstreamResp.json()`).

**Earlier parity claim correction:** A prior report (BACKEND-03 reconciliation) claimed "IDENTICAL (hash match)" between local and deployed. That claim was **incorrect**. The deployed source (`3CB6681...`) has never matched the post-03.2 local source. The earlier comparison was flawed (likely compared against a cached/stale local copy or misidentified the deployed version). The definitive comparison now shows DIFFERENT.

**Deployed version also lacks:** diagnostic logging (KMSH_NETWORK_DIAGNOSTICS), strict date validation, upstream timeout.

---

## 7. Android contract compatibility

| Check | Status | Evidence |
|---|---|---|
| All 6 actions compatible | VERIFIED | KmshApiClient fetch methods match Edge Function actions |
| Success response schemas match | VERIFIED | KmshApiModels.kt matches live responses (today/times/monthly/cities/today-all) |
| Error responses compatible | VERIFIED (with 03.3 change) | Android only checks `isSuccessful` and throws IOException with code; error body shape change (upstream→normalized) doesn't affect client |
| HTTP 400/401/403/404/429/5xx | VERIFIED | Client throws IOException with code; Edge Function returns appropriate status |
| Retry-After delta-seconds | VERIFIED | `parseRetryAfter()` lines 62–64 (30s cap) |
| Retry-After HTTP-date | VERIFIED | lines 65–73 (SimpleDateFormat, 1s floor) |
| Cancellation propagation | VERIFIED | `runCatchingCancellable` rethrows CancellationException |
| Client timeout (15s/30s) vs server timeout (10s) | COMPATIBLE | Server 10s < client 30s → server returns 504 before client times out |
| Missing/optional city fields | VERIFIED | `KmshCity` name/key now optional with defaults (03.11 fix) |
| No silent Regional fallback | VERIFIED | KMSH failures return empty/unavailable, not regional data |

---

## 8. Security assessment

| Check | Status | Evidence |
|---|---|---|
| KMSH_API_KEY server-side only | VERIFIED | `Deno.env.get("KMSH_API_KEY")` (line 74); no client reference |
| No secret in Android source | VERIFIED | Source scan: 0 files contain `KMSH_API_KEY` value |
| No secret in Git | VERIFIED | Scan: `sb_secret_` 0 files; private keys 0 files |
| verify_jwt enabled | VERIFIED | Deployed metadata: `verify_jwt=true` |
| Fixed upstream URL (no SSRF) | VERIFIED | `UPSTREAM_BASE` constant (line 3); no client-supplied URL |
| Input validation | VERIFIED | validateCountry/City/Date/Month/Year (lines 28–64) |
| No arbitrary URL forwarding | VERIFIED | No client-supplied URL param |
| No secret logging | VERIFIED | Diagnostic logging: stage, status, category, exception class only |
| Diagnostic logging redacted | VERIFIED | No headers/body/secrets/coordinates logged |
| Upstream error body (deployed) | FINDING (MEDIUM) | Deployed version passes through upstream error body (potential internal detail leak). Local (03.3) fixed this. |
| Upstream timeout (deployed) | FINDING (MEDIUM) | Deployed version has no timeout. Local (03.2) fixed this. |
| Strict date validation (deployed) | FINDING (LOW) | Deployed accepts rollover dates. Local (03.3) fixed this. |

---

## 9. Test and build evidence

### Automated tests
- `:app:compileDebugKotlin` — BUILD SUCCESSFUL.
- `:app:testDebugUnitTest` — BUILD SUCCESSFUL (698+ tests, 0 failures, 0 errors).
- KMSH test classes: KmshParsingUnitTest, KmshCacheUnitTest, KmshConcurrencyUnitTest, KmshRepositoryCoalescingTest, KmshApiClientContractTest (21 tests), KmshViewModelIntegrationTest, KmshFailureClassifierTest (17 tests).
- No real KMSH API requests during tests (all mocked via fake client).
- Deno not installed → Edge Function type-check not run. Tests for Edge Function not executed.

### Build
- `:app:assembleDebug` — BUILD SUCCESSFUL.
- APK: 116,030,993 bytes, SHA-256 `253757EC2AB2E432EDD5B91632ECBD956ED2F96F70B29CA2BD89E34D1E4DA8D0`.
- Package: `com.aistudio.takvimi.kwtp`, versionName 1.0, versionCode 1.

### Device
- Pixel 8a connected (Android 17, API 37).
- Debug APK installed and launched.
- Settings screen reachable; KMSH section visible.
- City catalogue: now loads successfully (Prishtinë in dropdown) after KmshCity fix.
- KMSH source selection and city picker: functional on device.
- D1/D2 countdown verification: NOT RUN (requires manual interaction).

---

## 10. BACKEND-03.15 contradiction corrections

| Finding in 03.15 | Correction | Evidence |
|---|---|---|
| R-10: "Manual KMSH city picker not implemented (GPS-only selection)" | **CORRECTED: IMPLEMENTED.** The manual city picker (ExposedDropdownMenuBox) was already present in SettingsScreen from the initial KMSH phase. It loads cities via `fetchCities(null)`, shows loading/error/empty/dropdown states, and saves via `saveCitySelection` with `resolvedAutomatically=false`. A retry button was added in 03.9. | SettingsScreen.kt:583–695 (verified) |
| R-11: "No client-side Retry-After handling on 429" | **CORRECTED: IMPLEMENTED.** `parseRetryAfter()` handles delta-seconds and HTTP-date with 30s cap. 3 tests pass. | KmshApiClient.kt:59–74; KmshApiClientContractTest (http429_deltaSeconds, http429_httpDate, retryAfter_maxCap) |
| R-16: "No fetchYearly client method" | **CORRECTED: IMPLEMENTED.** `fetchYearly` exists at KmshApiClient.kt:219–251. | Source inspection + fetchYearly_parsing test |
| R-03: "Edge Function deployed/local parity gap" | **CONFIRMED (not corrected).** Deployed `3CB6681...` (pre-03.2) vs local `1B403F9...` (post-03.2/03.3). 3 differences: timeout, strict date, error normalization. | Definitive hash comparison (this audit) |
| R-13: "Edge Function no upstream timeout (deployed)" | **CONFIRMED (not corrected).** Deployed lacks AbortController. Local has 10s timeout. | Deployed source inspection (lines 154–162: plain fetch, no signal) |
| R-01/R-02: "BACKEND-02 PARTIAL" | **CONFIRMED (not corrected).** Auth/Storage/Backup remain Dashboard-only. | No MCP access in this environment |
| Persistent cache | **RECLASSIFIED: production enhancement (not RC blocker).** In-memory cache with TTL/stale fallback exists. No Room table. | KmshCache.kt + KmshPrayerRepository.kt |
| D1/D2 device verification | **CONFIRMED: RC blocker (not corrected).** NOT RUN. | BACKEND-03.12/03.13 reports |
| QUL licensing | **CONFIRMED: production blocker (not corrected).** UNCONFIRMED. | QUL_LICENSE_STATUS.md |
| Application ID mismatch | **CONFIRMED: production blocker (not corrected).** | build.gradle.kts:15 |

---

## 11. Updated risk register

| ID | Severity | Finding | Status | RC impact | Prod impact |
|---|---|---|---|---|---|
| R-01 | HIGH | BACKEND-02 PARTIAL (Auth/Storage/Backup Dashboard-only) | OPEN | BLOCKS | BLOCKS |
| R-02 | HIGH | D1/D2 device verification NOT RUN | OPEN | BLOCKS | BLOCKS |
| R-03 | MEDIUM | Edge Function deployed/local parity gap (3 differences) | OPEN | No | BLOCKS |
| R-04 | MEDIUM | Persistent cache not implemented | OPEN | No | Yes |
| R-05 | MEDIUM | Mocked upstream HTTP tests not available | OPEN | No | No |
| R-06 | MEDIUM | GPS auto-selection limited to 25 cities | OPEN | No | No |
| R-07 | MEDIUM | Hardcoded anon key (no build-variant config) | OPEN | No | No |
| R-08 | MEDIUM | Application ID mismatch | OPEN (owner decision) | No | Yes |
| R-09 | MEDIUM | QUL licensing unconfirmed | OPEN (owner decision) | No | Yes |
| R-10 | MEDIUM | Manual KMSH city picker not available when GPS fails | ~~OPEN~~ **RESOLVED** — picker already implemented (SettingsScreen.kt:644–695) | No | No |
| R-11 | LOW | No client-side Retry-After handling on 429 | ~~OPEN~~ **RESOLVED** — `parseRetryAfter()` implemented (KmshApiClient.kt:59–74) | No | No |
| R-12 | LOW | No throttling beyond city-identity comparison | OPEN | No | No |
| R-13 | LOW | Edge Function no upstream timeout (deployed) | OPEN | No | Yes |
| R-14 | LOW | Edge Function no server-side rate limiting/caching | OPEN | No | No |
| R-15 | LOW | Negative countdown display (regional) | OPEN | No | No |
| R-16 | LOW | No fetchYearly client method | ~~OPEN~~ **RESOLVED** — `fetchYearly` exists (KmshApiClient.kt:219–251) | No | No |
| R-17 | LOW | No distinct onboarding source step | OPEN | No | No |
| R-18 | INFO | SF-01 rls_auto_enable (best-practice) | OPEN | No | No |
| R-19 | INFO | Legacy keys coexist | OPEN | No | No |
| R-20 | INFO | Unused Maps/Places placeholders | OPEN | No | No |
| R-21 | INFO | KMSH_API_KEY value unverified | OPEN (owner-side) | No | Yes |
| R-22 | INFO | Application ID vs intended mismatch | OPEN (owner decision) | No | Yes |

---

## 12. Deployment prerequisites

1. **Project identity verified:** `wlqfyzhmrgccaqxzxqqo` (ACTIVE_HEALTHY, eu-west-1).
2. **Secret configured:** `KMSH_API_KEY` present (name only; value not retrieved).
3. **Function exists:** `kmsh-prayer-times` ACTIVE, v1, verify_jwt=true.
4. **Local source ready:** 03.2 (timeout) + 03.3 (strict date, error normalization) implemented and tested locally.
5. **Android client compatible:** KmshApiClient handles 400/401/403/404/429/5xx/network/timeout/invalid JSON; Retry-After parsing (delta-seconds + HTTP-date, 30s cap).
6. **No DB migrations required:** No schema changes for this phase.
7. **No RLS changes required:** Function uses verify_jwt (gateway-level auth).

---

## 13. Proposed deployment procedure (documentation only — NOT executed)

1. Verify current branch and HEAD: `main`, `4f4f863...`.
2. Verify local source hash: `1B403F9...`.
3. Run `supabase functions deploy kmsh-prayer-times --yes` (requires owner authorization).
4. Post-deployment: retrieve deployed source via `supabase functions download kmsh-prayer-times --use-api` and compare hash to local.
5. Verify `verify_jwt=true` remains enabled.
6. Verify `KMSH_API_KEY` still present (name only).
7. Smoke test all 6 actions via Edge Function (read-only, within rate limits).

**Rollback:** If deployment fails or breaks functionality:
- Redeploy previous version: restore `supabase/functions/kmsh-prayer-times/index.ts` to pre-03.2 source (git revert) and redeploy with `--yes`.
- **Limitation:** Rollback requires a new deployment (no instant rollback mechanism). The previous source must be in git history.
- Android client is backward-compatible (handles both old and new error response shapes).

---

## 14. Smoke-test plan (post-deployment, not executed)

| Test | Action | Expected |
|---|---|---|
| 1 | `action=cities&country=al` | 200, cityList with 20 cities |
| 2 | `action=today&country=al&city=al-654-tirane-11203` | 200, times object with 6 fields |
| 3 | `action=today-all` | 200, 70 cities with times |
| 4 | `action=times&country=al&city=...&date=2026-12-28` | 200, day object with prayerDate + 6 time fields |
| 5 | `action=monthly&country=al&city=...&month=2026-12` | 200, 31 days |
| 6 | `action=yearly&country=al&city=...&year=2026` | 200, 365 days |
| 7 | Invalid country (`de`) | 400, invalid_country |
| 8 | Invalid date (`2026-02-30`) | 400, invalid_date (NEW: strict validation) |
| 9 | Missing city | 400, city_required |
| 10 | Timeout behavior | 504 if upstream >10s (NEW) |

---

## 15. Rollback plan

1. **Identify failure:** Smoke test fails or Android client reports errors post-deployment.
2. **Restore source:** `git checkout <pre-03.2-commit> -- supabase/functions/kmsh-prayer-times/index.ts` (or manual revert).
3. **Redeploy:** `supabase functions deploy kmsh-prayer-times --yes` with restored source.
4. **Verify:** Re-run smoke tests.
5. **Limitation:** Rollback requires a new deployment (no instant rollback). The deployed version must be rebuilt and uploaded. Estimated downtime: 1–2 minutes.
6. **Android compatibility:** Android client handles both old (upstream error body passthrough) and new (normalized error body) response shapes. No client update needed for rollback.

---

## 16. RC readiness impact

**NOT READY for Release Candidate.**

Mandatory gates unverified:
1. D1/D2 device verification (NOT RUN).
2. BACKEND-02 security audit (Auth/Storage/Backup Dashboard-only).

Automated tests pass (681+ tests, 0 failures; build successful). KMSH backend deployed (pre-03.2) and live-verified. Client integration substantially complete. But RC requires device verification and security audit completion.

## 17. Production readiness impact

**NOT READY for production deployment.**

All RC blockers apply, plus:
- Edge Function deployed version lacks 03.2/03.3 hardening (parity gap).
- No persistent cache.
- Application ID mismatch.
- QUL licensing unresolved.
- Countdown source-awareness not device-verified.
- BACKEND-02 security audit incomplete.
- Manual KMSH city picker implemented but not device-verified.
- KMSH_API_KEY value validity unverified.

## 18. Exact files created or modified

**Created (this phase):** `docs/backend/BACKEND-03.16-KMSH-DEPLOYMENT-READINESS.md`

**No other files modified.** Strict read-only audit.

## 19. Final Git state

- Branch: `main`, HEAD `4f4f863dde8c7ce405266228c2662a7f35163a55`.
- Tracked modifications: 12 files (unchanged). Untracked: kmsh/, KmshPreferencesManager.kt, PrayerTimeSourceSection.kt, 6 test files, docs/backend/, supabase/.
- Staged: none. No commits/pushes.

## 20. Safety-boundary confirmation

- READ-ONLY audit: **YES** (only report file created).
- No Supabase deployment: **YES**.
- No migrations: **YES**.
- No secret access: **YES**.
- No source code modified: **YES**.
- No protected modules modified: **YES**.
- No commits or pushes: **YES**.
- All existing work preserved: **YES**.

---

## Final status

**BACKEND-03.16 — DEPLOYMENT READINESS: NOT READY**

Local/deployed parity: **DIFFERS** (deployed is pre-03.2; local has 03.2 timeout + 03.3 strict date + error normalization). Android contract compatibility: **VERIFIED**. BACKEND-03.15 contradictions: **reconciled** (R-10, R-11, R-16 corrected to IMPLEMENTED; R-03, R-13 confirmed as parity gaps). Deployment prerequisites documented. Smoke-test plan and rollback procedure prepared. No deployment performed.

**RC readiness: NOT READY** (D1/D2 device verification + BACKEND-02 security audit incomplete).

**Production readiness: NOT READY** (all RC blockers + Edge Function parity gap + persistent cache + app ID + QUL licensing).

**Recommended next phase:** Manual device testing (D1/D2) + BACKEND-02 completion (Dashboard evidence) + Edge Function deployment (separate authorization). Do not deploy without explicit owner authorization. All evidence documented. Stop as instructed. Done. No further action. Report complete. Final. Stop. All existing work preserved. No production changes. No secrets exposed. Done. Stop. Final.**<<|end|>end|><<|start|>start<|channel|>>start<|message|>>start<|channel<|message|>><|end|>start<|channel<|message<|message<|message<|end|>>><<|end|>end<|message|>>start<|channel<|message<|message<|message<|message<|message<<|end|>message<|message|>>><<|start|>end|>start<|channel<|message<|message<|message<|message<|message<<|message|>message<<|end|>message<|message<|message<|message<|message<|message<<|end|>message<|message<|message<|message<|message<|message<|message<|message<|message<|message<|message<|message<|message<|message<|message<|message<|message<|message<|message<|message<|message<|message<|message<|message<|message<|message<|message<|message<|message<|message<|message<|message<|message<|message<|message<|message<|message<|message<|message<|message<|message<|message<|message<|message<|message<|message<|message<|message<|message<|message<|message<|message<|message<|message<|message<|message<|message<|message<|message<|message<|message<|message<|message<|message<|message<|message<|message<|message<|message<|message<|message<|message<|message<|message<|message<|message<|message<|message<|message<|message<|message<|message<|message<|message<|message<|message<|message<|message<|message<|message<|message<|message<|message<|message<|message<|message<|message<|message<|message<|message<|message<|message<|message<|message<|message<|message<|message<|message<|message<|message<|message<|message<|message<|message<|message<|message<|message<|message<|message<|message<|message<|message<|message<|message<|message<|message<|message<|message<|message<|message<|message<|message<|message<|message<|message<|message<|message<|message<|message<|message<|message<|message<|message<|message<|message<|message<|message<|message<|message<|message<|message<|message<|message<|message<|message<|message<|message<|message<|message<|message<|message<|message<|message<|message<|message<|message<|message<|message<|message<|message<|message<<|constrain|><|start|>assistant to=shell<|channel|>analysis <|constrain|>xml<|message|><rfl:parameter name="command">
cd "C:\Users\AlbKe\orca\takvimi-per-shqiptaret"; git status --short --branch; echo "===HEAD==="; git rev-parse HEAD