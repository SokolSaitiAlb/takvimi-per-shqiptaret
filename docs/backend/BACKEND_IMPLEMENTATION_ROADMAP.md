# Backend Implementation Roadmap

**Project:** Takvimi për Shqiptarët  
**Repository:** `SokolSaitiAlb/takvimi-per-shqiptaret`  
**Roadmap branch:** `docs/backend-implementation-roadmap`  
**Base branch:** `main`  
**Base commit:** `4f4f863dde8c7ce405266228c2662a7f35163a55`  
**Status:** PLANNING — implementation not started  
**Last updated:** 2026-12-27

## 1. Purpose and scope

This roadmap defines the backend architecture and implementation sequence for a shared Android/iOS backend. The intended platform is Supabase, subject to project-access, security, plan, and configuration verification.

The application remains **offline-first**. Core religious functionality must continue to work without an account or network connection. Backend adoption must not weaken data integrity or modify protected religious functionality without a separate, explicit scope and review.

This document is a plan, not authorization to deploy, publish, redistribute content, or expose privileged credentials.

## 2. Owner-approved product decisions

### 2.1 User/account model

**Decision: Guest Mode + Account (both).**

- Guest Mode is local-only; it must not create an anonymous cloud account.
- Account sign-in providers: Google, Apple, and Email through Supabase Auth.
- Session lifecycle is managed by Supabase Auth.
- User profile data is stored in PostgreSQL.
- Authorization and row ownership are enforced with PostgreSQL Row Level Security (RLS).
- Existing local guest data may be transferred to an account only through an explicit, validated, transactional migration flow.
- Account linking must avoid accidental duplicate identities and must require verified provider ownership.

### 2.2 Backup model

**Decision: automatic cloud sync/backup + local encrypted backup + manual restore.**

- Automatic cloud sync is available to signed-in users.
- Local encrypted export remains available for portability and recovery.
- Backup format must be versioned and forward/backward compatibility rules documented.
- Integrity and authenticity must be verified before import.
- Restore policy is **IMPORT + ABORT**: if any incoming record conflicts with an existing local record, abort the complete import without partial writes or overwriting existing records.
- Backup encryption target: AES-256-GCM.
- Android key protection: Android Keystore.
- iOS key protection: iOS Keychain.
- Cross-device recovery requires a separately designed recovery key or recovery passphrase mechanism. A device-bound Keystore/Keychain key alone cannot decrypt a backup on another device.
- Recovery secrets must never be uploaded or logged in plaintext. Recovery UX, rate limits, key derivation, salt/nonce handling, and loss scenarios must be specified before implementation.

### 2.3 Technology responsibilities

| Capability | Intended technology |
|---|---|
| Guest Mode | Local-only |
| Google / Apple / Email login | Supabase Auth |
| Session management | Supabase Auth SDKs |
| User profile | Supabase PostgreSQL |
| Authorization | PostgreSQL RLS |
| Android operational persistence | Existing Room database |
| iOS operational persistence | Native iOS persistence; exact choice in design phase |
| Cloud structured data | Supabase PostgreSQL |
| Encrypted backup archives | Supabase Storage |
| Privileged server operations | Supabase Edge Functions / server-side secrets |
| Local key protection | Android Keystore / iOS Keychain |
| Schema and policy history | Supabase CLI migrations in Git |

The Supabase publishable key may be embedded in mobile clients. Supabase secret/service-role credentials must remain server-side and must never be included in APK/IPA artifacts, source control, client logs, or user backups. Publishable keys are not a substitute for RLS.

## 3. Ten-phase implementation roadmap

