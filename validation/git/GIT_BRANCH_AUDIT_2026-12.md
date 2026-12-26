# GIT_BRANCH_AUDIT_2026-12 — Repository Consolidation & Integration Audit

Audit date: 2026-12-13
Repository: https://github.com/SokolSaitiAlb/takvimi-per-shqiptaret
Audited main SHA: a1d40856219e8c10abf2bb3cefd56f4951b25977 (main HEAD at audit)
Audited main commit date: 2026-12-13 16:16:49 +0100

## 1. Executive Summary

- Total remote branches inspected: 40 (excluding origin/HEAD).
- Open PRs: 23. Merged PRs: 13.
- Main is at a1d40856 (post-merge of PR #31, #32, #33, #34, #36, #38, etc.).
- Most feature PRs (#19-#29, #35, #37) remain OPEN and DRAFT; several are already merged into main (#30, #31, #32, #33, #34, #36, #38).
- CI on main: latest run SUCCESS (9m15s, run 49126679698).
- No destructive changes performed; this audit is READ-ONLY.

## 2. Repository Baseline

- Default branch: main
- Main HEAD: a1d40856219e8c10abf2bb3cefd56f4951b25977
- Application ID: com.aistudio.takvimi.kwtp
- Namespace: com.example
- Gradle: 9.3.1, JDK 21 (Android Studio JBR)
- Target SDK: 36, minSdk 26

## 3. Complete Branch Inventory (selected)

| Branch | Status | Ahead/Behind vs main | PR |
|---|---|---|---|
| feat/about-us-contact | ALREADY_INTEGRATED (PR #33 merged) | 0 / 3 | #33 (merged) |
| feat/activate-whatsapp-community | ALREADY_INTEGRATED (PR #32 merged) | — | #32 (merged) |
| fix/community-navigation-phase-01 | ALREADY_INTEGRATED (PR #36 merged) | — | #36 (merged) |
| fix/free-03j-1-unsigned-release-ci | ALREADY_INTEGRATED (PR #34 merged) | 7 / 13 | #34 (merged) |
| ci/test-failure-diagnostics | ALREADY_INTEGRATED (PR #31 merged) | 2 / 14 | #31 (merged) |
| feat/quran-learning-foundation | NEEDS_REBASE_OR_SYNC (PR #35 draft) | 8 / 13 | #35 (draft) |
| feat/halal-overpass-discovery | NEEDS_REBASE_OR_SYNC | 12 / 14 | #28 (open) |
| feat/accessibility-adaptive-tablet | NEEDS_REBASE_OR_SYNC | 7 / 14 | #27 (open) |
| feat/android-app-shortcuts | NEEDS_REBASE_OR_SYNC | 4 / 14 | #26 (open) |
| feat/prayer-quick-settings-tile | NEEDS_REBASE_OR_SYNC | 3 / 14 | #25 (open) |
| feat/place-data-reporting | NEEDS_REBASE_OR_SYNC | 6 / 14 | #24 (open) |
| feat/quran-study-plan-progress | NEEDS_REBASE_OR_SYNC | 5 / 14 | #22 (open) |
| feat/qibla-distance-to-kaaba | NEEDS_REBASE_OR_SYNC | 5 / 14 | #21 (open) |
| fix/backup-restore-json-roundtrip | NEEDS_REBASE_OR_SYNC | 5 / 14 | #20 (open) |
| fix/privacy-policy-local-first-dec-2026 | NEEDS_REBASE_OR_SYNC | 12 / 14 | #19 (open) |
| feat/android-auto-quran-media-library | NEEDS_REBASE_OR_SYNC | 7 / 14 | #29 (draft) |
| feat/community-github-pages | ALREADY_INTEGRATED (PR #38 merged) | 2 / 2 | #38 (merged) |
| feat/community-hub-whatsapp | OBSOLETE_CANDIDATE (alt approach) | 9 / 44 | PR #23 (draft) |
| fix/community-navigation-phase-01 | ALREADY_INTEGRATED (PR #36 merged) | 10 / 15 | #36 (merged) |
| fix/privacy-policy-local-first-alignment | NEEDS_REBASE_OR_SYNC | 3 / 2 | #37 (open) |
| fix/release-signing-fail-closed | OBSOLETE (superseded by #34) | 7 / 99 | #13 (draft) |
| feat/permanently-free-open-source | ALREADY_INTEGRATED (PR #15 merged) | — | #15 (merged) |
| feat/quran-background-audio | ALREADY_INTEGRATED (PR #17/#18 merged) | — | #17/#18 (merged) |
| feat/quran-learning-foundation | NEEDS_REBASE_OR_SYNC (DRAFT) | 8 / 13 | #35 (draft) |

Many agent/*, docs/*, qa/*, governance/* branches exist; most are documentation/governance work.

## 4. Complete Open PR Inventory (selected)

| PR | Title | Branch | State | Mergeable | Draft |
|---|---|---|---|---|---|
| #37 | fix(privacy): align privacy policy with local-first Android app | fix/privacy-policy-local-first-alignment | OPEN | MERGEABLE | no |
| #35 | feat(quran-learning): phase 1 learning foundation | feat/quran-learning-foundation | OPEN | MERGEABLE | DRAFT |
| #29 | feat: expose Quran audio library to Android Auto | feat/android-auto-quran-media-library | DRAFT | MERGEABLE | yes |
| #28 | feat: enable halal place discovery from OpenStreetMap | feat/halal-overpass-discovery | DRAFT | MERGEABLE | yes |
| #27 | feat: adapt navigation for tablets and expanded screens | feat/accessibility-adaptive-tablet | DRAFT | MERGEABLE | yes |
| #26 | feat: add Android launcher shortcuts | feat/android-app-shortcuts | DRAFT | MERGEABLE | yes |
| #25 | feat: add prayer times Quick Settings tile | feat/prayer-quick-settings-tile | DRAFT | MERGEABLE | yes |
| #24 | feat: let users report incorrect mosque and halal place data | feat/place-data-reporting | DRAFT | MERGEABLE | yes |
| #22 | feat: connect Quran reader progress to active study plan | feat/quran-study-plan-progress | DRAFT | MERGEABLE | yes |
| #21 | feat: show distance from current location to Kaaba | feat/qibla-distance-to-kaaba | DRAFT | MERGEABLE | yes |
| #20 | fix: implement safe local JSON backup restore | fix/backup-restore-json-roundtrip | DRAFT | MERGEABLE | yes |
| #19 | docs: align privacy disclosures with local-first Android app | fix/privacy-policy-local-first-dec-2026 | DRAFT | MERGEABLE | yes |
| #13 | fix(signing): require explicit Release keystore | fix/release-signing-fail-closed | DRAFT | MERGEABLE | yes |
| #12 | CI: capture full Robolectric test diagnostics | diagnostic/git-35-robolectric-stacktrace | DRAFT | MERGEABLE | yes |
| #11 | GIT.19 — GitHub Governance & CI/CD Hardening | governance/github-hardening | OPEN | MERGEABLE | no |
| #9-#2 | various agent/* | DRAFT | MERGEABLE | yes |

Merged PRs include: #1, #10, #14, #15, #16, #17, #18, #30, #31, #32, #33, #34, #36, #38.

## 5. Critical Dependency Analysis

### A. Privacy and Backup
- PR #19 (old) vs PR #37 (new alignment). PR #37 is the newer, preferred one.
- Backup policy: local-first JSON backup/restore (PR #20). Need to verify scope (Quran bookmarks, favorites, notes, dhikr sessions, prayer progress, fasting logs).
- Data Safety: must reflect local-first, no cloud sync of worship data.

### B. Quran Reader and QUL
- QUL.05D (Word-by-Word), QUL.05E (Audio), QUL.05F (Unified Reader), QUL.05G (Pixel 8a Stabilization), QUL.05H (Git Delivery) — all require licensing verification (QUL.LIC.03 written permissions, QUL.LIC.04 replacement of unauthorized resources). These are release blockers.

### C. Android Features
- Overlapping files: MainActivity.kt, MoreScreen.kt (touched by #32, #33, #35, #36). Need integration testing.
- PR #20 backup/restore: high risk, transaction rollback needed.
- PR #22 study plan: suspected progress-calculation defect (last-read position != completed ayahs).

## 6. CI and Build Status

- Latest main CI: SUCCESS (run 49126679698, 9m15s).
- Latest pages build: SUCCESS.
- PR-specific CI varies; most open PRs have not been re-run against latest main.
- Debug build: SUCCESS on multiple branches.
- Release (unsigned AAB): verified unsigned on fix/free-03j-1-unsigned-release-ci.
- Signed release AAB: not available (no signing secrets in PR CI).

## 7. Pixel 8a Validation Matrix

| Feature | Status |
|---|---|
| Quran Reader | PARTIALLY_TESTED |
| Arabic RTL rendering | NOT_TESTED |
| Albanian translations | PARTIALLY_TESTED |
| Tafsir | NOT_TESTED |
| Word-by-Word | NOT_TESTED |
| Quran audio | NOT_TESTED |
| Background playback | NOT_TESTED |
| Lock-screen controls | NOT_TESTED |
| Bookmarks and reading progress | NOT_TESTED |
| Backup/Restore | NOT_TESTED |
| Prayer notifications | NOT_TESTED |
| Qibla | NOT_TESTED |
| Community navigation | PASS_WITH_EVIDENCE (PR #36) |
| Place reporting | NOT_TESTED |
| Quick Settings Tile | NOT_TESTED |
| Launcher Shortcuts | NOT_TESTED |
| Android Auto | BLOCKED (no host) |
| Performance and crash stability | PARTIALLY_TESTED |

## 8. Missing Documentation

Existing docs/audits/ has many reports. Missing per target structure:
- validation/git/GIT_BRANCH_AUDIT_2026-12.md (this file)
- validation/git/GIT_INTEGRATION_STATUS.md
- validation/git/GIT_CI_VALIDATION.md
- validation/git/GIT_MERGE_PUSH_REPORT.md
- validation/git/GIT_RELEASE_READINESS.md
- validation/pixel8a/* (PIXEL8A_MASTER_VALIDATION.md etc.)
- validation/audits/PRIVACY_VALIDATION.md
- validation/audits/QUL_LICENSE_STATUS.md
- validation/audits/APP_STABILITY_REPORT.md
- validation/roadmap/PROJECT_COMPLETION_ROADMAP.md

## 9. Prioritized Execution Plan

### P0 — Release blockers
1. QUL licensing (QUL.LIC.03/04) — HIGH — written permissions + resource replacement — blocks release.
2. Privacy Policy + Backup decision (PR #19/#37 + #20) — HIGH — legal review + backup scope.
3. Google Play Data Safety — HIGH — declarations.
4. Release signing — MEDIUM — secrets management.

### P1 — Quran Reader
5. QUL.05D Word-by-Word — HIGH
6. QUL.05E Audio Integration — HIGH
7. QUL.05F Unified Reader UI — MEDIUM
8. QUL.05G Pixel 8a Stabilization — MEDIUM
9. QUL.05H Git Delivery — LOW

### P2 — Core functionality stabilization
10. PR #20 Backup/Restore — HIGH
11. PR #21 Qibla Distance — LOW
12. PR #22 Quran Study Progress — MEDIUM (fix progress calc)
13. PR #24 Place Reporting — LOW
14. PR #28 Halal Discovery — MEDIUM

### P3 — Android enhancements
15. PR #25 Quick Settings Tile — MEDIUM
16. PR #26 Launcher Shortcuts — LOW
17. PR #27 Tablet Navigation — MEDIUM
18. PR #29 Android Auto — HIGH (licensing + host)

### P4 — Quran Learning
19. PR #35 Quran Learning — HIGH (content review)

## 10. Known Issues

- PR #23 (community-hub-whatsapp) is an older alternative to PR #32; should not be combined.
- PR #13 (release-signing-fail-closed) superseded by PR #34.
- PR #37 (privacy alignment) is newer than PR #19; PR #19 likely superseded.
- Many open PRs are DRAFT and need individual validation.
- Android Auto physical verification blocked (no DHU host).

## 11. Final Assessment

- Repository is in active development with many feature PRs.
- Several PRs merged recently (#31-#38).
- Critical blockers: QUL licensing, Privacy/Backup policy decision.
- Recommended next phase: Address P0 release blockers (licensing + privacy) before P1 Quran Reader work.

## 12. Governance confirmation

This audit was READ-ONLY. No branches, PRs, main, signing secrets, Firebase resources, or application code were modified. No pushes, merges, or deletions performed. Report created locally (uncommitted) at validation/git/GIT_BRANCH_AUDIT_2026-12.md.
