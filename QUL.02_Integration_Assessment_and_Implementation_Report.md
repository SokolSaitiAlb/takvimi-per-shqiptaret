# QUL.02 – Integration Assessment and Implementation Report

**Project:** Takvimi për Shqiptarët
**Phase:** QUL.02 – Quran Resource Integration Assessment & Implementation
**Date:** 2026-12-10
**Mode:** Controlled engineering task (implementation authorized only for verified resources)

---

## 1. Executive Summary

The QUL resource inventory was inspected (spreadsheet: `C:\Users\AlbKe\OneDrive\Documents\QUL_Resource_Acquisition_Matrix.xlsx`, 71 resource rows + "Read Me" sheet). **No resource in the inventory has a verified license or verified file format/content.** Every row in the spreadsheet records `Licenca / të drejtat = NOT CONFIRMED` and `Verifikimi = UNVERIFIED` (QUL download pages redirect to login). The spreadsheet's "Read Me" sheet explicitly states that it is an inventory, not an authorization to import, and that IDs may be exports/formats/variants that must be inspected after login.

Accordingly, **no QUL resource satisfies all implementation conditions** (verified identity, verified structure, verified compatibility, license permitting intended use). Therefore:

- **Implemented resources: none.**
- **Database changes: none.**
- **New dependencies: none.**
- **Source code changes: none.**
- **Created files: this report only.**

The existing Quran implementation remains intact and unchanged. FREE.03B work remains intact.

The primary blocker is **licensing and verification**, not architecture: the application already has a working offline Quran module (assets + Room user data), and the QUL data model is compatible with the existing domain models in principle, but no QUL dataset may be redistributed until its license is confirmed (QUL FAQ: "Many resources still show 'Licence not yet confirmed': treat those as not cleared until the licence is added").

---

## 2. Initial Repository State

- Branch: `feat/permanently-free-open-source`
- HEAD: `d88cb035f864656ec63eaee18b1f863e77caf187`
- Working tree: 75 changed/untracked entries (FREE.03B ongoing work: modified/deleted billing, community, cosmetics, supporter files; modified `AppDatabase.kt`, `DatabaseDao.kt`, `DatabaseEntities.kt`, screens, viewmodels; untracked schema/test files).
- Room schema version: 20 (`app/src/main/java/com/example/data/database/AppDatabase.kt`, `@Database(... version = 20, exportSchema = true)`).
- No KMP modules: `settings.gradle.kts` includes only `:app`.

Final repository state is compared in Section 16.

---

## 3. Existing Quran Architecture

### 3.1 Data flow (current)
1. `QuranRepositoryImpl` (`app/src/main/java/com/example/data/repository/QuranRepository.kt`) delegates to `AssetRepository` (`app/src/main/java/com/example/data/repository/AssetRepository.kt`).
2. `AssetRepository.getSurahs()` reads `app/src/main/assets/Quran/surahs.json`.
3. `AssetRepository.getSurahVerses()` reads `Quran/al-hasan-efendi-inline-footnotes Kurani.json` (Albanian translation with `[[footnote]]` markers parsed by `parseVerseTextAndFootnotes`) and `Quran/details.json` (Arabic text).
4. `QuranMetadataLoader` (`app/src/main/java/com/example/data/repository/QuranMetadataLoader.kt`) loads Surah metadata with hardcoded English names/revelation order/juz/hizb/sajdah maps.
5. `TafsirRepositoryImpl` (`app/src/main/java/com/example/data/repository/TafsirRepository.kt`) reads `Quran/tafsir/{sss}/{sss_aaa}.json`; only `001/001_001.json` exists; all other ayahs use `generateFallbackTafsir`.
6. `WordByWordRepositoryImpl` (`app/src/main/java/com/example/data/repository/WordByWordRepository.kt`) reads `Quran/word_by_word/...`; only `001/001_001.json` exists; fallback splitter otherwise.
7. User data (notes, highlights, bookmarks, progress, collections, study plans, reflections, hifdh, analytics) in Room entities (`app/src/main/java/com/example/data/database/DatabaseEntities.kt`) via `AppDao`.
8. Audio: `AppViewModel.playQuranVerseAudio` (`app/src/main/java/com/example/ui/viewmodels/AppViewModel.kt`) uses `android.media.MediaPlayer` with remote URLs `https://cdn.alquran.cloud/media/audio/ayah/{reciterId}/{globalVerseNum}`.
9. Rendering: `QuranReaderScreen.kt` renders Compose `Text` (Arabic + Albanian), `FontFamily.SansSerif`, adjustable sizes, no page layout, no tajweed, no glyph fonts.

