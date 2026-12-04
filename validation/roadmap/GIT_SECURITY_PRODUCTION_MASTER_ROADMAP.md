# Takvimi për Shqiptarët — Git Security & Production Readiness Roadmap

**Date:** 2026-12-04  
**Repository:** `SokolSaitiAlb/takvimi-per-shqiptaret`  
**Planning baseline:** PRs #1–#8; GIT.15 branch  
**Status:** Planning document — does not authorize merges, deployments, migrations, Play Console changes, or signing operations.

## 1. Executive objective

Move the repository from a set of partially integrated Android/Firebase changes to a reviewed, testable, privacy-preserving and production-operable application. Work is split into independent tracks with explicit dependency gates. Security fixes must be implemented before public community scoring or production rollout.

## 2. Current verified Git state (2026-12-04)

| PR | Workstream | Current state | Dependency / key gate |
|---|---|---|---|
| #1 | Android + Firebase integration | OPEN, not merged | BLOCK; identity/configuration and integration review |
| #2 | GIT.07 billing verification + CI hardening | OPEN, draft | Firebase config, package identity, RTDN semantics, release signing evidence |
| #3 | GIT.10 server-authoritative community counters | OPEN, draft | Review transaction/idempotency logic; historical counter backfill |
| #4 | GIT.11 dependency advisory inventory | OPEN, draft | Inventory only; targeted compatible upgrades still required |
| #5 | GIT.12 Firestore Rules Emulator tests | OPEN, draft | Stacked on #3 |
| #6 | GIT.13 guarded counter backfill | OPEN, draft | Stacked on #3; dry-run and maintenance/backup gates |
| #7 | GIT.14 leaderboard authority lockdown | OPEN, draft | Stacked on #5; public client writes denied; legacy data cleanup still pending |
| #8 | GIT.15 activity event trust architecture | OPEN, draft | Stacked on #7; architecture only, no scoring implementation |

Latest observed GIT.14 workflow run for head SHA `77afbbcbffe907c6acf2108ab1e8d6067e80be6e` completed successfully across Android Build & Test, Firebase Functions Build & Tests, and Firestore Rules Emulator Tests. A prior run failed Android build; subsequent run on the latest SHA passed. GIT.15 documentation workflow runs for its two commits completed successfully. These results do not replace final review of each PR diff or prove production Firebase configuration.

`main` remains unchanged by these PRs. No PR has been merged and no production deployment or data migration has been performed.

## 3. Workstream A — Git integration and security baseline

### A1. Finalize the existing PR stack

Order of review:
1. PR #3 — GIT.10 community counter integrity.
2. PR #5 — GIT.12 Firestore Rules Emulator regression tests.
3. PR #6 — GIT.13 counter backfill utility.
4. PR #7 — GIT.14 leaderboard authority lockdown.
5. PR #8 — GIT.15 activity event trust architecture.
6. PR #4 — GIT.11 dependency advisory inventory (review alongside compatible dependency remediation).

PR #2 (billing) and PR #1 (initial integration) require a separate integration/security review. Do not merge a stacked PR before its base has been reviewed and merged. Keep all PRs open until exact-commit review and explicit owner authorization.

### A2. GIT.16 — Dependency advisory remediation

- Retrieve the complete npm audit artifact and map each advisory to the dependency path.
- Prioritize the high-severity `serialize-javascript` advisory.
- Select compatible, minimal direct dependency updates; avoid broad `npm audit fix --force`.
- Run Functions unit tests/build and Android CI after changes.
- Document unresolved transitive advisories and why they cannot yet be upgraded.
- Acceptance: no unexplained high severity; all residual advisories have owner-approved disposition.

### A3. GIT.17 — Firestore and counter rollout readiness

- Review counter trigger transaction behavior and event ordering under retries.
- Run backfill dry-run against a non-production fixture/emulator and compare calculated totals.
- Add backup/restore and maintenance runbook.
- Verify trigger pause/coordination strategy to prevent double counting during migration.
- Validate comment moderation transitions into PUBLISHED.
- No production apply until explicit project ID, backup, maintenance window and approval.

