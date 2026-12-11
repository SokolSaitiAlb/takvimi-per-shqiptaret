# QUL.04 – Integration Architecture and Implementation Plan

**Project:** Takvimi për Shqiptarët
**Phase:** QUL.04 – Quran Integration Architecture & Implementation Planning
**Mode:** Read-only architecture and planning (no implementation)
**Repository:** `C:\Users\AlbKe\orca\takvimi-per-shqiptaret`
**QUL bundle:** `C:\Users\AlbKe\OneDrive\Documents\qul-bundle`

---

## 1. Executive Summary

This plan proposes an incremental, non-destructive integration of validated QUL resources into the existing Android application. The repository is currently Android-only (`settings.gradle.kts` includes only `:app`); no KMP/iOS targets exist. Room remains at version 20 and stores user-owned data only. Canonical Quran content is currently loaded from APK assets.

Key decisions:
- Keep canonical Quran content separate from user-owned data.
- Do not modify Room schema for canonical content; use a separate read-only content source (assets/SQLite) behind repository interfaces.
- Prefer Unicode Uthmani text rendering first; defer glyph-based Mushaf rendering until a coherent, licensed package exists.
- Multi-translation architecture must be additive and must not overwrite the existing Hasan Efendi Nahi translation or user data.
- Audio integration remains blocked on recording rights; design Media3-based engine but do not add dependencies now.
- All QUL resources remain `UNCONFIRMED – NOT CLEARED FOR REDISTRIBUTION`; licensing is a hard gate for every phase.

No implementation is authorized by this document.

---

## 2. Verified Current Architecture

### 2.1 Entry points and modules
- `QuranRepository` / `QuranRepositoryImpl` (`app/src/main/java/com/example/data/repository/QuranRepository.kt`): surah/verse access, metadata, search, reading sessions/stats.
- `AssetRepository` (`app/src/main/java/com/example/data/repository/AssetRepository.kt`): loads `Quran/surahs.json`, `Quran/al-hasan-efendi-inline-footnotes Kurani.json`, `Quran/details.json`, tafsir and word_by_word from assets.
- `QuranMetadataLoader` (`app/src/main/java/com/example/data/repository/QuranMetadataLoader.kt`): loads surah metadata with hardcoded English names/revelation order/juz/hizb/sajdah.
- `TafsirRepositoryImpl` (`app/src/main/java/com/example/data/repository/TafsirRepository.kt`): reads `quran/tafsir/{sss}/{sss_aaa}.json`; falls back to `generateFallbackTafsir`.
- `WordByWordRepositoryImpl` (`app/src/main/java/com/example/data/repository/WordByWordRepository.kt`): reads `quran/word_by_word/...`; fallback splitter.
- `QuranReaderRepositoryImpl` (`app/src/main/java/com/example/data/repository/QuranReaderRepository.kt`): SharedPreferences + bookmarks/notes/favorites via `AppDao`.
- `SearchRepositoryImpl` (`app/src/main/java/com/example/data/repository/SearchRepository.kt`): in-memory search over cached Quran.
- Room: `AppDatabase` v20 (`app/src/main/java/com/example/data/database/AppDatabase.kt`), entities in `DatabaseEntities.kt` (user data only).
- Audio: `AppViewModel.playQuranVerseAudio` (`app/src/main/java/com/example/ui/viewmodels/AppViewModel.kt`) uses `android.media.MediaPlayer` with remote CDN URLs.
- UI: `QuranReaderScreen.kt` renders Compose `Text` (Arabic + Albanian), `FontFamily.SansSerif`, no page layout, no tajweed, no glyph fonts.
- Navigation: `MainActivity.kt` routes `QuranRoute`, `QuranReaderRoute.Surah`, `QuranStudyRoute`, etc.

### 2.2 Domain models
- `Surah`, `Verse` (`data/models/Models.kt`)
- `SurahMeta`, `AyahItem`, `SearchResult`, `QuranSearchTarget` (`data/models/QuranModels.kt`)
- `QuranWordItem`, `AyahWordByWordData` (`data/models/QuranWordModels.kt`)
- `AyahTafsirDetail` (`data/models/QuranTafsirModels.kt`)

---

## 3. Proposed Content Architecture

### 3.1 Canonical vs user data
**Canonical content (read-only, versioned):**
- Surah metadata, ayah Arabic text, Uthmani text, translations, tafsir, word-by-word, Juz/Hizb/Rub/Sajda, recitation metadata/segments.

