# BACKEND-03.19 — EVIDENCE RECONCILIATION & FINAL RC DECISION

## 1. Executive summary

- **This is a READ-ONLY reconciliation.** No source, tests, Supabase config, DB, Edge Function, or Git state was modified. Only this report was created.
- **Owner-confirmed Supabase Dashboard evidence incorporated** (Auth, attack protection, email security, MFA, SMTP, backups). These values are now VERIFIED current configuration, not historical assumptions.
- **Authentication architecture:** The Android app is local-first and does NOT use Supabase Auth (no Supabase client SDK, no Firebase Auth; `app/build.gradle.kts` L150 confirms Firebase removed). Supabase Auth configuration is effectively unused by the app; the KMSH Edge Function authenticates via public anon JWT with `verify_jwt=true`.
- **Backup/recovery:** Supabase managed DB backups are NOT available on the Free plan (owner-confirmed: no scheduled backups, no PITR). Local Room DB + app-level `BackupRestoreRepository` (JSON, 14 tables, version contract, count validation) + Android Auto Backup provide device-level recovery only. Local backup does NOT replace Supabase DB backups, but no user/server-side data is stored in Supabase, so the gap is a configuration-recovery limitation, not a user-data loss.
- **Storage/RLS:** PASS — 0 buckets, 0 storage-schema policies (revalidated). SF-01 (`rls_auto_enable` SECURITY DEFINER, PUBLIC EXECUTE) is low practical risk (direct invocation errors outside event-trigger context).
- **Edge Function parity gap:** UNRESOLVED. Local `1B403F9A…` vs deployed `3CB6681F…`. Deployed v1 lacks 10s timeout, strict date validation, normalized error bodies. Medium RC risk; production blocker.
- **Automated tests:** 697 passed, 0 failed, 0 skipped, 0 errors, 88 classes (preserved from 03.17; no new run contradicts). `KmshApiClientContractTest`: 21 `@Test`. Retry-After and `fetchYearly` implemented and tested.
- **Physical verification:** D1 PARTIAL (calculation verified; real boundary not observed). D2 NOT RUN. Offline/recovery PENDING. GPS PENDING. Manual KMSH selection + persistence PASS. Source switching PASS.
- **RC readiness: NOT READY — RC GATE OPEN.** D1/D2/offline required gates remain incomplete; residual risks not explicitly accepted by owner.
- **Production readiness: NOT READY.** RC blockers + parity gap + app ID + QUL + backup/PITR + Auth misconfigurations.

## 2. Repository baseline and Git preservation evidence

- Branch: `main`, tracking `origin/main`. HEAD: `4f4f863dde8c7ce405266228c2662a7f35163a55` (unchanged across 03.17/03.18/03.19).
- Tracked modifications: 12 files (unchanged). Untracked: `app/src/main/java/com/example/data/kmsh/` (13), `KmshPreferencesManager.kt`, `PrayerTimeSourceSection.kt`, 7 test files, `docs/backend/`, `supabase/`.
- Staged: none. No commits/pushes. No destructive Git operations.
- Reports present: BACKEND-02, 03.6.3, 03.7, 03.8, 03.9, 03.10, 03.11, 03.12, 03.13, 03.14, 03.15, 03.16, 03.17, 03.18, and this 03.19.
- This phase added only `docs/backend/BACKEND-03.19-EVIDENCE-RECONCILIATION-FINAL-RC-DECISION.md`.

## 3. Supabase Dashboard evidence (owner-confirmed, current)

Project: `Takvimi-per-shqiptaret`, ref `wlqfyzhmrgccaqxzxqqo`, region `eu-west-1`, status ACTIVE_HEALTHY, Postgres 17.12.

### Authentication (current, verified)

- Email provider: ENABLED. Allow new users: ON. Allow manual linking: ON.
- Anonymous sign-ins: ON.
- Confirm email: ON.
- Phone, SAML, Web3, all OAuth providers: DISABLED. No custom providers.
- Site URL: `http://localhost:3000`. Redirect URLs: NONE.

### Attack protection (current, verified)