| Phase | Work | Required output / exit gate |
|---|---|---|
| **BACKEND-01** | Architecture & requirements audit | Existing app/data-flow audit, owner decisions, system boundaries, risks, and unresolved questions documented. Read-only source audit complete; cloud project access mismatch remains open. |
| **BACKEND-02** | Security & API keys audit | PARTIAL / BLOCKED — Android configuration inspected; exact Supabase project access mismatch prevents verification of keys, Auth, RLS, Storage, Edge Functions, plan and backups. See `BACKEND-02_SECURITY_API_KEYS_AUDIT.md`. |
| **BACKEND-03** | Database schema design | Data inventory and ownership matrix; stable cross-device IDs; user/profile schema; sync metadata; deletion tombstones; indexes, constraints, retention, migration and rollback plan. No schema deployed until reviewed. |
| **BACKEND-04** | Authentication design | Guest-to-account migration, Google/Apple/Email flows, provider linking, session refresh/revocation, account deletion, recovery and duplicate-account handling. |
| **BACKEND-05** | Cloud Backup & Restore design | Versioned archive contract, AES-256-GCM envelope, key hierarchy and cross-device recovery, integrity validation, upload/download lifecycle, IMPORT + ABORT semantics, export portability and failure recovery. |
| **BACKEND-06** | RLS policies & security testing | Threat model, least-privilege RLS policies for every table and Storage bucket, negative cross-user tests, authenticated/unauthenticated tests, Edge Function authorization tests, and security review. |
| **BACKEND-07** | Local Supabase development | Supabase CLI + local stack, migrations, seed data, local environment templates, separate development/production projects, reproducible setup and CI validation. |
| **BACKEND-08** | Android integration | Add Supabase integration behind repository interfaces; preserve Room/offline behavior; implement opt-in account, sync queue, retries, idempotency and safe guest-data migration. |
| **BACKEND-09** | iOS integration | Native Swift integration using the same backend contract; secure Keychain handling; parity with account, sync, backup and restore behavior. |
| **BACKEND-10** | End-to-end testing | Cross-platform account and sync tests; offline/online transitions; multi-device conflict tests; backup recovery; IMPORT + ABORT atomicity; account deletion; security and regression suite. |

A phase is not complete merely because code compiles. Each phase requires documented evidence, tests appropriate to its scope, and explicit acceptance of its exit criteria.

## 4. BACKEND-01 source-audit baseline

The initial source audit was performed against `main` at `4f4f863dde8c7ce405266228c2662a7f35163a55` on 2026-12-27.

Findings recorded from the repository:

- The current shipped implementation is Android-focused and uses Kotlin/Jetpack Compose, Room and DataStore. An iOS roadmap/checklist exists, but it is not evidence of a completed Swift application.
- Supabase Auth/SDK and a Supabase client integration were not identified in the inspected Android application source.
- The existing local JSON backup/restore implementation is not yet a complete cloud sync/backup system.
- The current restore path uses DAO insert methods with REPLACE conflict behavior for relevant records. This does not meet the approved all-or-nothing IMPORT + ABORT requirement.
- The existing backup coverage must be reconciled against the complete inventory of user-owned data before it can be called comprehensive.
- The existing JSON backup is not an application-level encrypted cross-device recovery format.
- Android OS backup/data-extraction rules are a separate mechanism from user-controlled encrypted backup and must be reviewed independently.
- The intended Supabase project shown in the owner's dashboard was not verifiably matched to the project exposed by the connected Supabase integration. Auth, RLS, Storage, Edge Functions, billing/plan and backup configuration remain unverified.

These findings are planning inputs, not authorization to change application code, Room schema, Supabase schema, policies, credentials or deployments.

## 5. Data classification principles

The data inventory in BACKEND-03 must classify every current Room entity and DataStore key before any synchronization is implemented.

Initial principles:

1. **User-owned mutable data** may be synchronized after ownership, identity, conflict and deletion semantics are defined.
2. **Static/reference content** (including Quran assets, prayer calculation resources and offline datasets) should remain local unless a separately approved distribution/update requirement exists.
3. **Device-specific state** (notification scheduling, caches, transient UI state and local retry state) must not be copied to other devices by default.
4. **Religious calculation and content integrity** must not depend on successful cloud synchronization.
5. Stable UUIDs or equivalent globally unique identifiers are required where local auto-increment IDs cannot safely identify the same logical record across devices.
6. Sync must be idempotent and must define conflict behavior per data type; a generic last-write-wins policy is not acceptable without explicit justification.
7. Deletes need explicit propagation semantics (for example, tombstones) so deleted records do not reappear after another device reconnects.

