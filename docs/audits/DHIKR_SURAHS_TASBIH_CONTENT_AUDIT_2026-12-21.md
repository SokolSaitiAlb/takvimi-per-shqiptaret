# Dhikr Surah and Post-Prayer Tasbih Content Update

**Date:** 2026-12-21  
**Repository:** `SokolSaitiAlb/takvimi-per-shqiptaret`  
**Base:** `main`  
**Branch:** `content/dhikr-surahs-and-post-prayer-tasbih`  
**Scope:** Content-only update; no Kotlin/Android source changes.

## 1. Changes

### Morning adhkar
- Replaced the empty combined entry for the three Quls with three distinct records: Al-Ikhlas (112:1–4), Al-Falaq (113:1–5), and An-Nas (114:1–6).
- Added the complete Arabic text, transliteration, and Albanian translation for each surah.
- Each surah has its own repetition count of 3.
- The Arabic text and Albanian wording were taken from the existing Quran module asset `app/src/main/assets/Quran/details.json`; the malformed first Arabic verse of An-Nas in that asset was normalized to the standard verse wording in the adhkar records. The Quran asset itself was not modified.
- The repetition reference remains Sunan at-Tirmidhi 3575 (listed in the existing morning article as Hasan Sahih).

### Post-prayer tasbih
- Split the combined 33/33/33 entry in `dhikr.json` into three independent records:
  - SubhanAllah — 33 repetitions.
  - Alhamdulillah — 33 repetitions.
  - Allahu Akbar — 33 repetitions.
- Split the combined library section into three independent sections, each with its own Arabic phrase, transliteration, Albanian translation, and repetition count of 33.
- Preserved the existing daily-content reference to `dhikr_prayer_1`; it now resolves to the first tasbih record. The other two records remain available in the Dhikr list and the post-prayer library article.

## 2. Source and religious-review boundary

- Quran Arabic and Albanian text are reused from the repository's existing Quran module data; this update does not add a new Quran source or replace Quran assets.
- The repetition count for the three Quls is associated with the existing Tirmidhi 3575 reference.
- The post-prayer tasbih reference is Sahih Muslim 597.
- Transliteration is a reading aid and should be checked by a competent Arabic/Quran reviewer.
- This content update is not a formal tajwid, qira'ah, hadith takhrij, or religious certification. A qualified reviewer should check Arabic orthography, pronunciation/transliteration, Albanian translation, and hadith attribution before public release.

## 3. Validation

- All four inspected JSON files parse successfully.
- Dhikr IDs are unique.
- Morning article section IDs are unique.
- Post-prayer article section IDs are unique.
- All preconfigured daily-content Dhikr references resolve.
- Each of the three Quls has non-empty Arabic, transliteration, and translation and a repetition count of 3.
- Each post-prayer tasbih phrase has its own repetition count of 33.
- No Kotlin/Android code, prayer calculation, Qibla, Adhan, Quran assets, WBW, or Tafsir code was changed.
- Android build, unit/instrumentation tests, navigation checks, and device testing have not been run.

## 4. Release status

This branch is prepared for technical and content review. It is not merged and does not authorize public release. Test on the Android Dhikr screens after merge approval, then obtain religious review before publication.
