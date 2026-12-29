# BACKEND-03.18 — OWNER VERIFICATION & FINAL RC GATE

## 1. Executive summary

- **Automated regression: PASS.** `:app:compileDebugKotlin` and `:app:testDebugUnitTest` succeeded; 697 tests, 0 failures, 0 skipped, 0 errors (88 test classes).
- **Pixel 8a: connected.** Package `com.aistudio.takvimi.kwtp`, versionName 1.0, versionCode 1, lastUpdateTime 2026-12-29 01:12:19. Unchanged from BACKEND-03.17.
- **D1 (real prayer boundary): PARTIAL.** Calculation verified against device clock (Dreka 11:42, countdown non-negative and accurate). Real boundary observation NOT performed. Requires owner wait or explicit residual-risk acceptance.
- **D2 (Isha→next-day Fajr): NOT RUN.** Cannot be observed in this session (device time 07:xx). Code-level + automated-test evidence only.
- **Offline/recovery: PENDING.** Airplane Mode toggle requires system-UI owner interaction; code + unit tests exist. Exact steps provided.
- **Auth Dashboard evidence: PENDING.** All provider/URL/password/MFA/SMTP settings are Dashboard-only. Exact navigation steps provided. Historical values preserved but not assumed current.
- **Backup/PITR evidence: PENDING.** Dashboard-only. Exact navigation steps provided.
- **Storage classification: PASS — NO STORAGE BUCKETS OR POLICIES CURRENTLY CONFIGURED** (revalidated: 0 buckets, 0 storage-schema policies). Current inventory/exposure confirmed; future readiness distinguished.
- **Edge Function parity gap: UNRESOLVED production finding.** Deployed v1 lacks 03.2/03.3 hardening (10s timeout, strict date, normalized errors). Classified as production blocker and medium RC risk requiring owner acceptance; not an automatic critical RC blocker because deployed function serves data successfully.
- **SF-01 (rls_auto_enable):** Reconfirmed; practical risk LOW; best-practice finding.
- **RC readiness: NOT READY** (D1/D2 physical evidence and mandatory Auth/Backup evidence incomplete; residual risk not yet explicitly accepted by owner).
- **Production readiness: NOT READY** (RC blockers + parity gap + app ID + QUL + backup/PITR + Auth).

## 2. Authorization and boundaries

- READ-ONLY audit + automated regression. No Supabase deployment/config/migration/secret access. No destructive Git ops. No commits/pushes. No app data cleared, onboarding reset, or clock change. No protected modules modified. Owner interaction permitted only for explicitly requested verification; no bypass of auth/permissions.
- All prior work preserved. No source/test/report overwritten without inspection.

## 3. Initial/final Git state

- Branch: `main`, tracking `origin/main`. HEAD: `4f4f863dde8c7ce405266228c2662a7f35163a55` (unchanged).
- Tracked modifications: 12 (unchanged). Untracked unchanged + `docs/backend/` (now includes 03.17 and this 03.18 report). Staged: none.
- BACKEND-03.17 report hash (SHA-256): `3B5704561C2D02DB326F46C7DBC3BEE24589CF399F83932EAD2851E1C07C19EA` (unchanged).
- Final Git state identical except this report added. No commits/pushes.

## 4. Pixel 8a identity and APK evidence

- Device: Google Pixel 8a, serial 48031JEKB09019, Android 17 (API 37). ADB 1.0.41.
- Package `com.aistudio.takvimi.kwtp`: versionName 1.0, versionCode 1, minSdk 26, targetSdk 36. lastUpdateTime 2026-12-29 01:12:19. installerPackageName null (sideloaded).
- APK SHA-256 (independently pulled in 03.17): `5715B49C0933DAB636E1C49031436677142A4797AA286625470B453132F34C1E`. Size 116,031,740 bytes.
- System timezone: `Europe/Skopje` (CET). Device time during this phase: ~07:xx CET, Tue Dec 29 2026.

## 5. D1 evidence

