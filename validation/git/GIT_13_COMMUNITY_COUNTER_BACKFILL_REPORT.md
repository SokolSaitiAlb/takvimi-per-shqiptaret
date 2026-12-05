# GIT.13 — Community Counter Backfill Utility

**Project:** Takvimi për Shqiptarët  
**Repository:** `SokolSaitiAlb/takvimi-per-shqiptaret`  
**Branch:** `agent/git-12-community-counter-backfill` (branch label retained; phase number corrected to avoid collision with PR #5)  
**Base:** `agent/git-10-firestore-counters`  
**Pull request:** pending  
**Date:** 2026-12-04

## Objective

Provide a controlled, repeatable reconciliation utility for the pre-existing Firestore community engagement documents before the GIT.10 state-based counter triggers are enabled in production.

## Implemented

- Added `functions/scripts/backfillCommunityCounters.js`.
- Added the npm script `backfill:community-counters`.
- Added CI syntax validation with `node --check` for the migration utility.
- Added CI-only ephemeral debug keystore generation; no signing key is committed or reused for release signing.
- Default execution is **DRY RUN** and performs no writes.
- Apply mode requires both `--apply` and an exact active project confirmation:
  `--confirm-maintenance-window=<project-id>`.
- Resolves the Firebase project from Admin SDK configuration / standard project environment variables and fails closed when it cannot identify the project.
- Paginates posts, likes, and comments; avoids loading all engagement documents into memory.
- Seeds state IDs using the exact SHA-256 document-path key used by `CommunityCounterService`.
- Uses Firestore document update/create timestamps as source event timestamps, preserving ordering against trigger events.
- Counts all existing likes and only comments whose moderation status is `PUBLISHED`; pending comments are reported but excluded.
- Reconciles each post's aggregate counters from source documents.
- Uses batches capped below Firestore's 500-write maximum.
- Re-running is designed to be idempotent: state documents are merged and counters are recomputed from source collections.

## Mandatory operational constraints

1. Run only in a controlled maintenance window.
2. Pause client writes that create/delete likes and comments.
3. Pause/disable the corresponding create/delete triggers for the duration of the backfill, or otherwise guarantee they cannot race with the migration.
4. Run the dry-run first and retain its summary.
5. Confirm the exact Firebase project ID before apply mode.
6. Back up/export Firestore before applying.
7. Run apply mode once; verify scanned counts against post aggregates and source collection counts.
8. Re-enable triggers and client writes only after verification.

This utility does **not** pause services, export backups, deploy functions, or alter Firebase project configuration. It must not be run against production until the operator has completed the controls above.

## Verification status

- Static implementation added.
- Not executed against a live or emulator Firestore database.
- No production data read or write performed.
- No Firebase deployment performed.
- Automated emulator coverage for Firestore Security Rules remains a separate outstanding phase.
- The Android CI Kotlin Compose plugin resolution issue is tracked separately and must be green on the exact candidate commit before merge.

## Governance

- PR #1 remains blocked/open.
- PR #2 remains draft/open.
- PR #3 remains draft/open.
- PR #4 remains draft/open.
- This branch is stacked on PR #3 and must not be merged independently.
- No merge, production deployment, Play Console action, or signing operation was performed.

## Outcome

**GIT.13 IMPLEMENTATION: UTILITY ADDED; NOT PRODUCTION-VERIFIED.**  
The tool is safe-by-default, but its apply path remains operationally gated and requires emulator/integration validation before use.

## Addendum — GIT.17B correction (2026-12-05)

Superseding detail: the initial utility did not reconcile stale or tombstoned
`communityCounterState` documents, and it did not provide executable coverage for its reconciliation
contract. GIT.17B corrected this in commit `d3b60ffa24d9a753753e3cc1b906f5db63a520d3`:

- Deleted engagements are now tombstoned (`isPresent: false`), never left present and not deleted.
- Deleted-then-recreated engagements are restored to present with the newer source timestamp.
- `eventTimestamp` is preserved with `max(existing, source)` semantics so newer trigger state is not
  downgraded; tombstones use `max(existing, runTimestamp)`.
- Repeated apply runs are idempotent and avoid rewriting unchanged post counters or
  `counterUpdatedAt`.
- Dry-run remains write-free; apply still requires the exact project confirmation.
- Pagination and the Firestore 500-write batch ceiling are preserved.
- `functions/test/backfillCommunityCounters.spec.js` covers 15 reconciliation behaviors.
- Trigger-schema parity is maintained by writing `engagementPath` into state documents.

Validation on the `agent/git-17b-backend` branch: `npm run build` exit 0, `npm test` **219 passing**,
`npm run test:backfill` **15 passing**, and the Firestore Rules emulator suite **23 passing**. No
production backfill, migration, or deployment was performed. See
`validation/git/GIT_17B_BACKEND_IMPLEMENTATION_REPORT.md`.
