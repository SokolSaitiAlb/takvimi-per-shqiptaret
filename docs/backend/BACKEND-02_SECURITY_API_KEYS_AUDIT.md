# BACKEND-02 — Security & API Keys Audit Report

**Project:** Takvimi për Shqiptarët  
**Repository:** `SokolSaitiAlb/takvimi-per-shqiptaret`  
**Branch:** `docs/backend-implementation-roadmap`  
**Date:** 2026-12-27  
**Mode:** STRICT READ-ONLY AUDIT  
**Phase status:** PARTIAL — BLOCKED ON TARGET SUPABASE PROJECT ACCESS  
**Implementation status:** NOT STARTED

## 1. Executive summary

The Android repository configuration was inspected and the current Supabase connector's project visibility was checked. The intended Supabase project could not be accessed through the connected integration. The connector exposes a different project, so no claims are made about the target project's actual API keys, Auth settings, RLS policies, Storage buckets, Edge Functions, plan, backups, or operational security.

No credentials were revealed, created, rotated, copied, or changed. No Supabase project settings, database objects, policies, functions, or deployments were modified.

**BACKEND-02 cannot be marked complete until the owner connects the correct Supabase project or grants the integration read access to it.**

## 2. Scope and evidence

Read-only checks performed:

- Listed Supabase projects visible to the connected Supabase integration.
- Attempted to retrieve metadata for the owner-designated target project `wlqfyzhmrgccaqxzxqqo`.
- Attempted to retrieve organization metadata for the owner-designated organization `tfcrzzhyznljrjjtbhvo`.
- Inspected `app/build.gradle.kts`, `app/.env.example`, `.gitignore`, `gradle/libs.versions.toml`, and root `build.gradle.kts` on this branch.
- Searched repository code for `MAPS_API_KEY`, `PLACES_API_KEY`, `BuildConfig.MAPS_API_KEY`, `BuildConfig.PLACES_API_KEY`, and Secrets Gradle Plugin references. Code search indexes the base/default branch; the relevant Gradle and environment files were separately read from this branch.
- Reviewed current official Supabase API-key guidance and the 2026 changelog.

Not performed: build execution, local filesystem secret scan, Dashboard inspection, API-key value retrieval, provider configuration inspection, RLS/policy inspection, bucket inspection, Edge Function inspection, billing/backup inspection, or any mutation.

## 3. Supabase project identity and access

| Check | Evidence | Result |
|---|---|---|
| Intended project ref | Owner-designated ref: `wlqfyzhmrgccaqxzxqqo` | Known target |
| Visible projects from connected integration | One project returned: `jnocavueyspoqsqerjcw` | Does not match target |
| Visible project's status | `INACTIVE` | Not the target project |
| Target project metadata request | Permission denied by integration | NOT VERIFIED |
| Organization metadata request | Permission denied by integration | NOT VERIFIED |

**Finding SUP-02-01 — CRITICAL BLOCKER:** The connected integration cannot demonstrate access to the intended project. Do not use the visible unrelated project as a substitute.

The following target-project controls remain **NOT VERIFIED**, not passed:

- Project URL, region, lifecycle/status, and ownership/access roles.
- Publishable key inventory, enabled/disabled state, rotation history, and key usage.
- Secret-key inventory and storage location. Secret values were not requested or displayed.
- Legacy `anon` / `service_role` key status and migration plan.
- Supabase Auth providers (Google, Apple, Email), redirect URLs, SMTP, MFA, session lifetime and refresh/revocation settings.
- RLS status for exposed tables, grants, policies, views, functions and Storage objects.
- Storage buckets, public/private access, object policies, upload limits and lifecycle/retention.
- Edge Functions, JWT verification settings, environment secrets and authorization checks.
- Database backups, PITR/retention, restore capability and plan/billing limits.
- Project-level security/performance/health advisor findings.

No target-project configuration was changed.

## 4. Current API-key security requirements

Official Supabase guidance distinguishes public client keys from privileged server keys:

- Use an `sb_publishable_...` key in shipped mobile clients. A publishable key is public by design and is not user authorization.
- Keep `sb_secret_...` exclusively in trusted server-side components. It bypasses RLS and must never enter an APK/IPA, mobile source, Git, client logs, or user backup.
- Treat legacy `anon` as the predecessor to publishable keys and `service_role` as the privileged predecessor to secret keys.
- RLS and least-privilege grants must be configured and tested independently of the key type.
- Never use a user-editable Auth `user_metadata` claim for authorization decisions. Authorization data belongs in trusted server-controlled claims or database ownership rules.
- UPDATE policies require both ownership validation in `USING` and `WITH CHECK`; authenticated role membership alone is not row ownership.
- Review views for RLS bypass behavior and avoid casually introducing `SECURITY DEFINER` functions.

Supabase's current API-key documentation states that legacy `anon` and `service_role` keys are being deprecated in early 2027. New implementation should target publishable/secret keys, with a documented migration plan if the target project still uses legacy keys.

**Project-specific result:** Not assessable until access to the correct project is available.

Official references:
- https://supabase.com/docs/guides/getting-started/api-keys
- https://supabase.com/docs/guides/security/product-security
- https://supabase.com/docs/guides/database/postgres/row-level-security
- https://supabase.com/docs/guides/api/securing-your-api