- CAPTCHA: DISABLED (provider/secret not configured).
- Leaked password protection: UNAVAILABLE on current Free Plan.

### Email security (current, verified)

- Secure email change: ON. Secure password change: ON. Require current password when updating: ON.
- Minimum password length: 6. Requirements: lowercase, uppercase, digits, symbols.
- Magic links and email OTP: ON. OTP expiration: 3600s. OTP length: 8 digits.

### MFA (current, verified)

- MFA: ENABLED. Max factors per user: 10.
- SMS MFA: DISABLED (Pro Plan required).
- AAL1 session limit: ON. AAL1 verification window: 15 minutes.

### SMTP (current, verified)

- Custom SMTP: DISABLED. Supabase default email service used.
- Production email deliverability NOT tested/claimed.

### Database backups (current, verified)

- Plan: FREE.
- Scheduled backups: NOT INCLUDED.
- PITR: NOT AVAILABLE (Pro add-on, $100/month).
- Restore to new project: requires Pro + physical backups.
- No backups assumed.

### Reconciliation with historical evidence

- Historical BACKEND-02 reported: Email enabled, anonymous sign-ins enabled, confirm email enabled, CAPTCHA disabled, site URL `http://localhost:3000`, no redirect URLs, password min 6, TOTP available, custom SMTP not configured, leaked-password protection unavailable on Free plan. **All match current owner-confirmed values.** Historical evidence is now confirmed current. No discrepancy.
- New detail added by owner: Secure email/password change ON, require current password ON, password complexity (lower/upper/digit/symbol), magic links + OTP (3600s, 8 digits), MFA enabled with 10 factors, AAL1 15-min window, SMS MFA disabled (Pro). These strengthen the Auth picture beyond historical.

## 4. Authentication architecture relevance

- **App does not use Supabase Auth.** Evidence:
  - No Supabase client SDK dependency (`app/build.gradle.kts` — no `supabase`, `gotrue`, `postgrest`, `realtime`).
  - No `FirebaseAuth`/`GoogleSignIn`/`signInWith`/`currentUser` references in `app/src`.
  - `app/build.gradle.kts` L150: "Firebase dependencies removed for the permanently free, local-first build."
  - Supabase usage is limited to the KMSH Edge Function client (`KmshApiClient.kt`), which sends the public anon JWT (`apikey` + `Authorization: Bearer`) and calls `kmsh-prayer-times` with `verify_jwt=true`. No user accounts, no session management, no RLS-dependent data access.
- **Consequence:** Supabase Auth configuration is security-relevant as defense-in-depth and as a production-hardening item, but it is not on the critical path for app functionality. Anonymous sign-ins being ON with zero users is unnecessary exposure (attack surface for account creation/abuse if endpoints are reachable), though no app feature consumes it. Site URL `http://localhost:3000` + no redirect URLs is a misconfiguration that matters only if Auth is later enabled for a production domain.
- **KMSH Edge Function auth:** Uses anon JWT (public, publishable). `verify_jwt=true` ensures only valid anon/service tokens reach the function. KMSH_API_KEY stays server-side. No user identity involved.

## 5. Backup and recovery assessment

- **Supabase managed DB backups:** NOT available on Free plan (owner-confirmed: no scheduled backups, no PITR, restore-to-new-project requires Pro + physical backups). **Do not claim backups exist.**
- **Local Room DB:** SQLite on device, schema v23, append-only verification history with triggers. Recoverable only via device-level backup.
- **App-level backup/export/import:** `BackupRestoreRepository` (JSON, 14 tables, version contract, count validation) + `BackupRestoreScreen`/`BackupRestoreViewModel`. Android Auto Backup configured (`backup_rules.xml`, `data_extraction_rules.xml` modified in this sprint). This is device-level encrypted backup, distinct from Supabase infra.
- **Server-side data:** None stored in Supabase beyond ephemeral KMSH cache (client-side). The KMSH source-of-truth is the upstream KMSH API, not this project's Supabase. Therefore the Supabase backup gap does not risk user prayer data; it risks only project configuration and the Edge Function.
- **Conclusion:** Local Room backup does NOT replace Supabase DB backups, and vice versa. They protect different assets. The Free-plan backup gap is a production-recovery limitation for project config, acceptable for RC only with explicit owner acceptance. For production, either upgrade to Pro or accept the risk.