- **KMSH active:** Yes (Settings shows `Orari zyrtar KMSH` = `Aktuale`). City `Prishtinë`, key `xk-746-prishtine-15126`, tz `Europe/Belgrade`, synced 2026-12-29 00:44, manual mode (autoResolved=false).
- **Correct date/time displayed:** Yes (home shows `E Martë, 29 Dhjetor`, `20 REXHEB 1448 H`).
- **Next prayer correct:** DREKA 11:42 (matches KMSH timetable).
- **Countdown non-negative and accurate:** `4 orë, 5 min` at 07:37 ≈ 4h5m to 11:42. Non-negative. Source-aware (`HomeScreen.kt` L235-310).
- **Real boundary observation:** NOT performed. Would require waiting until 11:42 (and each subsequent prayer). No clock change made.
- **Restart persistence:** Verified (force-stop + relaunch; KMSH remains Aktuale, city persisted).
- **Status: PARTIAL.** Calculation verified; physical boundary observation PENDING. Owner must either observe a real boundary (record before/after countdown, next-prayer update) or explicitly accept residual risk.

## 6. D2 evidence

- **NOT RUN.** Device time ~07:xx (after Fajr, far from Isha). Isha→next-day-Fajr transition cannot be observed in this session.
- **Code-level verification:** `KmshCountdownCalculator.computeNext()` handles date rollover; `KmshPrayerTimes` carries per-date times; next-prayer flow in `AppViewModel.kt` L382-425.
- **Automated tests:** rollover scenarios covered in KmshViewModelIntegrationTest / KmshParsingUnitTest (part of 697 passing).
- **Physical observation status: NOT OBSERVED.** Do not claim verified.
- **Status: NOT RUN / PENDING.** Owner must observe the actual transition or explicitly accept code+test evidence as sufficient.

## 7. Offline/recovery evidence

- **PENDING.** Airplane Mode toggle via ADB blocked (broadcast permission denied; `settings put global airplane_mode_on 1` did not drop connectivity; ping 8.8.8.8 remained ~70ms). Setting restored to 0. No router/DNS/TLS/JWT/Supabase changes made.
- **Code-level evidence:** `KmshPrayerRepository` retains cached times on failure; stale fallback within max stale age (today 2h, month 24h); no silent Regional fallback when KMSH selected. `KmshCache` LRU country-isolated.
- **Unit tests:** `KmshCacheUnitTest`, `KmshRepositoryCoalescingTest` (part of 697 passing).
- **Owner steps:** (1) Confirm KMSH data loaded online (Settings shows synced timestamp). (2) System UI → enable Airplane Mode. (3) Reopen/refresh app via normal UI. (4) Observe cached vs stale vs error state; confirm no Regional values presented as KMSH. (5) Disable Airplane Mode; verify recovery/refresh. (6) Report findings.

## 8. Auth Dashboard evidence

- **PENDING (Dashboard-only).** Revalidated via SQL: `auth.users` = 0, `auth.identities` = 0. Provider/URL/password/MFA/SMTP/leaked-password/session settings are not exposed via CLI.
- **Historical values preserved** (from BACKEND-02/03.15, owner-verified earlier): Email enabled; anonymous sign-ins enabled; confirm email enabled; CAPTCHA disabled; site URL `http://localhost:3000`; no redirect URLs; password min 6; TOTP available; custom SMTP not configured; leaked-password protection unavailable on Free plan. These are historical, not assumed current.
- **Owner navigation steps:** Dashboard → Authentication → (a) Providers (Email: enabled, confirm email, password min/complexity; Anonymous: enabled; Phone/SMS if applicable); (b) URL Configuration (Site URL, Redirect URLs); (c) Policies (CAPTCHA); (d) MFA (TOTP, SMS); (e) SMTP settings; (f) project plan's leaked-password protection availability. Record each current value + timestamp + screenshot (no secrets).
- **Risk:** Site URL `http://localhost:3000` and no redirect URLs (if still current) are misconfiguration risks for production. Must be reconciled before production.

## 9. Backup/PITR evidence

