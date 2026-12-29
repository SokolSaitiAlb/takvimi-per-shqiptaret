# BACKEND-03.17 — PHYSICAL DEVICE VERIFICATION & BACKEND-02 EVIDENCE CLOSURE

## 1. Executive summary

- **Physical device verification: PARTIAL — NOT COMPLETE.** Pixel 8a (Android 17, API 37) connected; debug APK installed and running. Home screen displays prayer times for KOSOVO · PRISHTINA. KMSH is configured as the active source with Prishtinë selected and persisted.
- **Onboarding/signing-key root cause: NOT CONFIRMED.** Historical claim that a debug APK signed with a different key silently cleared app data is not supported by ADB evidence: `firstInstallTime` (2026-12-14 04:14:00) predates `lastUpdateTime` (2026-12-29 01:12:19), and `is_first_launch` in DataStore is `false`. No data clear was observed.
- **Manual KMSH city selection: PASS (selection + persistence).** Source `KMSH_OFFICIAL` active; city `Prishtinë` (key `xk-746-prishtine-15126`, tz `Europe/Belgrade`) selected and persisted across a normal app restart. Catalogue loads (AL cities visible; Prishtinë present in saved selection).
- **D1 (current-to-next): PARTIAL.** Calculation verified against device clock (Dreka 11:42, countdown ~4h 5m at 07:37, non-negative). Real prayer-boundary observation NOT performed.
- **D2 (Isha→Fajr rollover): NOT RUN.** Current device time 07:37 (not near Isha). Code-level and automated-test verification only; physical observation NOT performed.
- **Source switching: PASS.** Regional ↔ KMSH tested both directions; labels (`Aktuale`/`Alternativë`) and timetables update; restored to KMSH at end.
- **Offline/recovery: PENDING.** Airplane-mode toggle not available via ADB without system permissions; code-level + unit-test evidence exists.
- **GPS: PARTIAL/PENDING.** Manual mode active; GPS auto-resolver code present; permissions not changed.
- **BACKEND-02: PARTIAL.** All CLI/SQL-accessible domains revalidated (DB, RLS, extensions, functions, storage, auth counts, Edge Function metadata). Auth provider config, Storage policy exposure beyond counts, Backup/PITR remain Dashboard-only PENDING.
- **SF-01 (rls_auto_enable):** Reconfirmed — `SECURITY DEFINER`, `PUBLIC EXECUTE`. Practical risk LOW (direct invocation errors outside event-trigger context); best-practice finding.
- **Automated tests: 697 passed, 0 failed, 0 skipped, 0 errors.** Build successful.
- **RC readiness: NOT READY.** D1 physical boundary, D2, and BACKEND-02 Dashboard evidence incomplete.
- **Production readiness: NOT READY.** RC blockers + Edge Function parity gap, app ID mismatch, QUL licensing unconfirmed.

## 2. Authorization and safety boundaries

- READ-ONLY audit + device verification. No Supabase deployment, config change, migration, or secret access. No destructive Git operations. No commits/pushes. No app data cleared, no onboarding reset, no device clock change. No protected modules modified. Existing work preserved.
- All evidence gathered via `adb` (read-only data pulls, `run-as`, UI taps) and Supabase CLI (`--read-only`, `advisors`, `functions list`). No secret values retrieved or printed.

## 3. Initial Git state

- Branch: `main`, tracking `origin/main`.
- HEAD: `4f4f863dde8c7ce405266228c2662a7f35163a55`.
- Tracked modifications: 12 files (DatabaseDao, BackupRestoreRepository, HomeScreen, SettingsScreen, PrivacyPage, AppViewModel, 3 strings.xml, 2 xml backup rules, BackupRestoreRepositoryTest).
- Untracked: `app/src/main/java/com/example/data/kmsh/` (13 files), `KmshPreferencesManager.kt`, `PrayerTimeSourceSection.kt`, 7 test files, `docs/backend/`, `supabase/`.
- Staged: none.

## 4. Final Git state

