# GIT.14 — Leaderboard Authority Remediation

**Project:** Takvimi për Shqiptarët  
**Repository:** `SokolSaitiAlb/takvimi-per-shqiptaret`  
**Branch:** `agent/git-13-leaderboard-authority` (legacy branch slug; phase identifier is GIT.14)  
**Base:** `agent/git-12-firestore-rules-emulator`  
**Pull request:** pending  
**Date:** 2026-12-04

## 1. Finding

The existing Android leaderboard score was calculated from local Room statistics (prayers, dhikr sessions, fasting logs, Quran reading, quizzes, and challenge participation) and uploaded directly by the client. Those local records are not server-verifiable evidence. Existing Firestore rules only constrained score bounds and growth rate; a modified client could still submit fabricated scores.

A trusted backend cannot reconstruct these local metrics from the current data model. The implementation therefore does not pretend that moving the same client-supplied score into a callable function would make it authoritative.

## 2. Implemented security boundary

### Firestore rules
- Public ranking reads remain enabled.
- All client writes to `communityLeaderboards/{boardKey}/rankings/{userId}` are denied.
- Admin SDK Cloud Functions are the only permitted write authority.

### Android
- Removed direct client writes to leaderboard ranking documents.
- `syncMyContribution()` is deliberately a no-op until server-verifiable activity events exist.
- Opt-in records user consent only; it does not publish local scores.
- Opt-out invokes `removeMyLeaderboardEntries` through Firebase Callable Functions.
- Local `getMyContribution()` remains a local-only personal calculation and must not be represented as a verified public ranking.

### Firebase Functions
- Added `removeUserLeaderboardEntries` service.
- Added authenticated callable `removeMyLeaderboardEntries`.
- The callable removes the current UID from all 15 period/category ranking documents using Admin SDK.
- Unauthenticated requests are rejected.
- Added unit tests for the exact 15 target paths and invalid UID rejection.

### Emulator regression tests
- Client create of own leaderboard entry is denied.
- Client update of existing score is denied.
- Client delete of existing score is denied.

## 3. Legacy data cleanup

Added `functions/scripts/purgeUntrustedLeaderboardEntries.js` and npm command:

`npm run purge:untrusted-leaderboards`

- Default mode is DRY RUN and performs no writes.
- Apply mode requires `--apply`, exact `--confirm-project=<project-id>`, and `--confirm-delete-untrusted-leaderboards`.
- Enumerates all 15 known board paths explicitly. It does not rely on parent collection listing, because Firestore subcollections can exist without a parent document.
- Paginates ranking documents and caps batches below Firestore's 500-write limit.
- No production cleanup has been run.

## 4. Important limitations / next work

This phase closes the client-forgery vulnerability, but it does **not** yet restore public score publishing.

A future phase must define and implement server-verifiable activity events. Candidate sources require separate integrity decisions:
- Dhikr challenge progress currently has client-writable participant and daily progress records.
- Prayer, Quran, fasting, and dhikr totals currently include local Room-only metrics.
- A server-side score cannot treat those client values as verified without a trusted event/attestation model, anti-replay/idempotency controls, and abuse limits.

Until that source model is implemented and tested:
- Public leaderboard rankings remain read-only to clients.
- Opt-in does not publish a score.
- Local contribution calculations remain local-only.
- Legacy ranking documents should be removed using the reviewed migration utility after backup and maintenance approval.

## 5. Verification status

- Implementation committed to isolated branch.
- Firestore Rules Emulator tests added; CI result pending.
- Functions unit tests added; CI result pending.
- Android dependency added for Firebase Callable Functions; Android build result pending.
- Migration utility syntax check added to CI.
- No live Firestore mutation, Firebase deployment, or production data migration performed.

## 6. Governance

- PR #1 remains blocked/open.
- PR #2 remains draft/open.
- PR #3 remains draft/open.
- PR #4 remains draft/open.
- PR #5 remains draft/open.
- PR #6 remains draft/open.
- This phase is stacked on PR #5 and must not be merged independently.
- No merge, production deployment, Play Console action, or signing operation was performed.

## Outcome

**GIT.14 SECURITY LOCKDOWN IMPLEMENTED — PUBLIC SCORE PUBLISHING DISABLED UNTIL A SERVER-VERIFIABLE EVENT MODEL EXISTS.**