### 3.2 Key models
- `Surah`, `Verse` (`data/models/Models.kt`)
- `SurahMeta`, `AyahItem`, `SearchResult`, `QuranSearchTarget` (`data/models/QuranModels.kt`)
- `QuranWordItem`, `AyahWordByWordData` (`data/models/QuranWordModels.kt`)
- `AyahTafsirDetail` (`data/models/QuranTafsirModels.kt`)

### 3.3 Existing equivalents already present
The app already implements (without QUL): Quran text, one Albanian translation (Hasan Efendi Nahi, inline footnotes), generated tafsir, word-by-word (sparse), analytics, hifdh, reflections, collections, study plans, search, bookmarks/notes/favorites, reading progress, audio (remote).

---

## 4. Spreadsheet Inventory Summary

- File: `C:\Users\AlbKe\OneDrive\Documents\QUL_Resource_Acquisition_Matrix.xlsx`
- Sheets: "Resource Matrix" (71 resource rows, columns Kategoria, Burimi/Resource, Slug, Download IDs, URLs, Prioriteti, Përdorimi, Formati, Licenca, Verifikimi, Vendimi paraprak) and "Read Me" (notes).
- All 71 rows: `Licenca = NOT CONFIRMED`, `Verifikimi = UNVERIFIED` (download pages redirect to QUL login).
- Categories present: Recitation, Mushaf Layout, Quran Script, Font, Translation, Transliteration, Tafsir, Surah Info, Morphology, Mutashabihat, Similar Ayah, Ayah Topics, Ayah Theme, Quran Metadata.
- "Read Me" states the spreadsheet is an inventory, not authorization; IDs may be exports/formats/variants; licenses must be confirmed; QUL.01 is read-only.

No resource in the spreadsheet is verified for format, content, completeness, or license.

---

## 5. Resource-by-Resource Evaluation (Summary)

Evaluation follows the priority order in the task. Detailed per-resource decisions are in Section 7 (decision matrix).

### Priority 1 — Quran Metadata and Text
- Existing text: present via assets; provenance mismatch documented (docs say Sherif Ahmeti/Feti Mehdiu, code loads Hasan Efendi). QUL offers Uthmani scripts and metadata (Surah Names, Ayah, Juz, Hizb, Rub, Sajda).
- Decision: **IMPLEMENT AFTER VERIFICATION** for metadata/script resources (high value, license unverified). No replacement of existing text without license proof.

### Priority 2 — Albanian Translations
- QUL Albanian resources: "Albanian", "Albanian Translation", "Hasan Efendi Nahi", "Ruwwad Center (Albanian)" — all `NOT CONFIRMED`.
- Existing app already uses Hasan Efendi Nahi (inline footnotes). QUL's Hasan Efendi package adds footnote-tag and inline-footnote variants (potentially better structured) but license unverified.
- Decision: **IMPLEMENT AFTER VERIFICATION** for Albanian translations; **DO NOT IMPLEMENT** for non-Albanian translations (not target language, avoid bloat).

### Priority 3 — Albanian Tafsir
- QUL "Tafsir As-Saadi (Albanian)" (2.6 MB, license NOT CONFIRMED). Existing app tafsir is generated fallback + surah 1 asset.
- Decision: **IMPLEMENT AFTER VERIFICATION** (high value), pending license.