**User-owned data (Room v20, mutable):**
- Bookmarks, notes, highlights, reading progress, memorization progress, collections, study plans, reflections.

Principle: canonical content and user data are separate. User records are never overwritten by content imports. Room schema is not modified for canonical content.

### 3.2 Storage strategy per category
| Category | Recommended storage | Rationale |
|---|---|---|
| Surah/ayah metadata | Read-only SQLite or in-memory from JSON | Small, query-heavy |
| Uthmani/word-by-word text | Read-only SQLite or bundled JSON | Large but structured |
| Translations | Read-only SQLite (one table per translation) | Clean separation, multi-translation |
| Tafsir | Read-only SQLite | Large text, grouped ayahs |
| Juz/Hizb/Rub/Sajda | Read-only SQLite/JSON | Small |
| Recitation metadata/segments | Read-only SQLite | Timing data, large |
| Audio files | On-demand download + local cache | Rights-gated, large |
| Mushaf layouts/fonts | On-demand download + local cache | Very large (fonts ~100MB+) |
| User data | Room (existing) | Already established |

---

## 4. Data Mapping Specification

### 4.1 Identifiers
- `AyahKey`: normalized `surah:ayah` (e.g. `2:255`). Currently implicit (two Int fields). Proposed value type for correctness; **not implemented**.
- `WordLocation`: `surah:ayah:word` (e.g. `1:1:2`). Currently `QuranWordItem.position` only.
- Global word ID: QUL `id` (1..83668) in word-by-word DB. Existing `WordProgressEntity.wordId` uses `"1_1_1"` string. Reconciliation requires a migration plan to preserve user progress; **not implemented**.

### 4.2 Mapping table
| QUL field | Existing field | Transform |
|---|---|---|
| `verse_key` / `ayah_key` | `surahNumber`+`verseNumber` | Normalize to `AyahKey` |
| `location` (word) | `QuranWordItem.position` | Add `wordLocation` |
| `id` (global word) | `WordProgressEntity.wordId` | Map with migration plan |
| Translation `text` | `AyahItem.translationSq` | Multi-translation container |
| Translation footnote variants | `Verse.footnotes` | Map tags to list |
| Tafsir `ayah_key`/`group_ayah_key`/`ayah_keys` | `AyahTafsirDetail.surah/ayah` | Grouped ayah handling |
| Juz/Hizb/Rub/Sajda | `SurahMeta.juzStart/hizbStart`, `AyahItem.juz/hizb/page` | Replace placeholder page values |
| Reciter ID | `AppViewModel` reciter list | Map to new reciter registry |
| Audio URL | `cdn.alquran.cloud` URLs | Use QUL CDN URLs or downloaded files |
| Segments | None | New word-timing model |

### 4.3 Recitation DB conversion strategy
The recitation SQLite DB stores `ayah_number` as a **global verse index**, not per-surah ayah number. Safe conversion:
1. Parse `audio_url` (pattern `.../SSSAAA.mp3`) to obtain canonical `surah:ayah`.
2. Or join with canonical ayah metadata by row order (row n corresponds to nth ayah in canonical order) — less safe, use URL parsing.
3. Validate that parsed keys exactly match the canonical 6,236 set (0 missing/extra) before use.
4. Never use `ayah_number` column directly as per-surah ayah number.

### 4.4 Multi-translation architecture
- Add a `Translation` domain model: `id`, `translatorName`, `language`, `source`, `text`, `footnotes`.
- Store translations in a read-only content source keyed by `AyahKey` + `translationId`.
- UI: selectable translator; display one at a time; no mixing.
- Existing `AyahItem.translationSq` remains as the current default (Hasan Efendi) until a migration decision is made.
- Provenance discrepancy (docs say Sherif Ahmeti/Feti Mehdiu, code loads Hasan Efendi) remains unresolved; do not resolve by assumption.

---

## 5. Albanian Translations and Tafsir