### A4. GIT.18 — Firebase identity and deployment configuration

- Resolve Android application ID mismatch using authoritative Play Console/project evidence.
- Confirm Firebase project ownership and Android app registration.
- Add/verify correct Google Services plugin and Firebase initialization.
- Verify `google-services.json` provenance without committing secrets or wrong-environment config.
- Verify `.firebaserc`, Functions runtime, IAM and environment separation.
- Validate RTDN Pub/Sub subscription, notification deduplication and retry semantics.
- No deployment until configuration and ownership are proven.

## 4. Workstream B — Billing and supporter entitlement

### GIT.19 — Billing end-to-end integration closure (PR #2)

- Confirm Android callable client wiring and Firebase initialization.
- Test authenticated purchase verification against emulator/stubbed Google Play API.
- Verify exact package name, product IDs, purchase token ownership, expiry, acknowledgement and auto-renew state.
- Test RTDN out-of-order, duplicate, retry, revoked, expired and replacement events.
- Verify idempotent entitlement state transitions.
- Keep fail-closed behavior for invalid or unavailable server responses.
- No live Play purchase mutation, production RTDN deployment or release signing without explicit authorization.

## 5. Workstream C — Server-verifiable activity events

### GIT.20 — Activity policy decisions and timezone contract

Before implementing ingestion, decide:
- Which activity claims are self-reported and how UI labels disclose that.
- Whether self-reported activity may appear in any public leaderboard.
- IANA timezone source and user-change behavior.
- Local devotional-day boundary and DST handling.
- Retention, opt-in, opt-out and account-deletion behavior.
- Abuse-control thresholds and moderation/quarantine behavior.

No daily streak or ranking aggregation until these decisions are approved. A server receipt timestamp proves when the server received a claim, not when the religious act occurred.

### GIT.21 — Dhikr event ingestion prototype

- Callable `submitDhikrActivity`; UID derived from Firebase Auth context.
- App Check enforcement only after valid project/app configuration is confirmed.
- Strict schema and quantity bounds; no client score or aggregate fields.
- UID-scoped UUID idempotency; transaction-based daily caps/rate limits.
- Server timestamp; immutable event ledger; safe logging.
- Unit and Emulator tests: unauthenticated, cross-user, duplicate, conflicting replay, malformed ID, invalid challenge, inactive challenge, quantity boundary, concurrent requests, daily cap and DST/timezone boundaries.
- Accepted evidence remains `SELF_REPORTED`.
- No public ranking write in this phase.

### GIT.22 — Android offline event queue and migration

- Keep Room as local UX state; label it local/self-reported.
- Queue immutable event IDs and minimal claims for eventual sync.
- Retry safely without duplicate increments.
- Separate server-accepted state from pending/rejected state.
- Remove direct Firestore writes of client-calculated daily totals and participant streak fields.
- Preserve offline dhikr counter usability if backend is unavailable.
- Add migration tests and no-loss local data behavior.

### GIT.23 — Challenge participant authority and privacy rules

- Separate public challenge metadata from private participant progress.
- Deny client writes to canonical counts, streaks, daily aggregates and score projections.
- Implement server-authoritative join/leave participant-count transitions with idempotency.
- Enforce participant ownership for private reads.
- Test opt-in/opt-out, account deletion and access boundaries.
- Review existing participant docs; do not silently promote historical client-controlled values.

### GIT.24 — Leaderboard policy and projection (conditional)

- Only proceed if product owner approves a clearly disclosed self-reported leaderboard.
- Keep rankings disabled by default until consent and privacy UX exist.
- Project scores from accepted event ledger only; preserve evidence class.
- Never include prayer, fasting or Quran activity as objectively verified.
- If self-reported competition is not approved, retain private progress/badges and keep public rankings disabled.
- Purge legacy untrusted leaderboard entries only after backup and explicit migration approval.

## 6. Workstream D — Prayer methodology, privacy and product integrity

### GIT.25 — Source and licensing closure

