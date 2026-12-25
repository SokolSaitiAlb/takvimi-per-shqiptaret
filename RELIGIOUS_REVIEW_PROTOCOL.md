# RELIGIOUS REVIEW PROTOCOL

**Project:** Takvimi për Shqiptarët  
**Protocol ID:** RELIGIOUS.REVIEW.01  
**Version:** 1.0  
**Status:** Pending qualified scholar review

## 1. Purpose

This protocol defines how Quranic verses, adhkar, duas, and hadith-based claims are reviewed before they can be considered for inclusion in the application.

It is a documentation and quality-control process. It is not a fatwa, ijazah, institutional endorsement, or substitute for a qualified scholar's judgment.

## 2. Non-negotiable principles

1. Religious accuracy takes priority over content quantity.
2. Every proposed content item receives an individual decision.
3. Arabic source wording must not be silently rewritten.
4. Quranic text, hadith wording, translation, transliteration, and editorial explanation must be distinguishable.
5. A hadith grade must be attributed to the scholar or grading source that issued it.
6. Differences in chains, editions, numbering, or scholarly grading must be documented.
7. Repetition counts, timing, virtues, and promised outcomes require evidence.
8. Unverified or disputed content remains blocked from publication.
9. Corrections must be traceable; no silent substitution of religious wording.
10. No implementation or publication follows automatically from scholarly review.

## 3. Content classification

Each entry must be classified as one of:

- **QURAN:** Exact Quranic verse or passage, with surah and ayah reference.
- **HADITH:** Prophetic report, with collection, identifier, relevant wording, and grading evidence.
- **DUA_FROM_HADITH:** Supplication reported in a hadith; retain the hadith source and context.
- **EDITORIAL_EXPLANATION:** Explanatory text written by the project; never present it as revelation or Prophetic wording.

A Quranic dua must not be labeled as a hadith. A commonly used supplication must not be attributed to the Prophet ﷺ without evidence.

## 4. Required record for each content ID

Each record must include:

- Stable content ID and title.
- Content classification.
- Exact Arabic text and source location.
- Collection, book/chapter, hadith number, or Quran surah/ayah.
- Edition or numbering system where relevant.
- Variant wording or chain information where relevant.
- Hadith grading, grading authority, and cited source; or not applicable for Quran.
- Transliteration and Albanian translation.
- Context, occasion, and any timing claim.
- Repetition count and its evidence, or not applicable.
- Reviewer decision, date, and conditions.
- Evidence links or bibliographic details.
- Change history.

## 5. Review workflow

### Step 1 — Evidence preparation
The project prepares the source text, references, variants, translations, and known uncertainties. Project research is preliminary and does not equal scholarly approval.

### Step 2 — Qualified review
A qualified imam or scholar with relevant hadith knowledge reviews each item. The reviewer is asked to identify the source actually checked, not merely approve a combined list.

### Step 3 — Individual decision
The reviewer assigns one status to each content ID:

| Status | Meaning |
|---|---|
| APPROVED | Accepted as submitted for the stated use |
| APPROVED_WITH_CORRECTIONS | Accepted only after specified corrections |
| NEEDS_MORE_EVIDENCE | Additional evidence or source verification required |
| DISPUTED | Material scholarly disagreement requires documentation |
| REJECTED | Not accepted for the proposed use |
| DEFERRED | No decision at this time |

### Step 4 — Editorial correction
Corrections are applied only against the reviewer's written instructions. The corrected entry is checked against the decision record.

### Step 5 — Catalog gate
Only APPROVED entries, and APPROVED_WITH_CORRECTIONS entries whose corrections have been verified, may enter the approved content catalog.

### Step 6 — Separate technical and owner approval
Religious approval does not authorize code changes, database changes, application publication, or release. Technical specification and implementation require separate owner authorization.

## 6. Hadith grading and disagreement policy

- Never label a narration simply “Sahih” without recording whose grading is being represented.
- Do not conflate different chains or variants.
- Do not suppress a relevant contrary grading.
- If a collection's compiler grading differs from a later scholar's grading, record both accurately.
- If the reviewer cannot resolve a material issue, use NEEDS_MORE_EVIDENCE, DISPUTED, or DEFERRED.
- Do not infer authenticity from a website's presentation, popularity, or inclusion in a secondary collection.
- Hadith numbering can vary by edition; record enough bibliographic detail to identify the report.

## 7. Arabic, transliteration, and translation