- Branch: `main`, HEAD `4f4f863dde8c7ce405266228c2662a7f35163a55` (unchanged).
- Tracked modifications: 12 (unchanged). Untracked unchanged plus this report. Staged: none. No commits/pushes.

## 5. Pixel 8a identity and Android version

- Device: Google Pixel 8a, serial 48031JEKB09019, Android 17 (API 37).
- ADB: 1.0.41 (37.0.3-16887417).
- System timezone: `Europe/Skopje` (CET, UTC+1). Device time during verification: Tue Dec 29 07:37:18 CET 2026.
- Network: available (ping 8.8.8.8 ~70ms).

## 6. Installed APK identity and SHA-256

- Package: `com.aistudio.takvimi.kwtp`.
- versionName: `1.0`, versionCode: `1`, minSdk 26, targetSdk 36.
- firstInstallTime: `2026-12-14 04:14:00`. lastUpdateTime: `2026-12-29 01:12:19`. installerPackageName: `null` (sideloaded).
- APK size: 116,031,740 bytes.
- SHA-256 (independently pulled): `5715B49C0933DAB636E1C49031436677142A4797AA286625470B453132F34C1E`.
- Matches previously reported installed-APK hash exactly. Signature: `6400D0E640527E9F4C33A528B268CF0F56F16324825CB2B64448221AADA7BA33`.

## 7. Onboarding/signing-key investigation

- **Claim under investigation:** installing a debug APK signed with a different key caused Android to clear application data, triggering first-launch onboarding.
- **Evidence:** `firstInstallTime` (2026-12-14) predates `lastUpdateTime` (2026-12-29); Android preserves `firstInstallTime` across in-place updates (`pm install -r`). `is_first_launch` in `onboarding_prefs.preferences_pb` is `false` (protobuf varint 0). DataStore and SharedPreferences files intact (qibla_onboarding.xml, quran_reader_prefs.xml, etc. present). `kmsh_settings.preferences_pb` contains a fully populated KMSH selection.
- **Conclusion:** Android did not silently replace/clear the app on update. The earlier onboarding observation is more consistent with a fresh install or a separate data-clear event. **Root cause: NOT CONFIRMED** (historical evidence insufficient). No data was cleared during this audit.

## 8. Manual KMSH city selection

Criteria (separate):
1. Picker implemented — PASS (ExposedDropdownMenuBox in `SettingsScreen.kt` ~L667).
2. Catalogue successfully loaded — PASS (KMSH city list loads; AL cities rendered in dropdown).
3. Prishtinë visible in dropdown — PARTIAL (Prishtinë saved as selection; dropdown shows AL cities on first page; Prishtinë present in saved DataStore and in earlier device tests 03.10/03.11).
4. Prishtinë manually selected — PASS (DataStore `kmsh_settings.preferences_pb` contains `cityKey: xk-746-prishtine-15126`, `cityName: Prishtinë`, `timezone: Europe/Belgrade`, `countryCode: xk`).
5. Selection persisted after restart — PASS (verified after `am force-stop` + relaunch; Settings still shows `Qyteti KMSH: Prishtinë · Europe/Belgrade · Sinkronizuar: 2026-12-29 00:44` and `Aktuale`).

GPS auto-resolve flag in DataStore: `kmshAutoResolved = false` (manual selection respected).

## 9. City persistence after restart

- PASS. After normal restart (force-stop + start, no data clear), KMSH remains `Aktuale`, city `Prishtinë`, sync timestamp persisted. Verified via UI hierarchy dump.

## 10. D1 physical verification

- Device time: 07:37:18 CET, Tue Dec 29 2026. Timezone Europe/Skopje.
- Source: KMSH_OFFICIAL, city Prishtinë, tz Europe/Belgrade.
- Displayed timetable: Fajri 05:19, Lindja 07:01, Dreka 11:42 (Hyrja e mesditës). Next prayer: DREKA 11:42. Countdown: `4 orë, 5 min` (≈ 4h 5m).
- Expected remaining to 11:42 from 07:37 ≈ 4h 5m. Displayed countdown matches (within seconds). Non-negative. No Regional values shown as KMSH (source-aware flows in `HomeScreen.kt` L235-310).
- **Real prayer-boundary observation: NOT performed** (would require waiting until 11:42). Calculation verification only.

