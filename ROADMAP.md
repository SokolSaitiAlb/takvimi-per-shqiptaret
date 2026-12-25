# Religious Review & Dhikr Content Roadmap

**Project:** Takvimi për Shqiptarët  
**Epic:** RELIGIOUS.REVIEW.01  
**Status:** Planning — scholar review pending  
**Scope:** Documentation-first workflow. No application implementation is authorized by this roadmap.

## Objectives

1. Obtain qualified religious review of every proposed dhikr and dua.
2. Preserve exact Arabic source text and accurately distinguish Quranic verses from hadith.
3. Publish no narration, grading, attribution, repetition count, or virtue without adequate evidence and an explicit review decision.
4. Create a technically safe implementation plan only after the religious content catalog is approved.
5. Protect all existing prayer, Quran, and worship functionality from regression.

## Branch sequence

| Order | Branch | Scope | Exit gate |
|---|---|---|---|
| 01 | `docs/religious-review-01` | Review protocol, source specifications, per-ID forms, roadmap, checklist, technical requirements | Complete documentation package ready for qualified reviewer |
| 02 | `docs/religious-review-01-decisions` | Record scholar decisions per content ID | Individual decisions recorded; unresolved items remain blocked |
| 03 | `docs/dhikr-content-catalog-01` | Build catalog from approved entries only | Every included entry has APPROVED status and evidence |
| 04 | `docs/dhikr-technical-spec-01` | Audit existing architecture and finalize technical specification | Technical spec reviewed and separately approved |
| 05 | `feat/dhikr-content-model-01` | Implement isolated content model, if needed | Model and persistence tests pass |
| 06 | `feat/dhikr-library-ui-01` | Add content browsing and detail UI | UI tests pass; protected modules unchanged |
| 07 | `feat/dhikr-new-counters-01` | Add only counters required by approved content | Counter logic and boundary tests pass |
| 08 | `test/dhikr-validation-01` | Functional, content-integrity, and regression validation | Validation evidence complete |
| 09 | `docs/dhikr-release-readiness-01` | Assemble release-readiness evidence | Explicit owner authorization required before release |

Branches 02–09 are proposed names only. Do not create them until their predecessor's exit gate is met and the owner authorizes the next phase.

## Phase details

### Phase 01 — Religious review package
- Consolidate AUTHENTICITY.01, DHIKR.AUTHENTICITY.02, and DHIKR.AUTHENTICITY.03.
- Give every proposed item a stable content ID.
- Provide exact source references and mark uncertain references or gradings.
- Prepare one independent decision form per ID (34 records across the three collections).
- Keep Quranic supplications distinct from hadith narrations.
- Submit the package to a qualified imam or hadith scholar.
- Do not treat this documentation as a fatwa, scholarly endorsement, or publication approval.

### Phase 02 — Individual scholar decisions
- Record the reviewer's identity, qualifications, review date, sources checked, and decision for each ID.
- Capture corrections to Arabic, transliteration, Albanian translation, context, grading, and repetition counts.
- Preserve disagreements and uncertainty rather than silently resolving them.
- Keep rejected, disputed, deferred, and evidence-incomplete entries out of the approved catalog.

### Phase 03 — Approved content catalog
- Include only individually approved entries.
- Preserve source attribution and reviewer conditions.
- Distinguish Quran, hadith, and editorial explanatory text.
- Do not infer a hadith grade from a website label without recording the relevant scholar/source.

### Phase 04 — Technical specification
- Read-only audit of the current Dhikr architecture before proposing changes.
- Identify existing models, repositories, persistence, navigation, and UI components.
- Document data migration needs, offline behavior, accessibility, and tests.
- Specify `authenticity_grade`, `counter_target`, `counter_mode`, `religious_review_status`, and `content_version`.
- Specify fixed-target and open-ended counters, manual interaction, local persistence, Arabic immutability, and evidence-backed virtue claims.
- Explicitly identify protected modules and regression checks.
- Obtain owner approval before implementation.

### Phases 05–08 — Controlled implementation and validation
- Implement only the approved scope.
- Keep changes isolated and reviewable.
- Add tests for Arabic text integrity, source metadata, counters, persistence, and UI.
- Run regression checks against all protected modules.
- Stop on unexpected scope expansion or any protected-module modification.

### Phase 09 — Release readiness
- Assemble scholarly decisions, content catalog, code review, test evidence, and known risks.
- Verify licenses and redistribution rights for any external material.
- Keep release blocked until the owner explicitly authorizes it.

## Required documentation inventory

