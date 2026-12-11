# QUL.03.1 – Report Consistency Verification

**Project:** Takvimi për Shqiptarët
**Phase:** QUL.03.1 – Independent verification of QUL.03 claims
**Mode:** Strict read-only audit
**Resource directory:** `C:\Users\AlbKe\OneDrive\Documents\qul-bundle`
**Repository:** `C:\Users\AlbKe\orca\takvimi-per-shqiptaret`

---

## 1. Audit Scope and Methodology

Independent re-verification of numerical, structural and technical claims in `docs/audits/QUL.03_Local_Resource_Validation_Report.md`. Methods used: direct file enumeration, SHA-256 hashing, JSON parsing, SQLite read-only inspection via sql.js, canonical ayah-key reconstruction from `quran-metadata-surah-name.sqlite` (`chapters.id` + `verses_count`), tar archive listing, and licensing file search. No files were modified except this report.

---

## 2. Repository Baseline and Final State

**Baseline (verified at start):**
- Branch: `feat/permanently-free-open-source`
- HEAD: `d88cb035f864656ec63eaee18b1f863e77caf187`
- Remote: `https://github.com/SokolSaitiAlb/takvimi-per-shqiptaret`
- Working tree: 77+ pre-existing changed/untracked entries (FREE.03B protected).
- `docs/audits/QUL.03_Local_Resource_Validation_Report.md`: exists.

**Final state:** branch/HEAD unchanged; no pre-existing file modified by this audit; only new artifact `docs/audits/QUL.03.1_Report_Consistency_Verification.md`.

---

## 3. Verification of the 6,236 Canonical Ayah Keys

- Canonical source: `quran-metadata/surah-names/quran-metadata-surah-name.sqlite` table `chapters` (`id`, `verses_count`).
- Result: 114 surahs, total 6,236 ayahs. Expected key set constructed as `surah:ayah` for every surah/ayah (not merely `1:1 … 114:6`).
- `quran-metadata/ayah/quran-metadata-ayah.sqlite` (`verses.verse_key`): 6,236 keys, 0 missing, 0 extra, 0 duplicates → **VERIFIED**.
- Translation/tafsir JSON+DB resources (Hasan Efendi variants, Albanian, Ruwwad JSON, Ahmeti, Saheeh International, Tafsir As-Saadi): 6,236 keys, 0 missing, 0 extra, 0 duplicates → **VERIFIED**.
- Recitation JSON (Mishari/Husary/Sudais): 6,236 keys, 0 missing/extra/dup → **VERIFIED**.
- Recitation SQLite DBs: 6,236 rows each, but `ayah_number` column stores a **global verse index**, not the per-surah ayah number (e.g. row 3001 → surah 26, ayah 69). Reconstructed keys from `audio_url` (`SSSAAA.mp3`) yield 6,236 unique canonical keys, 0 missing/extra → **PARTIALLY VERIFIED** (coverage verified via URL, not via the `ayah_number` column as implied). All `duration` NULL; all `segments` non-null.
- Ruwwad Center SQLite DB: 18,708 rows = exactly 3 rows per canonical key; distinct keys 6,236; no language column. Text analysis shows Sinhala (6,236), Vietnamese (~6,196), Albanian (~6,276) → **VERIFIED** contamination.

---

## 4. Resource Inventory Reconciliation

- Total files: 62 (61 data + README.md) → **VERIFIED**.
- ZIP: 57, BZIP2: 4, README: 1 → **VERIFIED**.
- No unexpected/extra file types in bundle → **VERIFIED**.
- Archive extraction: all 57 ZIPs and 4 BZIP2s extracted successfully to temp (no extraction into bundle/repo) → **VERIFIED**.
- Font archives: each BZIP2 contains 604 files (TTF/WOFF/WOFF2) → 1,812 total font files, i.e. 604 per format (not 604 total) → **PARTIALLY VERIFIED** (QUL.03 wording "604×3" is accurate but easily misread; clarified here).

---

## 5. JSON and SQLite Validation Results

- JSON: 26/26 valid, 0 syntax errors → **VERIFIED**.
- SQLite: 33/33 `PRAGMA integrity_check` = `ok` → **VERIFIED**.
- Word-by-word: Uthmani and QPC V2 glyph DBs each 83,668 rows, 83,668 distinct `location` values → **VERIFIED**.
- Metadata: chapters 114, verses 6,236, juz 30, hizbs 60, rub 240, sajdah 15 → **VERIFIED**.
- Mushaf layout DB: 604 pages, 15 lines/page, 9,046 page/line rows; `first_word_id`/`last_word_id` ranges present; `info.font_name = v4-tajweed` → **VERIFIED**.
- Morphology: roots 1,642 + root_words 50,298; lemmas 4,817 + lemma_words 72,510; stems 12,113 + stem_words 77,427; ayah roots 6,214; ayah lemmas 6,216; ayah stems 6,236 → **VERIFIED**.
- Topics 2,512; themes 2,098; mutashabihat 814 phrases / 2,232 verse links; similar-ayah 1,162 → **VERIFIED**.
- Tafsir As-Saadi: 6,236 rows, HTML-tagged text, ayah grouping fields present → **VERIFIED**.

