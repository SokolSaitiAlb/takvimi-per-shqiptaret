# RELIGIOUS.REVIEW.01 — TODO CHECKLIST

**Repository:** SokolSaitiAlb/takvimi-per-shqiptaret  
**Branch:** `docs/religious-review-01`  
**Status:** Documentation planning  
**Rule:** Check an item only when evidence exists. Do not mark work complete based on intention.

## A. Branch and scope control

- [x] Dedicated documentation branch created.
- [x] Branch base verified against `main` at creation.
- [ ] Confirm only the three authorized documentation files are changed.
- [ ] Confirm no application source, resource, build, dependency, or configuration files are changed.
- [ ] Confirm no unrelated branch or pull request was modified.
- [ ] Confirm PR #35 remains DRAFT / OPEN / NOT MERGED.

## B. Religious review package preparation

- [ ] Consolidate AUTHENTICITY.01 content IDs and source references.
- [ ] Consolidate DHIKR.AUTHENTICITY.02 content IDs and source references.
- [ ] Consolidate DHIKR.AUTHENTICITY.03 content IDs and source references.
- [ ] Verify every Arabic text against the cited primary source.
- [ ] Verify each hadith number and collection/edition reference.
- [ ] Record grading with the scholar/source responsible for that grading.
- [ ] Identify variant chains and materially different gradings.
- [ ] Verify Quranic verse references independently from hadith references.
- [ ] Verify transliteration and Albanian translation.
- [ ] Verify repetition counts and timing claims.
- [ ] Mark unresolved evidence as NEEDS_MORE_EVIDENCE or DEFERRED.
- [ ] Prepare an individual decision form for every content ID.

## C. Qualified reviewer

- [ ] Identify an appropriately qualified imam or hadith scholar.
- [ ] Confirm reviewer consent to review the material.
- [ ] Send the complete versioned package.
- [ ] Record the submission date and package version.
- [ ] Record reviewer identity and qualifications with permission.
- [ ] Obtain written decisions per content ID.
- [ ] Preserve corrections and scholarly disagreements.

## D. Decision processing

For every content ID:
- [ ] Source checked and recorded.
- [ ] Arabic wording checked.
- [ ] Transliteration checked.
- [ ] Albanian translation checked.
- [ ] Context and occasion checked.
- [ ] Repetition count checked or marked not applicable.
- [ ] Hadith grading checked or marked not applicable.
- [ ] Decision recorded: APPROVED / APPROVED_WITH_CORRECTIONS / NEEDS_MORE_EVIDENCE / DISPUTED / REJECTED / DEFERRED.
- [ ] Conditions and required corrections recorded.
- [ ] Reviewer date and evidence reference recorded.

## E. Approved catalog

- [ ] Only individually APPROVED entries included.
- [ ] APPROVED_WITH_CORRECTIONS entries included only after corrections are verified.
- [ ] Rejected, disputed, deferred, and unresolved entries excluded.
- [ ] Quran and hadith sources clearly distinguished.
- [ ] Arabic source text preserved exactly.
- [ ] Source and reviewer metadata retained.
- [ ] Catalog version and change history recorded.

## F. Technical specification — blocked until Gate 03

- [ ] Read-only audit of existing Dhikr implementation.
- [ ] Identify models, repositories, DAOs, persistence, and navigation.
- [ ] Identify existing counter behavior and state ownership.
- [ ] Assess schema/migration impact only if required.
- [ ] Specify offline behavior and content integrity.
- [ ] Specify UI and accessibility behavior.
- [ ] Define unit, integration, UI, and regression tests.
- [ ] Document protected modules and forbidden scope.
- [ ] Obtain explicit owner approval for the technical specification.

## G. Implementation — blocked until separate authorization

- [ ] Content model implemented within approved scope.
- [ ] Library UI implemented within approved scope.
- [ ] New counters implemented only where specified.
- [ ] Existing Dhikr behavior preserved.
- [ ] Arabic content integrity tests pass.
- [ ] Source metadata tests pass.
- [ ] Counter boundary and persistence tests pass.
- [ ] UI and accessibility tests pass.
- [ ] No unapproved dependency or database change.
- [ ] No protected-module changes.

## H. Regression and release readiness

- [ ] Prayer Engine regression checks pass.
- [ ] Qibla regression checks pass.
- [ ] Adhan regression checks pass.
- [ ] Quran Reader regression checks pass.
- [ ] WBW and Tafsir regression checks pass.
- [ ] Hifz and progress-data regression checks pass.
- [ ] Existing Dhikr counters regression checks pass.
- [ ] Privacy and backup behavior unchanged.
- [ ] License and redistribution rights checked.
- [ ] Final audit report and residual risks documented.
- [ ] Pull request reviewed.
- [ ] Explicit owner authorization obtained before merge.
- [ ] Explicit owner authorization obtained before release.

## Stop conditions

Stop the phase and report findings if:
- A cited narration cannot be verified.
- Arabic wording differs from the primary source.
- A grading is disputed or incorrectly attributed.
- A required scholar decision is missing.
- Work requires touching a protected module.
- Scope expands beyond the authorized documentation or implementation phase.
- Any unexpected source/configuration change appears.

**Completion rule:** A checkbox is not evidence. Link or identify the evidence supporting every completed item.