- Arabic text is checked character-by-character against the cited source.
- Diacritics and orthographic variants are documented where relevant.
- Grammatical adaptations for singular, dual, masculine, or feminine use must be labeled as adaptations, not exact hadith quotations.
- Transliteration must support accurate pronunciation and remain consistent.
- Albanian translation must preserve meaning without adding unsupported promises or claims.
- Explanatory notes must be visually and semantically separated from the transmitted text.

## 8. Repetition, timing, and virtue claims

- A fixed count is included only when supported by the reviewed source.
- A timing window is included only when supported by the reviewed source.
- Do not invent a counter target for a supplication without a transmitted count.
- Do not turn a general virtue into a guaranteed worldly outcome.
- Do not claim guaranteed debt cancellation, healing, protection, or provision beyond what the evidence actually states.
- If the source does not establish a count or timing, display no fixed count or mark it as unspecified.

## 9. Reviewer decision form

**Content ID:**  
**Reviewer name and qualification:**  
**Review date:**  
**Source(s) checked:**  
**Chain / variant / edition:**  
**Hadith grading and authority (if applicable):**  
**Arabic text:** APPROVED / CORRECTION REQUIRED  
**Transliteration:** APPROVED / CORRECTION REQUIRED  
**Albanian translation:** APPROVED / CORRECTION REQUIRED  
**Context and use:** APPROVED / CORRECTION REQUIRED  
**Repetition / timing:** VERIFIED / NOT VERIFIED / NOT APPLICABLE  
**Decision:** APPROVED / APPROVED_WITH_CORRECTIONS / NEEDS_MORE_EVIDENCE / DISPUTED / REJECTED / DEFERRED  
**Required corrections and conditions:**  
**Evidence / notes:**  
**Reviewer confirmation:**  

## 10. Publication and implementation gates

No entry is eligible for the approved catalog until its individual review decision is recorded.

No technical implementation begins until:
1. The approved catalog is complete.
2. A read-only technical audit has identified the existing Dhikr architecture and protected boundaries.
3. A technical specification has been reviewed.
4. The project owner explicitly authorizes implementation.

No merge or release occurs without separate explicit owner authorization.

## 11. Protected application areas

This protocol does not authorize changes to:
- Prayer Engine and prayer-time calculations
- Qibla
- Adhan
- Quran Reader
- Word-by-Word Quran (WBW)
- Tafsir
- Hifz and Hifz progress data
- Existing Dhikr behavior and counters
- Privacy, backup, or unrelated application modules

PR #35 remains DRAFT / OPEN / NOT MERGED unless explicitly changed by the project owner.

## 12. Current decision

**Protocol status:** PENDING QUALIFIED SCHOLAR REVIEW  
**Content publication:** NOT AUTHORIZED  
**Application implementation:** NOT AUTHORIZED  
**Merge / release:** NOT AUTHORIZED

The governing principle is: **Religious accuracy before content quantity.**


## 13. Required collection-specific review coverage

The review package must contain individual decisions for all 34 IDs:

- AUTHENTICITY.01: DHK-01–06.
- AUTHENTICITY.02: SAL-01–08, MOR-01–06, DUA-01–06.
- AUTHENTICITY.03: FAM-01–02, RIZ-01–02, HOM-01, FOD-01–02, DIF-01.

SAL, MOR, DUA, and AUTHENTICITY.03 entries must not be approved by association with another entry. DUA-05 (Quran 20:25–28) and FAM-02 (Quran 25:74) are Quranic supplications and must be reviewed against the Quran text, not assigned hadith grading.

## 14. Technical metadata and counter contract

The technical record must support:

- `authenticity_grade`: grading/assessment with its authority and evidence; not applicable for Quranic text.
- `counter_target`: verified positive integer or null.
- `counter_mode`: `FIXED_TARGET` or `OPEN_ENDED`.
- `religious_review_status`: an individual status for each content ID.
- `content_version`: independently versioned content record.

A verified target of 100 displays 0/100 initially. An item with no prescribed count must not receive an artificial target, percentage, or completion state. Counting is manual and locally persisted. Counter interaction must not alter canonical Arabic text. No reward or virtue claim may appear unless supported by the relevant reviewed source.

New counters must not alter existing post-prayer Dhikr behavior, the existing 33-count counters, or the Al-Ikhlas, Al-Falaq, and An-Nas counters and their 3/3 automatic sequence. These are protected regression boundaries.

This technical contract is separate from religious review. Neither gate authorizes implementation or publication.
