# PR41.02.R1 - Discrepancy Register

Date: 2026-12-19
Repository: C:\Users\AlbKe\orca\takvimi-per-shqiptaret
Baseline HEAD: b0cccb6d84747726c1b40f12dc066ef6e8111ebf

## Discrepancies identified

| ID | Report reference | Source evidence | Problem | Proposed correction | Status |
|---|---|---|---|---|---|
| D-01 | PR41_02_FINAL_DECISION.md classification counts: KEEP 45, ARCHIVE_CANDIDATE 20, REVIEW_REQUIRED 1 | Independent file inventory: 66 total; 11 filenames match R1_/R2_/R2. ; 1 REVIEW_REQUIRED file | Counts do not sum correctly to the actual classification rule used (KEEP = 66-11-1 = 54) | Correct to KEEP 54, ARCHIVE_CANDIDATE 11, REVIEW_REQUIRED 1 | VERIFIED |
| D-02 | PR41_02_FINAL_DECISION.md provenance counts: PROBABLE 25, UNKNOWN 41 | QUL_LIC-matching files (including QUL_LICENSE_STATUS.md) = 54; non-matching = 12 | PROBABLE undercounted; UNKNOWN overcounted | Correct to PROBABLE 54, UNKNOWN 12 | VERIFIED |
| D-03 | PR41_02_AUTHORIZATION_MATRIX.md: APP_VAL_01 listed as 8 files | Actual APP_VAL_01 files = 7 | Count error | Correct to 7 | VERIFIED |
| D-04 | PR41_02_AUTHORIZATION_MATRIX.md: QUL_LIC_09 listed as 20 files | Actual QUL_LIC_09 files = 27 | Count error | Correct to 27 | VERIFIED |
| D-05 | PR41_02_AUTHORIZATION_MATRIX.md: QUL_LIC family totals implied 46 (5+6+4+7+20+4) | Actual QUL_LIC phase files = 53 plus QUL_LICENSE_STATUS.md = 54 | Count error | Correct totals to 53 phase files + 1 root licensing file | VERIFIED |
| D-06 | PR41_02_66_UNTRACKED_FILES_PROVENANCE_REVIEW.md: PROBABLE 25 / UNKNOWN 41 | Same as D-02 | Count error | Correct to PROBABLE 54 / UNKNOWN 12 | VERIFIED |
| D-07 | PR41_02_66_UNTRACKED_FILES_PROVENANCE_REVIEW.md: KEEP 45 / ARCHIVE_CANDIDATE 20 / REVIEW_REQUIRED 1 | Same as D-01 | Count error | Correct to KEEP 54 / ARCHIVE_CANDIDATE 11 / REVIEW_REQUIRED 1 | VERIFIED |
| D-08 | docs/audits/QURAN_CENTER_PHASE_00_DISCOVERY.md: attributes QUL.TRANSPARENCY.01 to PR #35 | Repository evidence: main commit 793b1f0e is merge of PR #39 (docs/qul-transparency-01); PR #35 remains DRAFT/OPEN | Factual attribution error in source report | Document as unsupported claim; no repository change made | VERIFIED (error exists) |
| D-09 | Duplicate detection claim: 0 exact duplicates | Independent SHA-256 grouping: 0 duplicate groups | Claim supported | No correction needed | VERIFIED |
| D-10 | Sensitive-data claim: 0 findings | Pattern scan found only textual references to signing secrets and public contact details; no credentials or restricted religious content | Claim supported | No correction needed | VERIFIED |

## Items not changed
- No file classifications were changed without evidence.
- No repository files were modified.
- No 66 source files were moved, deleted, or archived.
- No Git operations were performed.

## Conclusion
All material numerical discrepancies were identified and corrected in PR41_02_R1_CORRECTED_REPORT.md. The only factual content inconsistency requiring owner attention is D-08.