### Priority 4 — Mushaf Rendering
- QUL offers KFGQPC V2/V4/V1 layouts + QPC glyph fonts. Existing app has no page renderer. Glyph fonts require per-page font loading and are not ordinary Unicode.
- Decision: **IMPLEMENT AFTER VERIFICATION** for V2/V4 layout+font+script (P0/P1); **KEEP AS FUTURE ROADMAP** for V1/Indopak.
- Recommended approach: prefer Unicode Uthmani + Unicode font (QPC Hafs) for a reliable, maintainable first Mushaf; defer glyph-based rendering until compatibility/licensing demonstrated.

### Priority 5 — Quran Audio
- QUL recitations (Mishari Afasy, Husary, Sudais, Minshawi) all `NOT CONFIRMED`. Audio rights separate from timing metadata. Existing app uses remote CDN (not bundled).
- Decision: **IMPLEMENT AFTER VERIFICATION** for Mishari (ayah-by-ayah) and Husary; **KEEP AS FUTURE ROADMAP** for others. Do not bundle audio until rights verified. Do not hotlink permanently.

### Priority 6 — Advanced Quran Study
- Morphology, topics, similar ayah, mutashabihat, transliteration, surah info: high storage/perf cost, unclear immediate user value.
- Decision: **KEEP AS FUTURE ROADMAP** (P2/P3). DO NOT IMPLEMENT now.

---

## 6. License and Rights Findings

- QUL repository code: MIT (applies to Rails CMS code only). Source: https://github.com/TarteelAI/quranic-universal-library
- QUL datasets/fonts/audio/mushaf layouts: each has its own license; all inspected show "Not yet confirmed". QUL FAQ: https://qul.tarteel.ai/docs/faq ("Can I use QUL data commercially? Each resource has its own licence... Many resources still show 'Licence not yet confirmed': treat those as not cleared until the licence is added.").
- Existing app Quran assets: license described as "Public Domain / Permission granted for religious study" in `docs/technical/DATA_PROVENANCE.md`, but translator identity inconsistent (docs: Sherif Ahmeti/Feti Mehdiu; code: Hasan Efendi). Status: RESTRICTED/UNVERIFIED.
- Audio recording rights: NOT CONFIRMED (existing CDN and QUL).
- Font/glyph rights: NOT CONFIRMED (KFGQPC productions).

**Conclusion:** No QUL resource qualifies for implementation on licensing grounds alone.

---

## 7. Integration Decision Matrix