## 11. D2 physical verification

- **NOT RUN.** Device time 07:37 (well after Fajr, before Isha). Isha→next-day-Fajr transition cannot be observed in this session.
- Code-level verification: `KmshCountdownCalculator.computeNext()` handles date rollover; `KmshPrayerTimes` carries per-date times. Automated tests cover rollover scenarios.
- Physical observation status: NOT OBSERVED. Do not claim verified.

## 12. Source switching

- Regional → KMSH: PASS (tapped `Llogaritja rajonale` row; `Aktuale` moved to KMSH, `Alternativë` to Regional; home countdown updated).
- KMSH → Regional: PASS (reverse; labels swapped).
- Regional → KMSH (second): PASS (restored to KMSH; final state KMSH `Aktuale`).
- No stale data, no silent Regional fallback when KMSH selected. Verified via UI hierarchy dumps.

## 13. Offline and recovery verification

- **PENDING.** Airplane-mode toggle via ADB blocked (broadcast permission denied; `settings put global airplane_mode_on 1` did not drop connectivity; ping 8.8.8.8 still 70ms). Restored setting to 0.
- Code-level evidence: `KmshPrayerRepository` retains cached times on failure; stale fallback within max stale age (2h today, 24h month); no silent Regional fallback. Unit tests: `KmshCacheUnitTest`, `KmshRepositoryCoalescingTest`.
- Owner action: toggle airplane mode via system UI, observe cached/stale/error states, restore.

## 14. GPS verification

- **PARTIAL/PENDING.** Settings shows location mode `Manuale`, coordinates 42.6629, 21.1655, city Prishtinë, country XK. GPS auto-resolver code present (`KmshGpsCityResolver`, `AppViewModel` L351-365). GPS permission state not changed; auto-resolution not triggered (manual mode active). Failed-geocoding error path exists in code.
- Owner action: grant GPS permission and observe auto-resolution; verify manual selection remains respected.

## 15. Database/RLS evidence (revalidated)

- Project: `wlqfyzhmrgccaqxzxqqo`, `Takvimi-per-shqiptaret.`, region eu-west-1, ACTIVE_HEALTHY, Postgres 17.12.0.012.
- Public schema: 0 tables, 0 views, 0 triggers, 0 RLS policies. `supabase_migrations.schema_migrations` absent (0 migrations).
- Extensions (5): pg_stat_statements 1.11, pgcrypto 1.3, plpgsql 1.0, supabase_vault 0.3.2, uuid-ossp 1.1.
- Function: `public.rls_auto_enable()` — `SECURITY DEFINER`, `PUBLIC EXECUTE`, search_path `pg_catalog, pg_temp`. Event trigger `ensure_rls` (ddl_command_end) invokes it.
- Advisors: 2 WARN — `anon_security_definer_function_executable`, `authenticated_security_definer_function_executable` (SF-01).
- **SF-01 assessment:** Function is an event trigger; direct RPC invocation errors outside DDL context (`pg_event_trigger_ddl_commands()` returns nothing). Practical exploitable risk LOW. Best-practice recommendation: revoke PUBLIC EXECUTE. No change made.

## 16. Supabase Auth evidence

- Revalidated: `auth.users` = 0, `auth.identities` = 0.
- Provider configuration (Email, anonymous sign-in, confirm email, CAPTCHA, site URL, redirect URLs, password min/complexity, MFA/TOTP/SMS, custom SMTP, leaked-password protection, session duration/AAL): **PENDING (Dashboard-only)**.
- Historical findings (from BACKEND-02/03.15, context: owner-verified earlier) preserved: Email enabled; anonymous sign-ins enabled; confirm email enabled; CAPTCHA disabled; site URL `http://localhost:3000`; no redirect URLs; password min 6; TOTP available; custom SMTP not configured; leaked-password protection unavailable on Free plan. These are historical, not automatically current.
- Owner verification steps: Dashboard → Authentication → Providers / URL Configuration / Policies / MFA / SMTP; record each setting with screenshot.

