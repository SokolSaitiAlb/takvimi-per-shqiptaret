# Hadith Reference & Grading Audit

**Date:** 2026-12-21  
**Repository:** `SokolSaitiAlb/takvimi-per-shqiptaret`  
**Base:** `main` at `04342d4229cffb026fe11cafca4686e60e8bf312`  
**Working branch:** `content/dua-hadith-quality-cleanup`  
**Mode:** Content/data audit and corrections. Owner subsequently authorized merge to `main` for internal Android build/device testing only; public release remains blocked pending specialist religious review.

## 1. Executive result

- The legacy `hadithe.json` list now contains **9** distinct entries. The Gabriel-hadith excerpt was removed from this list because the full hadith already exists as Nawawi 2 in the library.
- The library contains **9 physical hadith JSON records**: Bukhari 1, Muslim 1, Nawawi 5, Riyad as-Salihin 1, Topics 1.
- Collection metadata previously declared **98** records while only 9 records existed. The metadata counts have been aligned to the physical inventory: **1 + 1 + 5 + 1 + 1 = 9**.
- Daily content references were updated from the removed `hadith_faith_1` to the existing `hadith_brotherhood_1`; all daily hadith IDs resolve.
- References and grading notes were corrected or qualified where the cited source does not support an unqualified Sahih/Hasan label.
- This is not a formal scholarly takhrij or independent isnad authentication. It is a source-to-record verification against the cited collection pages and the grading text displayed by those sources.

## 2. Legacy list: 9 records

| ID | Source / reference | Grading / qualification |
|---|---|---|
| `hadith_prayer_1` | Jami' at-Tirmidhi 2621 | Tirmidhi: Hasan Sahih Gharib; Darussalam listing: Sahih. |
| `hadith_character_1` | Muwatta Malik, Book 47, Hadith 8 | The Muwatta wording is a balagh report; this route does not present a complete isnad. No independent grade is asserted. |
| `hadith_knowledge_1` | Sunan Ibn Majah 224 | The chain of this Ibn Majah route is graded Da'if Jiddan by Darussalam. Sunnah.com notes that the first sentence is authentic through other routes; do not label this specific chain Hasan. |
| `hadith_family_1` | Jami' at-Tirmidhi 3895 | Tirmidhi: Hasan Gharib Sahih; Darussalam listing: Sahih. The app displays the first portion of the hadith, not the final additional clause. |
| `hadith_charity_1` | Sahih Muslim 2588 | Full matn and Albanian translation now included. |
| `hadith_patience_1` | Sahih al-Bukhari 1283 | Exact reference confirmed; narrator Anas ibn Malik. |
| `hadith_ramadan_1` | Sahih al-Bukhari 38; Sahih Muslim 760a | Muttafaqun 'alayh. |
| `hadith_brotherhood_1` | Sahih al-Bukhari 13; Sahih Muslim 45a | Muttafaqun 'alayh. |
| `hadith_manners_1` | Sahih al-Bukhari 6018 | Full hadith wording now included: neighbour, guest, and speaking good or remaining silent. |

### Important corrections

1. **Prayer:** replaced the vague dual source label with the exact Tirmidhi reference and grading.
2. **Character:** changed the Arabic to match the Muwatta wording `بُعِثْتُ لِأُتَمِّمَ حُسْنَ الْأَخْلَاقِ`; removed the unsupported Abu Huraira attribution and made the balagh/disconnected status explicit.
3. **Knowledge:** removed the incorrect unqualified “Hasan” label. Ibn Majah 224 is not to be presented as an authenticated chain; only the first sentence has corroborating routes.
4. **Charity and manners:** expanded the matn and Albanian translation to match the cited full hadith rather than showing only a fragment.
5. **Gabriel excerpt:** removed `hadith_faith_1` as a duplicate excerpt of the full Nawawi 2 / Sahih Muslim 8a hadith. The day-1 featured hadith now points to `hadith_brotherhood_1`.

## 3. Library: 9 physical records

| File / ID | Verified reference(s) | Displayed authenticity |
|---|---|---|
| Bukhari `bukhari_f_1` | Sahih al-Bukhari 10; related parallel: Sahih Muslim 40 | Sahih al-Bukhari |
| Muslim `muslim_p_1` | Sahih Muslim 223; related parallel: Jami' at-Tirmidhi 3517 | Sahih Muslim |
| Nawawi 1 | Sahih al-Bukhari 1; Sahih Muslim 1907a | Sahih, Muttafaqun 'alayh |
| Nawawi 2 | Sahih Muslim 8a (Hadith of Gabriel); related version: Sahih al-Bukhari 50 | Sahih Muslim |
| Nawawi 3 | Sahih al-Bukhari 8; Sahih Muslim 16b | Sahih, Muttafaqun 'alayh |
| Nawawi 4 | Sahih al-Bukhari 3208; Sahih Muslim 2643a | Sahih, Muttafaqun 'alayh |
| Nawawi 5 | Sahih al-Bukhari 2697; Sahih Muslim 1718a | Sahih, Muttafaqun 'alayh |
| Riyad as-Salihin `riyad_p_1` | Sahih Muslim 2999 | Sahih Muslim |
| Parents topic `topic_parents_1` | Sahih al-Bukhari 5971; Sahih Muslim 2548b | Sahih, Muttafaqun 'alayh |

