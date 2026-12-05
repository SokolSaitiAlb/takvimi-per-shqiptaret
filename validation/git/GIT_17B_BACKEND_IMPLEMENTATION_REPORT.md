# GIT.17B — Backend Implementation and Validation Report

**Project:** Takvimi për Shqiptarët
**Repository:** `SokolSaitiAlb/takvimi-per-shqiptaret`
**Branch:** `agent/git-17b-backend`
**Implementation commit:** `d3b60ffa24d9a753753e3cc1b906f5db63a520d3`
**Base:** `origin/agent/git-15-activity-event-architecture` (`a84186755ec76cd94af14bd28c678c92411a9b97`)
**Date:** 2026-12-05
**Scope:** Backend only (Functions + Firestore Rules tests). No PR merge, no deployment, no production data write.

---

## STATUS

**BACKEND IMPLEMENTED AND LOCALLY VALIDATED — NOT MERGED, NOT DEPLOYED.**
This report does **not** claim global GIT.17B completion; it covers the backend defects D1/D2, the PR #6 stale-state backfill reconciliation, and the missing PR #5 Firestore Rules emulator coverage.

---

## IMPLEMENTED

### 1. PR #6 — community counter backfill stale-state reconciliation

`functions/scripts/backfillCommunityCounters.js` was reworked so reconciliation is derived from authoritative engagement documents, not from previously stored counters.

- Stale `communityCounterState/{sha256(path)}` documents whose source like/comment no longer exists are rewritten as `isPresent: false` tombstones. They are never deleted.
- Delete-then-recreate with the same engagement ID is represented as `isPresent: true` with the recreated source timestamp.
- `eventTimestamp` is always `max(existing eventTimestamp, authoritative source timestamp)`; a newer trigger-produced value is never downgraded.
- Tombstones use `max(existing eventTimestamp, runTimestamp)`, so a delayed duplicate create trigger cannot re-increment a deleted engagement.
- Present-state writes are skipped when the document already matches, making repeated apply runs idempotent and leaving `counterUpdatedAt` untouched when post counters already match.
- Post aggregates (`likeCount`, `commentCount`) are recomputed and written only when they differ.
- Source traversal paginates posts, likes, and comments by document ID; state reconciliation also paginates the state collection.
- Writes are committed in batches capped at `DEFAULT_MAX_BATCH_WRITES = 400`; any requested `maxBatchWrites` is clamped to Firestore's hard limit of 500.
- Dry-run remains the default and performs zero writes. Apply requires `--apply` plus `--confirm-maintenance-window=<exact-active-project-id>`. An optional `--project` must match the active project; a maintenance-window flag in dry-run is rejected.
- The active project is resolved only from Admin SDK configuration / standard Firebase project environment variables; the script fails closed when it cannot identify one.
- State documents now carry `engagementPath` (the source document path) in addition to the SHA-256 key, matching the live trigger schema and making operator inspection possible without recomputing hashes.
- Only `PUBLISHED` comments are counted; `PENDING` comments are reported and excluded; `REJECTED` comments are ignored. Existing state for pending comments is tombstoned.
- The header and report document the operational coordination assumption: apply mode must run while client engagement writes and the like/comment triggers are paused.

### 2. D1 — RFC 3339 fractional seconds (`functions/src/googlePlayService.ts`)

`parseRfc3339ToMillis` previously used `Math.round(Number("0." + frac) * 1000)`. For fractions such as `.9999`, rounding produced `1000ms`, carried into the next second, and then failed the calendar round-trip check, rejecting a valid timestamp.

The parser now truncates the fraction to millisecond precision (`Number((frac + "000").slice(0, 3))`), preserving calendar fields and accepting arbitrary fractional-second precision.

### 3. D2 — error classification ordering (`functions/src/googlePlayService.ts`)