## 5. Android environment and build configuration

### 5.1 Verified files

| File | Finding |
|---|---|
| `app/build.gradle.kts` | Applies `libs.plugins.secrets`; configures `.env` and `.env.example` |
| `app/.env.example` | Contains only `MAPS_API_KEY=YOUR_MAPS_API_KEY_HERE` and `PLACES_API_KEY=YOUR_PLACES_API_KEY_HERE` |
| `gradle/libs.versions.toml` | Declares plugin ID `com.google.android.libraries.mapsplatform.secrets-gradle-plugin`, version `2.0.1` |
| root `build.gradle.kts` | Declares the Secrets plugin alias with `apply false` |
| `.gitignore` | Ignores `.env`, `.env.local`, `.env.*.local`, signing keys and local/build files |

### 5.2 Key usage search

Searches for `MAPS_API_KEY` and `PLACES_API_KEY` found the placeholder file and historical audit documentation, but no application-source usage. Searches for `BuildConfig.MAPS_API_KEY` and `BuildConfig.PLACES_API_KEY` returned no source matches.

This is not enough to remove the plugin safely: the Gradle module explicitly configures the two property files, and the plugin may generate BuildConfig fields or affect variant configuration even if current app source does not reference them.

**Finding AND-02-01 — MEDIUM:** `app/.env.example` appears functionally unused by application source but remains wired into Gradle. Retain it for now. A separate, tested cleanup should remove the plugin alias/configuration, version-catalog declaration/version, and placeholder file together only after confirming no generated fields or build variants depend on it.

### 5.3 Ignore rules and secret exposure

The existing ignore rules are appropriate and must remain. Do not remove environment-file exclusions or signing credential exclusions. The inspected placeholder file contains no real key values.

A complete repository history scan and local working-tree scan were not performed in this phase; therefore this report does not claim a full secret-leak clearance.

## 6. Relevant current Supabase changes

The official changelog contains changes relevant to future implementation:

1. Supabase documents deprecation of legacy `anon` and `service_role` keys in early 2027; new client/server integration should use publishable/secret keys.
2. Supabase Storage signed URL tokens require an expiration claim (breaking change dated 2026-12-02). Any future custom signed-URL generation must include a valid expiry.
3. The official Kotlin SDK's v4 moved to the `io.supabase` Maven group/package and is marked public alpha in the 2026-12-01 changelog. Evaluate SDK stability and version pinning before Android adoption; do not silently upgrade.
4. New public-schema tables are no longer automatically exposed through the Data API by default for new projects from 2026-05-30, with enforcement for all projects from 2026-10-30. Future schema design must distinguish table grants/Data API exposure from RLS policies.

References:
- https://supabase.com/changelog
- https://supabase.com/changelog/storage-signed-url-expiration-required
- https://supabase.com/changelog/supabase-kt-v4-alpha
- https://supabase.com/changelog/data-api-public-schema-exposure

## 7. Findings and severity

| ID | Severity | Finding | Status |
|---|---|---|---|
| SUP-02-01 | Critical blocker | Connected Supabase integration does not expose the intended project; project metadata requests are denied | OPEN |
| SUP-02-02 | High | API key types, active/disabled status, secret storage and legacy-key status of target project cannot be verified | BLOCKED |
| SUP-02-03 | High | Auth providers, redirect configuration, SMTP and session controls cannot be verified | BLOCKED |
| SUP-02-04 | High | RLS, grants, Storage policies and Edge Function authorization cannot be verified | BLOCKED |
| SUP-02-05 | High | Backups, retention/PITR, restore capability and plan limits cannot be verified | BLOCKED |
| AND-02-01 | Medium | Secrets Gradle Plugin and `app/.env.example` remain wired despite no source usage found for the two placeholder variables | OPEN — retain pending tested cleanup |
| AND-02-02 | Low | `.gitignore` environment and signing exclusions are present and should be preserved | VERIFIED |

## 8. Required next actions

1. Reconnect/authorize the Supabase integration against the exact intended project ref `wlqfyzhmrgccaqxzxqqo`. Confirm the project identity before any project-specific query.
2. Provide read-only access sufficient to inspect project metadata, API key names/types/status (without exposing values), Auth configuration, RLS/policies, Storage buckets/policies, Edge Functions, advisors, organization plan and backup/retention settings.
3. Repeat the target-project checks and record each unavailable capability explicitly.
4. Perform a separate branch-scoped Gradle cleanup assessment for the Secrets plugin. Only remove `app/.env.example` together with unused plugin configuration if a successful build and variant checks prove the removal safe.
5. Keep all implementation and production changes out of this phase. No schema, Auth, policy, bucket, secret, or deployment changes are authorized by this audit.

## 9. Exit decision

**BACKEND-02: PARTIAL / BLOCKED — NOT COMPLETE.**

The Android configuration review has identified a safe interim decision: preserve `.gitignore` and retain `app/.env.example` until a tested plugin cleanup is possible.

The Supabase security audit cannot be completed without access to the exact target project. No backend implementation has started. BACKEND-03 must not begin until BACKEND-02's project identity and security baseline are resolved and documented.