| Candidate | Format | Coverage | Footnotes | Compatibility | Coexistence | Blocker |
|---|---|---|---|---|---|---|
| Hasan Efendi Nahi (simple/footnote-tags/inline/chunks) | JSON+SQLite | 6,236 | Yes (multiple variants) | High (matches existing) | Yes | License UNCONFIRMED |
| Sherif Ahmeti (Albanian Translation) | JSON+SQLite | 6,236 | No (simple) | High | Yes | License UNCONFIRMED; provenance unresolved |
| Generic Albanian | JSON+SQLite | 6,236 | No | High | Yes | License UNCONFIRMED; translator unknown |
| Ruwwad Center Albanian | JSON (6,236) / DB (18,708, contaminated) | 6,236 (JSON) | No | High | Yes | License UNCONFIRMED; DB unusable without language filtering |
| Tafsir As-Saadi Albanian | JSON+SQLite | 6,236 | HTML tags, grouped ayahs | High | Yes (separate source) | License UNCONFIRMED |

Recommendation: multi-translation architecture with per-translator identity and attribution; do not overwrite existing content.

---

## 6. Arabic Script and Mushaf Strategy

### Options
A. **Dynamic Unicode Uthmani Reader** (recommended first):
- Uses Uthmani word-by-word Unicode text + a Unicode Arabic font (e.g. QPC Hafs).
- Pros: reliable, searchable, selectable, accessible, RTL shaping via Android text engine.
- Cons: not page-faithful.

B. **Page-faithful glyph-based Mushaf** (deferred):
- Requires coherent version-matched layout + glyph script + per-page fonts.
- Current bundle is incoherent (V4 layout + V2 glyphs/font).
- Pros: visual fidelity.
- Cons: per-page font loading, memory, accessibility conflicts, licensing.

C. **Future coherent licensed package** (goal):
- Obtain matching V4 layout + V4 glyph script + V4 tajweed font, or V2 layout + V2 glyphs + V2 font.
- Only implement after version coherence and license verification.

### Incremental approach
1. Phase B: Unicode Uthmani reader with proper Arabic font, RTL, diacritics, search.
2. Phase H: evaluate glyph-based Mushaf only after coherent package + license.

### Consequences
- Text selection/copy/paste: works in A, not in B (glyphs are PUA).
- Search: works in A (Unicode), not in B without underlying text mapping.
- Accessibility: A supports dynamic font scaling; B conflicts with fixed page geometry.
- Word highlighting: feasible in both, but B requires glyph-to-word mapping.
- Tajweed: possible in A via color spans; B requires V4 tajweed font.
- Page fidelity: only B.
- Font licensing: A needs one Unicode font; B needs 604 per-page fonts (large, license-gated).

---

## 7. Audio Architecture

Recommended future Android architecture (not implemented now):
- Media3 (ExoPlayer) + `MediaSessionService` for background playback and notification controls.
- `QuranAudioEngine` interface: playAyah, playRange, pause/resume/stop, seek, repeat mode (NONE/AYAH/RANGE), speed, state flow.
- Segment-driven word highlighting via QUL `segments` (timestamp arrays).
- `AudioCache`: download + store + integrity check; engine prefers cached file.
- Reciter registry mapped from QUL reciter IDs.
- Persistence of playback state (surah, ayah, position, reciter, repeat mode).

Rights separation:
- Recording rights: UNCONFIRMED.
- CDN delivery: QUL docs warn CDN is shared, not guaranteed; download and self-host after rights verification.
- Timing metadata rights: UNCONFIRMED (do not assume metadata rights grant audio rights).

No audio download, integration or dependency change is permitted in this phase.

---

## 8. Search and Advanced Quran Functionality

### Core (Phase F)
- Arabic search (Unicode contains → later FTS).
- Albanian translation search.
- Multi-translation search (only after multi-translation support).
- Tafsir search.

### Advanced (Phase I, product-gated)
- Word-by-word lookup (Uthmani/QPC V2 glyph).
- Morphology (roots/lemmas/stems) — large storage; needs demonstrated product need.
- Topics and themes.
- Similar ayahs and mutashabihat.

Avoid adding large datasets without demonstrated product need. Keep advanced features behind a separate study module.

---

## 9. Licensing Clearance Matrix