- **PENDING (Dashboard-only).** Project status ACTIVE_HEALTHY, Postgres 17.12, eu-west-1. Plan not upgraded during this phase.
- **Historical (BACKEND-02):** Free plan, no scheduled project backups, no PITR. Treated as historical until revalidated.
- **Android application-level backups** (Android Auto Backup, local AES-256-GCM restore) verified separately (RELEASE-04.x); distinct from Supabase infra.
- **Owner navigation steps:** Dashboard → Project Settings → Database → Backups. Record: plan tier, scheduled backup availability/schedule, retention period, PITR availability/status, restore-point availability, recovery limitations. Do not upgrade plan or change settings.
- **Risk:** Absence of scheduled backups/PITR on Free plan is a production-recovery limitation; acceptable for RC only if owner explicitly accepts.

## 10. Storage classification

- **Revalidated (read-only):** `storage.buckets` = 0 rows; `pg_policies` for `storage` schema = 0 rows.
- **Classification: PASS — NO STORAGE BUCKETS OR POLICIES CURRENTLY CONFIGURED.**
- Current inventory: none. Current exposure: none. No public/private bucket exposure, no object exposure risk.
- Future Storage configuration readiness: PARTIAL (service exists; no buckets/policies). Future backup-bucket suitability: requires owner decision + configuration; not a current exposure.
- No buckets/policies created.

## 11. Edge Function RC/Production risk classification

- **Confirmed parity gap (unchanged):**
  - Local index.ts SHA-256: `1B403F9ACC7EDAC0C6B5554CC77C054D43A55F92A627552B7199E45F37CF9945`
  - Deployed source hash: `3CB6681FFC52F35CC51ABB44E970565A21BCCF24004B55CA14152538AECF6268`
  - Local includes: 10s upstream timeout, strict date validation, normalized error bodies. Deployed v1 lacks these.
- **Deployed function status:** ACTIVE, version 1, `verify_jwt = true`. Serving cities/times successfully (device verification in 03.10-03.12).
- **Classification:**
  1. Required for proposed RC? Yes (KMSH source depends on it).
  2. Does current behavior create critical/high RC risk? No critical. Medium: no upstream timeout (potential hang on slow upstream), loose date validation (invalid dates rejected by local but deployed may forward), error-body passthrough (minor info leak). Data correctness for valid requests is unaffected.
  3. Can RC be evaluated safely with deployed version? Yes, with owner's explicit acceptance of medium residual risk.
  4. Parity gap is a production blocker; for RC it is a medium risk requiring explicit owner acceptance, not an automatic RC blocker.
- **No deployment performed.** Closure requires `supabase functions deploy kmsh-prayer-times` (owner authorization).

## 12. Full reconciled risk register

| ID | Finding | Severity | Status | RC impact | Production impact | Required owner action |
|---|---|---|---|---|---|---|
| R1 | D1 real prayer boundary not observed | Medium | PARTIAL | Blocks (unless residual risk accepted) | Same | Observe real boundary or accept code+calc evidence |
| R2 | D2 Isha→Fajr rollover not observed | Medium | NOT RUN | Blocks (unless accepted) | Same | Observe transition or accept code+test evidence |
| R3 | Auth Dashboard evidence incomplete | Medium | PENDING | Blocks (unless accepted) | Blocks | Provide Dashboard evidence (Sec. 8) |
| R4 | Backup/PITR evidence incomplete | Medium | PENDING | Blocks (unless accepted) | Blocks | Provide Dashboard evidence (Sec. 9) |
| R5 | Edge Function parity gap | Medium (RC) / High (prod) | UNRESOLVED | Medium (acceptance required) | Blocks | Authorize deployment |
| R6 | rls_auto_enable PUBLIC EXECUTE (SF-01) | Low | VERIFIED | None | Low (best-practice) | Optional revoke PUBLIC execute |
| R7 | Application ID mismatch | Medium | PENDING | None (RC uses current ID) | Blocks | Decide final application ID |
| R8 | QUL licensing unconfirmed | Medium | PENDING | None | Blocks | Confirm redistribution permission |
| R9 | Offline/recovery not physically verified | Low | PENDING | Low | Low | Toggle Airplane Mode (Sec. 7) |
| R10 | GPS auto-resolution not physically verified | Low | PENDING | Low | Low | Grant GPS + observe |
| R11 | Persistent on-disk KMSH cache absent | Low | NOT IMPLEMENTED | None | Low (reliability) | Approve schema/dependency |
| R12 | Mocked upstream HTTP tests absent | Low | NOT IMPLEMENTED | None | Low (test coverage) | Approve dependency |
| R13 | Auth site URL / redirect URLs (if current) | Medium | PENDING | Medium | Medium | Reconcile in Dashboard |
| R14 | Storage inventory | Low | PASS | None | None | None |
| R15 | Negative countdown (regional) | Low | FIXED (03.13) | None | None | None |