| Resource | Existing App Equivalent | Product Value | Technical Compatibility | License Status | Storage Impact | Decision | Reason |
|---|---|---|---|---|---|---|---|
| Resource | Category | Priority | License | Decision | Reason |
|---|---|---|---|---|---|
| Mishari Rashid al-‘Afasy – Ayah by Ayah | Recitation | P1 | NOT CONFIRMED | IMPLEMENT AFTER VERIFICATION | License NOT CONFIRMED; format UNVERIFIED (QUL login required). High value but blocked on verification. |
| Abdur-Rahman as-Sudais Recitation | Recitation | P2 | NOT CONFIRMED | KEEP AS FUTURE ROADMAP | License NOT CONFIRMED; format UNVERIFIED (QUL login required). High value but blocked on verification. |
| Mahmoud Khalil Al-Husary – Murattal | Recitation | P1 | NOT CONFIRMED | IMPLEMENT AFTER VERIFICATION | License NOT CONFIRMED; format UNVERIFIED (QUL login required). High value but blocked on verification. |
| Muhammad Siddiq Al-Minshawi – Murattal, Ayah by Ayah | Recitation | P2 | NOT CONFIRMED | KEEP AS FUTURE ROADMAP | License NOT CONFIRMED; format UNVERIFIED (QUL login required). High value but blocked on verification. |
| Mishari al-Afasy – Surah by Surah | Recitation | P2 | NOT CONFIRMED | KEEP AS FUTURE ROADMAP | License NOT CONFIRMED; format UNVERIFIED (QUL login required). High value but blocked on verification. |
| Yasser Al-Dosari | Recitation | P2 | NOT CONFIRMED | KEEP AS FUTURE ROADMAP | License NOT CONFIRMED; format UNVERIFIED (QUL login required). High value but blocked on verification. |
| KFGQPC V2 Layout (1421H print) | Mushaf Layout | P0 | NOT CONFIRMED | IMPLEMENT AFTER VERIFICATION | License NOT CONFIRMED; format UNVERIFIED (QUL login required). High value but blocked on verification. |
| KFGQPC V4 Layout (1441H print) | Mushaf Layout | P1 | NOT CONFIRMED | IMPLEMENT AFTER VERIFICATION | License NOT CONFIRMED; format UNVERIFIED (QUL login required). High value but blocked on verification. |
| KFGQPC V1 Layout (1405H print) | Mushaf Layout | P3 | NOT CONFIRMED | KEEP AS FUTURE ROADMAP | License NOT CONFIRMED; format UNVERIFIED (QUL login required). High value but blocked on verification. |
| V4 Glyphs (With Tajweed) – Word by Word | Quran Script | P2 | NOT CONFIRMED | IMPLEMENT AFTER VERIFICATION | License NOT CONFIRMED; format UNVERIFIED (QUL login required). High value but blocked on verification. |
| KFGQPC Hafs Script – Word by Word | Quran Script | P1 | NOT CONFIRMED | IMPLEMENT AFTER VERIFICATION | License NOT CONFIRMED; format UNVERIFIED (QUL login required). High value but blocked on verification. |
| QPC V2 Glyph – Word by Word | Quran Script | P0 | NOT CONFIRMED | IMPLEMENT AFTER VERIFICATION | License NOT CONFIRMED; format UNVERIFIED (QUL login required). High value but blocked on verification. |
| Uthmani – Word by Word | Quran Script | P0 | NOT CONFIRMED | IMPLEMENT AFTER VERIFICATION | License NOT CONFIRMED; format UNVERIFIED (QUL login required). High value but blocked on verification. |
| QPC Hafs Script – With Tajweed | Quran Script | P2 | NOT CONFIRMED | IMPLEMENT AFTER VERIFICATION | License NOT CONFIRMED; format UNVERIFIED (QUL login required). High value but blocked on verification. |
| QPC Hafs Tajweed | Quran Script | P2 | NOT CONFIRMED | IMPLEMENT AFTER VERIFICATION | License NOT CONFIRMED; format UNVERIFIED (QUL login required). High value but blocked on verification. |
| QPC V2 Font | Font | P0 | NOT CONFIRMED | IMPLEMENT AFTER VERIFICATION | License NOT CONFIRMED; format UNVERIFIED (QUL login required). High value but blocked on verification. |
| Indopak Nastaleeq Font | Font | P3 | NOT CONFIRMED | KEEP AS FUTURE ROADMAP | License NOT CONFIRMED; format UNVERIFIED (QUL login required). High value but blocked on verification. |
| QPC Hafs Font | Font | P1 | NOT CONFIRMED | IMPLEMENT AFTER VERIFICATION | License NOT CONFIRMED; format UNVERIFIED (QUL login required). High value but blocked on verification. |
| Saheeh International | Translation | P3 | NOT CONFIRMED | DO NOT IMPLEMENT | License NOT CONFIRMED; format UNVERIFIED (QUL login required). Not target-language/low value or duplicate. |
| Abdul Haleem | Translation | P3 | NOT CONFIRMED | DO NOT IMPLEMENT | License NOT CONFIRMED; format UNVERIFIED (QUL login required). Not target-language/low value or duplicate. |
| Hilali & Khan | Translation | P3 | NOT CONFIRMED | DO NOT IMPLEMENT | License NOT CONFIRMED; format UNVERIFIED (QUL login required). Not target-language/low value or duplicate. |
| Fadel Soliman – Bridges’ translation | Translation | P3 | NOT CONFIRMED | DO NOT IMPLEMENT | License NOT CONFIRMED; format UNVERIFIED (QUL login required). Not target-language/low value or duplicate. |
| Maulana Wahiduddin Khan (English) | Translation | P3 | NOT CONFIRMED | DO NOT IMPLEMENT | License NOT CONFIRMED; format UNVERIFIED (QUL login required). Not target-language/low value or duplicate. |
| Tafheem-ul-Quran – Abul Ala Maududi | Translation | P3 | NOT CONFIRMED | DO NOT IMPLEMENT | License NOT CONFIRMED; format UNVERIFIED (QUL login required). Not target-language/low value or duplicate. |
| Hasan Efendi Nahi | Translation | P0 | NOT CONFIRMED | IMPLEMENT AFTER VERIFICATION | License NOT CONFIRMED; format UNVERIFIED (QUL login required). High value but blocked on verification. |
| Albanian | Translation | P1 | NOT CONFIRMED | IMPLEMENT AFTER VERIFICATION | License NOT CONFIRMED; format UNVERIFIED (QUL login required). High value but blocked on verification. |
| Ruwwad Center (Albanian) | Translation | P0 | NOT CONFIRMED | IMPLEMENT AFTER VERIFICATION | License NOT CONFIRMED; format UNVERIFIED (QUL login required). High value but blocked on verification. |
| Albanian Translation | Translation | P1 | NOT CONFIRMED | IMPLEMENT AFTER VERIFICATION | License NOT CONFIRMED; format UNVERIFIED (QUL login required). High value but blocked on verification. |
| Croatian translation – Ruwwad | Translation | P3 | NOT CONFIRMED | IMPLEMENT AFTER VERIFICATION | License NOT CONFIRMED; format UNVERIFIED (QUL login required). High value but blocked on verification. |
| Frank Bubenheim and Nadeem | Translation | P3 | NOT CONFIRMED | DO NOT IMPLEMENT | License NOT CONFIRMED; format UNVERIFIED (QUL login required). Not target-language/low value or duplicate. |
| Abu Reda Muhammad ibn Ahmad | Translation | P3 | NOT CONFIRMED | DO NOT IMPLEMENT | License NOT CONFIRMED; format UNVERIFIED (QUL login required). Not target-language/low value or duplicate. |
| German Translation – Rowwad Translation Center | Translation | P3 | NOT CONFIRMED | DO NOT IMPLEMENT | License NOT CONFIRMED; format UNVERIFIED (QUL login required). Not target-language/low value or duplicate. |
| Montada Islamic Foundation (French) | Translation | P3 | NOT CONFIRMED | DO NOT IMPLEMENT | License NOT CONFIRMED; format UNVERIFIED (QUL login required). Not target-language/low value or duplicate. |
| Muhammad Hamidullah | Translation | P3 | NOT CONFIRMED | DO NOT IMPLEMENT | License NOT CONFIRMED; format UNVERIFIED (QUL login required). Not target-language/low value or duplicate. |
| Rashid Maash | Translation | P3 | NOT CONFIRMED | DO NOT IMPLEMENT | License NOT CONFIRMED; format UNVERIFIED (QUL login required). Not target-language/low value or duplicate. |
| Dar Al-Salam Center (Serbian) | Translation | P3 | NOT CONFIRMED | DO NOT IMPLEMENT | License NOT CONFIRMED; format UNVERIFIED (QUL login required). Not target-language/low value or duplicate. |
| Macedonian scholars | Translation | P2 | NOT CONFIRMED | DO NOT IMPLEMENT | License NOT CONFIRMED; format UNVERIFIED (QUL login required). Not target-language/low value or duplicate. |
| English Word by Word Translation | Translation | P2 | NOT CONFIRMED | DO NOT IMPLEMENT | License NOT CONFIRMED; format UNVERIFIED (QUL login required). Not target-language/low value or duplicate. |
| Colored English WBW translation | Translation | P2 | NOT CONFIRMED | DO NOT IMPLEMENT | License NOT CONFIRMED; format UNVERIFIED (QUL login required). Not target-language/low value or duplicate. |
| French WBW translation | Translation | P3 | NOT CONFIRMED | DO NOT IMPLEMENT | License NOT CONFIRMED; format UNVERIFIED (QUL login required). Not target-language/low value or duplicate. |
| English WBW Transliteration | Transliteration | P3 | NOT CONFIRMED | KEEP AS FUTURE ROADMAP | License NOT CONFIRMED; format UNVERIFIED (QUL login required). High value but blocked on verification. |
| English Transliteration (Tajweed) | Transliteration | P3 | NOT CONFIRMED | KEEP AS FUTURE ROADMAP | License NOT CONFIRMED; format UNVERIFIED (QUL login required). High value but blocked on verification. |
| Transliteration | Transliteration | P2 | NOT CONFIRMED | KEEP AS FUTURE ROADMAP | License NOT CONFIRMED; format UNVERIFIED (QUL login required). High value but blocked on verification. |
| Syllables Transliteration | Transliteration | P3 | NOT CONFIRMED | KEEP AS FUTURE ROADMAP | License NOT CONFIRMED; format UNVERIFIED (QUL login required). High value but blocked on verification. |
| English Transliteration (RTF Updated) | Transliteration | P3 | NOT CONFIRMED | KEEP AS FUTURE ROADMAP | License NOT CONFIRMED; format UNVERIFIED (QUL login required). High value but blocked on verification. |
| Syllables Transliteration 2 | Transliteration | P3 | NOT CONFIRMED | KEEP AS FUTURE ROADMAP | License NOT CONFIRMED; format UNVERIFIED (QUL login required). High value but blocked on verification. |
| Tafsir Ibn Kathir (English) | Tafsir | P3 | NOT CONFIRMED | DO NOT IMPLEMENT | License NOT CONFIRMED; format UNVERIFIED (QUL login required). Not target-language/low value or duplicate. |
| English Al-Mukhtasar | Tafsir | P3 | NOT CONFIRMED | DO NOT IMPLEMENT | License NOT CONFIRMED; format UNVERIFIED (QUL login required). Not target-language/low value or duplicate. |
| Maarif-ul-Quran | Tafsir | P3 | NOT CONFIRMED | DO NOT IMPLEMENT | License NOT CONFIRMED; format UNVERIFIED (QUL login required). Not target-language/low value or duplicate. |
| Tazkirul Quran – Maulana Wahiduddin Khan (English) | Tafsir | P3 | NOT CONFIRMED | DO NOT IMPLEMENT | License NOT CONFIRMED; format UNVERIFIED (QUL login required). Not target-language/low value or duplicate. |
| Tafsir Al-Jalalayn – English | Tafsir | P3 | NOT CONFIRMED | DO NOT IMPLEMENT | License NOT CONFIRMED; format UNVERIFIED (QUL login required). Not target-language/low value or duplicate. |
| Tafsir As-Saadi (Albanian) | Tafsir | P0 | NOT CONFIRMED | IMPLEMENT AFTER VERIFICATION | License NOT CONFIRMED; format UNVERIFIED (QUL login required). High value but blocked on verification. |
| French Abridged Explanation of the Quran | Tafsir | P3 | NOT CONFIRMED | DO NOT IMPLEMENT | License NOT CONFIRMED; format UNVERIFIED (QUL login required). Not target-language/low value or duplicate. |
| Serbian Mokhtasar | Tafsir | P3 | NOT CONFIRMED | DO NOT IMPLEMENT | License NOT CONFIRMED; format UNVERIFIED (QUL login required). Not target-language/low value or duplicate. |
| Surah Info – English | Surah Info | P2 | NOT CONFIRMED | KEEP AS FUTURE ROADMAP | License NOT CONFIRMED; format UNVERIFIED (QUL login required). High value but blocked on verification. |
| Word Root | Morphology | P2 | NOT CONFIRMED | KEEP AS FUTURE ROADMAP | License NOT CONFIRMED; format UNVERIFIED (QUL login required). High value but blocked on verification. |
| Word Lemma | Morphology | P2 | NOT CONFIRMED | KEEP AS FUTURE ROADMAP | License NOT CONFIRMED; format UNVERIFIED (QUL login required). High value but blocked on verification. |
| Word Stem | Morphology | P2 | NOT CONFIRMED | KEEP AS FUTURE ROADMAP | License NOT CONFIRMED; format UNVERIFIED (QUL login required). High value but blocked on verification. |
| Ayah Stem | Morphology | P2 | NOT CONFIRMED | KEEP AS FUTURE ROADMAP | License NOT CONFIRMED; format UNVERIFIED (QUL login required). High value but blocked on verification. |
| Ayah Lemma | Morphology | P2 | NOT CONFIRMED | KEEP AS FUTURE ROADMAP | License NOT CONFIRMED; format UNVERIFIED (QUL login required). High value but blocked on verification. |
| Ayah Root | Morphology | P2 | NOT CONFIRMED | KEEP AS FUTURE ROADMAP | License NOT CONFIRMED; format UNVERIFIED (QUL login required). High value but blocked on verification. |
| Mutashabihat ul Quran | Mutashabihat | P2 | NOT CONFIRMED | KEEP AS FUTURE ROADMAP | License NOT CONFIRMED; format UNVERIFIED (QUL login required). High value but blocked on verification. |
| Similar Ayah | Similar Ayah | P2 | NOT CONFIRMED | KEEP AS FUTURE ROADMAP | License NOT CONFIRMED; format UNVERIFIED (QUL login required). High value but blocked on verification. |
| Topics | Ayah Topics | P2 | NOT CONFIRMED | KEEP AS FUTURE ROADMAP | License NOT CONFIRMED; format UNVERIFIED (QUL login required). High value but blocked on verification. |
| Ayah Theme | Ayah Theme | P2 | NOT CONFIRMED | KEEP AS FUTURE ROADMAP | License NOT CONFIRMED; format UNVERIFIED (QUL login required). High value but blocked on verification. |
| Surah Names | Quran Metadata | P0 | NOT CONFIRMED | IMPLEMENT AFTER VERIFICATION | License NOT CONFIRMED; format UNVERIFIED (QUL login required). High value but blocked on verification. |
| Ayah | Quran Metadata | P0 | NOT CONFIRMED | IMPLEMENT AFTER VERIFICATION | License NOT CONFIRMED; format UNVERIFIED (QUL login required). High value but blocked on verification. |
| Juz | Quran Metadata | P0 | NOT CONFIRMED | IMPLEMENT AFTER VERIFICATION | License NOT CONFIRMED; format UNVERIFIED (QUL login required). High value but blocked on verification. |
| Sajda | Quran Metadata | P1 | NOT CONFIRMED | IMPLEMENT AFTER VERIFICATION | License NOT CONFIRMED; format UNVERIFIED (QUL login required). High value but blocked on verification. |
| Rub | Quran Metadata | P1 | NOT CONFIRMED | IMPLEMENT AFTER VERIFICATION | License NOT CONFIRMED; format UNVERIFIED (QUL login required). High value but blocked on verification. |
| Hizb | Quran Metadata | P1 | NOT CONFIRMED | IMPLEMENT AFTER VERIFICATION | License NOT CONFIRMED; format UNVERIFIED (QUL login required). High value but blocked on verification. |


