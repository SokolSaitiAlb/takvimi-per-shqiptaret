# QURAN_CENTER_PHASE_02.R3 — Implementation Readiness & Owner Decision Matrix

Date: 2026-12-20
Repository: C:\Users\AlbKe\orca\takvimi-per-shqiptaret
Branch: main
HEAD: 04342d4229cffb026fe11cafca4686e60e8bf312
PR #35: OPEN / DRAFT / NOT MERGED (head 27ee8f72)
PR #46: MERGED
PR #47: MERGED

## 1. Executive summary

This report consolidates the implementation-readiness audit for the Quran Learning Center. It is audit and planning only; no implementation is authorized.

Verified facts:
- PR #35 contains 18 Noorani Qaida lessons, all with contentStatus = DRAFT and isPublished = true.
- No UI filtering by publication status was found; DRAFT content is effectively visible.
- Lesson progress and Hifz progress use separate DataStores.
- Quran licensing remains UNCONFIRMED — NOT CLEARED FOR REDISTRIBUTION.
- 16 of 18 lessons have no exercises.
- Tajweed is not implemented beyond basic Madd and Tanwin references.

Readiness: NOT READY FOR IMPLEMENTATION. Multiple gates remain blocked by missing qualified review, owner decisions, and technical evidence.

## 2. Baseline and evidence manifest

- Branch: main
- HEAD: 04342d4229cffb026fe11cafca4686e60e8bf312
- origin/main: 04342d4229cffb026fe11cafca4686e60e8bf312
- Tracked modifications: 0 (before this report)
- Staged changes: 0
- Untracked files: 66
- PR #35: OPEN / DRAFT / NOT MERGED
- PR #46: MERGED
- PR #47: MERGED

Evidence sources:
- docs/audits/QURAN_CENTER_PHASE_00_DISCOVERY.md
- docs/audits/QURAN_CENTER_PHASE_01_CONTENT_VALIDATION.md
- docs/audits/QURAN_CENTER_PHASE_02_SPECIFICATION.md
- docs/audits/QURAN_CENTER_PHASE_02_R1_GAP_CLOSURE.md
- docs/audits/QURAN_CENTER_PHASE_02_R2_FINAL_CONSISTENCY.md
- docs/audits/QURAN_CENTER_PHASE_02_R2_1_OWNER_REVIEW.md
- PR #35 source (feat/quran-learning-foundation, head 27ee8f72)

## 3. Owner decision register

| ID | Decision | Status | Source | Blocks implementation? | Required evidence |
|---|---|---|---|---|---|
| OD-01 | DRAFT content must not be publicly visible | RESOLVED | PHASE_02 binding decisions | Yes | None |
| OD-02 | No PUBLISHED without qualified review and owner authorization | RESOLVED | PHASE_02 binding decisions | Yes | None |
| OD-03 | Tajweed remains separate module | RESOLVED | PHASE_02 binding decisions | Yes | None |
| OD-04 | Hifz progress remains independent | RESOLVED | PHASE_02 binding decisions | Yes | None |
| OD-05 | Audio prohibited until rights confirmed | RESOLVED | PHASE_02 binding decisions | Yes | Rights holder confirmation |
| OD-06 | Application remains free and open source | RESOLVED | PHASE_02 binding decisions | Yes | None |
| OD-07 | Religious approval, copyright, technical readiness, owner authorization are independent | RESOLVED | PHASE_02 binding decisions | Yes | None |
| OD-08 | DRAFT visibility in non-production builds | OPEN | R2.1 (genuinely unresolved) | No | Owner decision |
| OD-09 | Sufficiency of reviewer qualification evidence | OPEN | R2.1 (genuinely unresolved) | Yes | Owner approval of framework |
| OD-10 | Timing of exercise creation relative to qualified review | OPEN | R2.1 (genuinely unresolved) | No | Owner decision |
| OD-11 | Minimum word-reading progression before Quranic fragments | EXPERT-DEPENDENT | R2.1 (requires qualified educator) | Yes | Qualified educator definition |
| OD-12 | Qualified reviewer identification | BLOCKED | PHASE_02.R3 | Yes | Verifiable reviewer credentials |

## 4. Four outstanding owner questions

### Q1: DRAFT visibility in non-production builds
- Operational consequences: If DRAFT is visible in debug builds, developers can test content; if not, content review requires special builds.
- Risks: Accidental exposure of unreviewed content in distributed builds.
- Owner decision required: Yes.
- Fail-closed interim default: DRAFT not visible in any build that could be distributed.

### Q2: Sufficiency of reviewer qualification evidence
- Operational consequences: Determines whether a candidate reviewer can be authorized.
- Risks: Unqualified approval of religious content.
- Owner decision required: Yes (framework approval).
- Qualified expertise required: Yes.

### Q3: Timing of exercise creation relative to qualified review
- Operational consequences: Determines whether exercises are authored before or after review.
- Risks: Unreviewed exercises published; or delayed content delivery.
- Owner decision required: Yes.
- Fail-closed interim default: exercises require review before publication.

