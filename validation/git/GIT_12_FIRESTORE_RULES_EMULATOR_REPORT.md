# GIT.12 — Firestore Rules Emulator Regression Suite

**Project:** Takvimi për Shqiptarët  
**Branch:** `agent/git-12-firestore-rules-emulator`  
**Base:** GIT.10 candidate `63e7ec7e406850902921705a1b221c6fcf3144f5`  
**Status:** IMPLEMENTATION COMMITTED — CI VERIFICATION PENDING  
**Date:** 2026-12-04

## Objective

Add executable Firestore Security Rules tests for the community counter trust boundary introduced in GIT.10. Tests run against the Firebase Firestore Emulator with the actual repository `firestore.rules`; no production Firebase project is used.

## Implemented

- Added isolated `firestore-tests/` package with Firebase Rules Unit Testing, Firebase client SDK, Firebase CLI and Mocha.
- Added regression coverage for:
  - Author-only `userReflection` edits.
  - Rejection of client `likeCount` and `commentCount` changes.
  - Rejection of non-author reflection edits.
  - Own-like create/delete and cross-UID spoof rejection.
  - Like rejection when the parent post is not published.
  - Comment parent moderation and author binding.
  - Client read/write denial for `communityCounterEvents`.
  - Client read/write denial for `communityCounterState`.
- Added Firestore Emulator configuration on localhost port 8080; this is local/test configuration only.
- Added a dedicated GitHub Actions job that installs the isolated test dependencies, starts the emulator, and executes the rules suite.

## Explicit non-goals

- No Firestore rules deployment.
- No production data migration or backfill.
- No change to leaderboard score authorization.
- No modification to Prayer Engine, Qibla, Compass, or Location.
- No merge to `integrate-android` or `main`.

## Known remaining security gaps

1. Leaderboard `contributionScore` remains client-writable under bounded rules and needs a separate server-authoritative remediation.
2. Existing likes/comments require a designed and verified state backfill before the GIT.10 counter triggers are enabled in production.
3. Comment moderation transitions from PENDING to PUBLISHED need an explicit trigger if that workflow is introduced.
4. CI must pass on the exact branch head before this phase is marked verified.

## Verification

- CI status at report creation: pending.
- No claim of emulator test success is made until GitHub Actions reports a successful rules job.