- `docs/quran-dhikr/authenticity/AUTHENTICITY_01_DHIKR_CONTENT_SPEC.md`
- `docs/quran-dhikr/authenticity/DHIKR_AUTHENTICITY_02_CONTENT_SPEC.md`
- `docs/quran-dhikr/authenticity/DHIKR_AUTHENTICITY_03_FAMILY_RIZQ_DAILY_DUAS.md`
- `docs/quran-dhikr/review/RELIGIOUS_REVIEW_CHECKLIST.md`
- `docs/quran-dhikr/review/RELIGIOUS_REVIEW_FORMS_01.md`
- `docs/quran-dhikr/review/RELIGIOUS_REVIEW_FORMS_02.md`
- `docs/quran-dhikr/review/RELIGIOUS_REVIEW_FORMS_03.md`
- `DHIKR_TECHNICAL_SPEC_01.md`

## Mandatory approval gates

- **GATE 01:** Complete review package and per-ID forms; ready for qualified reviewer.
- **GATE 02:** Individual scholarly decisions documented.
- **GATE 03:** Approved-only content catalog accepted.
- **GATE 04:** Technical specification accepted by owner.
- **GATE 05–08:** Implementation and validation completed within approved scope.
- **GATE 09:** Separate explicit release authorization.

Passing a technical gate does not replace religious review or owner approval.

## Protected scope

No unapproved changes to:
- Prayer Engine or prayer-time calculations
- Qibla
- Adhan
- Quran Reader
- Word-by-Word Quran (WBW)
- Tafsir
- Hifz and its progress data
- Existing Dhikr behavior and counters
- Backup/privacy policy or unrelated application modules

New counters must not alter existing post-prayer Dhikr, the existing 33-count targets, or the Al-Ikhlas / Al-Falaq / An-Nas 3/3 counters and automatic transition.

PR #35 must remain DRAFT / OPEN / NOT MERGED unless the owner explicitly changes that instruction.

## Current status

| Area | Status |
|---|---|
| Branch 01 | Created |
| Review documentation inventory | Being consolidated |
| Qualified scholar review | Pending |
| Individual decisions | Not started |
| Approved catalog | Blocked pending review |
| Technical specification | Draft; review pending |
| Application implementation | Not authorized |
| Release | Not authorized |


## Documentation inventory and detailed Phase 01 deliverables

The following files are required on this branch before Gate 01 can be marked complete:

- `docs/quran-dhikr/authenticity/AUTHENTICITY_01_DHIKR_CONTENT_SPEC.md`
- `docs/quran-dhikr/authenticity/DHIKR_AUTHENTICITY_02_CONTENT_SPEC.md`
- `docs/quran-dhikr/authenticity/DHIKR_AUTHENTICITY_03_FAMILY_RIZQ_DAILY_DUAS.md`
- `docs/quran-dhikr/review/RELIGIOUS_REVIEW_CHECKLIST.md`
- `docs/quran-dhikr/review/RELIGIOUS_REVIEW_FORMS_01.md`
- `docs/quran-dhikr/review/RELIGIOUS_REVIEW_FORMS_02.md`
- `DHIKR_TECHNICAL_SPEC_01.md`

### Phase 01A — Content specification consolidation
- Preserve the three source collections as separate, versioned documents.
- Maintain stable IDs: DHK-01–06; SAL-01–08; MOR-01–06; DUA-01–06; FAM-01–02; RIZ-01–02; HOM-01; FOD-01–02; DIF-01.
- Clearly distinguish Quranic verses, hadith narrations, and editorial explanations.
- Mark every item PENDING_REVIEW until an individual decision exists.

### Phase 01B — Individual review forms
- Provide one independent review record for every content ID.
- Include reviewer identity/qualification, date, source/edition, chain or variant, grading authority, Arabic, transliteration, Albanian translation, context, repetition/timing, decision, corrections, and evidence.
- Keep SAL, MOR, and DUA forms separate by collection; DUA-05 must be reviewed as Quran, not hadith.
- A collection-level or blanket approval is insufficient.

### Phase 01C — Technical requirements alignment
- Keep religious approval and technical approval as independent gates.
- Require `authenticity_grade`, `counter_target`, `counter_mode`, `religious_review_status`, and `content_version`.
- Enforce fixed-target versus open-ended counter behavior, local persistence, manual interaction, Arabic text immutability, and evidence-backed virtue claims.
- Preserve all existing Dhikr counters and the Al-Ikhlas / Al-Falaq / An-Nas 3/3 automatic sequence.

Gate 01 remains pending until the complete file inventory is present and checked. These documentation additions do not authorize implementation, publication, merge, or release.
