# GIT.40 — Repository Consolidation & Production Documentation Alignment

Audit date: 2026-12-15
Repository: https://github.com/SokolSaitiAlb/takvimi-per-shqiptaret

## Scope and evidence

This report records the GitHub PR inventory and the state of PR #41 at the time of this audit. PR states were read from the GitHub Pull Requests API with `state=all`; CI status was read from the workflow runs associated with the exact head SHA. The inventory is a point-in-time snapshot and may change after this date.

The report intentionally does not assign branch deletion, archive, keep, rebase, or consolidation classifications. Such decisions require branch-level content comparison and owner approval; the previous report contained classifications and behind-count claims that were not adequately substantiated.

## Repository baseline

- Default branch: `main`.
- Audited `main` HEAD: `9986e973ab7193c0bfc92664101af291d3360d4b`.
- Pull requests returned by the all-states API: 41.
- Open PRs: 24.
- Closed PRs: 17, of which 15 are merged and 2 are closed without merge.
- Branch protection: NOT VERIFIED. No assumption about protection settings is made.

## Pull request inventory (snapshot 2026-12-15)

### Open — Draft

| PR | Branch |
|---:|---|
| #2 | `agent/git-07-verification` |
| #3 | `agent/git-10-firestore-counters` |
| #4 | `agent/git-11-dependency-security` |
| #5 | `agent/git-12-firestore-rules-emulator` |
| #6 | `agent/git-12-community-counter-backfill` |
| #7 | `agent/git-13-leaderboard-authority` |
| #8 | `agent/git-15-activity-event-architecture` |
| #9 | `agent/git-17b-backend` |
| #12 | `diagnostic/git-35-robolectric-stacktrace` |
| #13 | `fix/release-signing-fail-closed` |
| #19 | `fix/privacy-policy-local-first-dec-2026` |
| #20 | `fix/backup-restore-json-roundtrip` |
| #21 | `feat/qibla-distance-to-kaaba` |
| #22 | `feat/quran-study-plan-progress` |
| #24 | `feat/place-data-reporting` |
| #25 | `feat/prayer-quick-settings-tile` |
| #26 | `feat/android-app-shortcuts` |
| #27 | `feat/accessibility-adaptive-tablet` |
| #28 | `feat/halal-overpass-discovery` |
| #29 | `feat/android-auto-quran-media-library` |
| #35 | `feat/quran-learning-foundation` |

### Open — Ready for review (not draft)

| PR | Branch |
|---:|---|
| #11 | `governance/github-hardening` |
| #37 | `fix/privacy-policy-local-first-alignment` |
| #41 | `docs/production-readiness-main-alignment` |

### Closed

- Merged: #1, #10, #14, #15, #16, #17, #18, #30, #31, #33, #34, #36, #38, #39, #40.
- Closed without merge: #23, #32.

These states are a snapshot, not a recommendation to merge, close, delete, or otherwise modify any PR or branch.

## PR #41 — verified state before this correction

- URL: https://github.com/SokolSaitiAlb/takvimi-per-shqiptaret/pull/41
- State: OPEN.
- Draft: false (ready for review).
- Merged: false.
- Base branch: `main`.
- Head branch: `docs/production-readiness-main-alignment`.
- Head SHA before this correction: `b0cccb6d84747726c1b40f12dc066ef6e8111ebf`.
- Base SHA: `9986e973ab7193c0bfc92664101af291d3360d4b`.
- Compare result before this correction: 1 commit ahead, 0 behind; 2 files in the PR diff (`PRODUCTION_README.md`, this report).
- Android CI for the pre-correction head: run #254, run ID `49657699724`, completed with conclusion `success`.
- CI run URL: https://github.com/SokolSaitiAlb/takvimi-per-shqiptaret/actions/runs/49657699724.

The earlier `aa4cdbe` short SHA and “CI: not run” statement were incorrect for the current PR head and have been removed.

## Production documentation alignment

`PRODUCTION_README.md` was updated on this branch to describe the observed `main` state. Its values must be interpreted against the audited main SHA recorded in that file, not as a claim that this documentation branch is itself production-ready.

Verified values recorded there include:
- Gradle application ID: `com.aistudio.takvimi.kwtp`.
- Namespace: `com.example`.
- Version name/code: `1.0` / `1`.
- minSdk / targetSdk: `26` / `36`.
- Room schema version: `20`.
- Manifest `allowBackup`: `true`; backup XML files were described as templates with concrete exclusions commented out.
- QUL licensing: UNCONFIRMED — NOT CLEARED FOR REDISTRIBUTION.
- Signed production AAB: NOT verified.

The intended Play package ID discrepancy remains documented and unchanged. No application source, Quran asset, signing secret, Firebase resource, or production configuration is changed by this documentation correction.

## Prior claims withdrawn

The following statements from the previous report are withdrawn because they were incorrect, stale, or not sufficiently verified:
- PR #35 described as “DRAFT→READY”; current verified state is OPEN/DRAFT.
- A blanket “10–14 commits behind main” claim for a set of PRs.
- The `13+` closed/merged PR count.
- Branch keep/delete/obsolete classifications and rebase/consolidation sequencing presented as verified conclusions.
- The short commit SHA `aa4cdbe` as the current PR head.
- “CI: not run” for the previous PR head.

No branch-level disposition is made in this corrected report.

## Validation and governance

- This is a documentation-only correction.
- No application source code or Quran assets are changed.
- No branch is deleted, rebased, force-pushed, or merged.
- No PR is merged or closed.
- PR #35 remains OPEN/DRAFT and is not modified.
- PR #41 must remain OPEN; merge requires separate explicit owner authorization.
- No GitHub Release or production deployment is created.
- The CI result for the corrected commit must be recorded only after the workflow completes. The pre-correction CI result above is not a substitute for that run.
