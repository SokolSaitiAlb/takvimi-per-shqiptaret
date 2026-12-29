# BACKEND-02 — Security & API Keys Audit

**Audit date:** 2026-12-28
**Repository branch:** main
**HEAD commit:** 4f4f863dde8c7ce405266228c2662a7f35163a55
**Audit mode:** READ-ONLY
**Phase status:** PARTIAL / BLOCKED

---

## 1. Worktree baseline

- Branch: `main` (expected `docs/backend-implementation-roadmap` does **not** exist in this clone; audit performed on `main` to preserve existing work).
- Tracked modifications present (pre-existing, preserved): `DatabaseDao.kt`, `BackupRestoreRepository.kt`, `SettingsScreen.kt`, `PrivacyPage.kt`, `AppViewModel.kt`, `strings.xml` (×3), `backup_rules.xml`, `data_extraction_rules.xml`, `BackupRestoreRepositoryTest.kt`.
- Untracked: `app/src/main/java/com/example/data/kmsh/`, `KmshPreferencesManager.kt`, `PrayerTimeSourceSection.kt`, `KmshParsingUnitTest.kt`, `supabase/`.
- No staged changes. No commits or pushes performed during this audit.
- `git diff --check`: no whitespace errors reported on changed tracked files (run during final verification).

## 2. Supabase MCP discovery and project identity

### MCP availability
- **NOT AVAILABLE.** The OpenCode tool namespaces in this environment are `automation` and `opencode`. No Supabase MCP server/tool is exposed. Configuring Supabase MCP in an external application does not make it available here.
- Therefore, all project-scoped metadata that would normally come from MCP (Auth config, RLS policies, Storage buckets, backup/PITR) is **inaccessible** via MCP in this environment.

### Project identity (verified via Supabase CLI, read-only)
- Expected project ref: `wlqfyzhmrgccaqxzxqqo`
- Actual project ref (from `supabase projects list`): `wlqfyzhmrgccaqxzxqqo`
- Project name: `Takvimi-per-shqiptaret.`
- Status: `ACTIVE_HEALTHY`
- Region: `eu-west-1`
- Organization: `tfcrzzhyznljrjjtbhvo`
- Linked: `true`
- Evidence source: `supabase projects list` (CLI, authenticated session, linked project).
- **Result: VERIFIED — target project identity confirmed.**

The earlier blocked/incorrect project (`jnocavueyspoqsqerjcw`) was not used or inspected.

## 2a. Supabase CLI initialization & project linking (BACKEND-02 sub-task)

- CLI version: `3.8.0` (installed).
- Authentication: already authenticated (verified via `supabase projects list`, no token exposed).
- `supabase/` directory: already present (`.temp/`, `config.jsonc`, `README.md`, `functions/`). No `config.toml` (CLI v3 format uses `config.jsonc`).
- `supabase init`: **NOT run** — configuration already exists; running would risk overwriting.
- `supabase link --project-ref wlqfyzhmrgccaqxzxqqo`: **NOT re-run** — already linked (`.temp/linked-project.json` ref = `wlqfyzhmrgccaqxzxqqo`).
- Remote identity verified: `supabase projects list` returns `wlqfyzhmrgccaqxzxqqo` / `Takvimi-per-shqiptaret.` / `ACTIVE_HEALTHY` / `eu-west-1`.
- Read-only connection tests:
  - `supabase status`: failed (Docker not running) — local stack not started; no production impact.
  - `supabase migration list` (local): failed (no local DB) — expected.
  - `supabase migration list --remote`: succeeded; remote migrations list is **empty** (no Supabase migrations applied; app schema managed by Room). No production DB writes performed.
- Security inspection capabilities remain the same as documented (Auth/RLS/Storage/Backup BLOCKED).

## 3. API keys security audit

Evidence source: `supabase projects api-keys` (CLI, read-only metadata only). Values were not recorded in this document.

| Key name | Type | Prefix | Notes |
|---|---|---|---|
| `anon` | legacy | (redacted) | Legacy anon key; publishable at anon role |
| `service_role` | legacy | (redacted) | Legacy service-role key; **server-side only** |
| `default` | publishable | (redacted) | New publishable key (public client use) |
| `default` | secret | (redacted) | New secret key; **server-side only** |

Findings:
- **INFO-01** Publishable keys (`anon`, `sb_publishable_...`) are intended for public client-side use; the Android client uses the legacy `anon` JWT for the KMSH Edge Function. Acceptable.
- **INFO-02** Secret keys (`service_role`, `sb_secret_...`) must remain server-side only. No evidence of client-side embedding found in tracked source (scan for `sb_secret_` returned 0 files; `service_role` appears only in a comment in `supabase/config.jsonc`).
- **MED-01** Legacy `anon`/`service_role` keys coexist with new publishable/secret keys. Migration concern: document and plan deprecation of legacy keys once new keys are fully adopted. Requires owner authorization before rotation.
- **BLOCKED-01** Full key metadata (creation dates, last-used) not available via CLI; MCP/inspection unavailable.

No secret values were printed in this report. `KMSH_API_KEY` existence confirmed via `supabase secrets list` (value not disclosed).

## 4. Auth configuration audit

- **BLOCKED / NOT VERIFIED.** Supabase Auth configuration (providers, redirect URLs, site URL, session/refresh settings, password policy) is not inspectable via the Supabase CLI in this environment, and no Supabase MCP is available.
- Intended architecture (documented, not verified against live config):
  - Guest Mode: local-only, no anonymous cloud account.
  - Account Mode: authenticated user account via Supabase Auth (Google, Apple, Email).
  - No anonymous cloud account creation for Guest Mode.