### Q4: Minimum progression before Quranic fragments
- Operational consequences: Determines when learners are ready for lesson 16.
- Risks: Premature exposure to Quranic text without adequate preparation.
- Qualified educator required: Yes.
- Owner decision required: No (expert-dependent).

## 5. 18-lesson exercise coverage matrix

Source: PR #35, LearningRepository.kt (head 27ee8f72)

| Lesson | Title | contentStatus | isPublished | Exercises | Objective-to-exercise mapping | Qualified review required |
|---|---|---|---|---|---|---|
| 1 | Shkronjat arabe | DRAFT | true | 1 | Letter identification exists | Yes |
| 2 | Shkronjat e ngjashme | DRAFT | true | 0 | Missing | Yes |
| 3 | Shkronjat e lidhura | DRAFT | true | 0 | Missing | Yes |
| 4 | Harakat | DRAFT | true | 0 | Missing | Yes |
| 5 | Ushtrime me harakat | DRAFT | true | 0 | Missing | Yes |
| 6 | Tanwin | DRAFT | true | 0 | Missing | Yes |
| 7 | Ushtrime me tanwin | DRAFT | true | 0 | Missing | Yes |
| 8 | Sukoon / Jazm | DRAFT | true | 0 | Missing | Yes |
| 9 | Ushtrime me sukoon | DRAFT | true | 0 | Missing | Yes |
| 10 | Tashdeed / Shaddah | DRAFT | true | 0 | Missing | Yes |
| 11 | Tashdeed me harakat | DRAFT | true | 0 | Missing | Yes |
| 12 | Madd bazë | DRAFT | true | 0 | Missing | Yes |
| 13 | Ushtrime Madd | DRAFT | true | 0 | Missing | Yes |
| 14 | Leen | DRAFT | true | 0 | Missing | Yes |
| 15 | Kombinime rregullash | DRAFT | true | 0 | Missing | Yes |
| 16 | Fjalë/fragmente kuranore | DRAFT | true | 0 | Missing | Yes |
| 17 | Përsëritje e përgjithshme | DRAFT | true | 0 | Missing | Yes |
| 18 | Vlerësim final | DRAFT | true | 1 | Quiz exists | Yes |

Verified: 16 of 18 lessons have no exercises. Only lessons 1 and 18 contain exercises.

## 6. Publication lifecycle and DRAFT filtering audit