| Resource (QUL ID) | Local path | Technical status | Attribution | Redistribution | Commercial | Offline bundle | Required evidence | Clearance |
|---|---|---|---|---|---|---|---|---|
| Hasan Efendi Nahi (765-788) | `translation/hasan-efendi-nahi/` | Valid | Unknown | Unknown | Unknown | Unknown | Explicit license from QUL/author | UNCONFIRMED |
| Sherif Ahmeti (303/304) | `translation/albanian-translation/` | Valid | Unknown | Unknown | Unknown | Unknown | Explicit license | UNCONFIRMED |
| Generic Albanian (249/250) | `translation/albanian/` | Valid | Unknown | Unknown | Unknown | Unknown | Explicit license + translator identity | UNCONFIRMED |
| Ruwwad Center Albanian (755/756) | `translation/ruwwad-center-albanian/` | Valid (JSON) / Contaminated (DB) | Unknown | Unknown | Unknown | Unknown | Explicit license | UNCONFIRMED |
| Tafsir As-Saadi Albanian (741/742) | `tafsir/tafsir-as-saadi-albanian/` | Valid | Unknown | Unknown | Unknown | Unknown | Explicit license | UNCONFIRMED |
| Uthmani WbW (93/94) | `quran-script/uthmani-word-by-word/` | Valid | Unknown | Unknown | Unknown | Unknown | Explicit license | UNCONFIRMED |
| QPC V2 Glyph (589/590) | `quran-script/qpc-v2-glyph-word-by-word/` | Valid | Unknown | Unknown | Unknown | Unknown | Explicit license + version coherence | UNCONFIRMED |
| QPC V2 Font (616-618) | `font/qpc-v2-font/` | Valid (604×3) | Unknown | Unknown | Unknown | Unknown | KFGQPC redistribution terms | UNCONFIRMED |
| KFGQPC V4 Layout (27) | `mushaf-layout/kfgqpc-v4-layout-1441h-print/` | Valid | Unknown | Unknown | Unknown | Unknown | Explicit license + matching glyphs/font | UNCONFIRMED |
| Recitations (209/210, 199/200, 1135/1136) | `recitation/...` | Valid metadata | Unknown | Unknown | Unknown | Unknown | Recording rights + CDN terms | UNCONFIRMED |
| Quran metadata (113-118, 103-106) | `quran-metadata/...` | Valid | Unknown | Unknown | Unknown | Unknown | Explicit license | UNCONFIRMED |
| Morphology/advanced (124-126, 1184-1186, 121, 122/123, 74, 128) | `morphology/`, `mutashabihat/`, etc. | Valid | Unknown | Unknown | Unknown | Unknown | Explicit license | UNCONFIRMED |

All resources remain `UNCONFIRMED – NOT CLEARED FOR REDISTRIBUTION`.

Evidence needed to clear: explicit license text or written permission covering redistribution, commercial use, offline bundling, and attribution requirements.

---

## 10. Phased Implementation Roadmap

### Phase A – Canonical Metadata and Identifiers
- Scope: Import surah metadata, ayah metadata, Juz/Hizb/Rub/Sajda into a read-only content source; introduce `AyahKey`/`WordLocation` value types.
- Resources: Quran metadata (113-118, 103-106).
- Prerequisites: license clearance.
- Modules: `QuranRepositoryImpl`, `QuranMetadataLoader`, new content source.
- Migration impact: none (read-only source).
- Licensing gate: metadata license confirmed.
- Tests: 114 surahs, 6,236 ayahs, 30 juz, 60 hizb, 240 rub, 15 sajda.
- Acceptance: metadata queries match canonical counts.
- Risks: hardcoded map replacement; rollback by keeping old loader.

### Phase B – Unicode Uthmani Content
- Scope: Import Uthmani word-by-word text; add script-selection layer; proper Arabic font.
- Resources: Uthmani WbW (93/94).
- Prerequisites: Phase A.
- Modules: `AssetRepository`, `WordByWordRepositoryImpl`, reader UI.
- Migration impact: none.
- Licensing gate: Uthmani script license confirmed.
- Tests: 83,668 word records, RTL, diacritics, search.
- Acceptance: Arabic text renders correctly with new font.
- Risks: font packaging size; rollback to existing asset.

### Phase C – Multi-Translation Support
- Scope: Add `Translation` model and read-only multi-translation source; translator selection UI.
- Resources: Hasan Efendi, Ahmeti, generic Albanian, Ruwwad JSON.
- Prerequisites: Phase A.
- Modules: `AyahItem`/new model, reader UI, settings.
- Migration impact: none (additive).
- Licensing gate: each translation license confirmed.
- Tests: no mixing between translators; 6,236 per translation.
- Acceptance: user can switch translations; attribution displayed.
- Risks: provenance discrepancy unresolved; rollback by hiding selector.

