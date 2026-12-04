# GIT.09 — Merge Authorization Decision

**Project:** Takvimi për Shqiptarët  
**Repository:** `SokolSaitiAlb/takvimi-per-shqiptaret`  
**Decision date:** 2026-12-04  
**Authority:** Explicit user authorization required for any merge into `main`.

## Decision

**NO MERGE AUTHORIZATION GRANTED.**

This document prepares the merge decision only. It does not execute, request, or imply permission to merge any pull request.

## Pull request disposition

| PR | Purpose | Current state | Decision |
|---|---|---|---|
| #1 | Integrate Android and Firebase project | OPEN, head `integrate-android`, base `main` | **BLOCK — do not merge** |
| #2 | GIT.07 billing / CI / RTDN remediation | OPEN, DRAFT, head `agent/git-07-verification`, base `integrate-android` | **Keep draft — do not merge** |
| #3 | GIT.10 server-authoritative community counters | OPEN, DRAFT, head `agent/git-10-firestore-counters`, base `integrate-android` | **Keep draft — do not merge** |

## Evidence considered

1. GIT.08 final review returned **REQUEST CHANGES** for PR #1.
2. PR #1 still contains the old client-side billing verifier and original RTDN handling because PR #2 has not been merged.
3. Android application ID `com.aistudio.takvimi.kwtp` conflicts with the backend Google Play package identity `com.albkestrel.takvimi_per_shqiptaret`.
4. Firebase Android runtime project configuration remains unconfirmed.
5. Firestore community leaderboard contribution scores remain client-writable and lack an authoritative source.
6. Dependency installation reported 13 npm advisories (12 moderate, 1 high); exact advisory mapping and remediation are pending.
7. Release bundle task success does not verify the authorized Play upload-key signature or Play Console upload continuity.
8. PR #3 is still undergoing CI and has not completed independent rules/emulator verification.

## Conditions before a future merge decision

- Complete and review PR #2 remediation; verify the final commit and CI.
- Complete and review PR #3 remediation; verify the final commit and CI.
- Add Firestore Rules Emulator tests for client counter forgery, valid like/comment actions, author-only reflection updates, and leaderboard write boundaries.
- Resolve the canonical Play application ID with evidence from the Play Console listing.
- Confirm the intended Firebase project and Android app registration; verify callable invocation and Firestore access in a non-production environment.
- Capture and triage the exact npm dependency advisories; update only with compatibility-tested changes.
- Verify authorized signing configuration and bundle signature without exposing signing credentials.
- Re-run final verification on the exact commits proposed for integration.
- Obtain a separate, explicit user instruction naming the PR and merge target.

## Protected state

- `main` remains unchanged.
- `integrate-android` remains unchanged by this authorization decision.
- PR #1 remains open and unmerged.
- PR #2 and PR #3 remain draft and unmerged.
- No release deployment or Play Console upload was performed.

## Final outcome

**MERGE DECISION: BLOCKED / NOT AUTHORIZED.**

A successful CI run on an isolated branch is not permission to merge. Only the user can authorize the next merge step after the listed blockers are resolved.
