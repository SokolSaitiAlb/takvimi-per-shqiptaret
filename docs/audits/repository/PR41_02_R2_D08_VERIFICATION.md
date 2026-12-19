# PR41.02.R2 - GitHub Read-Only Verification of D-08

Date: 2026-12-19
Repository: SokolSaitiAlb/takvimi-per-shqiptaret
Audit directory: C:\Users\AlbKe\Downloads\takvimi-pr41-audit

## 1. Executive Summary

D-08 is resolved in favor of PR #39. Commit 793b1f0e is the merge commit for PR #39 ("docs: close QUL.TRANSPARENCY.01"). PR #35 is OPEN and DRAFT, not merged, and did not bring QUL.TRANSPARENCY.01 to main.

Verdict: D-08 VERIFIED - PR #39

## 2. Scope and Read-Only Guarantees

- Only read-only GitHub CLI and Git commands were used.
- No repository files were modified.
- No Git mutations were performed.
- No GitHub mutations were performed.

## 3. PR #35 Evidence

Source: gh pr view 35 --repo SokolSaitiAlb/takvimi-per-shqiptaret

- Number: 35
- Title: feat(quran-learning): phase 1 learning foundation
- State: OPEN
- Draft: true
- Merged: false (mergedAt null, mergeCommit null)
- Head branch: feat/quran-learning-foundation
- Head SHA: 27ee8f7262abed593755ef1cb140355db4204cb0
- Base branch: main
- Base SHA at PR creation: 793b1f0e915f3343add12b75a4f75b064a7d95fa
- Created: 2026-12-12T20:35:13Z
- Updated: 2026-12-14T10:20:06Z
- URL: https://github.com/SokolSaitiAlb/takvimi-per-shqiptaret/pull/35

Conclusion: PR #35 remains DRAFT/OPEN and is not merged.

## 4. PR #39 Evidence

Source: gh pr view 39 --repo SokolSaitiAlb/takvimi-per-shqiptaret

- Number: 39
- Title: docs: close QUL.TRANSPARENCY.01
- State: MERGED
- Draft: false
- Merged: true
- Merged at: 2026-12-14T00:23:15Z
- Merge commit: 793b1f0e915f3343add12b75a4f75b064a7d95fa
- Head branch: docs/qul-transparency-01
- Head SHA: 721d84be2474e28535e6fa3a65c85adbd97336c2
- Base branch: main
- Base SHA: a1d40856219e8c10abf2bb3cefd56f4951b25977
- Created: 2026-12-14T00:11:56Z
- URL: https://github.com/SokolSaitiAlb/takvimi-per-shqiptaret/pull/39

Conclusion: PR #39 merged QUL.TRANSPARENCY.01 into main via merge commit 793b1f0e.

## 5. Commit 793b1f0e Evidence

Source: git show -s --format='%H%n%P%n%an <%ae>%n%ad%n%cn <%ce>%n%cd%n%s' 793b1f0e915f3343add12b75a4f75b064a7d95fa

- Full SHA: 793b1f0e915f3343add12b75a4f75b064a7d95fa
- Parents: a1d40856219e8c10abf2bb3cefd56f4951b25977, 721d84be2474e28535e6fa3a65c85adbd97336c2
- Author: Alb Kestrel <160356602+SokolSaitiAlb@users.noreply.github.com>
- Author date: 2026-12-14 01:23:15 +0100
- Committer: GitHub <noreply@github.com>
- Commit date: 2026-12-14 01:23:15 +0100
- Message: Merge pull request #39 from SokolSaitiAlb/docs/qul-transparency-01
- Type: merge commit

The second parent (721d84be) matches PR #39 head SHA. The merge commit SHA matches PR #39 mergeCommit.

## 6. PR-to-Commit Relationship

- PR #39 head SHA 721d84be is the second parent of merge commit 793b1f0e.
- PR #39 mergeCommit is 793b1f0e.
- Therefore, commit 793b1f0e is definitively the merge of PR #39.
- PR #35 base SHA is 793b1f0e, meaning PR #35 was created on top of the already-merged PR #39 result. PR #35 itself is not merged.

## 7. D-08 Claim-by-Claim Verification

Claim A (from QURAN_CENTER_PHASE_00_DISCOVERY.md):
- "793b1f0e... is main" -> PARTIALLY VERIFIED (it is a main commit and merge commit for PR #39, but main has since advanced).
- "PR #35 merged QUL.TRANSPARENCY.01" -> REFUTED (PR #35 is OPEN/DRAFT, not merged; PR #39 merged QUL.TRANSPARENCY.01).

Claim B (from discrepancy register D-08):
- "QUL.TRANSPARENCY.01 belongs to PR #39" -> VERIFIED.
- "PR #35 remains DRAFT/OPEN" -> VERIFIED.

## 8. Evidence Table

| Source | Endpoint/Command | Field | Value |
|---|---|---|---|
| GitHub | gh pr view 35 | state | OPEN |
| GitHub | gh pr view 35 | isDraft | true |
| GitHub | gh pr view 35 | mergedAt | null |
| GitHub | gh pr view 35 | mergeCommit | null |
| GitHub | gh pr view 39 | state | MERGED |
| GitHub | gh pr view 39 | isDraft | false |
| GitHub | gh pr view 39 | mergedAt | 2026-12-14T00:23:15Z |
| GitHub | gh pr view 39 | mergeCommit.oid | 793b1f0e915f3343add12b75a4f75b064a7d95fa |
| Git | git show 793b1f0e | parents | a1d40856..., 721d84be... |
| Git | git show 793b1f0e | message | Merge pull request #39 ... |

## 9. Remaining Uncertainties

None material. The attribution error in QURAN_CENTER_PHASE_00_DISCOVERY.md is confirmed.

## 10. Final Verdict

D-08 VERIFIED - PR #39

## Safety verification

- Branch: docs/production-readiness-main-alignment (unchanged)
- HEAD: b0cccb6d84747726c1b40f12dc066ef6e8111ebf (unchanged)
- Tracked modifications: 0
- Staged changes: 0
- Untracked files: 66 (unchanged)
- Git mutations: NONE
- GitHub mutations: NONE