### Phase D – Tafsir
- Scope: Add Tafsir As-Saadi Albanian as an additional source alongside generated tafsir.
- Resources: Tafsir As-Saadi Albanian (741/742).
- Prerequisites: Phase A.
- Modules: `TafsirRepositoryImpl`.
- Migration impact: none.
- Licensing gate: tafsir license confirmed.
- Tests: 6,236 entries, grouped ayah handling, HTML rendering.
- Acceptance: tafsir displays correctly; fallback remains.
- Risks: HTML sanitization; rollback to generated tafsir.

### Phase E – Word-by-Word Content
- Scope: Import full word-by-word dataset; enhance word study.
- Resources: Uthmani WbW, QPC V2 glyph (if coherent).
- Prerequisites: Phase B.
- Modules: `WordByWordRepositoryImpl`, `VocabularyRepository`, `WordLearningViewModel`.
- Migration impact: none.
- Licensing gate: word-by-word license confirmed.
- Tests: 83,668 records, word lookup.
- Acceptance: word detail works offline.
- Risks: storage; rollback to fallback splitter.

### Phase F – Search
- Scope: Arabic/Albanian/translation/tafsir search; FTS if needed.
- Prerequisites: Phases B, C, D.
- Modules: `SearchRepositoryImpl`.
- Migration impact: none.
- Licensing gate: none new (uses imported content).
- Tests: accuracy, performance.
- Acceptance: search returns correct results.
- Risks: memory; rollback to in-memory search.

### Phase G – Audio Architecture
- Scope: Media3 engine, offline cache, segments, repeat/range, background playback, persistence.
- Resources: recitation metadata (209/210, 199/200, 1135/1136).
- Prerequisites: Phase A (canonical keys).
- Modules: new audio package, `AppViewModel` refactor.
- Migration impact: none.
- Licensing gate: recording + CDN + metadata rights confirmed.
- Tests: playback lifecycle, segments, repeat, missing-file handling.
- Acceptance: stable playback with word highlighting.
- Risks: dependency addition (Media3), rights; rollback to MediaPlayer.

### Phase H – Mushaf Rendering
- Scope: Unicode page-faithful reader first; glyph-based only with coherent licensed package.
- Resources: coherent layout + glyph + font package (to be obtained).
- Prerequisites: Phase B, license clearance, coherent package.
- Modules: new Mushaf renderer, font loader.
- Migration impact: none.
- Licensing gate: font/layout/glyph licenses confirmed.
- Tests: page mapping, glyph lookup, font loading, navigation, accessibility.
- Acceptance: page-faithful rendering without breaking accessibility.
- Risks: storage, memory, version mismatch; rollback to Unicode reader.

### Phase I – Advanced Morphology and Thematic Content
- Scope: Morphology, topics, themes, similar ayahs, mutashabihat.
- Resources: morphology (124-126, 1184-1186), topics (74), themes (128), similar (122/123), mutashabihat (121).
- Prerequisites: Phases A, B.
- Modules: word study, new study screens.
- Migration impact: none.
- Licensing gate: all licenses confirmed.
- Tests: counts, lookup, performance.
- Acceptance: features usable without degrading core reader.
- Risks: storage/perf; rollback by disabling module.

---

## 11. Dependencies and Risks

- Licensing is the dominant dependency for every content phase.
- Coherent Mushaf package must be obtained (current bundle is incoherent).
- Ruwwad DB must be replaced by JSON or filtered by language.
- Recitation DB requires URL-based key reconstruction.
- Provenance discrepancy in existing Quran assets unresolved.
- Room schema must not be touched for canonical content.
- No KMP/iOS targets exist; cross-platform claims are aspirational.

---

## 12. Explicit Implementation Gates

No phase may begin implementation unless all of the following are true:
1. Resource license explicitly confirmed (redistribution, commercial, offline).
2. Attribution requirements documented.
3. Technical validation completed (counts, keys, integrity).
4. Version coherence verified (for Mushaf).
5. No conflict with FREE.03B or existing user data.
6. Rollback strategy defined.
7. Tests specified.

Technical planning does not authorize resource redistribution or implementation.

---

## 13. Final Verdict

`PLAN COMPLETE – READY FOR LICENSE-CLEARED IMPLEMENTATION`

The plan is complete and sufficient to serve as an implementation specification. Implementation remains blocked until licensing clearance is obtained for each resource.