`classifyError` checked the broad `/invalid|bad request|malformed/` rule before the specific `/empty response|missing|invalid response/` rule, so `"invalid response"` was classified as `INVALID_REQUEST`. The specific `INVALID_RESPONSE` check now runs first. `INVALID_REQUEST`, `RATE_LIMITED`, `API_UNAVAILABLE`, and `UNKNOWN_FAILURE` behavior is otherwise unchanged.

### 4. Trigger schema and duplicate-create coverage (`functions/src/communityCounters.ts`)

`CommunityCounterService` now persists `engagementPath` alongside the hashed state document. A regression test covers two create deliveries for the same engagement arriving under different event IDs.

### 5. PR #5 — missing Firestore Rules emulator coverage (`firestore-tests/rules.spec.js`)

Added 12 regression tests (suite now 23 tests) covering:

- unauthenticated engagement and post writes;
- forged counters, authors, and report counts on post creation;
- invalid post type/status, oversized reflection, and missing canonical reference;
- author attempts to change moderation status, authorship, report counts, or counters;
- author-only post deletion and cross-user like/comment deletion rejection;
- unpublished-post read protection;
- invalid like payloads and immutable like updates;
- forged/invalid comment status, oversized comments, and comment edits;
- system-managed collections (events, milestones, billing registry, purchase token registry);
- moderation-report creation restrictions;
- supporter entitlement forgery;
- public leaderboard reads with server-only writes.

A missing-reference fixture was corrected so the document genuinely omits `canonicalReferenceId` rather than serializing `undefined`.

### 6. CI

`.github/workflows/android.yml` now runs the backfill suite after the Functions tests:

```yaml
- name: Run community counter backfill tests
  run: npm run test:backfill
  working-directory: functions
```

The existing ephemeral Android debug-keystore generation, Functions build/test steps, and Firestore Rules emulator job are preserved. `functions/package.json` adds `test:backfill`; `backfill:community-counters` is retained.

### 7. Repository hygiene

`.gitignore` now excludes generated `firestore-tests/node_modules/` and emulator debug logs so generated artifacts are not committed.

---

## VALIDATION

Toolchain used (portable, not system-installed):

- Node.js `v20.18.1`
- Temurin OpenJDK `21.0.13.1+2`
- `firebase-tools` `14.27.0`

All commands were run in `C:\Users\AlbKe\orca\takvimi-per-shqiptaret-git17b`. `node` and `java` were prepended to `PATH` from the portable toolchain.

| # | Command | Working directory | Result | Exit |
|---|---------|-------------------|--------|------|
| 1 | `node --check scripts/backfillCommunityCounters.js` | `functions` | syntax OK | 0 |
| 2 | `npm run build` | `functions` | TypeScript build OK | 0 |
| 3 | `npm test` | `functions` | **219 passing, 0 failing** | 0 |
| 4 | `npm run test:backfill` | `functions` | **15 passing, 0 failing** | 0 |
| 5 | `npx firebase emulators:exec --config ../firebase.json --only firestore --project demo-takvimi-firestore-rules "npm test"` | `firestore-tests` | **23 passing, 0 failing** | 0 |

Baseline before these changes was **214 passing** in `functions`. The five additional passing tests are four new RFC 3339 precision/truncation cases (the defect-documenting test was replaced with passing expectations) and one duplicate-create trigger case. The D2 change corrects an existing assertion within the same test count.

### Backfill behavior coverage (15 tests)

1. Dry-run is the default and performs no writes.
2. Apply requires an exact project confirmation and fails before touching Firestore.
3. A maintenance-window confirmation is rejected in dry-run.
4. Stale state for a deleted engagement becomes absent and the aggregate is recomputed.
5. A tombstone timestamp is never moved backwards.
6. Delete-then-recreate with the same ID is represented as present and counted once.
7. Backfilled state remains authoritative for stale/duplicate trigger events.
8. Repeated reconciliation produces no writes.
9. A newer trigger timestamp is not downgraded.
10. Equal post counters and `counterUpdatedAt` are not rewritten.
11. Only published comments are counted; pending state is tombstoned; rejected comments are ignored.
12. Pagination visits every engagement without skipping or duplicating.
13. Batches never exceed the configured limit.
14. A requested batch size is clamped to the Firestore hard limit of 500.
15. State document IDs match the live trigger service's SHA-256 key.

