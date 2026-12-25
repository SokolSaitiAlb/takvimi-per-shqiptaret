# RELIGIOUS_REVIEW_CHECKLIST.md

**Project:** Takvimi për Shqiptarët  
**Epic:** RELIGIOUS.REVIEW.01  
**Version:** 1.0.0  
**Status:** PENDING QUALIFIED ISLAMIC REVIEW  
**Implementation / publication:** NOT AUTHORIZED

## 1. Coverage register

| Collection | IDs | Required decisions |
|---|---|---:|
| AUTHENTICITY.01 | DHK-01–06 | 6 |
| AUTHENTICITY.02 — post-prayer | SAL-01–08 | 8 |
| AUTHENTICITY.02 — morning/evening | MOR-01–06 | 6 |
| AUTHENTICITY.02 — daily duas | DUA-01–06 | 6 |
| AUTHENTICITY.03 | FAM-01–02, RIZ-01–02, HOM-01, FOD-01–02, DIF-01 | 8 |
| **Total** | **34 unique IDs** | **34 individual decisions** |

## 2. Per-entry verification

For every ID:
- [ ] Exact Arabic text checked against a primary source.
- [ ] Collection, book/chapter, hadith number or Quran surah/ayah verified.
- [ ] Edition/numbering system recorded where relevant.
- [ ] Narrator and chain/variant checked where applicable.
- [ ] Grading recorded with the scholar/source responsible.
- [ ] Relevant contrary gradings or scholarly disagreements documented.
- [ ] Albanian transliteration checked for pronunciation.
- [ ] Albanian translation checked for semantic accuracy.
- [ ] Occasion and context checked.
- [ ] Repetition count verified or marked NOT APPLICABLE / UNSPECIFIED.
- [ ] Timing claim verified or removed.
- [ ] Reward/virtue claims verified individually.
- [ ] Reviewer decision, date, and conditions recorded.
- [ ] Content version assigned.

## 3. Classification controls

- [ ] Quranic verses are classified as QURAN, not Hadith.
- [ ] Hadith-based duas retain their hadith source and context.
- [ ] Editorial explanations are not presented as transmitted wording.
- [ ] Singular/dual grammatical adaptations are labelled as adaptations.
- [ ] Different narrations and wordings are not merged.
- [ ] Weak or disputed narrations are not labelled Sahih.
- [ ] No item receives approval by association with another item.

## 4. Counter and technical handoff

- [ ] `authenticity_grade` includes grading attribution/evidence or NOT_APPLICABLE for Quran.
- [ ] `counter_target` is a verified positive integer or null.
- [ ] `counter_mode` is FIXED_TARGET or OPEN_ENDED.
- [ ] `religious_review_status` is recorded per ID.
- [ ] `content_version` is recorded per item.
- [ ] Verified 100-count items display initial progress 0/100.
- [ ] Unspecified-count items do not show artificial targets or completion percentages.
- [ ] Counting is manual; progress is local.
- [ ] Counter actions cannot mutate canonical Arabic text.
- [ ] No unsupported virtue/reward claim is displayed.
- [ ] Existing Dhikr counters and the three-surah 3/3 sequence remain unchanged.

## 5. Reviewer and evidence record

- [ ] Reviewer identity and relevant qualification recorded with permission.
- [ ] Date and package version recorded.
- [ ] Source editions and evidence references recorded.
- [ ] Written decision captured for each of the 34 IDs.
- [ ] Corrections and disagreements retained in the audit trail.

## 6. Gate decision

Gate 01 is complete only when all documentation and individual review forms are ready for submission. Gate 02 is complete only when each ID has its own written decision. No religious review status automatically authorizes implementation or publication.

**Current status:** PENDING QUALIFIED REVIEW.
