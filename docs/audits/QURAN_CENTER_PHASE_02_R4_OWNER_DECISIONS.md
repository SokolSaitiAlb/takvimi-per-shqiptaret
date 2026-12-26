# QURAN_CENTER_PHASE_02.R4 — Owner Decision Record & Expert Dependency Closure

Date: 2026-12-20
Repository: C:\Users\AlbKe\orca\takvimi-per-shqiptaret
Branch: main
HEAD: 04342d4229cffb026fe11cafca4686e60e8bf312
origin/main: 04342d4229cffb026fe11cafca4686e60e8bf312
PR #35: OPEN / DRAFT / NOT MERGED
PR #46: MERGED
PR #47: MERGED

## 1. Document control

- Report title: QURAN_CENTER_PHASE_02.R4 — Owner Decision Record & Expert Dependency Closure
- Date of creation: 2026-12-20
- Repository: C:\Users\AlbKe\orca\takvimi-per-shqiptaret
- Branch: main
- Baseline HEAD: 04342d4229cffb026fe11cafca4686e60e8bf312
- Source reports reviewed:
  - docs/audits/QURAN_CENTER_PHASE_02_R3_IMPLEMENTATION_READINESS.md
  - docs/audits/QURAN_CENTER_PHASE_02_R2_1_OWNER_REVIEW.md
  - docs/audits/QURAN_CENTER_PHASE_02_R2_FINAL_CONSISTENCY.md
  - docs/audits/QURAN_CENTER_PHASE_02_R1_GAP_CLOSURE.md
  - docs/audits/QURAN_CENTER_PHASE_02_SPECIFICATION.md
  - docs/audits/QURAN_CENTER_PHASE_00_DISCOVERY.md
  - docs/audits/QURAN_CENTER_PHASE_01_R3_PR35_READINESS.md
- Scope: documentation only

## 2. Executive summary

Owner decisions OD-08, OD-09, and OD-10 are now OWNER-APPROVED. OD-11 remains EXPERT-DEPENDENT / OPEN.

- OD-08 (DRAFT visibility): OWNER-APPROVED. Technical enforcement not yet verified.
- OD-09 (Reviewer qualification): OWNER-APPROVED. Actual reviewers remain unverified.
- OD-10 (Exercise review): OWNER-APPROVED. Existing exercise coverage/reviews remain incomplete.
- OD-11 (Minimum progression): EXPERT-DEPENDENT / OPEN. Qualified educator input required.

Implementation readiness remains NOT READY. Independent gates remain open.

## 3. Owner decision register

### OD-08 — DRAFT Visibility Policy
Status: OWNER-APPROVED

Approved wording:
"DRAFT lessons must not be visible in any build that could be distributed to end users. Controlled visibility for development and testing is permitted, provided it cannot expose DRAFT content through a distributable build. Production builds must expose only content that has completed the required review and publication authorization."

Interpretation:
- DRAFT content must not be exposed through distributable builds.
- Controlled development/testing visibility is permitted only when it cannot expose DRAFT content through a distributable build.
- Production visibility requires completion of the required review and publication authorization.
- This is a documented owner policy, not implementation authorization.

### OD-09 — Reviewer Qualification & Verification Policy
Status: OWNER-APPROVED

Approved wording:
"Reviewer qualifications must be verifiable and relevant to the specific competency domain being reviewed. General certificates must not automatically establish competence across all domains. The project owner approves the verification framework but does not replace professional competency assessment. No reviewer may be authorized to approve content until the required qualifications and domain-specific competence have been verified."

Interpretation:
- Evidence must be verifiable.
- Qualifications must match the reviewer's assigned competency domain.
- A general certificate does not automatically establish competence in every domain.
- Owner approval of the framework does not constitute professional verification.
- No actual reviewer is considered verified or authorized merely because this policy has been approved.
- Reviewer identity, credentials, domain competence, authenticity, and assignment authorization remain independently verifiable requirements.

### OD-10 — Exercise Creation & Review Policy
Status: OWNER-APPROVED

Approved wording:
"Exercises may be drafted before qualified review of the associated lesson. Each exercise must map to concrete and measurable learning objectives. All required exercises must be reviewed and approved by a qualified reviewer before the lesson can be published. Material changes to approved exercises require renewed review of the affected content."

Interpretation:
- Exercise drafting may precede qualified lesson review.
- Each exercise must map to concrete and measurable learning objectives.
- All required exercises must receive qualified review and approval before publication.
- Material changes require renewed review of affected content.
- Approval of this policy does not mean existing exercises have been reviewed or approved.
- Do not invent passing scores, mastery thresholds, exercise counts, or educational criteria.

### OD-11 — Minimum Progression Before Quranic Fragments
Status: EXPERT-DEPENDENT — OPEN

This is not an owner-approved educational decision.

Required professional input:
- A qualified Quran/Arabic reading educator must identify prerequisite competencies.
- The educator must define a defensible progression from letters and reading marks to words and then Quranic fragments.
- Progression criteria must be measurable, documented, and appropriate to the learner's level.
- Any minimum proficiency or mastery threshold must be established by the qualified educator, not invented by the development team or inferred from technical tests.
- The reviewer qualification policy OD-09 applies to the professional who performs this review.

Until appropriate expert input and review are documented:
- OD-11 remains open.
- Do not define a final progression sequence or mastery threshold.
- Do not implement progression gates.
- Do not claim Quranic fragment readiness.

## 4. Expert dependency register