## 6. Storage and RLS assessment

- **Storage inventory:** PASS — 0 buckets, 0 storage-schema policies (revalidated via SQL in 03.17). No public/private exposure, no object exposure risk. Current inventory/exposure: none.
- **Future Storage readiness:** PARTIAL — service exists; no buckets/policies configured. Backup-bucket suitability requires owner decision + configuration. Not a current exposure.
- **RLS:** Public schema has 0 tables, 0 views, 0 triggers, 0 RLS policies, 0 migrations. `rls_auto_enable()` event trigger (`ensure_rls`) enables RLS on any future public table automatically.
- **SF-01:** `rls_auto_enable()` is SECURITY DEFINER with PUBLIC EXECUTE. Advisors flag 2 WARN. Practical risk LOW: direct invocation errors outside DDL event-trigger context (`pg_event_trigger_ddl_commands()` returns nothing). Best-practice recommendation: revoke PUBLIC EXECUTE. Not a demonstrated data exposure. Optional hardening.

## 7. Edge Function local/deployed parity

- **Local index.ts SHA-256:** `1B403F9ACC7EDAC0C6B5554CC77C054D43A55F92A627552B7199E45F37CF9945`
- **Deployed source hash:** `3CB6681FFC52F35CC51ABB44E970565A21BCCF24004B55CA14152538AECF6268`
- **Deployed bundle ezbr_sha256:** `41d12098257c2a107f1943efe22228a5ff846a927e6a2ace8c97a4c73591b59d`
- **Deployed status:** ACTIVE, version 1, `verify_jwt=true`.
- **Protections absent from deployed v1:** 10s upstream timeout, strict date validation (calendar rollover rejection), normalized error bodies (upstream error bodies may pass through).
- **RC impact:** Medium. Deployed function serves data successfully (device-verified in 03.10-03.12). Missing timeout → potential hang on slow upstream; loose date validation → invalid dates may reach upstream; error-body passthrough → minor info leak. Data correctness for valid requests unaffected. RC can be evaluated with explicit owner acceptance of medium residual risk.
- **Production impact:** High. Parity gap is a production blocker. Closure requires `supabase functions deploy kmsh-prayer-times` (owner authorization). No deployment performed.

## 8. Android/KMSH test evidence

- **Automated regression (03.17/03.18):** `:app:compileDebugKotlin` BUILD SUCCESSFUL; `:app:testDebugUnitTest` BUILD SUCCESSFUL.
- **Tests:** 697 total, 697 passed, 0 failed, 0 skipped, 0 errors, 88 test classes.
- **KMSH tests (7 files):** `KmshApiClientContractTest` (21 `@Test`), `KmshCacheUnitTest`, `KmshConcurrencyUnitTest`, `KmshFailureClassifierTest`, `KmshParsingUnitTest`, `KmshRepositoryCoalescingTest`, `KmshViewModelIntegrationTest`. All pass.
- **Reconciled counts:** 697 (not 698+/681+). `KmshApiClientContractTest` = 21 (not 20). Retry-After: delta-seconds, HTTP-date, 30s cap, one retry on 429 — implemented and tested. `fetchYearly`: implemented and tested (`fetchYearly_parsing`). Manual picker exists; catalogue loads; selection + persistence verified. Negative countdown fixed in 03.13.
- **Deno type-check:** NOT RUN (Deno not installed; not installed per boundary).

## 9. Physical device verification matrix