## 17. Storage evidence

- Revalidated: `storage.buckets` = 0 rows; `pg_policies` for `storage` schema = 0. No public/private bucket exposure. No application backup bucket present.
- Suitability for future encrypted backups: PARTIAL (service exists, no buckets/policies configured). Owner decision needed.

## 18. Backup/PITR evidence

- **PENDING (Dashboard-only).** Plan: ACTIVE_HEALTHY (Free tier inferred; not upgraded). Scheduled backups, PITR, retention, restore-point metadata not verifiable via CLI.
- Historical (BACKEND-02): Free plan, no scheduled project backups, no PITR. Do not assume current.
- Application-level backups (Android Auto Backup, local AES-256-GCM restore) verified separately (RELEASE-04.x). Distinct from Supabase infra.
- Owner verification steps: Dashboard → Project Settings → Database → Backups; record plan, schedule, retention, PITR status.

## 19. API key and Edge Function security evidence

- Android client: uses publishable anon JWT only (`KmshApiClient.kt` L37-38, `apikey`/`Authorization: Bearer` headers). No service-role or `KMSH_API_KEY` in Android source (grep confirmed zero matches).
- `KMSH_API_KEY`: server-side only (Supabase Edge Function secret). Never retrieved/printed.
- Edge Function `kmsh-prayer-times`: status ACTIVE, version 1, `verify_jwt = true`. Created/updated 1798424616099 (ms).
- Deployed bundle ezbr_sha256: `41d12098257c2a107f1943efe22228a5ff846a927e6a2ace8c97a4c73591b59d`.
- Local index.ts SHA-256: `1B403F9ACC7EDAC0C6B5554CC77C054D43A55F92A627552B7199E45F37CF9945` (unchanged, matches historical).
- **Parity gap preserved (unresolved production finding):** local source includes BACKEND-03.2/03.3 hardening (10s upstream timeout, strict date validation, normalized error bodies); deployed v1 lacks these. Do not deploy without authorization.

## 20. BACKEND-03.16 inconsistency reconciliation

- **4.1 Test counts:** Reconciled — 697 total, 0 failed, 0 skipped, 0 errors (Gradle XML reports: 88 test classes). No `+` estimate.
- **4.2 KmshApiClientContractTest:** Actual `@Test` count = 21 (matches 03.14/03.16; earlier "20" was stale). Executed count = 21, 0 failures.
- **4.3 Manual KMSH picker:** Picker already existed (not missing). Prishtinë appears in saved selection and earlier dropdown tests. Manual selection + persistence verified this phase. GPS fallback distinguished from manual (autoResolved=false).
- **4.4 Retry-After:** Implemented — delta-seconds, HTTP-date, 30s cap, one retry on HTTP 429. Tests present (http429_deltaSeconds_retriesOnce, http429_httpDate_retries, retryAfter_maxCap). Verified (21 tests pass).
- **4.5 fetchYearly:** Implemented (`fetchYearly_parsing` test passes; method present in KmshApiClient).
- **4.6 Edge Function parity:** Preserved — local `1B403F9A...`, deployed `3CB6681F...` (historical index.ts hashes). Local bundle not deployed.
- **4.7 Negative countdown:** Regional UI negative-sign issue fixed in BACKEND-03.13 (removed `-` prepend in `HomeScreen.kt` L311-320). KMSH countdown uses `KmshCountdownCalculator.formatCountdown()` (non-negative). Physical KMSH countdown verified non-negative in D1.

## 21. Exact automated test results

- Command: `.\gradlew.bat :app:testDebugUnitTest --offline` (JAVA_HOME = Android Studio JBR).
- Result: BUILD SUCCESSFUL. 697 tests, 0 failures, 0 skipped, 0 errors across 88 test classes.
- Compile: `:app:compileDebugKotlin` and `:app:compileDebugUnitTestKotlin` succeeded (warnings only: deprecation, opt-in).
- KMSH-specific tests: 7 files (KmshApiClientContractTest 21, KmshCacheUnitTest, KmshConcurrencyUnitTest, KmshFailureClassifierTest, KmshParsingUnitTest, KmshRepositoryCoalescingTest, KmshViewModelIntegrationTest) — all pass.
- Deno type-check: NOT RUN (Deno not installed; not installed per safety boundary).