## 6. API keys and environment-file findings

### 6.1 Root `.env.example`

The root `.env.example` contains only a Gemini placeholder. No active application integration was established by the audit. It is not the Android Secrets Gradle Plugin's configured defaults file (the Android module points to `app/.env.example`).

**Action on this branch:** remove the unused root `.env.example` placeholder file.

### 6.2 `app/.env.example`

This file contains placeholder values for `MAPS_API_KEY` and `PLACES_API_KEY`. Code search did not identify application-source references to these names. However, `app/build.gradle.kts` currently applies the Android Secrets Gradle Plugin and configures:

- `propertiesFileName = ".env"`
- `defaultPropertiesFileName = ".env.example"`

Therefore, this file is currently wired into the Gradle plugin configuration even though the keys appear unused by application source. **Do not delete this file in this documentation-only change.** BACKEND-02 must first verify whether the plugin, generated BuildConfig fields, Maps/Places implementation, and build variants still require it. If not required, remove the file and its now-unused plugin configuration/declarations together in a separately tested change.

### 6.3 `.gitignore`

Keep ignoring local `.env` files and signing credentials. This is a necessary safeguard, not a reason to remove environment-file exclusions. Keep `debug.keystore`, `.jks`, `.keystore`, `.p12`, local properties and build outputs excluded from version control.

### 6.4 Secret handling rules

- Never commit real API keys, OAuth client secrets, Apple private keys, Supabase secret keys, service-role keys, recovery keys or passphrases.
- Mobile clients may contain only public/publishable identifiers and keys that are explicitly designed for public client use.
- Restrict third-party mobile API keys by application ID/signing certificate or platform as supported by the provider.
- Server credentials belong in managed server-side secret storage.
- Do not place credentials in roadmap documents, screenshots, issue comments, test fixtures or logs.

## 7. Non-goals and protected boundaries

- No Firebase Auth/Firestore parallel backend is planned unless a separately reviewed requirement justifies it.
- No second cloud database is planned alongside Supabase PostgreSQL.
- No forced account requirement: Guest Mode remains available.
- No cloud dependency for core prayer times, Qibla, Adhan, Quran reading or other core offline religious functions.
- No subscriptions, premium tier, paywall or paid access model.
- No redistribution of unlicensed Quran content or other assets.
- No changes to Prayer Engine, Qibla, Adhan, Quran Reader, WBW, Tafsir, Hifz or existing Dhikr counters as part of backend planning.
- No production deployment, OAuth provider activation, database migration or public release is authorized by this roadmap.

## 8. Branch and change-control policy

- Backend planning and implementation work must remain isolated from `main` until reviewed.
- Use separate, narrowly scoped commits/branches for each phase where practical.
- Database migrations must be versioned, reviewed, tested locally and have a rollback/recovery plan.
- Production changes require a separate explicit approval and evidence review.
- Never force-push, reset, clean, or rewrite shared history.
- Do not put secrets or generated build artifacts in Git.
- Preserve unrelated work and existing repository history.

## 9. Current status

| Item | Status |
|---|---|
| Owner decisions captured | COMPLETE |
| BACKEND-01 source audit | COMPLETE WITH OPEN ITEMS |
| Supabase project identity/access | BLOCKED — verify exact project |
| BACKEND-02 | PARTIAL / BLOCKED — target Supabase project access unresolved |
| Database schema changes | NOT AUTHORIZED |
| Supabase migrations/deployments | NOT AUTHORIZED |
| Android/iOS implementation | NOT STARTED |

**Current phase:** BACKEND-02 — PARTIAL / BLOCKED. The Android Secrets Gradle Plugin / environment-file dependency has an interim safe decision; the target Supabase project identity/access mismatch remains unresolved. See `BACKEND-02_SECURITY_API_KEYS_AUDIT.md`. BACKEND-03 must not begin until BACKEND-02 is completed and accepted.