| Check | Status | Evidence |
|---|---|---|
| Device connected (Pixel 8a, Android 17/API 37) | PASS | ADB 1.0.41, serial 48031JEKB09019 |
| Installed APK SHA-256 | PASS | `5715B49C…` matches prior report |
| Onboarding/signing-key root cause | NOT CONFIRMED | firstInstallTime predates lastUpdateTime; is_first_launch=false; data intact |
| Manual KMSH selection (Prishtinë) | PASS | DataStore `kmsh_settings`: key `xk-746-prishtine-15126`, tz `Europe/Belgrade`, autoResolved=false |
| Catalogue loads | PASS | AL cities rendered; Prishtinë in saved selection + earlier dropdown tests |
| Prishtinë manually selected | PASS | DataStore evidence |
| Selection persisted after restart | PASS | Verified after force-stop + relaunch |
| D1 current-to-next calculation | PARTIAL (calc verified) | Dreka 11:42, countdown ~4h5m at 07:37, non-negative, source-aware |
| D1 real prayer boundary | NOT OBSERVED | Would require waiting until 11:42; no clock change |
| D2 Isha→next-day Fajr | NOT RUN | Device time ~07:xx; code-level + automated-test evidence only |
| Source switching (Regional↔KMSH) | PASS | Labels (Aktuale/Alternativë) + timetables update; restored to KMSH |
| Offline/recovery | PENDING | Airplane Mode toggle blocked via ADB; code + unit tests exist |
| GPS auto-resolution | PENDING | Manual mode active; code present; permissions unchanged |
| App-level backup/restore | PASS (separate, RELEASE-04.x) | 14 tables, version contract, count validation, Android Auto Backup config |

## 10. Reconciled risk register

| ID | Finding | Severity | Status | RC impact | Production impact | Required closure action |
|---|---|---|---|---|---|---|
| R1 | D1 real prayer boundary not observed | Medium | PARTIAL | Blocks (unless residual risk accepted) | Same | Observe real boundary or owner accepts code+calc evidence |
| R2 | D2 Isha→Fajr rollover not observed | Medium | NOT RUN | Blocks (unless accepted) | Same | Observe transition or owner accepts code+test evidence |
| R3 | Auth Dashboard evidence | — | VERIFIED (current) | None (config known) | Medium (misconfig) | Reconcile site URL/redirect URLs/CAPTCHA before production |
| R4 | Backup/PITR evidence | — | VERIFIED (current) | None (config known) | High (no backups/PITR on Free) | Upgrade plan or accept risk |
| R5 | Edge Function parity gap | Medium (RC) / High (prod) | OPEN | Medium (acceptance required) | Blocks | Owner authorizes deployment |
| R6 | rls_auto_enable PUBLIC EXECUTE (SF-01) | Low | VERIFIED | None | Low (best-practice) | Optional revoke PUBLIC execute |
| R7 | Application ID mismatch | Medium | OPEN | None (RC uses current ID) | Blocks | Owner decides final application ID |
| R8 | QUL licensing unconfirmed | Medium | OPEN | None | Blocks | Confirm redistribution permission |
| R9 | Offline/recovery not physically verified | Low | PENDING | Low | Low | Toggle Airplane Mode (owner) |
| R10 | GPS auto-resolution not physically verified | Low | PENDING | Low | Low | Grant GPS + observe (owner) |
| R11 | Persistent on-disk KMSH cache absent | Low | OPEN (not impl) | None | Low (reliability) | Approve schema/dependency |
| R12 | Mocked upstream HTTP tests absent | Low | OPEN (not impl) | None | Low (test coverage) | Approve dependency |
| R13 | Anonymous sign-ins ON (unused) | Low | VERIFIED | None | Low (attack surface) | Disable if not needed (owner) |
| R14 | CAPTCHA disabled + leaked password unavailable | Medium | VERIFIED | None (Auth unused) | Medium (if Auth enabled later) | Enable CAPTCHA / upgrade plan (owner) |
| R15 | Site URL localhost + no redirect URLs | Medium | VERIFIED | None (Auth unused) | Medium (if Auth enabled later) | Reconcile before production (owner) |
| R16 | Storage inventory | Low | PASS | None | None | None |
| R17 | Negative countdown (regional) | Low | FIXED (03.13) | None | None | None |

