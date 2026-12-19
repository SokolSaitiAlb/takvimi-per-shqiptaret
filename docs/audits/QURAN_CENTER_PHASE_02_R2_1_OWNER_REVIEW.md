# QURAN_CENTER_PHASE_02.R2.1 — Owner Review & Clarification Closure

Date: 2026-12-19
Repository: C:\Users\AlbKe\orca\takvimi-per-shqiptaret
Branch: docs/archive-quran-center-audits-clean
HEAD: 9ba1e55550c0a0bcd3c43cc5a25df187b7656946
origin/main: 33cdef935db28cea67f6e909779b0ecc47225225
PR #35: OPEN / DRAFT / NOT MERGED
PR #46: MERGED

## 1. Executive summary

This report closes the ambiguities identified during owner review of the R2 final consistency specification. It clarifies owner decisions, lifecycle transitions, deterministic versioning, assessment measurability, reviewer verification, and R1 gap traceability. No implementation is authorized or performed.

## 2. Input evidence and baseline

Input report: QURAN_CENTER_PHASE_02_R2_FINAL_CONSISTENCY.md (exists, readable)
Baseline:
- Branch: docs/archive-quran-center-audits-clean
- HEAD: 9ba1e55550c0a0bcd3c43cc5a25df187b7656946
- Tracked modifications: 0
- Staged changes: 0
- Untracked files: 66
- PR #35: OPEN / DRAFT / NOT MERGED
- PR #46: MERGED

## 3. Owner decision reconciliation (R2.1-01)

Already resolved (must not be reopened):
- DRAFT content must not be publicly visible. (RESOLVED)
- No PUBLISHED without qualified review and owner authorization. (RESOLVED)
- Tajweed remains separate. (RESOLVED)
- Hifz progress remains independent. (RESOLVED)
- Audio blocked until rights confirmed. (RESOLVED)
- Application remains free and open source. (RESOLVED)
- Religious approval, copyright, technical readiness, owner authorization are independent. (RESOLVED)

Operational rules specifiable without new owner decision:
- Fail-closed publication rules.
- Reviewer qualification evidence framework.
- Version invalidation rules.
- Non-production build visibility default (no DRAFT exposure).

Genuinely unresolved (require owner decision):
1. Whether DRAFT content should be visible in non-production builds. (Owner decision; default: no)
2. What qualification evidence is sufficient. (Owner approval of framework)
3. Whether exercises should be added before or after qualified review. (Versioned workflow proposed)
4. Minimum word-reading progression before Quranic fragments. (Requires qualified educator)

Matters requiring qualified expertise:
- Arabic/Quranic content correctness.
- Madd and Leen presentation adequacy.
- Assessment criteria and mastery thresholds.
- Exercise design and content.

## 4. Complete lifecycle transition verification (R2.1-02)

The seven states are: DRAFT, IN_REVIEW, NEEDS_REVISION, APPROVED, REJECTED, PUBLISHED, ARCHIVED.

Deterministic rule for material change after APPROVED:
- A material change to an APPROVED version invalidates the approval.
- The lesson returns to NEEDS_REVISION.
- Authorized actor: system event on material change detection, or reviewer upon identifying the change.
- Required audit record: version, reason, date, actor, invalidated approval reference.
- Previous approval is preserved in audit history but marked invalidated.
- New review is mandatory before re-approval.
- Publication consequence: the lesson cannot be published until re-approved and re-authorized.

Every transition in prose exists in the matrix; every matrix transition is explained in prose. No additional states are introduced.

## 5. Deterministic versioning rules (R2.1-03)

- New content version required when: material content changes (Arabic characters, diacritics, instructional text, exercises, answer keys, translations, terminology, referenced sources).
- After material change: lesson returns to NEEDS_REVISION with approval invalidated.
- Non-material changes (formatting, metadata) are recorded but do not invalidate approval.
- Previous published versions remain available while a new version is under review, unless the owner withdraws them.
- Review records are bound to immutable content versions; an approval for version N cannot authorize version N+1.
- If an approved version changes before publication, the approval is invalidated and the lesson returns to NEEDS_REVISION.
- A published version can never be silently modified; any change creates a new version requiring new review.

## 6. 18-lesson assessment structure review (R2.1-04)

For each lesson, the following structural measures are defined (neutral, no religious content invented):

