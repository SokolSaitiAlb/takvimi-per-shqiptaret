# DHIKR_AUTHENTICITY_02_CONTENT_SPEC.md

**Project:** Takvimi për Shqiptarët  
**Document ID:** AUTHENTICITY.02 + DHIKR.SPEC.02  
**Version:** 1.0.0  
**Date:** 2026-12-25  
**Status:** DRAFT — PENDING RELIGIOUS REVIEW  
**Implementation:** NOT AUTHORIZED  
**Publication:** NOT AUTHORIZED

## 1. Scope

This document specifies three additional collections:
1. Post-obligatory-prayer Dhikr.
2. Morning and evening Adhkar.
3. Daily Duas.

All entries require individual religious review.

## 2. Post-prayer Dhikr

| ID | Entry | Count | Primary reference |
|---|---|---:|---|
| SAL-01 | Astaghfirullah | 3 | Muslim 591 |
| SAL-02 | Allahumma Antas-Salam | 1 | Muslim 591 |
| SAL-03 | SubhanAllah | 33 | Muslim 597a |
| SAL-04 | Alhamdulillah | 33 | Muslim 597a |
| SAL-05 | Allahu Akbar | 33 | Muslim 597a |
| SAL-06 | Tahlil completion | 1 | Muslim 597a |
| SAL-07 | Ayat al-Kursi | 1 | An-Nasa'i al-Kubra 9848 |
| SAL-08 | Protective surahs | Pending interpretation | Abu Dawud 1523 |

## 3. Morning and evening Adhkar

| ID | Entry | Count | Primary reference |
|---|---|---:|---|
| MOR-01 | Al-Ikhlas | 3 | Abu Dawud 5082 |
| MOR-02 | Al-Falaq | 3 | Abu Dawud 5082 |
| MOR-03 | An-Nas | 3 | Abu Dawud 5082 |
| MOR-04 | Bismillah alladhi la yadurru | 3 | Abu Dawud 5088 |
| MOR-05 | Raditu billahi Rabban | 3, pending grading | Abu Dawud 5072 / Tirmidhi 3389 |
| MOR-06 | Sayyid al-Istighfar | 1 | Bukhari 6306 |

Morning and evening time windows must be independently reviewed and documented.

## 4. Daily Duas

| ID | Occasion | Primary reference |
|---|---|---|
| DUA-01 | Before sleeping | Bukhari 6324 |
| DUA-02 | Upon waking | Bukhari 6324 — reference/wording requires confirmation |
| DUA-03 | Travel | Muslim 1342 |
| DUA-04 | Distress | Tirmidhi 3524 |
| DUA-05 | Asking for ease | Quran 20:25–28 |
| DUA-06 | Leaving home | Abu Dawud 5095 |

## 5. Required content fields

Each entry must contain:
- Unique identifier.
- Arabic original text.
- Albanian transliteration.
- Albanian translation.
- Category and occasion.
- Repetition count or explicitly unspecified.
- Reading time, if useful and non-prescriptive.
- Source collection and reference.
- Narrator, where applicable.
- Authenticity grading with grading authority, where applicable.
- Religious review status.
- Content version.

## 6. Functional requirements

- Arabic text must support RTL rendering.
- Counters must preserve their individual verified targets.
- No artificial religious repetition requirements.
- Local progress persistence.
- Manual counter interaction.
- No automatic completion of religious acts.
- No forced daily streaks.
- Quranic duas must be distinguished from Prophetic narrations.
- Different hadith wordings must remain separate.
- Source references must be accessible from each entry.
- No reward or virtue claim may be displayed unless supported by the relevant reviewed source.

## 7. Religious review requirements

- Verify every Arabic text against the primary source.
- Verify every source reference and edition/numbering system.
- Verify every repetition count.
- Verify morning and evening timing.
- Review the interpretation of Mu'awwidhat.
- Review the grading and variants of Raditu billahi Rabban.
- Review the Ayat al-Kursi narration and exact source.
- Verify Sayyid al-Istighfar against Bukhari 6306.
- Review Albanian translations and transliterations.
- Obtain independent religious approval for each ID.

## 8. Protected application components

No changes are authorized to:
- Prayer Engine.
- Prayer calculations.
- Qibla.
- Adhan.
- Existing post-prayer Dhikr.
- Quran Reader.
- Word-by-Word Quran.
- Tafsir.
- Hifz.
- Existing Dhikr counters.

## 9. Approval lifecycle

PENDING_REVIEW → APPROVED / APPROVED_WITH_CORRECTIONS / NEEDS_MORE_EVIDENCE / DISPUTED / REJECTED / DEFERRED.

PUBLISHED only after explicit owner authorization. Approval of one entry does not approve any other entry.

## 10. Final status

**Documentation:** DRAFTED  
**Hadith verification:** PARTIALLY DOCUMENTED  
**Religious review:** PENDING  
**Implementation:** NOT AUTHORIZED  
**Publication:** NOT AUTHORIZED