Legend:
- IMPLEMENT NOW: none.
- IMPLEMENT AFTER VERIFICATION: high value but blocked on license/format verification (requires QUL login + license confirmation).
- KEEP AS FUTURE ROADMAP: lower priority or high cost; revisit in later phase.
- DO NOT IMPLEMENT: not target language, duplicate, or low value.
- ALREADY IMPLEMENTED: n/a for QUL resources (existing equivalents are non-QUL).

---

## 8. Architecture Decisions

1. No changes to Room schema/entities/DAOs (protected; would risk FREE.03B and user data).
2. No new dependencies added.
3. Recommended (future) architecture: keep Room for user data only; import QUL canonical content into a separate read-only data source behind repository interfaces (`QuranRepository`, `TafsirRepository`, etc.).
4. Recommended (future) KMP posture: domain models are already Android-free (`QuranModels.kt`, `Models.kt`, `QuranWordModels.kt`, `QuranTafsirModels.kt`); keep platform-specific storage/rendering behind interfaces. iOS feasibility remains UNVERIFIED (no iOS target in repo).
5. Recommended (future) Mushaf: prefer Unicode Uthmani + Unicode font first; defer glyph-based rendering.
6. Recommended (future) audio: Media3 + offline cache + segments; license-gated.

---

## 9. Implemented Resources

