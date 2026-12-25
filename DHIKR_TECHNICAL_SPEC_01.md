# DHIKR_TECHNICAL_SPEC_01.md

**Project:** Takvimi për Shqiptarët  
**Document ID:** DHIKR.TECHNICAL.SPEC.01  
**Version:** 1.0.0  
**Date:** 2026-12-25  
**Status:** DRAFT — PENDING OWNER AND TECHNICAL REVIEW  
**Religious approval:** SEPARATE GATE — PENDING  
**Implementation:** NOT AUTHORIZED  
**Publication:** NOT AUTHORIZED  

---

## 1. Purpose and scope

This document defines the technical requirements for future Dhikr content counters and their data fields. It does not approve religious content, authorize implementation, or authorize publication.

The technical specification and religious review are independent approval gates:

1. **Religious gate:** verifies Arabic wording, source attribution, hadith grading, translations, transliterations, repetition counts, and reported virtues for each entry.
2. **Technical gate:** verifies data modeling, counter behavior, local persistence, accessibility, and regression isolation.
3. **Owner authorization:** implementation and publication require separate, explicit approval after the relevant gates are satisfied.

No entry may be treated as religiously approved because its technical specification is complete.

## 2. Required content and state fields

Each applicable Dhikr entry or its associated content/state model must support the following fields:

| Field | Meaning | Requirement |
|---|---|---|
| `authenticity_grade` | Hadith/source authenticity assessment | Record only a verified grading with its attribution and source. Do not infer or invent a grade. For Quranic text or non-hadith content, use an explicit not-applicable representation rather than a fabricated grade. |
| `counter_target` | Repetition target, when one is established | Positive integer for a verified fixed target; `null` when no target is established. |
| `counter_mode` | Counter behavior | `FIXED_TARGET` or `OPEN_ENDED`. |
| `religious_review_status` | Individual religious review state | Track per entry; never inherit approval from another entry. |
| `content_version` | Version of the content record | Version independently of the application release. Increment when the approved content changes. |

Suggested status values must align with the project's religious review protocol, including `PENDING_REVIEW`, `APPROVED`, `APPROVED_WITH_CORRECTIONS`, `NEEDS_MORE_EVIDENCE`, `DISPUTED`, `REJECTED`, and `DEFERRED`. The exact persisted enum and migration strategy require a separate technical design review.

## 3. Counter rules

### 3.1 Fixed-target Dhikr

For an entry whose repetition target is independently verified and approved:

- Set `counter_mode = FIXED_TARGET`.
- Set `counter_target` to the verified positive integer.
- For a target of 100, display initial progress as **0/100**.
- Increase progress only through an explicit user action.
- Do not allow the displayed count to exceed the target.
- Display completion only when the target is reached.
- Do not imply that reaching a UI target independently establishes religious acceptance or completion beyond the verified narration.

### 3.2 Open-ended Dhikr

For an entry without a specified or approved repetition target:

- Set `counter_mode = OPEN_ENDED`.
- Set `counter_target = null`.
- Permit manual repetition counting.
- Do not impose a religious target, artificial completion state, or completion percentage.
- Do not display a progress bar or percentage suggesting a prescribed quantity.

### 3.3 Manual interaction

The counter must support explicit manual increment and decrement. A reset action must require confirmation. Counter controls must not automatically perform religious recitations or claim that a recitation occurred.

### 3.4 Local persistence

Counter progress must be persisted locally and restored consistently after the application is reopened. The implementation design must define behavior for reset, app data removal, backup/restore, and content-version changes before coding begins. No cloud synchronization is implied by this requirement.

### 3.5 Arabic text integrity

Counter interactions must never modify the canonical Arabic source text. The Arabic text, transliteration, translation, source references, and religious review metadata must remain independent of counter state.

The UI must render Arabic with correct right-to-left direction and readable typography. Counter updates must not rewrite, concatenate, truncate, normalize, or otherwise mutate the stored Arabic content.

## 4. Religious content integrity

- No reported virtue or reward may be displayed unless it is supported by the relevant, individually reviewed source.
- Source collection and hadith numbering must be recorded together.
- Hadith grading must include its attribution; disagreements must remain documented.
- Different narrations and wordings must not be merged into a fabricated quotation.
- Quranic verses, Prophetic narrations, and editorial explanations must remain distinguishable.
- Pending or disputed content must not be presented as religiously approved.
- Translation and transliteration must not add claims absent from the source.
- A fixed repetition target may be used only after its religious basis has been reviewed.

## 5. Non-regression and protected existing behavior