- Current live Auth configuration: **unknown / unverified**. No providers were enabled or disabled during this audit.

## 5. Database / RLS audit

- **BLOCKED / NOT VERIFIED.** No `psql`/`pg_dump` available; no Supabase MCP; DB password not used. RLS status, policies, grants, and security-definer functions could not be inspected.
- No write SQL was executed. No schema or policy changes were made.
- **Recommendation:** Run a read-only RLS audit using a service-role-scoped connection in a controlled environment (separate authorization) before production.

## 6. Storage security audit

- **BLOCKED / NOT VERIFIED.** Storage buckets, public/private status, size/MIME restrictions, and object policies could not be inspected (no MCP, no CLI storage inspection used).
- No Storage objects were uploaded, downloaded, or modified.
- Intended backup model (documented): AES-256-GCM encrypted backups, Android Keystore / iOS Keychain, cross-device recovery via separate recovery key/passphrase, IMPORT+ABORT restore policy.

## 7. Edge Functions security audit

Evidence source: `supabase functions list` (read-only).

| Function | Status | verify_jwt | Notes |
|---|---|---|---|
| `kmsh-prayer-times` | ACTIVE | `true` | Deployed during KMSH phase; validates inputs; fixed upstream URL; no key exposure |

Findings:
- **INFO-03** `verify_jwt=true` is enabled — good.
- **INFO-04** Only one function deployed; no privileged credential leakage in function metadata.
- **MED-02** Function was deployed from a local working tree; ensure the deployed source matches the committed `supabase/functions/kmsh-prayer-times/index.ts`. Requires repository hygiene review.

## 8. Backup, recovery and plan audit

- **BLOCKED / NOT VERIFIED.** Backup frequency, retention, PITR, recovery window, and plan limitations could not be inspected via CLI or MCP.
- Supabase infrastructure backups must not be confused with the application's own encrypted user backup system (documented separately in `docs/audits/RELEASE-04.x`).

## 9. Android configuration audit

Evidence sources: `app/build.gradle.kts`, `.gitignore`, `app/.env.example`, source scan.

- Secrets Gradle Plugin configured: `propertiesFileName = ".env"`, `defaultPropertiesFileName = ".env.example"`.
- `app/.env.example` contains placeholders: `MAPS_API_KEY`, `PLACES_API_KEY`.
- **MED-03** Source scan found **no usage** of `MAPS_API_KEY` or `PLACES_API_KEY` in `app/src`. These placeholders are retained only through plugin configuration; likely unused. Do not remove without a separately tested configuration change.
- No `BuildConfig` field references found in source.
- `.gitignore` excludes `.env`, `.env.local`, `.env.*.local`, keystores, signing credentials — **correct and must be preserved**.
- Scan for secret patterns in tracked files: `sb_secret_` (0 files), `BEGIN PRIVATE KEY` (0), `AIza` (2 files, validation reports only, not source). `service_role` (1 file, comment only in `supabase/config.jsonc`).
- **Result: VERIFIED — no secrets exposed in tracked source.**

## 10. Risk register

| ID | Severity | Title | Evidence | Remediation | Owner auth required |
|---|---|---|---|---|---|
| MED-01 | MEDIUM | Legacy anon/service_role keys coexist with new keys | API key metadata | Plan deprecation/rotation of legacy keys | Yes |
| MED-02 | MEDIUM | Deployed Edge Function source parity unverified | `functions list` + local file | Compare deployed bundle to committed source | No |
| MED-03 | MEDIUM | Unused Maps/Places placeholders retained | Source scan (0 usages) | Remove after tested config change | Yes |
| BLOCKED-01 | BLOCKED | Auth config uninspectable | No MCP, no CLI | Obtain Supabase MCP or dashboard access | Yes |
| BLOCKED-02 | BLOCKED | DB/RLS uninspectable | No psql/MCP, no DB password | Read-only RLS audit with authorized connection | Yes |
| BLOCKED-03 | BLOCKED | Storage uninspectable | No MCP | Inspect via dashboard/MCP | Yes |
| BLOCKED-04 | BLOCKED | Backup/PITR uninspectable | No MCP/CLI | Inspect via dashboard/MCP | Yes |
| INFO-01 | INFO | Publishable anon key used by Android client | `KmshApiClient.kt` | Acceptable; keep verify_jwt enabled | No |
| INFO-02 | INFO | No client-side secret embedding detected | Source scan | None | No |
| INFO-03 | INFO | Edge Function JWT verification enabled | `functions list` | None | No |
| INFO-04 | INFO | Single Edge Function, no privileged leakage | `functions list` | None | No |

## 11. Unverified / blocked items
- Supabase Auth configuration (providers, redirects, session policy).
- Database RLS status and policies.
- Storage buckets and object policies.
- Backup/PITR/retention configuration.
- Full API key lifecycle metadata.

## 12. Conclusion
- **BACKEND-02 is PARTIAL / BLOCKED.** Target project identity is verified, and Android configuration + Edge Function metadata + API key *types* are verified. Auth, RLS, Storage, and Backup/PITR remain inaccessible in this environment.
- No Supabase configuration was modified. No writes were performed. Protected religious components were not touched.

## 13. Next action
- Configure a project-scoped Supabase MCP connection for `wlqfyzhmrgccaqxzxqqo` in OpenCode (or grant read-only DB access), then re-run BACKEND-02 to complete Auth/RLS/Storage/Backup domains. Do not proceed to BACKEND-03 until BACKEND-02 is COMPLETE.