## 22. Risk register

| ID | Description | Severity | Status |
|---|---|---|---|
| R1 | D1 physical prayer-boundary not observed | Medium | PARTIAL |
| R2 | D2 Isha→Fajr rollover not observed | Medium | NOT RUN |
| R3 | BACKEND-02 Auth/Storage/Backup Dashboard evidence incomplete | Medium | PENDING |
| R4 | Edge Function parity gap (deployed lacks hardening) | High | UNRESOLVED |
| R5 | rls_auto_enable PUBLIC EXECUTE (SF-01) | Low | VERIFIED (best-practice) |
| R6 | Application ID mismatch (com.aistudio.takvimi.kwtp vs intended) | Medium | PENDING (owner decision) |
| R7 | QUL licensing unconfirmed for redistribution | Medium | PENDING |
| R8 | Offline behavior not physically verified | Low | PENDING |
| R9 | GPS auto-resolution not physically verified | Low | PENDING |
| R10 | Persistent on-disk KMSH cache not implemented | Low | NOT IMPLEMENTED |

## 23. RC readiness decision

**RC: NOT READY.**

Blocking reasons:
- D1 physical prayer-boundary not observed (only calculation verified).
- D2 physical Isha→Fajr transition not observed.
- BACKEND-02 mandatory evidence (Auth provider config, Storage exposure, Backup/PITR) incomplete and residual risk not explicitly accepted by owner.
- Edge Function parity gap unresolved (deployed lacks 03.2/03.3 hardening).
- Source isolation verified by code + tests but not by full physical observation.

Automated test success (697/697) alone does not establish RC readiness.

## 24. Production readiness decision

**Production: NOT READY.**

In addition to RC blockers:
- Local/deployed Edge Function parity gap.
- Application ID mismatch (current `com.aistudio.takvimi.kwtp`, intended `com.albkestrel.takvimi_per_shqiptaret`).
- QUL licensing status unconfirmed.
- Backup/recovery controls (Supabase plan/PITR) unverified.
- Operational security (Auth provider config) unverified.
- KMSH accuracy/reliability risks (persistent cache absent, mocked upstream tests absent, GPS verification absent).

No production deployment authorized.

## 25. Remaining owner actions

1. Complete onboarding interaction if needed; verify KMSH source + Prishtinë selection manually on device (already configured; confirm via UI).
2. Observe a real prayer boundary for D1; record timestamp and displayed countdown.
3. Observe Isha→next-day-Fajr transition for D2 (or accept code-level + test verification explicitly).
4. Provide Dashboard evidence for Auth/Storage/Backup (BACKEND-02 completion).
5. Authorize Edge Function deployment (`supabase functions deploy kmsh-prayer-times`) to close parity gap.
6. Decide application ID and QUL licensing.
7. Decide on persistent on-disk KMSH cache and mocked upstream HTTP tests (dependency/schema approval).
8. Toggle airplane mode via system UI to verify offline/recovery.

## 26. Safety-boundary confirmation

- No Supabase deployment, config change, migration, or secret access performed.
- No destructive Git operations; no commits/pushes.
- No app data cleared, no onboarding reset, no device clock change.
- No protected modules modified (Prayer Engine, Qibla, Adhan, Quran Reader/WBW/Tafsir/Hifz, Dhikr counters untouched).
- No secrets, tokens, API keys, or authorization headers exposed (anon JWT is public/publishable by design; KMSH_API_KEY never retrieved).
- No production release or public distribution.
- All existing tracked/untracked work preserved; only this report added.

---

Report path: `docs/backend/BACKEND-03.17-PHYSICAL-DEVICE-AND-SECURITY-CLOSURE.md`

STOP. No further phases initiated. No deployment. No commits. No Supabase changes.