Actual implementation (PR #35, head 27ee8f72):
- `contentStatus` field exists (default "DRAFT"), set to "DRAFT" for all 18 lessons.
- `isPublished` field exists (default true), set to true for all 18 lessons.
- No repository filtering by status or publication flag was found.
- No UI visibility conditions based on contentStatus or isPublished were found.
- Result: DRAFT content is effectively visible to end users.

Proposed R2.1 lifecycle: DRAFT, IN_REVIEW, NEEDS_REVISION, APPROVED, REJECTED, PUBLISHED, ARCHIVED (7 states). Not yet implemented.

Finding: The current implementation does not enforce DRAFT invisibility. This is a MEDIUM severity gap requiring owner decision and implementation in a future authorized phase.

## 7. Independent progression and persistence audit

Actual implementation (PR #35):
- Lesson progress: DataStore "learning_progress_prefs", key "progress_<lessonId>".
- Hifz progress: DataStore "hifz_progress_prefs", key "sessions".
- Repository separation: LearningRepository and HifzRepository are separate interfaces and implementations.
- Serialization: kotlinx.serialization JSON.
- Corruption handling: runCatching with fallback to default; raw data preserved with warning log.
- No cross-modification: lesson progress cannot modify Hifz data or vice versa.

Potential risks:
- No explicit schema versioning in DataStore preferences.
- No migration mechanism for schema changes.
- Key collision risk is low (different DataStore names).

Tajweed: not implemented. No Tajweed repository, models, or UI exists.

Arabic Reading: not implemented as a separate domain. The existing 18 lessons are Noorani Qaida, not the proposed ArabicReading domain.

## 8. Qualified reviewer dependency matrix

| Domain | Required competency | Evidence required | Currently verified? | Authorized? | Blocker | Evidence needed |
|---|---|---|---|---|---|---|
| Arabic letter/reading correctness | Arabic language + Noorani Qaida teaching | Credentials, experience, institutional confirmation | No | No | No verified reviewer | Verifiable credentials |
| Harakat/Tanwin/Sukoon/Shaddah | Arabic phonetics + Noorani Qaida | Credentials, experience | No | No | No verified reviewer | Verifiable credentials |
| Madd and Leen | Arabic phonetics + Noorani Qaida | Credentials, experience | No | No | No verified reviewer | Verifiable credentials |
| Tajweed | Tajweed qualification | Tajweed certificate, institutional confirmation | No | No | No Tajweed implementation | Tajweed credentials |
| Exercise/assessment validity | Educational design + Arabic | Teaching credentials, experience | No | No | No exercises designed | Teaching credentials |
| Minimum progression before fragments | Qualified educator | Educational credentials | No | No | No progression standard defined | Educator definition |
| Final publication approval | Owner | Owner authorization | N/A | N/A | All gates must pass | Owner decision |

No reviewer is currently verified. No assignment is authorized.

## 9. Implementation readiness gates

| Gate ID | Gate | Acceptance criteria | Current status | Blocks implementation? |
|---|---|---|---|---|
| G-01 | Owner decision closure | All 4 outstanding questions resolved | BLOCKED | Yes |
| G-02 | Qualified reviewer framework | Reviewer qualification evidence standard approved | BLOCKED | Yes |
| G-03 | Educational assessment specification | Assessment criteria defined by qualified educator | BLOCKED | Yes |
| G-04 | Lesson exercise coverage | Exercises designed and mapped to objectives | BLOCKED | Yes |
| G-05 | DRAFT publication safety | Fail-closed filtering implemented and tested | BLOCKED | Yes |
| G-06 | Independent progress architecture | Separation verified (already exists) | PASS | No |
| G-07 | Versioning and approval invalidation | Versioning model implemented | BLOCKED | Yes |
| G-08 | Quran asset and copyright restrictions | Licensing confirmed | BLOCKED | Yes |
| G-09 | Technical test requirements | Tests defined and passing | BLOCKED | Yes |
| G-10 | Physical-device verification | Manual testing on device | NOT VERIFIED | Yes |
| G-11 | Explicit owner authorization | Owner authorizes implementation | BLOCKED | Yes |

Passing one gate does not imply another has passed.

## 10. Dependency-ordered work breakdown

Phase 1 (Documentation/specification closure — authorized):
1. PHASE_02.R2.1 gap closure (completed).
2. PHASE_02.R2 final consistency (completed).
3. Owner decision on 4 outstanding questions.

Phase 2 (Qualified expert review — requires owner authorization):
4. Qualified Arabic/Quran teacher review of 18 lessons.
5. Qualified educator definition of assessment criteria.
6. Qualified educator definition of word-reading progression.

Phase 3 (Technical implementation — requires owner authorization):
7. Implement fail-closed publication filtering.
8. Implement content governance model (7 states).
9. Implement lesson objective and exercise architecture.
10. Implement qualified review evidence and versioning.
11. Implement independent progress architecture (already exists).

Phase 4 (Testing — requires owner authorization):
12. Implement publication safety tests.
13. Implement versioning and review integrity tests.
14. Implement educational quality tests.
15. Implement Hifz independence tests.

Phase 5 (Content expansion — requires owner + qualified approval):
16. Add exercises to lessons 2-17.
17. Expand word-reading lessons.
18. Wire audio from approved sources (blocked by licensing).

Dependencies: Phase 2 before Phase 3; Phase 3 before Phase 4; Phase 5 after Phase 2-4.

## 11. Risks, unknowns, and evidence gaps

- No qualified reviewer has been identified or verified.
- No assessment criteria have been defined by a qualified educator.
- No word-reading progression standard exists.
- Quran licensing is unconfirmed.
- DRAFT content is currently visible (security/publication risk).
- 16 of 18 lessons have no exercises.
- No audio assets are wired.
- No versioning mechanism exists in code.
- No Tajweed implementation exists.
- PR #35 is draft and not merged; implementation is not on main.

## 12. Final readiness verdict

NOT READY FOR IMPLEMENTATION

What is complete:
- Specification and governance framework (PHASE_02, R1, R2, R2.1).
- 18-lesson inventory and assessment requirements.
- Publication lifecycle and fail-closed rules.
- Reviewer qualification evidence standard.
- Independent progress architecture (already exists).

What remains blocked:
- Owner decisions (4 outstanding).
- Qualified reviewer identification and verification.
- Qualified educator input on assessment criteria and progression.
- Quran licensing confirmation.
- Implementation authorization.

What the owner must decide:
- DRAFT visibility in non-production builds.
- Sufficiency of reviewer qualification evidence.
- Timing of exercise creation relative to review.
- Minimum word-reading progression before Quranic fragments.

What requires qualified expert input:
- Arabic/Quranic content correctness.
- Madd and Leen presentation.
- Assessment criteria and mastery thresholds.
- Word-reading progression standard.

What evidence is required before implementation authorization:
- Owner decisions on 4 outstanding questions.
- Verified reviewer qualifications.
- Qualified educator definitions.
- Licensing confirmation.
- All readiness gates passing.

## 13. Non-mutation and Git safety verification

- Branch: main (unchanged)
- HEAD: 04342d4229cffb026fe11cafca4686e60e8bf312 (unchanged)
- Tracked modifications: 0 (before this report)
- Staged changes: 0
- Untracked files: 66 (unchanged)
- PR #35: OPEN / DRAFT / NOT MERGED
- PR #46: MERGED
- PR #47: MERGED
- No Git or GitHub mutations (except this authorized report creation)
- No release or publication occurred

Report path: docs/audits/QURAN_CENTER_PHASE_02_R3_IMPLEMENTATION_READINESS.md

STOP. Awaiting owner review. No implementation began. No PHASE_03 started.