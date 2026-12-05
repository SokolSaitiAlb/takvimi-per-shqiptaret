# GIT.10 — Community Counter Integrity Remediation

**Project:** Takvimi për Shqiptarët  
**Repository:** `SokolSaitiAlb/takvimi-per-shqiptaret`  
**Working branch:** `agent/git-10-firestore-counters`  
**Pull request:** #3 — DRAFT  
**Base:** `integrate-android`  
**Report date:** 2026-12-04  
**Candidate head at report creation:** `63e7ec7e406850902921705a1b221c6fcf3144f5`

## Objective

Prevent authenticated clients from forging aggregate community engagement counters. Likes and comments are the source-of-truth documents; aggregate counters are maintained only by trusted Firebase Admin SDK triggers.

## Implemented changes

### Firebase Functions

File: `functions/src/communityCounters.ts`

- Added transaction-backed event ledger to deduplicate Firestore trigger retries.
- Added per-engagement state keyed by SHA-256 of the source document path.
- Added timestamp-ordered state reconciliation to avoid older create/delete events reversing newer state when Firestore delivers triggers out of order.
- Rejects invalid IDs, event keys, fields, states, timestamps, and corrupted counter values.
- Uses Firestore transactions to atomically update event ledger, per-engagement state, and post aggregate.

File: `functions/src/index.ts`

- Added create/delete triggers for `communityPosts/{postId}/likes/{userId}`.
- Added create/delete triggers for `communityPosts/{postId}/comments/{commentId}`.
- Only published comments affect public `commentCount`.
- Uses event IDs and event timestamps from Firestore trigger context.

### Firestore Security Rules

File: `firestore.rules`

- Post authors can update only `userReflection` (maximum 2,000 characters).
- Clients cannot update `likeCount` or `commentCount`.
- Like and comment writes require a published parent post.
- Clients cannot read/write the server-side `communityCounterEvents` or `communityCounterState` collections.

### Android repository

File: `app/src/main/java/com/example/data/repository/community/FirebaseCommunityRepositoryImpl.kt`

- Removed client-side aggregate counter writes.
- Like toggles now create/delete only the user's like document, using a Firestore transaction.
- Comment create/delete no longer directly mutate `commentCount`.
- Write operations fail closed when Firestore is unavailable.
- Error paths no longer report false success for the modified operations.

### Tests

File: `functions/src/__tests__/communityCounters.spec.ts`

New coverage includes:
- Duplicate event idempotency.
- Create then delete reconciliation.
- Older create delivered after a newer delete.
- Negative counter boundary.
- Independent like/comment counters.
- Missing post behavior.
- Invalid IDs, event keys, deltas, and corrupted stored values.

## CI evidence

- Run `47396860436` on head `1699e7ae2b1d29033e3ee1dd968d1829d953739e`: Firebase Functions build and tests passed; **211 tests passed**. This run predates the final timestamp precision-only commit.
- Run `47397076461` on head `63e7ec7e406850902921705a1b221c6fcf3144f5`: Firebase Functions build and tests passed; Android lint/build job was still running at report creation.
- An earlier run on head `0f7af59a653c72be125d0efd642adfa314884453` failed because it started before the `applyStateEvent` implementation commit was present. That failure is superseded by the later successful Functions build/test run.
- Another earlier Android attempt could not resolve the published Kotlin Compose Gradle plugin `2.2.10`; the version is published by the Kotlin team. No dependency version was changed based on a single resolution failure. Android CI is being rechecked on the latest candidate.

Do not attribute CI results from one head SHA to a different commit.

## Important rollout limitations

1. **Existing engagement migration is not implemented.** Existing like/comment documents and aggregate counters predate the new per-engagement state collection. A controlled backfill/reconciliation is required before production rollout so future deletion events for legacy documents have a corresponding state record.
2. **No Firestore Rules Emulator suite is configured yet.** Security rule changes require emulator tests for client counter forgery, own-like create/delete, published-parent checks, author-only reflection edits, and event/state collection denial.
3. **Leaderboard contribution scores remain client-writable.** This is a separate security remediation and remains open.
4. **Moderation workflow:** pending comments are excluded from the aggregate. If a future moderation flow changes a comment from PENDING to PUBLISHED, an explicit state-transition trigger will be required.
5. **No production Firebase deployment was performed.** Cloud Functions were compiled and unit-tested only.

## PR / branch governance

- PR #3 is OPEN and DRAFT.
- No merge to `integrate-android` or `main` was performed.
- PR #1 remains open and unmerged.
- PR #2 remains open, draft, and unmerged.
- No production deployment, Firebase configuration change, Play Console upload, or signing operation was performed.
- Prayer Engine, Qibla, Compass, and Location code were not modified.

## Current outcome

**GIT.10 IMPLEMENTATION: IN PROGRESS — FUNCTIONS BUILD/TEST PASS; ANDROID CI PENDING.**

Do not merge PR #3. Before release, complete Android CI, design and test the existing-data backfill, add Firestore Rules Emulator coverage, and remediate the client-writable leaderboard scores.