New counters must be isolated from existing Dhikr functionality. They must not alter, replace, reset, migrate, or otherwise interfere with:

- Existing post-prayer Dhikr.
- Existing post-prayer SubhanAllah, Alhamdulillah, and Allahu Akbar counters and their approved targets of 33 each.
- Existing Al-Ikhlas, Al-Falaq, and An-Nas counters, including their 3/3 targets.
- Existing automatic transition between those three surahs after the third repetition.
- Existing Dhikr persistence and state.

The following application components also remain protected:

- Prayer Engine and prayer calculations.
- Qibla.
- Adhan.
- Quran Reader.
- Word-by-Word Quran.
- Tafsir.
- Hifz and Hifz progress.

No refactoring, database migration, dependency update, or change to a protected component is authorized by this specification.

## 6. Technical acceptance criteria

- [ ] A verified fixed target of 100 starts at 0/100.
- [ ] An entry without an established target uses open-ended counting.
- [ ] Open-ended entries show no artificial target, percentage, or completion state.
- [ ] Increment and decrement are manual user actions.
- [ ] Reset requires confirmation.
- [ ] Progress persists locally and restores consistently.
- [ ] Counter state is separate from canonical Arabic and other content fields.
- [ ] Arabic RTL rendering remains correct during counter interaction.
- [ ] No unsupported reward claim is displayed.
- [ ] Each entry retains its own religious review status and content version.
- [ ] Regression tests demonstrate that existing post-prayer counters remain unchanged.
- [ ] Regression tests demonstrate that the 3/3 surah sequence and automatic transitions remain unchanged.
- [ ] Protected modules listed in Section 5 are unaffected.

All acceptance checks require test evidence before implementation can be considered complete.

## 7. Approval gates and lifecycle

| Gate | Required evidence | Current state |
|---|---|---|
| Religious review | Individual scholarly decision and evidence for each entry | PENDING |
| Technical design review | Approved data model, persistence behavior, and isolation strategy | PENDING |
| Owner implementation authorization | Explicit approval of the reviewed implementation scope | NOT AUTHORIZED |
| Regression validation | Passing tests and evidence for protected behavior | NOT STARTED |
| Publication authorization | Separate explicit owner approval | NOT AUTHORIZED |

A religious approval does not authorize code changes. A technical approval does not certify religious authenticity. Completion of either gate does not authorize publication.

## 8. Change control

Any proposal to change existing Dhikr behavior or a protected module must be documented separately, reviewed for impact, and explicitly authorized before implementation.

This document is a specification only. It does not authorize source-code changes, database changes, migrations, refactoring, merges, releases, or publication.

---

**Final status:** DRAFT — PENDING RELIGIOUS AND TECHNICAL REVIEW  
**Implementation:** NOT AUTHORIZED  
**Publication:** NOT AUTHORIZED  

**Project principle:** Religious accuracy, content integrity, and non-regression take precedence over feature quantity.


## 9. Explicit field and counter contract addendum

This addendum makes the required fields and counter semantics normative for future technical design:

| Field | Required semantics |
|---|---|
| `authenticity_grade` | Store the assessment and its grading authority/evidence. For Quranic entries, use NOT_APPLICABLE; never fabricate a hadith grade. |
| `counter_target` | Nullable. A positive integer only when a fixed repetition count is supported and individually approved. |
| `counter_mode` | `FIXED_TARGET` when a verified target exists; otherwise `OPEN_ENDED`. |
| `religious_review_status` | Per-entry lifecycle; no collection-level inheritance of approval. |
| `content_version` | Independent content version, changed whenever approved content or its metadata is revised. |

Additional counter invariants:

1. A fixed target of 100 begins at 0/100.
2. An open-ended counter has no target, percentage, or artificial completion state.
3. Increment/decrement are manual; no automatic recitation or completion.
4. Progress is stored locally and restored after app restart.
5. Reset requires an explicit user action and confirmation.
6. Counter state is stored separately from Arabic text and all source/content fields.
7. No reward, virtue, or promised outcome is shown unless the exact claim is supported by the individually reviewed source.
8. New counter state must be isolated from all existing Dhikr state.

Protected regression contract:
- Existing post-prayer Dhikr and its current 33-count counters remain unchanged.
- Existing Al-Ikhlas, Al-Falaq, and An-Nas counters retain 3/3 targets and the current automatic transition behavior.
- No shared-state refactor, reset, migration, or data rewrite may affect those counters.

This addendum is a requirements record only. It does not authorize implementation or schema changes.