| Dependency | Status | Required evidence | Current blocker |
|---|---|---|---|
| Arabic/Quranic content review | BLOCKED | Verifiable reviewer credentials | No verified reviewer |
| Assessment criteria definition | BLOCKED | Qualified educator definition | No educator identified |
| Word-reading progression standard | BLOCKED | Qualified educator definition | No standard defined |
| Quran licensing confirmation | BLOCKED | Rights holder permission | UNCONFIRMED |

## 5. R3 reconciliation

### R3 ambiguity A — OD-08 versus G-01
R3 identified OD-08 as open but recorded an interim default. R3 also contained a contradiction: OD-08 shown as not blocking implementation in one section, while G-01 treats unresolved owner decisions as a readiness blocker.

Resolution:
- OD-08 is now OWNER-APPROVED.
- The policy is no longer an unresolved owner decision.
- Approval does not mean technical implementation is complete.
- The corresponding implementation/readiness gate must remain blocked until independently verified.
- Do not claim the DRAFT publication safety gate has passed.

### R3 ambiguity B — Four outstanding matters versus owner decisions
R3 grouped four matters together, but they are not all owner-controlled decisions.

Resolution:
- OD-08: owner decision — now approved.
- OD-09: owner policy/framework decision — now approved; actual professional verification remains outstanding.
- OD-10: owner decision — now approved; exercise-level professional review remains outstanding.
- OD-11: expert-dependent educational requirement — still open.

Do not describe all four as unresolved owner decisions.

### R3 ambiguity C — Reviewer policy versus verified reviewers
OD-09 approval establishes the framework only.

It does not establish:
- Any reviewer's identity.
- Authenticity of credentials.
- Domain-specific competency.
- Assignment authorization.
- Qualified approval of any existing lesson.

Keep these gates distinct.

### R3 ambiguity D — Exercise policy versus exercise readiness
OD-10 approval establishes when and how exercises must be reviewed.

It does not:
- Add missing exercises.
- Validate the existing 18 lessons.
- Approve existing exercises.
- Establish mastery thresholds.
- Satisfy the exercise coverage gate.

Preserve the previously evidenced baseline: 18 lessons, with exercises reported for lessons 1 and 18 and none reported for lessons 2-17, subject to source verification.

### R3 ambiguity E — Owner approval versus implementation authorization
Explicitly state:
- OD-08, OD-09, and OD-10 are approved policies.
- No source-code or configuration changes are authorized.
- No implementation phase is authorized by R4.
- PHASE_03 remains unauthorized.
- PR #35 remains OPEN / DRAFT / NOT MERGED.

## 6. Updated readiness impact

| Area | R4 status | Explanation |
|---|---|---|
| OD-08 DRAFT visibility policy | OWNER-APPROVED | Technical enforcement not verified |
| OD-09 reviewer qualification framework | OWNER-APPROVED | Actual reviewers remain unverified |
| OD-10 exercise review policy | OWNER-APPROVED | Existing exercise coverage/reviews remain incomplete |
| OD-11 minimum progression | EXPERT-DEPENDENT / OPEN | Qualified educator input required |
| DRAFT publication safety implementation | BLOCKED | No implementation or validation authorized |
| Reviewer verification | BLOCKED | No verified reviewer evidence established |
| Exercise coverage and approval | BLOCKED | Policy approval does not create or approve exercises |
| Quran licensing | BLOCKED | UNCONFIRMED — NOT CLEARED FOR REDISTRIBUTION |
| Physical-device verification | NOT VERIFIED | No new evidence supplied |
| Implementation authorization | NOT GRANTED | R4 is documentation-only |
| Overall implementation readiness | NOT READY | Independent gates remain open |

## 7. Non-authorization statement

- No code, configuration, source, test, or asset changes are authorized.
- No PHASE_03 authorization.
- PR #35 remains OPEN / DRAFT / NOT MERGED.
- No merge or release authorization.
- No implementation is authorized by R4.

## 8. Final verdict

R4 owner policy decisions recorded. Expert-dependent OD-11 remains open. Technical readiness remains independently blocked. No implementation performed.

Status: NOT READY FOR IMPLEMENTATION (owner policies recorded, independent gates remain open).

## 9. Evidence and verification

Pre-flight Git state:
- Branch: main
- HEAD: 04342d4229cffb026fe11cafca4686e60e8bf312
- Tracked modifications: 0
- Staged changes: 0
- Untracked files: 67

Post-creation Git state:
- Branch: main (unchanged)
- HEAD: 04342d4229cffb026fe11cafca4686e60e8bf312 (unchanged)
- Tracked modifications: 0 (excluding this authorized report)
- Staged changes: 0
- Untracked files: 68 (67 pre-existing + 1 new R4 report)

Confirmation:
- All 67 pre-existing untracked files remain unchanged.
- No code, configuration, source, test, or asset changes occurred.
- PR #35: OPEN / DRAFT / NOT MERGED (verified read-only).
- PR #46: MERGED.
- PR #47: MERGED.
- No release or publication occurred.

Report SHA-256: to be calculated after creation.

## 10. Final safety verification

- Branch: main (unchanged)
- HEAD: 04342d4229cffb026fe11cafca4686e60e8bf312 (unchanged)
- Tracked modifications: 0 (excluding authorized report)
- Staged changes: 0
- Untracked files: 68 (67 pre-existing + 1 new)
- No application source modifications.
- No documentation written inside repository except this authorized report.
- No commits or pushes.
- No GitHub mutations.
- PR #35: OPEN / DRAFT / NOT MERGED
- PR #46: MERGED
- PR #47: MERGED
- No release or publication occurred.

Report path: docs/audits/QURAN_CENTER_PHASE_02_R4_OWNER_DECISIONS.md

STOP. Awaiting owner review. No implementation began. No PHASE_03 started.