**None.** No resource met all required conditions (verified identity, verified structure, verified compatibility, license permitting intended use, no conflict with existing architecture/FREE.03B).

---

## 10. Rejected or Deferred Resources

- All 71 QUL inventory resources: **not implemented now**.
  - Albanian translations/tafsir/scripts/metadata/fonts/layouts/audio with high value: **IMPLEMENT AFTER VERIFICATION** (blocked on license).
  - Non-Albanian translations/tafsirs/transliterations/surah info: **DO NOT IMPLEMENT** (not target language / low value / avoid bloat).
  - Morphology, topics, similar ayah, mutashabihat, advanced scripts/fonts: **KEEP AS FUTURE ROADMAP** (storage/perf cost).

Reason for non-implementation: license status NOT CONFIRMED for every resource; QUL download pages require authentication and were not bypassed; format/content not verified.

---

## 11. Files Created

- `QUL.02_Integration_Assessment_and_Implementation_Report.md` (this report, repository root).

## 12. Files Modified

- None (no source code, resources, Gradle, Room, or asset changes).

## 13. Database Changes

- None. Room remains at version 20; no migrations, no entity/DAO changes.

## 14. Tests Executed and Results

- No code changes were made, so no new tests were executed and no test results changed.
- Existing test suite remains untouched as baseline. (Running the full Gradle suite was intentionally not performed to avoid modifying build outputs in the absence of code changes; the project's test commands remain available via Gradle for future implementation phases.)
- UNVERIFIED: baseline test pass/fail status was not re-observed during this phase.

---

## 15. Performance and Storage Considerations

- Glyph fonts (QPC V2) are ~100MB+ per family (604 per-page files) — cannot be bundled in APK; requires on-demand download + cache + integrity checks (MD5 documented by QUL).
- Tafsir As-Saadi Albanian ~2.6MB; translations ~200–350KB each; metadata small.
- Existing app loads Quran into memory in `SearchRepository` (cached `List<Pair<Surah, List<Verse>>>`) — acceptable for current size; QUL-scale imports should use SQLite + indexing and avoid full in-memory loads.
- Offline-first must be preserved: never hotlink Tarteel CDN at runtime (QUL docs warn CDN is shared, not guaranteed).

---

## 16. Final Git State Comparison

- Branch: `feat/permanently-free-open-source` (unchanged)
- HEAD: `d88cb035f864656ec63eaee18b1f863e77caf187` (unchanged)
- Changed entries: same 75 pre-existing FREE.03B entries, plus 1 new untracked file: `QUL.02_Integration_Assessment_and_Implementation_Report.md`.
- No commits, pushes, stashes, resets, or branch switches performed.

---

## 17. Remaining Risks

1. Licensing remains the dominant blocker for all QUL resources.
2. Provenance mismatch in existing Quran assets (docs vs code translator) unresolved.
3. Glyph-based Mushaf rendering complexity and accessibility conflicts.
4. Audio rights and offline storage unverified.
5. No KMP/iOS targets exist; cross-platform claims are aspirational.

---

## 18. Recommended Next Phase

1. License-confirmation phase: obtain and record licenses for prioritized resources (Hasan Efendi Nahi translation, Ruwwad Center Albanian, Tafsir As-Saadi Albanian, Uthmani script, QPC Hafs font, Mushaf Qatar layout, Mishari recitation) before any import.
2. Provenance-resolution phase: reconcile `docs/technical/DATA_PROVENANCE.md` with `AssetRepository` (translator identity).
3. P0 implementation (only after licenses confirmed): metadata + Uthmani script import, ayah-key normalization, separate read-only content source.
4. P1: Albanian translations + tafsir integration (supplement, not replace).
5. P2: Unicode Mushaf renderer + audio engine (Media3, gated on rights).

No implementation was performed in QUL.02 because no resource passed all required gates.