## 4. Metadata inventory correction

The metadata counts are now aligned with the files that actually exist:

| Collection | Previous declared count | Physical records | Updated count |
|---|---:|---:|---:|
| Bukhari | 24 | 1 | 1 |
| Muslim | 14 | 1 | 1 |
| Nawawi 40 | 5 | 5 | 5 |
| Riyad as-Salihin | 13 | 1 | 1 |
| Topics | 42 | 1 | 1 |
| **Total** | **98** | **9** | **9** |

The Nawawi collection is titled “40 Hadith” but only five hadith files are currently present. Metadata correctly reports five available records; this does not mean the 40-hadith collection is complete. The other collections are likewise partial.

## 5. Source pages checked

Primary collection pages consulted:

- Bukhari 10: https://sunnah.com/bukhari:10
- Muslim 40: https://sunnah.com/muslim:40
- Muslim 223: https://sunnah.com/muslim:223
- Tirmidhi 3517: https://sunnah.com/tirmidhi:3517
- Bukhari 1 / 54: https://sunnah.com/bukhari:1 and https://sunnah.com/bukhari:54
- Muslim 1907a: https://sunnah.com/muslim:1907a
- Muslim 8a: https://sunnah.com/muslim:8a
- Bukhari 50: https://sunnah.com/bukhari:50
- Bukhari 8: https://sunnah.com/bukhari:8
- Muslim 16b: https://sunnah.com/muslim:16b
- Bukhari 3208: https://sunnah.com/bukhari:3208
- Muslim 2643a: https://sunnah.com/muslim:2643a
- Bukhari 2697: https://sunnah.com/bukhari:2697
- Muslim 1718a: https://sunnah.com/muslim:1718a
- Muslim 2999: https://sunnah.com/muslim:2999
- Bukhari 5971: https://sunnah.com/bukhari:5971
- Muslim 2548b: https://sunnah.com/muslim:2548b
- Tirmidhi 2621: https://sunnah.com/tirmidhi:2621
- Tirmidhi 3895: https://sunnah.com/tirmidhi:3895
- Muwatta Malik 47/8: https://sunnah.com/malik/47/8
- Ibn Majah 224: https://sunnah.com/ibnmajah:224
- Bukhari 1283: https://sunnah.com/bukhari:1283
- Bukhari 38: https://sunnah.com/bukhari:38
- Muslim 760a: https://sunnah.com/muslim:760a
- Bukhari 13: https://sunnah.com/bukhari:13
- Muslim 45a: https://sunnah.com/muslim:45a
- Muslim 2588: https://sunnah.com/muslim:2588
- Bukhari 6018: https://sunnah.com/bukhari:6018

## 6. Validation and limitations

- All audited JSON files parsed successfully after the edits.
- Legacy hadith IDs: 9; library hadith IDs: 9; no duplicate IDs within the library.
- All `daily_content.json` hadith references resolve to IDs in `hadithe.json`.
- The metadata sum matches the 9 physical library records.
- The Arabic matn and citation were checked against collection pages; this does not replace a specialist review of every letter, qira'ah/riwayah variant, narrator chain, or Albanian translation.
- No Android build, unit tests, instrumentation tests, or on-device rendering checks were run.
- In `dhikr.json`, the combined Ihlas/Felek/Nas entry currently has empty Arabic and transliteration fields; verify the UI behavior and restore complete text in a separately reviewed content change before treating that item as complete.
- No Kotlin code, prayer calculations, Quran text, Qibla, Adhan, or protected religious modules were changed.

## 7. Owner decision and release boundary

The owner approved merging this content/data correction branch to `main` for internal Android build and Pixel 8a verification. This merge is not approval for public release, Play publication, or religious certification.

Before public release, a qualified hadith reviewer must check the Arabic matn, variants, narrator chains, grading qualifications, transliteration and Albanian translation, especially the Muwatta Malik balagh and Ibn Majah 224 entries. The Ihlas/Felek/Nas combined dhikr entry also needs complete Arabic/transliteration content restored and verified. This report is evidence of source matching and data hygiene, not a religious certification.