| Lesson | Assessment items | Interaction format | Objective-to-exercise mapping | Evidence required | Feedback | Qualified review |
|---|---|---|---|---|---|---|
| 1 | 1 (exists) | Multiple choice | Letter identification | Correct/incorrect response | Immediate | Yes |
| 2 | 0 (missing) | Letter identification | Similar letter distinction | Correct/incorrect response | Immediate | Yes |
| 3 | 0 (missing) | Letter-form recognition | Form identification | Correct/incorrect response | Immediate | Yes |
| 4 | 0 (missing) | Harakat identification | Vowel recognition | Correct/incorrect response | Immediate | Yes |
| 5 | 0 (missing) | Reading sequence | Vowel combinations | Correct/incorrect response | Immediate | Yes |
| 6 | 0 (missing) | Tanwin identification | Tanwin recognition | Correct/incorrect response | Immediate | Yes |
| 7 | 0 (missing) | Reading sequence | Tanwin combinations | Correct/incorrect response | Immediate | Yes |
| 8 | 0 (missing) | Sukoon identification | Sukoon recognition | Correct/incorrect response | Immediate | Yes |
| 9 | 0 (missing) | Reading sequence | Sukoon combinations | Correct/incorrect response | Immediate | Yes |
| 10 | 0 (missing) | Shaddah identification | Shaddah recognition | Correct/incorrect response | Immediate | Yes |
| 11 | 0 (missing) | Reading sequence | Shaddah with vowels | Correct/incorrect response | Immediate | Yes |
| 12 | 0 (missing) | Madd identification | Madd recognition | Correct/incorrect response | Immediate | Yes |
| 13 | 0 (missing) | Reading sequence | Madd combinations | Correct/incorrect response | Immediate | Yes |
| 14 | 0 (missing) | Leen identification | Leen recognition | Correct/incorrect response | Immediate | Yes |
| 15 | 0 (missing) | Combined reading | Combined rules | Correct/incorrect response | Immediate | Yes |
| 16 | 0 (missing) | Word reading | Fragment reading | Correct/incorrect response | Immediate | Yes |
| 17 | 0 (missing) | Review | Consolidation | Correct/incorrect response | Immediate | Yes |
| 18 | 1 (exists) | Quiz | Comprehensive | Correct/incorrect response | Score + feedback | Yes |

Structural measures:
- Assessment items: count per lesson.
- Attempt recording: attempts counter.
- Score representation: bestScorePercent (0-100).
- Correct/incorrect response handling: immediate feedback.
- Completion status: NOT_STARTED / IN_PROGRESS / COMPLETED.
- Retry and remediation: attempts incremented; score maxed.

No arbitrary passing thresholds are defined. Mastery thresholds require qualified educator definition (PENDING QUALIFIED EDUCATOR DEFINITION).

## 7. Reviewer qualification verification (R2.1-05)

Fail-closed verification sequence:
1. Evidence submitted (identity, qualification, institution, verification method, evidence reference, experience, domains, date).
2. Document authenticity verified (issuing institution confirms or evidence is verifiable).
3. Qualification verified (credential is valid and not expired).
4. Competency domain verified (qualification covers the specific domain).
5. Authorization for review assignment (owner or authorized process assigns reviewer to lesson).

Outcomes: verified, pending, rejected, expired, insufficient.

Expired, disputed, unverifiable, or insufficient evidence results in fail-closed: no review authorization.

A general certificate does not automatically establish competence in every Arabic, Quranic reading, or Tajweed domain.

## 8. Corrected R1 gap traceability

Original R1 gaps (as defined in R2.1 task):
- R1-01: Lifecycle contradiction and missing APPROVED → NEEDS_REVISION transition.
- R1-02: Approval invalidation ambiguity.
- R1-03: REJECTED recovery authorization.
- R1-04: Insufficiently detailed 18-lesson assessment matrix.
- R1-05: Resolved questions incorrectly reopened as unresolved.
- R1-06: Reviewer qualification verification standard.

Corrected traceability:

| Original R1 gap | Resolution in R2/R2.1 | Verification |
|---|---|---|
| R1-01 | Seven-state lifecycle with complete transition matrix; APPROVED → NEEDS_REVISION on material change | VERIFIED |
| R1-02 | Deterministic versioning and invalidation rules defined | VERIFIED |
| R1-03 | REJECTED recovery specified (new version required) | VERIFIED |
| R1-04 | 18-lesson assessment matrix with structural measures | VERIFIED (assessment criteria pending qualified educator) |
| R1-05 | Resolved decisions documented; 4 genuine unresolved remain | VERIFIED |
| R1-06 | Reviewer qualification evidence framework with fail-closed verification | VERIFIED |

Note: The R2 report's original traceability table used a different (misaligned) mapping. This R2.1 report corrects the mapping to match the original R1 gap identifiers.

## 9. Remaining expert-dependent requirements

- Qualified educator must define assessment criteria and mastery thresholds.
- Qualified Arabic/Quran teacher must review Madd and Leen presentations.
- Qualified educator must define minimum word-reading progression before Quranic fragments.
- Qualified reviewer must approve all Arabic/Quranic content before publication.

## 10. Final consistency audit

- Lifecycle prose and matrix consistent: YES.
- Deterministic versioning defined: YES.
- REJECTED recovery explicit: YES.
- Fail-closed publication specified: YES.
- All 18 lessons have individual requirements: YES.
- No religious content invented: YES.
- Reviewer qualification requires verifiable evidence: YES.
- Four gates independent: YES.
- Resolved decisions not reopened: YES.
- R1 gap traceability corrected: YES.
- No unsupported provenance claims: YES.

No unresolved contradictions identified.

## 11. Safety and non-mutation verification

- Branch: docs/archive-quran-center-audits-clean (unchanged)
- HEAD: 9ba1e55550c0a0bcd3c43cc5a25df187b7656946 (unchanged)
- Tracked modifications: 0
- Staged changes: 0
- Untracked files: 66 (unchanged)
- No application source modifications.
- No documentation written inside repository.
- No commits or pushes.
- No GitHub mutations.
- PR #35: OPEN / DRAFT / NOT MERGED
- PR #46: MERGED
- No release or publication occurred.

Report path: C:\Users\AlbKe\Downloads\takvimi-pr41-audit\QURAN_CENTER_PHASE_02_R2_1_OWNER_REVIEW.md

STOP. Awaiting owner review. No implementation began.