- Resolve legal rights for BIK annual Takvim and NamazVakti data before redistribution.
- Confirm authoritative methodology for Fajr/Isha, Asr, Imsak, Temkin and regional offsets.
- Document source provenance and methodology per supported region.
- Keep Adhan/MWL and other computed methods accurately labeled.
- No source data bundled or called official without written clearance.
- Keep regional profile changes confirmation-based; no silent prayer-setting changes.

### GIT.26 — Prayer transparency and regional validation

- Reconcile existing Imsak 10/20-minute discrepancy and Temkin/city-offset policy through documented authority.
- Validate Kosovo, Albania, North Macedonia, Montenegro, Presheva and diaspora profiles.
- Test Albanian/English, TalkBack, reduced motion, location denial and timezone travel.
- Device-verify only against approved authoritative references.
- Prayer Engine, Qibla, Compass and Location remain protected unless a separately approved, tested change is essential.

## 7. Workstream E — Release readiness

### GIT.27 — Android quality and accessibility gate

- Full unit/instrumentation test matrix and regression suite.
- Release build and dependency/license inventory.
- Pixel 8a physical-device validation.
- Accessibility, localization, reduced motion, offline/poor-network and process-death tests.
- Crash-free startup, navigation and core prayer/Quran/Qibla flows.

### GIT.28 — Privacy, legal and operational readiness

- Privacy policy and data inventory match actual Firebase/analytics behavior.
- Account deletion, retention and user consent flows validated.
- Firebase security rules and IAM least privilege reviewed.
- Backup/restore, monitoring, incident response and rollback runbooks.
- No ads/tracking introduced; privacy-first product constraints preserved.

### GIT.29 — Google Play release readiness

- Resolve Play Console closed-testing requirements and tester retention.
- Verify store listing, target API, Data Safety, content rating and app access.
- Verify package identity and signing configuration in authorized Play Console.
- Test internal/closed release and staged rollout.
- Final release candidate review; explicit user approval required before production rollout.

## 8. Cross-cutting acceptance gates

A phase is COMPLETE only when:
1. Scope and non-goals are explicit.
2. Code changes are committed on a dedicated branch.
3. Relevant unit, integration and emulator tests pass on the exact head SHA.
4. Android lint/build and Functions build/tests pass where applicable.
5. Security/privacy regressions are tested.
6. Report records files changed, test commands/results, limitations and rollback considerations.
7. PR diff is reviewed and remains open until explicit merge authorization.

A workflow success is evidence for that exact commit only. It is not production readiness.

## 9. Non-negotiable boundaries

- No merge to `main` without explicit authorization.
- No Firebase production deploy, production migration, or destructive cleanup without explicit approval.
- No Play Console, signing key or payment-profile actions without explicit approval.
- No BIK/NamazVakti data redistribution without licensing clearance.
- No client-supplied score/aggregate trusted as authoritative.
- No claim that App Check or server ingestion proves worship occurred.
- No silent changes to prayer methodology or user preferences.
- Do not weaken offline prayer, Quran, Qibla or Dhikr functionality to enforce optional community features.

## 10. Recommended execution order

1. Finish exact-commit CI/review of PR #7 and PR #8.
2. Review PR #3/#5/#6 dependency chain; prepare counter migration runbook.
3. Resolve GIT.11 advisory inventory with targeted updates (GIT.16).
4. Resolve Firebase app identity/configuration and billing blockers (GIT.18–19).
5. Approve timezone and self-report policy (GIT.20).
6. Implement Dhikr ingestion and Android queue (GIT.21–22).
7. Lock down participant data and privacy lifecycle (GIT.23).
8. Decide whether public self-reported leaderboard is appropriate (GIT.24).
9. Close prayer source/licensing/methodology gates (GIT.25–26).
10. Execute release quality, privacy and Play readiness (GIT.27–29).

This is a dependency-aware plan, not a promise that every phase can be completed without product-owner, legal, Firebase or Play Console input. Blocked work must remain visibly BLOCKED rather than be simulated or bypassed.