Notes:
- Optional engineering improvements (R11, R12) are not mandatory RC blockers; documented technical reason: they improve reliability/test coverage but do not affect prayer-time correctness or source isolation, which are verified by existing unit tests (697 passing).
- Auth-related findings (R13-R15) are VERIFIED current configurations with documented residual risk. They are not RC blockers because the app does not use Supabase Auth, but they must be reconciled before production or before Auth is enabled.
- A documented risk acceptance is NOT the same as physical verification (R1, R2, R9, R10).

## 11. RC readiness decision

**RC: NOT READY — RC GATE OPEN.**

Exact outstanding conditions:
1. D1 physical prayer-boundary observation (R1) — or owner explicitly accepts code+calculation evidence as sufficient.
2. D2 physical Isha→Fajr observation (R2) — or owner explicitly accepts code+automated-test evidence as sufficient.
3. Offline/recovery physical verification (R9) — or owner explicitly accepts code+unit-test evidence as sufficient.

Auth (R3/R13-R15) and Backup/PITR (R4) evidence is now VERIFIED current configuration (owner-confirmed). Their residual risks are documented and must be accepted or mitigated before production, but they are not RC blockers because Supabase Auth is unused by the app and no user data resides in Supabase.

Edge Function parity (R5) is a medium RC risk requiring explicit owner acceptance; not an automatic critical RC blocker because deployed function serves data successfully.

KMSH source isolation and prayer-time accuracy are sufficiently verified (code + 697 tests + device calculation check + persistence + source switching).

If the owner explicitly accepts R1, R2, R9 (and R5) in writing, RC may be re-evaluated as READY. No automatic readiness is granted. Do not force a READY verdict.

## 12. Production readiness decision

**Production: NOT READY.**

In addition to RC blockers (if accepted for RC, still required for production):
- Edge Function parity gap closed (deployment, R5).
- Final application ID decision (R7).
- QUL redistribution permission confirmed (R8).
- Backup/recovery controls verified or upgraded (R4).
- Auth and operational security reconciled (R3/R13-R15).
- Remaining reliability/monitoring risks (R11, R12, R9, R10).
- Anonymous sign-ins disabled or justified (R13).

No production deployment authorized.

## 13. Explicit remaining actions

1. Owner observes D1 real prayer boundary (R1) OR explicitly accepts residual risk.
2. Owner observes D2 Isha→Fajr transition (R2) OR explicitly accepts residual risk.
3. Owner toggles Airplane Mode and reports offline behavior (R9).
4. Owner grants GPS permission and reports auto-resolution (R10) — optional.
5. Owner authorizes Edge Function deployment to close parity gap (R5).
6. Owner decides final application ID (R7) and QUL licensing (R8).
7. Owner reconciles Auth settings for production (site URL, redirect URLs, CAPTCHA) (R13-R15).
8. Owner decides on Supabase plan upgrade for backups/PITR (R4).
9. Owner optionally disables anonymous sign-ins (R13) and revokes PUBLIC EXECUTE on rls_auto_enable (R6).
10. Owner decides on persistent cache and MockWebServer tests (R11, R12).

## 14. Changes made and not made

### Made
- Created `docs/backend/BACKEND-03.19-EVIDENCE-RECONCILIATION-FINAL-RC-DECISION.md` (this report).
- Read existing reports (BACKEND-02, 03.17, 03.18, and supporting 03.7-03.16 references) for reconciliation.
- Inspected repository for Supabase Auth usage (grep: no Supabase client SDK, no Firebase Auth, no sign-in flows) and backup/export/import code (BackupRestoreRepository, Android Auto Backup config).
- Incorporated owner-confirmed Dashboard evidence verbatim (no secrets accessed).

### Not made
- No application source code, tests, or protected modules modified.
- No Supabase configuration, database, migration, or Edge Function changes.
- No deployment.
- No Git commits, pushes, or destructive operations.
- No app data cleared, onboarding reset, or device clock change.
- No secret values accessed or printed.
- No pending physical tests marked as passed.

---

STOP. No further phases initiated. No deployment. No Supabase changes. No commits. No pushes. Preserve all existing work. Report path: `docs/backend/BACKEND-03.19-EVIDENCE-RECONCILIATION-FINAL-RC-DECISION.md`.