### Notes on the emulator run

The first clean emulator run passed `23 passing` with exit 0. Subsequent retries hit local Windows port-in-use / `TIME_WAIT` contention from leftover emulator processes; after terminating the stray processes, the final run again reported `23 passing` and `Script exited successfully (code 0)`. No rules test failed in any run.

---

## GIT-STATE

- Worktree: `C:\Users\AlbKe\orca\takvimi-per-shqiptaret-git17b`
- Branch: `agent/git-17b-backend`
- Base: `origin/agent/git-15-activity-event-architecture` (`a841867`)
- Locally merged:
  - `origin/agent/git-10-firestore-counters` (`41f47c6`) — merge `85e2969`
  - `origin/agent/git-12-community-counter-backfill` (`be9ed79`) — merge `b4d7747`
- Implementation commit: `d3b60ffa24d9a753753e3cc1b906f5db63a520d3`
- This report is committed separately after the implementation commit.
- The original clone remains on `main`; `main` and `integrate-android` were not changed.
- No commit was pushed and no pull request was created/merged by this work.

The merge was necessary because PR #5/#7/#8 branched from an older base (`63e7ec7`) and do not contain later `git-10` commits `1771628` (moderation trigger) and `41f47c6`. A forward-merge of `git-10` into those PR branches is still required before any of them can be merged independently.

---

## BLOCKERS

1. **Global GIT.17B is not complete.** Android/Kotlin, UI, product acceptance, and PR review are outside this backend report and were not validated here.
2. **PR chain still requires forward merges.** PR #5, #7, and #8 do not contain the later `git-10` comment-moderation trigger commits. The local `agent/git-17b-backend` branch merged them to validate, but the upstream PR branches must be updated or merged in the correct order.
3. **No lint script exists** in `functions`. Validation used `node --check`, `tsc` (`npm run build`), and the test suites; no ESLint/Prettier run is claimed.
4. **Local emulator port contention.** Repeated runs can leave the Firestore emulator port/processes behind on Windows. This affects the local validation loop only, not the suite result.
5. **Backfill has not been run against a live or emulator Firestore database with production-shaped data.** Correctness is covered by the in-memory regression suite; operator controls (pause triggers, export/backup, project confirmation) remain prerequisites for any real apply run.
6. **No PR merge, push, or deployment was performed**, so CI has not yet run on the pushed commit.

---

## PRODUCTION-SAFETY

- No Firebase Functions deployment.
- No Firestore Rules deployment.
- No production backfill or migration execution.
- No production Firestore read or write.
- No PR merge.
- `main` and `integrate-android` were not modified.
- Tests were not skipped and rules were not disabled.
- No Prayer, Qibla, Compass, or Location code was changed.
- Backfill remains dry-run by default and apply mode remains gated by an exact project confirmation.
- GIT.18 was not started.

---

## NEXT-ACTION

1. Review and push `agent/git-17b-backend` (`90b934d` plus this report commit).
2. Open a backend PR targeting the correct integration branch and let CI run the Functions, backfill, and Firestore Rules jobs.
3. Forward-merge `git-10-firestore-counters` (`41f47c6`) into PR #5/#7/#8 so they contain the moderation trigger and counter-state schema.
4. After CI is green on the pushed SHA, coordinate the production maintenance window and run the backfill dry-run against a non-production project with production-shaped data.
5. Treat global GIT.17B sign-off as a separate step that includes Android/UI validation and PR review.

**Outcome:** backend defects D1/D2 fixed with passing regressions; PR #6 stale-state reconciliation implemented and covered by 15 passing tests; PR #5 rules coverage expanded to 23 passing emulator tests. Not merged, not deployed, not production-verified.