---

## 6. Mushaf Font/Layout Compatibility Findings

- Bundle contains:
  - KFGQPC V4 layout (604 pages, 15 lines, font_name `v4-tajweed`) — requires QPC V4 Tajweed glyphs/font (not present).
  - QPC V2 glyph word-by-word (83,668 records) + QPC V2 font (604 files per format) — requires KFGQPC V2 layout (not present).
  - Uthmani word-by-word (83,668 records) — Unicode, compatible with any Unicode Arabic font.
- Conclusion: the bundle does **not** form a coherent glyph-based Mushaf package. V4 layout ↔ V2 glyphs/fonts are version-mismatched. → **VERIFIED** (QUL.03 conclusion stands).
- Internal font family/PostScript names: **NOT VERIFIED** (no font-inspection tooling available in this environment).

---

## 7. Ruwwad Database Findings

- Schema: `translation(sura, ayah, ayah_key, text)`; 18,708 rows; 6,236 distinct `ayah_key`; exactly 3 rows per key; no language column.
- JSON counterpart: 6,236 Albanian records, keys match canonical set.
- Conclusion: DB is contaminated/ambiguous for Albanian; JSON is the technically cleaner candidate. → **VERIFIED**.

---

## 8. Audio Metadata Findings

- Reciters: Mishari al-Afasy (IDs 209/210), Husary (199/200), Sudais (1135/1136) per bundle README and QUL pages.
- Each: 6,236 ayah records; audio URLs follow `https://audio-cdn.tarteel.ai/.../SSSAAA.mp3`; parsed coverage 6,236/6,236 canonical keys, 0 missing/extra.
- No local audio files in bundle.
- `duration` NULL in all 6,236 rows (all 3 reciters); `segments` present in all rows.
- Rights: audio recording and timing metadata rights remain **UNCONFIRMED** (no license files). → **VERIFIED**.

---

## 9. Metadata and Advanced-Resource Count Verification

- Surahs 114, Juz 30, Hizb 60, Rub 240, Sajda 15 → **VERIFIED**.
- Uthmani WbW 83,668; QPC V2 glyph WbW 83,668 → **VERIFIED**.
- Tafsir As-Saadi Albanian 6,236 → **VERIFIED**.
- Morphology counts (above) → **VERIFIED**.
- Topics 2,512; themes 2,098; mutashabihat 814 phrases/2,232 verse links; similar-ayah 1,162 → **VERIFIED**.

---

## 10. Licensing and Attribution Evidence

- No `LICENSE`, notice, copyright or attribution files found in bundle (only README.md).
- README contains source URLs only; no permissions.
- Classification preserved: **UNCONFIRMED – NOT CLEARED FOR REDISTRIBUTION** for all resources. → **VERIFIED**.

---

## 11. Discrepancies Against QUL.03

| # | Discrepancy | Severity | Verdict |
|---|---|---|---|
| 1 | QUL.03 implied recitation DBs are keyed by `surah_number`+`ayah_number`; in reality `ayah_number` is a global verse index. Coverage is valid only via `audio_url`. | Medium | PARTIALLY VERIFIED |
| 2 | "604×3 font files" wording could be misread as 604 total; actual is 604 per format (1,812 total). | Low | PARTIALLY VERIFIED |
| 3 | Internal font family/PostScript names not verified (no tooling). | Low | NOT VERIFIED |
| 4 | QUL.03 stated "61 data files + README" without noting font file explosion (1,812 extracted). | Low | PARTIALLY VERIFIED |
| 5 | All other numerical/structural claims (counts, integrity, JSON validity, mushaf incoherence, Ruwwad contamination, audio null durations, licensing) independently confirmed. | — | VERIFIED |

No claim was found to be **INCORRECT** in a way that invalidates the report's conclusions.

---

## 12. Severity Classification

- Critical: 0
- High: 0
- Medium: 1 (recitation DB keying ambiguity)
- Low: 3

---

## 13. Final Readiness Verdict

**Overall: `QUL.04 READY WITH CONDITIONS`**

Technical readiness: VERIFIED for data validity, structure, key coverage, and compatibility analysis.
Licensing readiness: NOT VERIFIED (all resources UNCONFIRMED – NOT CLEARED FOR REDISTRIBUTION).

QUL.04 (Integration Planning) may proceed for architecture/planning, but no implementation may occur until licensing is resolved.

---

## 14. Final Integrity Verification

- Branch: `feat/permanently-free-open-source` (unchanged)
- HEAD: `d88cb035f864656ec63eaee18b1f863e77caf187` (unchanged)
- Working tree: pre-existing FREE.03B changes untouched; only new artifact added: `docs/audits/QUL.03.1_Report_Consistency_Verification.md`.
- `gradle/libs.versions.toml` anomaly: recorded only; not investigated or modified (out of scope for QUL.03.1).

No commits or pushes performed.