Optional engineering improvements (R11, R12) are not mandatory RC blockers; documented technical reason: they improve reliability/test coverage but do not affect prayer-time correctness or source isolation, which are verified by existing unit tests (697 passing).

## 13. Automated regression results

- `:app:compileDebugKotlin` — BUILD SUCCESSFUL (10s, warnings only: deprecation, opt-in).
- `:app:testDebugUnitTest` — BUILD SUCCESSFUL.
- Total: 697. Passed: 697. Failed: 0. Skipped: 0. Errors: 0. Test classes: 88.
- KMSH tests (7 files) all pass: KmshApiClientContractTest (21 @Test), KmshCacheUnitTest, KmshConcurrencyUnitTest, KmshFailureClassifierTest, KmshParsingUnitTest, KmshRepositoryCoalescingTest, KmshViewModelIntegrationTest.
- Deno type-check: NOT RUN (Deno not installed; not installed per boundary).

## 14. RC readiness decision

**RC: NOT READY.**

Exact outstanding conditions (must be closed or explicitly accepted by owner):
1. D1 physical prayer-boundary observation (R1) — or owner accepts calculation+code evidence.
2. D2 physical Isha→Fajr observation (R2) — or owner accepts code+automated-test evidence.
3. Auth Dashboard evidence (R3) — or owner accepts historical values as current with documented residual risk.
4. Backup/PITR evidence (R4) — or owner accepts historical Free-plan evidence with documented residual risk.
5. Edge Function parity residual risk (R5) — owner must explicitly accept medium RC risk (no timeout/strict-date/error-normalization on deployed v1).

If the owner explicitly accepts all five residual risks in writing, RC may be re-evaluated as READY. No automatic readiness is granted.

KMSH source isolation and prayer-time accuracy are sufficiently verified (code + 697 tests + device calculation check + persistence).

## 15. Production readiness decision

**Production: NOT READY.**

In addition to RC blockers (if accepted for RC, still required for production):
- Edge Function parity gap closed (deployment).
- Final application ID decision (R7).
- QUL redistribution permission confirmed (R8).
- Backup/recovery controls verified or upgraded (R4).
- Auth and operational security verified (R3, R13).
- Remaining reliability/monitoring risks (R11, R12, R9, R10).

No production deployment authorized.

## 16. Remaining owner actions

1. Observe D1 real prayer boundary (or accept residual risk) — Sec. 5.
2. Observe D2 Isha→Fajr transition (or accept residual risk) — Sec. 6.
3. Provide Auth Dashboard evidence — Sec. 8 steps.
4. Provide Backup/PITR evidence — Sec. 9 steps.
5. Toggle Airplane Mode and report offline behavior — Sec. 7 steps.
6. Grant GPS permission and report auto-resolution — optional.
7. Authorize Edge Function deployment to close parity gap.
8. Decide application ID and QUL licensing.
9. Decide on persistent cache and MockWebServer tests.
10. Optionally revoke PUBLIC EXECUTE on rls_auto_enable (SF-01).

## 17. Safety-boundary confirmation

- No Supabase deployment, config change, migration, or secret access.
- No destructive Git operations; no commits/pushes.
- No app data cleared, onboarding reset, or device clock change.
- No protected modules modified.
- No secrets/tokens/API keys/authorization headers exposed.
- No production release or public distribution.
- All existing tracked/untracked work preserved; only this report added.

---

Report path: `docs/backend/BACKEND-03.18-OWNER-VERIFICATION-FINAL-RC-GATE.md`

STOP. No further phases initiated. No deployment. No Supabase changes. No commits. No pushes. Preserve all existing work.