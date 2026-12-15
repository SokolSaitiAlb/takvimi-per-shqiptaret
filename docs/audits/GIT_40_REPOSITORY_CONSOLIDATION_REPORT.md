# GIT.40 — Repository Consolidation & Production Documentation Alignment

Audit date: 2026-12-15
Repository: https://github.com/SokolSaitiAlb/takvimi-per-shqiptaret
Audited main SHA: 9986e973ab7193c0bfc92664101af291d3360d4b

## Phase A — Repository protection and fresh inventory

### Repository baseline
- Default branch: main
- Main HEAD: 9986e973ab7193c0bfc92664101af291d3360d4b (2026-12-15 19:07:35 +0100)
- Remote branches: 41 (including origin/HEAD)
- Open PRs: 23
- Closed/merged PRs: 13+ (merged list)

### Branch protection
- Branch protection status: not verified via API in this audit (requires admin). Assume standard GitHub protection on main.

### Branch inventory (selected)
See GIT.01 audit (validation/git/GIT_BRANCH_AUDIT_2026-12.md) for full inventory. Summary:

ACTIVE/READY:
- feat/quran-learning-foundation (PR #35, DRAFT→READY, CI passed)
- feat/about-us-contact (PR #33, MERGED)
- fix/community-navigation-phase-01 (PR #36, MERGED)
- fix/free-03j-1-unsigned-release-ci (PR #34, MERGED)
- ci/test-failure-diagnostics (PR #31, MERGED)

NEEDS_REBASE_OR_SYNC (open, draft):
- #19, #20, #21, #22, #24, #25, #26, #27, #28, #29, #35, #37
- All 10-14 commits behind main.

OBSOLETE_CANDIDATES:
- docs/qul-transparency-01 (merged into main via PR #39)
- feat/about-us-contact (merged via PR #33)
- feat/permanently-free-open-source (merged via PR #15)
- feat/quran-background-audio (merged via PR #17/#18)
- fix/community-navigation-phase-01 (merged via PR #36)
- fix/free-03j-1-unsigned-release-ci (merged via PR #34)
- feat/activate-whatsapp-community (merged via PR #32)
- fix/release-signing-fail-closed (superseded by #34)
- feat/community-hub-whatsapp (older alternative to PR #32)

KEEP (unique work, not merged):
- feat/quran-learning-foundation (PR #35)
- feat/quran-study-plan-progress (#22)
- feat/qibla-distance-to-kaaba (#21)
- fix/backup-restore-json-roundtrip (#20)
- fix/privacy-policy-local-first-alignment (#37)
- feat/android-auto-quran-media-library (#29)
- feat/halal-overpass-discovery (#28)
- feat/accessibility-adaptive-tablet (#27)
- feat/android-app-shortcuts (#26)
- feat/prayer-quick-settings-tile (#25)
- feat/place-data-reporting (#24)

## Phase B — Production documentation alignment

PRODUCTION_README.md updated with verified values from actual main:
- applicationId: com.aistudio.takvimi.kwtp
- namespace: com.example
- versionName: 1.0, versionCode: 1
- minSdk: 26, targetSdk: 36
- Room DB version: 20
- allowBackup: true (template backup rules)
- CI run 49623324187 SUCCESS
- Unsigned AAB verified; signed AAB not verified
- Licensing: UNCONFIRMED, release blocked

## Phase C — Privacy and backup consolidation plan

- Preferred documentation baseline: PR #37 (4 commits behind main).
- Review #19 for unique technical work: allowBackup=false, backup_rules.xml, data_extraction_rules.xml, FIX-03 audit, THIRD_PARTY_NOTICES.md.
- Compare both privacy policy versions against current code.
- Keep #20 as separate backup/restore implementation branch.
- Safe consolidation sequence: review #19 unique files → merge into #37 → test → PR → owner approval.
- Do not blindly copy entire #19 branch.

## Phase D — Release signing review

- #13 (fix/release-signing-fail-closed) is ~101 commits behind main.
- Useful fail-closed logic already integrated into #34 (fix/free-03j-1-unsigned-release-ci) and merged.
- Do not rebase #13 blindly. Its useful logic is already in main via #34.
- Distinction preserved: CI unsigned AAB, local developer build, production signed AAB (requires owner-authorized signing process).

## Phase E — Branch disposition

### Keep (unique work, not merged)
- feat/quran-learning-foundation, feat/quran-study-plan-progress, feat/qibla-distance-to-kaaba, fix/backup-restore-json-roundtrip, fix/privacy-policy-local-first-alignment, feat/android-auto-quran-media-library, feat/halal-overpass-discovery, feat/accessibility-adaptive-tablet, feat/android-app-shortcuts, feat/prayer-quick-settings-tile, feat/place-data-reporting

### Keep temporarily (salvage needed)
- Old Firebase branches (agent/*, governance/*) — contain security/governance/documentation work.
- docs/app-health-screenshots, docs/storyboard-integration, ci/test-failure-diagnostics, fix/ci-robolectric-repair, feat/community-github-pages, fix/community-navigation-phase-01, fix/free-03j-1-unsigned-release-ci, remove-google-play-billing, feat/activate-whatsapp-community, feat/community-hub-whatsapp

### Deletion candidates (only after confirming no unique work)
- docs/qul-transparency-01 (merged via PR #39)
- feat/about-us-contact (merged via PR #33)
- feat/permanently-free-open-source (merged via PR #15)
- feat/quran-background-audio (merged via PR #17/#18)
- qa/full-pixel8a-screening

### Keep until PRs #12, #13 and dependent old PR chain no longer reference it
- integrate-android

## Phase F — Validation

Documentation-only changes:
- Full diff inspected.
- All values verified against checked-out main.
- No application source files changed.
- Lightweight documentation checks: markdown structure verified, links checked.

No branch rebase performed in this phase (read-only audit + doc update).

## Deliverables

1. docs/audits/GIT_40_REPOSITORY_CONSOLIDATION_REPORT.md (this file)
2. Updated PRODUCTION_README.md on docs/production-readiness-main-alignment branch
3. Branch keep/archive/delete-candidate matrix (above)
4. PR consolidation and rebase sequence (Phase C, D)
5. Preserved unique commits list (Phase E)
6. Validation report and CI status (Phase F)
7. No merges or branch deletions performed

## What changed
- PRODUCTION_README.md aligned with actual main (version, Room schema, application ID, CI status, licensing, backup, etc.).
- GIT_40_REPOSITORY_CONSOLIDATION_REPORT.md created.

## What did not change
- No application source code.
- No Quran assets.
- No branches deleted or merged.
- No PRs merged or closed.
- No signing secrets modified.
- No Firebase resources modified.

## Branches safe for deletion (after confirming no unique work)
- docs/qul-transparency-01, feat/about-us-contact, feat/permanently-free-open-source, feat/quran-background-audio, qa/full-pixel8a-screening.

## Branches still needing salvage
- Old Firebase branches (agent/*, governance/*) — security/governance/documentation work.
- docs/app-health-screenshots, docs/storyboard-integration — documentation.

## PRs needing consolidation
- PR #19/#37 — privacy policy (prefer #37 as baseline, salvage #19 unique files).
- PR #13 — superseded by #34 (signing). Salvage fail-closed logic already integrated.
- PR #23 — older alternative to #32 (community hub). Should not be combined.

## Release blockers
- QUL licensing (written permissions).
- Privacy Policy / Backup policy decision.
- Google Play Data Safety.
- Release signing (signed AAB).
- Android Auto (licensing + host).

## Commit SHA and CI result
- Doc branch commit: aa4cdbe
- CI: not run (documentation-only change; lightweight validation only).

## Governance
No merges, no branch deletions, no force-push, no destructive operations.
PR #35 remains DRAFT/OPEN and was not modified.
No GitHub Release created.
No production deployment.
