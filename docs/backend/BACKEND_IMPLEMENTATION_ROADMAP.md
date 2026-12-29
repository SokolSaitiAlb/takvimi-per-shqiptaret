# Backend Implementation Roadmap — Takvimi për Shqiptarët

**Last updated:** 2026-12-28
**Target Supabase project:** `wlqfyzhmrgccaqxzxqqo` (Takvimi-per-shqiptaret., eu-west-1)

## Phase status

| Phase | Status | Notes |
|---|---|---|
| BACKEND-01 | COMPLETE | Backend foundation / Supabase project linked |
| BACKEND-02 | **PARTIAL / BLOCKED** | Security & API Keys Audit. Supabase CLI v3.8.0 authenticated and project `wlqfyzhmrgccaqxzxqqo` linked/verified. Remote migrations empty. Auth, RLS, Storage, Backup/PITR inaccessible (no MCP, no DB access). See `BACKEND-02_SECURITY_API_KEYS_AUDIT.md`. |
| KMSH INTEGRATION | **BACKEND IMPLEMENTED — CLIENT INTEGRATION PENDING** | Separately authorized workstream. Edge Function `kmsh-prayer-times` deployed (verify_jwt=true); secret `KMSH_API_KEY` configured; Android client adapter + source selection implemented. See `KMSH_API_INTEGRATION.md`. Does not complete BACKEND-02. |
| BACKEND-03 | NOT STARTED | Blocked until BACKEND-02 is COMPLETE |

## Rules
- Do not begin BACKEND-03 while BACKEND-02 remains PARTIAL / BLOCKED.
- All backend work is READ-ONLY unless separately authorized.
- No secrets may be committed or exposed.
- Protected religious components (Prayer Engine, Qibla, Adhan, Quran Reader, WBW, Tafsir, Hifz, Dhikr) must not be modified by backend work.

## Required to unblock BACKEND-02
1. Project-scoped Supabase MCP connection for `wlqfyzhmrgccaqxzxqqo` in OpenCode, OR
2. Read-only database access (service-role-scoped, controlled environment) for RLS inspection.

## Audit artifacts
- `docs/backend/BACKEND-02_SECURITY_API_KEYS_AUDIT.md` — full evidence-backed audit report.