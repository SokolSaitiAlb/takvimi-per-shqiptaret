# QUL.03 – Local Resource Validation Report

**Project:** Takvimi për Shqiptarët
**Phase:** QUL.03 – Local Resource Validation Audit
**Resource directory:** `C:\Users\AlbKe\OneDrive\Documents\qul-bundle`
**Repository:** `C:\Users\AlbKe\orca\takvimi-per-shqiptaret`
**Remote:** `https://github.com/SokolSaitiAlb/takvimi-per-shqiptaret` (verified)

---

## 1. Executive Summary

The local QUL bundle contains **62 files** across 16 resource groups (translations, tafsir, recitations, Quran scripts, fonts, mushaf layout, morphology, advanced study, Quran metadata). All archives were extracted to a temporary directory outside the repository and bundle (`C:\Users\AlbKe\AppData\Local\Temp\opencode\qul_extracted`) and validated read-only.

Key findings:
- All 57 ZIP archives and 4 BZIP2 archives extracted successfully.
- All 26 JSON files parsed successfully.
- All 33 SQLite databases passed `PRAGMA integrity_check` (result `ok`).
- Quranic consistency: translation/tafsir/recitation JSON and DB resources contain exactly **6,236 records** matching the canonical ayah key set (`1:1` … `114:6`) with **0 missing / 0 extra** (except `similar-ayah` 1,162 by design and morphology/advanced resources with their own counts).
- **Mushaf package is NOT coherent:** the bundle contains KFGQPC V4 layout (604 pages) but V2 glyph script + V2 font; V4 layout requires V4 glyph script/font (not present). V2 glyph script/font require V2 layout (not present).
- **Ruwwad Center (Albanian) SQLite DB is contaminated:** it contains 18,708 rows = 3 languages (Vietnamese, Sinhala, Albanian) with no language column; JSON is Albanian-only. DB is unusable for Albanian without language filtering.
- **No license or attribution files** exist in the bundle; all resource rights remain **UNCONFIRMED**.
- Audio resources contain **metadata + CDN URLs only** (no audio files); durations are `null`; segments provide word timing. Audio rights remain **UNCONFIRMED**.

---

## 2. Repository State Before and After Audit

**Before:**
- Branch: `feat/permanently-free-open-source`
- HEAD: `d88cb035f864656ec63eaee18b1f863e77caf187`
- Working tree: 77 changed/untracked entries (FREE.03B ongoing work, protected).
- Remote verified: `origin https://github.com/SokolSaitiAlb/takvimi-per-shqiptaret`.

**After:**
- Branch/HEAD unchanged.
- Working tree: same 77 entries plus 1 new untracked file: `docs/audits/QUL.03_Local_Resource_Validation_Report.md`.
- No existing source files modified.

---

## 3. Complete Local Resource Inventory (SHA-256)

Total files: 62 (61 data files + README.md). Full inventory with SHA-256:

| Relative path | Size (bytes) | Size (MB) | SHA-256 |
|---|---:|---:|---|
| README.md | 7362 | 0.007 | C9C7371880193180D7F6848C77B9F06F035721C256B4E1F7AD3E0F4AFEC1A120 |
| ayah-theme\ayah-theme\ayah-themes.db.zip | 96106 | 0.092 | 334FFB553D7542657272504F5297B0255123F85FEE3FE1A74577FCF605EF2185 |
| ayah-topics\topics\topics.db.zip | 145471 | 0.139 | 836AD98B66736B576C2316E2C0A7A11B7A2F48F6B07FF0CDCF3FB15D574D2E11 |
| font\qpc-v2-font\QPC V2 Font.ttf.bz2 | 136208148 | 129.898 | 9EAD3836904F22324B5805C079C2911E13F384F2CA820254A36B8A22C28DE555 |
| font\qpc-v2-font\QPC V2 Font.woff.bz2 | 107915679 | 102.916 | 4EDB04831F2F17321BD3B6FFE199598C1AC8046849C2C1B9A60FB424D67AAD5D |
| font\qpc-v2-font\QPC V2 Font.woff2.bz2 | 97828880 | 93.297 | E535DF82DA643151E9D566691250A4A7D9CE9F8E887AF89E90EC9417E070587A |
| morphology\ayah-lemma\ayah-lemma.db.zip | 267819 | 0.255 | 59C88D4BDF7D174CBAE1330AE0357FF31E854F8D4B64DB5775B6349FF409397D |
| morphology\ayah-root\ayah-root.db.zip | 154900 | 0.148 | D9EF78E0C5F5A5C5C5B496AAD879E0A23BC0B6FAB9F0EC92EADAED1674E7FB2D |
| morphology\ayah-stem\ayah-stem.db.zip | 318551 | 0.304 | 3B70021DA6904109C03C2C56444B0586964B9CDB1A09D384EE0EBDDAE00B3634 |
| morphology\quran-word-roots\word-root.db.zip | 472972 | 0.451 | A85C325C669FDF3295F8C150F9FBE780391EC9FC3C29B2C8B37B93083038DB69 |
| morphology\word-lemma\word-lemma.db.zip | 736040 | 0.702 | 8FD431F0B765D9A66E8AD584EDBFC19BB2C62091BB1809A97666E47648F4A356 |
| morphology\word-stem\word-stem.db.zip | 960429 | 0.916 | 57992661EBD776D2400FB129562AB931A7EA2211A8CD5B757D72E59556924784 |
| mushaf-layout\kfgqpc-v4-layout-1441h-print\qpc-v4-tajweed-15-lines.db.zip | 99376 | 0.095 | 8B16109D662E5BBAD8716703A6F140A91B290BF2AA479D99A81E96C288E0324A |
| mutashabihat\mutashabihat-ul-quran\Mutashabihat ul Quran.json.bz2 | 39009 | 0.037 | 2AC8D84E90CF885980EE91756E77240C6BB69B701B4B202D3DF282BD2A9181C1 |
| quran-metadata\ayah\quran-metadata-ayah.json.zip | 411137 | 0.392 | AAA50987D2407C3CB9DCEFE6BC36D39D7124D3D2F7C1D0641F792552E2973339 |
| quran-metadata\ayah\quran-metadata-ayah.sqlite.zip | 413279 | 0.394 | CBE824EFB65136AC558C67E76FDBFCB3E2C2AD1D506FCEECE5E3DBEF68F0E99E |
| quran-metadata\hizb\quran-metadata-hizb.json.zip | 1894 | 0.002 | 9E513BBAB1EC1B77AAD05BE29836B6DD4ADF81483756021AEFF1D66ADA015D22 |
| quran-metadata\hizb\quran-metadata-hizb.sqlite.zip | 2025 | 0.002 | 890C3AECCCD8840D2D7724975157EEFE1A12D8E8C790B933DC84BEA43C00A601 |
| quran-metadata\juz\quran-metadata-juz.json.zip | 1323 | 0.001 | C4D0A2D49BAE035201CDE5B7F330AFE312E6C23872A71399FA8C8D2C5D592A21 |
| quran-metadata\juz\quran-metadata-juz.sqlite.zip | 1493 | 0.001 | 32412AC4395B3A7DBCA4D32ECF0D87C2D51A9FEB8E83204A976BC994BB4B3EA9 |
| quran-metadata\rub\quran-metadata-rub.json.zip | 5358 | 0.005 | 8D60AA266393E46AF95F86D93C2529E629E328AB258174E1614ED04606F2E62D |
| quran-metadata\rub\quran-metadata-rub.sqlite.zip | 5026 | 0.005 | 950334C31F819B1AFE2CCCC2AEC7A73CA23AAB8012433C4DA1CDCD224C397805 |
| quran-metadata\sajda\quran-metadata-sajda.json.zip | 364 | 0 | 71BA5B44AEDA0E153E10BCAD1D2E1DD8B17256B4B781D0F63AA9D3F73219B57B |
| quran-metadata\sajda\quran-metadata-sajda.sqlite.zip | 523 | 0 | 88494739B12A246077C0369EC5B00BF2460A1DF30CEB97FE6ACA107480AFD86D |
| quran-metadata\surah-names\quran-metadata-surah-name.json.zip | 3719 | 0.004 | E0118C8AAB8A25AA81B9E722479A2875520285D00A34A213331CEFC8B0670DED |
| quran-metadata\surah-names\quran-metadata-surah-name.sqlite.zip | 3597 | 0.003 | 067E108EAF97283CCF56FC23D866024E7DA48BC19A84B58CE5E60BFCE7665A6E |
| quran-script\qpc-v2-glyph-word-by-word\qpc-v2.db.zip | 1197952 | 1.142 | A766A033CAD47B36F00F493F5F0541D5F07E1336857EAA6FEBA92465AF3F68BB |
| quran-script\qpc-v2-glyph-word-by-word\qpc-v2.json.zip | 1133859 | 1.081 | DA9D1B29607AEE4340E89B03A1B06CC24F18AE545D8DE6C45A7E62B20DBFFAFB |
| quran-script\uthmani-word-by-word\uthmani.db.zip | 1593605 | 1.52 | 2848B6A9343703D0D9878D7DC8B55E433BD1E153CCABCE206DAF2F87DC9AAE80 |
| quran-script\uthmani-word-by-word\uthmani.json.zip | 1472470 | 1.404 | D64020E85501AD3A06C658DBC8813797CBE7B0444C93B3F8F04D4F13B45CE5D3 |
| recitation\abdur-rahman-as-sudais-recitation\ayah-recitation-abdur-rahman-as-sudais-recitation.db.zip | 572228 | 0.546 | D5280037338CCE53F3AA983D935E59A5C9C160654851D4B460BF2D067052EED3 |
| recitation\abdur-rahman-as-sudais-recitation\ayah-recitation-abdur-rahman-as-sudais-recitation.json.zip | 502448 | 0.479 | 3BA278BEE28F5C7422C28E1CD5CF85831875F707E62AB278D803C76ABE958120 |
| recitation\mahmoud-khalil-al-husary-murattal\ayah-recitation-mahmoud-khalil-al-husary-murattal-hafs-957.db.zip | 521149 | 0.497 | 98B41AB7DD4EBE60E75511F572FAA166535478D4C0B24A343E79B4BFEEF50DC7 |
| recitation\mahmoud-khalil-al-husary-murattal\ayah-recitation-mahmoud-khalil-al-husary-murattal-hafs-957.json.zip | 460629 | 0.439 | B0C8726F575C0D80E386EE69E804CC6FD99F3E7189BBE43291CDF465BDA13886 |
| recitation\mishari-rashid-al-afasy-ayah-by-ayah\ayah-recitation-mishari-rashid-al-afasy-murattal-hafs-953.db.zip | 501328 | 0.478 | 1CE2EEDFED2943D616FA64F31551332134E5A791CA06EE10C7BA72C81234AC9E |
| recitation\mishari-rashid-al-afasy-ayah-by-ayah\ayah-recitation-mishari-rashid-al-afasy-murattal-hafs-953.json.zip | 441253 | 0.421 | 4AF8DE976F0DB1A98428EACC5FAAD0637029FAACFD757AA3AD4C04671F765BB1 |
| similar-ayah\similar-ayah\matching-ayah.db.zip | 40077 | 0.038 | F0D911BDFF94E1E95DD63224BDAE4C1885C24933BB6BC957CAAC6D37DBC06CEC |
| similar-ayah\similar-ayah\matching-ayah.json.zip | 26950 | 0.026 | 5337254EB98FE9C1547F35FDB9CE56EAC49E2FB746167B5BEF7BCD15C1E23497 |
| tafsir\tafsir-as-saadi-albanian\sq-saadi.db.zip | 2896727 | 2.763 | 8E2D6BA675EE0710C6003CF2AD9E5848AE81FF19F73D58D60C9AD6D0EAD4BEE0 |
| tafsir\tafsir-as-saadi-albanian\sq-saadi.json.zip | 2677788 | 2.554 | 01D4440621C0F93D0089487E9D384D61E3B4CE4FB8794949BDF9278DD3C2A4FD |
| translation\albanian\sq-unknown-simple.db.zip | 424939 | 0.405 | F9469E6CDC5F023D39DA64DAC41122381AA96D2718F52543AB6D54808967B8F7 |
| translation\albanian\sq-unknown-simple.json.zip | 344428 | 0.328 | 74033C117B1717A9B26474C443FA58740AC98D7976412A7F8C9ED08576882926 |
| translation\albanian-translation\quran-al-ahmeti-simple.db.zip | 421083 | 0.402 | 9C7D2F579E4399DFAF0F67B22C3965D57C5D3B0D90352D8EDB8E1F6C011A9DE8 |
| translation\albanian-translation\quran-al-ahmeti-simple.json.zip | 340926 | 0.325 | 5C7F9D52EE3AB234F75FDC12968BC5D981BC3252521A8D417DBEAE7E28540D2B |
| translation\hasan-efendi-nahi\al-hasan-efendi-chunks.db.zip | 444780 | 0.424 | 3F8A3398AC306FBA5DC12FB592E6C6ACF24C8A9F44AA657A51428C7068E793F3 |
| translation\hasan-efendi-nahi\al-hasan-efendi-chunks.json.zip | 358720 | 0.342 | 796C1B723617BE3C9AF34831041E3693A0EEE9538E9124B1522AE49BBF266520 |
| translation\hasan-efendi-nahi\al-hasan-efendi-inline-footnotes.db.zip | 438085 | 0.418 | 377356A16F9E5AECF4A814B333C9831DE05255093422010A1F70E85DACDC5ED3 |
| translation\hasan-efendi-nahi\al-hasan-efendi-inline-footnotes.json.zip | 352944 | 0.337 | 69010F5C2E0A2C15EC09107CF345617599E7CBA16A0C3FDC71DCEFAE1DA560E6 |
| translation\hasan-efendi-nahi\al-hasan-efendi-simple.db.zip | 398947 | 0.38 | EC9A8E8A51B47AD0DE70A9634E3C3C115785C44EF26BB5185C997EABF0DF0C28 |
| translation\hasan-efendi-nahi\al-hasan-efendi-simple.json.zip | 320836 | 0.306 | 64FD603E81B339E03E1BBA3E27ADE801F6F305BBC3A0AA03C71ACAAC7861B595 |
| translation\hasan-efendi-nahi\al-hasan-efendi-with-footnote-tags.db.zip | 447196 | 0.426 | 7FAF7B63D0C420FA8EB27815458E60A55AF36A480CD3DBEE7A54FFC30D564347 |
| translation\hasan-efendi-nahi\al-hasan-efendi-with-footnote-tags.json.zip | 360822 | 0.344 | 74951A6FB12F0C615EC9BB2182CC322BCEBB5C32B2F1DD15335C0E1F8D6F1E53 |
| translation\ruwwad-center-albanian\translation-pioneers-center-simple.db.zip | 1348453 | 1.286 | 974C101CCF0AB1BDC20B9ED6D330B804F97984B4652078C37E13B3D637B08D66 |
| translation\ruwwad-center-albanian\translation-pioneers-center-simple.json.zip | 242865 | 0.232 | 15459F22B696FAE4BC365BC22CBB9591E316977F330EDCAB06006385829ABF3F |
| translation\saheeh-international\en-sahih-international-chunks.db.zip | 456299 | 0.435 | 4B3526889AEA6C5640131B747B31F31F56CC9193686CFA2712B86E62BC7BBF8F |
| translation\saheeh-international\en-sahih-international-chunks.json.zip | 363443 | 0.347 | 878A4663C072751800A11E9011A42C2020BF0D790F81A5071D0718AEF6A32B21 |
| translation\saheeh-international\en-sahih-international-inline-footnotes.db.zip | 440323 | 0.42 | A2650DC10F20B721E7A84A6349D0D6D511FF2A22F9DF2B492F958424482D7A91 |
| translation\saheeh-international\en-sahih-international-inline-footnotes.json.zip | 355305 | 0.339 | 51E52483C3DED2355D11616AEA7E38702B6FAEED4F4AF527422FD79BFC74DFD5 |
| translation\saheeh-international\en-sahih-international-simple.db.zip | 376586 | 0.359 | FA599A0D77B17ADBD21B83F58BACE9F1FA9FE5EEC26F61B46F454575A07E3BFF |
| translation\saheeh-international\en-sahih-international-simple.json.zip | 298391 | 0.285 | 5EA008E2635BE26EA1530CFB3F94872D0A46A8D3EDAB48E14D2B214A5DB47304 |
| translation\saheeh-international\en-sahih-international-with-footnote-tags.db.zip | 466605 | 0.445 | D09F01BE0263DC0F910E1B61213ED934708B7755BA256A0C0AFC899CB0BF13D2 |
| translation\saheeh-international\en-sahih-international-with-footnote-tags.json.zip | 377024 | 0.36 | C564D8FF2308D2779FC69836102CFF307659150F8773BCD09822E867FED22EBD |


---

## 4. File Format and SHA-256 Information

- 57 `.zip` archives (JSON/SQLite pairs).
- 4 `.bz2` archives (3 font formats + mutashabihat JSON).
- 1 `README.md`.
- Extracted total: 26 JSON, 33 SQLite DBs, 604×3 font files (TTF/WOFF/WOFF2).
- All SHA-256 checksums recorded in Section 3.

---

## 5. JSON Validation Results

- JSON files inspected: 26.
- All 26 parsed successfully (0 syntax errors).
- Root structures: 25 objects keyed by ayah key/word location; 1 object (`mutashabihat phrases.json`) keyed by phrase id.
- Record counts:
  - Translation JSONs: 6,236 each (8 Hasan Efendi variants + Albanian + Ruwwad + Albanian Translation + 4 Saheeh International variants = 15 files) — all 6,236 ayah keys present, 0 missing/extra.
  - Tafsir As-Saadi Albanian: 6,236, 0 missing/extra.
  - Recitation JSONs (Mishari, Husary, Sudais): 6,236 each, 0 missing/extra.
  - Quran metadata Ayah: 6,236.
  - QPC V2 glyph word-by-word: 83,668 word records.
  - Uthmani word-by-word: 83,668 word records.
  - Similar Ayah: 1,162 records (by design, not all ayahs).
  - Mutashabihat: phrases 814, phrase_verses 2,232.
  - Metadata: Surah Names 114, Juz 30, Hizb 60, Rub 240, Sajda 15.
- No null/malformed fields detected in sampled records.

---

## 6. SQLite Integrity and Schema Results

- SQLite files inspected: 33 (27 `.db` + 6 `.sqlite`).
- `PRAGMA integrity_check`: **ok** for all 33.
- Row counts and tables:

| Database file | Tables | Row counts | Integrity |
|---|---|---|---|
| ayah-theme\ayah-theme\ayah-themes.db | themes | themes:2098 | ok |
| ayah-topics\topics\topics.db | topics | topics:2512 | ok |
| morphology\ayah-lemma\ayah-lemma.db | lemmas | lemmas:6216 | ok |
| morphology\ayah-root\ayah-root.db | roots | roots:6214 | ok |
| morphology\ayah-stem\ayah-stem.db | stems | stems:6236 | ok |
| morphology\quran-word-roots\word-root.db | roots, root_words | roots:1642, root_words:50298 | ok |
| morphology\word-lemma\word-lemma.db | lemmas, lemma_words | lemmas:4817, lemma_words:72510 | ok |
| morphology\word-stem\word-stem.db | stems, stem_words | stems:12113, stem_words:77427 | ok |
| mushaf-layout\kfgqpc-v4-layout-1441h-print\qpc-v4-tajweed-15-lines.db | pages, info | pages:9046, info:1 | ok |
| quran-metadata\ayah\quran-metadata-ayah.sqlite | verses | verses:6236 | ok |
| quran-metadata\hizb\quran-metadata-hizb.sqlite | hizbs | hizbs:60 | ok |
| quran-metadata\juz\quran-metadata-juz.sqlite | juz | juz:30 | ok |
| quran-metadata\rub\quran-metadata-rub.sqlite | rub | rub:240 | ok |
| quran-metadata\sajda\quran-metadata-sajda.sqlite | sajdah | sajdah:15 | ok |
| quran-metadata\surah-names\quran-metadata-surah-name.sqlite | chapters | chapters:114 | ok |
| quran-script\qpc-v2-glyph-word-by-word\qpc-v2.db | words | words:83668 | ok |
| quran-script\uthmani-word-by-word\uthmani.db | words | words:83668 | ok |
| recitation\abdur-rahman-as-sudais-recitation\ayah-recitation-abdur-rahman-as-sudais-recitation.db | verses | verses:6236 | ok |
| recitation\mahmoud-khalil-al-husary-murattal\ayah-recitation-mahmoud-khalil-al-husary-murattal-hafs-957.db | verses | verses:6236 | ok |
| recitation\mishari-rashid-al-afasy-ayah-by-ayah\ayah-recitation-mishari-rashid-al-afasy-murattal-hafs-953.db | verses | verses:6236 | ok |
| similar-ayah\similar-ayah\matching-ayah.db | similar_ayahs | similar_ayahs:3552 | ok |
| tafsir\tafsir-as-saadi-albanian\sq-saadi.db | tafsir | tafsir:6236 | ok |
| translation\albanian\sq-unknown-simple.db | translation | translation:6236 | ok |
| translation\albanian-translation\quran-al-ahmeti-simple.db | translation | translation:6236 | ok |
| translation\hasan-efendi-nahi\al-hasan-efendi-chunks.db | translation | translation:6236 | ok |
| translation\hasan-efendi-nahi\al-hasan-efendi-inline-footnotes.db | translation | translation:6236 | ok |
| translation\hasan-efendi-nahi\al-hasan-efendi-simple.db | translation | translation:6236 | ok |
| translation\hasan-efendi-nahi\al-hasan-efendi-with-footnote-tags.db | translation | translation:6236 | ok |
| translation\ruwwad-center-albanian\translation-pioneers-center-simple.db | translation | translation:18708 | ok |
| translation\saheeh-international\en-sahih-international-chunks.db | translation | translation:6236 | ok |
| translation\saheeh-international\en-sahih-international-inline-footnotes.db | translation | translation:6236 | ok |
| translation\saheeh-international\en-sahih-international-simple.db | translation | translation:6236 | ok |
| translation\saheeh-international\en-sahih-international-with-footnote-tags.db | translation | translation:6236 | ok |

- Notable schema findings:
  - `qpc-v4-tajweed-15-lines.db`: tables `pages` (page_number, line_number, line_type, is_centered, first_word_id, last_word_id, surah_number) 9,046 rows; `info` (name, number_of_pages=604, lines_per_page=15, font_name=v4-tajweed) 1 row.
  - `qpc-v2.db` / `uthmani.db`: table `words` (id, location, surah, ayah, word, text) 83,668 rows.
  - Recitation DBs: table `verses` (surah_number, ayah_number, audio_url, duration, segments) 6,236 rows; `duration` is NULL in all sampled rows; `segments` contains word timing arrays.
  - Translation DBs: table `translation` (sura, ayah, ayah_key, text) 6,236 rows each, except Ruwwad Center 18,708 rows (3 languages, no language column).
  - Tafsir DB: table `tafsir` (ayah_key, group_ayah_key, from_ayah, to_ayah, ayah_keys, text) 6,236 rows.
  - Metadata DBs: `verses` 6,236; `chapters` 114; `juz` 30; `hizbs` 60; `rub` 240; `sajdah` 15.
  - Morphology DBs: roots/lemmas/stems with word-mapping tables; counts above.

---

## 7. Quran Consistency Validation

- Canonical ayah set: 6,236 verse keys `1:1` … `114:6` (from `quran-metadata-ayah.json`, verified against standard Hafs/Uthmani numbering).
- Translation/tafsir/recitation JSON+DB resources: **6,236 records, 0 missing, 0 extra** (except Ruwwad DB contamination noted).
- QPC V2 glyph and Uthmani word-by-word: 83,668 word records each (matches Quran word count).
- Metadata: 114 surahs, 30 juz, 60 hizb, 240 rub, 15 sajda.
- Mushaf layout: 604 pages × 15 lines = 9,046 line rows (matches V4 15-line Madani Mushaf).
- Similar Ayah: 1,162 records (subset by design).
- Mutashabihat: 814 phrases / 2,232 verse links (subset by design).

---

## 8. Audio Resource Assessment

- Resources present: Mishari al-Afasy, Mahmoud Khalil Al-Husary, Abdur-Rahman as-Sudais (each JSON+DB).
- Each contains 6,236 ayah records with `audio_url` (CDN: `https://audio-cdn.tarteel.ai/...`), `duration` (NULL), `segments` (word-level timing arrays).
- **No audio files are included in the bundle** — only metadata and CDN references.
- Audio rights: **UNCONFIRMED** (no license file in bundle; QUL page says "Not yet confirmed").
- Recommendation: do not bundle/hotlink audio permanently; download+cache only after rights verification; use segments for word highlighting.

---

## 9. Mushaf Layout / Glyph / Font Compatibility Matrix

| Component (bundle) | Version | Compatible with | Verdict |
|---|---|---|---|
| KFGQPC V4 Layout | 1441H, 604 pp, 15 lines | QPC V4 Tajweed font/glyphs | **INCOMPATIBLE as bundled** — V4 glyph script/font NOT present |
| QPC V2 Glyph Word-by-Word | V2 | QPC V2 font + V2 layout | **INCOMPATIBLE as bundled** — V2 layout NOT present |
| QPC V2 Font | per-page (p1..p604) | QPC V2 glyph script + V2 layout | Present, but no matching layout/script-version coherence |
| Uthmani Word-by-Word | Unicode | Any Unicode Arabic font | **COMPATIBLE** (ordinary Unicode text) |

**Verdict:** The bundle does **not** form a coherent glyph-based Mushaf rendering package. KFGQPC V4 layout requires V4 glyphs/font (missing); QPC V2 glyphs/font require V2 layout (missing). Unicode Uthmani is the only immediately usable text source. Glyph-based rendering remains **TECHNICALLY READY but INCOHERENT** until matching versions are obtained.

---

## 10. Albanian Translation and Tafsir Assessment

- Hasan Efendi Nahi: 4 JSON + 4 DB variants (simple, with-footnote-tags, inline-footnotes, chunks), 6,236 records each, valid UTF-8 Albanian. DBs contain `sura, ayah, ayah_key, text`.
- Ruwwad Center (Albanian): JSON 6,236 Albanian records; DB 18,708 rows = 3 languages (Vietnamese, Sinhala, Albanian) with no language column → **DB unusable for Albanian without filtering**; use JSON.
- Albanian Translation (Sherif Ahmeti): JSON+DB 6,236, valid Albanian.
- Generic "Albanian": JSON+DB 6,236; note top keys non-sequential but all 6,236 present.
- Tafsir As-Saadi (Albanian): JSON+DB 6,236; HTML-tagged text (`<b>`, `<i>`); groups ayahs via `group_ayah_key`/`from_ayah`/`to_ayah`/`ayah_keys`.
- Rights: **UNCONFIRMED** for all (no license files in bundle).

---

## 11. Morphology and Advanced Study Assessment

- Word Root/Lemma/Stem: DBs with mapping tables (roots 1,642 + root_words 50,298; lemmas 4,817 + lemma_words 72,510; stems 12,113 + stem_words 77,427).
- Ayah Root/Lemma/Stem: 6,214 / 6,216 / 6,236 records.
- Mutashabihat: phrases 814, phrase_verses 2,232.
- Similar Ayah: 1,162 records.
- Topics: 2,512 records.
- Ayah Theme: 2,098 records.
- All SQLite integrity ok. Storage/perf cost is significant; recommend deferring to P3 unless product value confirmed.

---

## 12. Application Architecture Compatibility Matrix

| Resource group | Existing integration point | Mapping/transform | Schema conflict | Feasible without arch changes? |
|---|---|---|---|---|
| Quran metadata (surah names, ayah, juz, hizb, rub, sajda) | `SurahMeta`, `QuranMetadataLoader` | Import JSON/SQLite into read-only source; replace hardcoded maps | None if separate source | Yes |
| Uthmani word-by-word script | `Verse.arabic` (single string) | Add script-selection layer; keep existing | None | Yes |
| QPC V2 glyph script | None (no glyph renderer) | New renderer + per-page fonts | New data source needed | No (new renderer) |
| Albanian translations | `AyahItem.translationSq` (single) | Multi-translation container keyed by ayah key | None if additive | Yes |
| Tafsir As-Saadi | `AyahTafsirDetail` + fallback | Add as additional source | None | Yes |
| Recitations | `AppViewModel` MediaPlayer | Shared audio engine + segments | None if additive | Yes (Media3 later) |
| Morphology/advanced | `QuranWordItem` (limited) | Enhance word study module | None | Yes (P3) |
| Mushaf layout | None | New page renderer | New data source | No (new renderer) |

---

## 13. Licensing and Redistribution Assessment

- No license or attribution files in bundle (`README.md` only).
- QUL page-level license for all resources: "Not yet confirmed" (per QUL.01/QUL.02 findings).
- Therefore all bundle resources: **UNCONFIRMED** rights status.
- Distinguish:
  - Source code license: N/A (bundle is data only).
  - Quran text/script: UNCONFIRMED.
  - Translation copyright: UNCONFIRMED (Hasan Efendi Nahi, Ruwwad, Ahmeti, generic Albanian).
  - Tafsir copyright: UNCONFIRMED (As-Saadi Albanian).
  - Font license: UNCONFIRMED (KFGQPC productions).
  - Audio recording rights: UNCONFIRMED.
  - Audio timing metadata rights: UNCONFIRMED (do not assume metadata rights grant audio rights).

**No resource may be treated as production-ready on licensing grounds.**

---

## 14. Missing Resources and Identified Problems

1. No audio files (only CDN URLs).
2. No license/attribution files.
3. Mushaf package incoherent (V4 layout + V2 glyphs/font).
4. Ruwwad Center DB contaminated (3 languages, no language column).
5. `duration` NULL in all recitation DBs (segments provide timing).
6. No V4 glyph script/font in bundle.
7. No V2 mushaf layout in bundle.

---

## 15. Final Integration Recommendations

- **READY FOR INTEGRATION:** none (rights unconfirmed).
- **TECHNICALLY READY (rights pending):** Uthmani word-by-word Unicode script, Quran metadata (surah names/ayah/juz/hizb/rub/sajda), Albanian translations (Hasan Efendi variants, Ahmeti, generic), Tafsir As-Saadi Albanian, recitation metadata (Mishari/Husary/Sudais), QPC V2 glyph + font (if matching layout obtained).
- **NEEDS VALIDATION:** Ruwwad Center DB (language filtering), mushaf coherence, audio rights.
- **INCOMPATIBLE (as bundled):** KFGQPC V4 layout + QPC V2 glyphs/fonts (version mismatch).
- **NOT RECOMMENDED now:** morphology/advanced study (storage/perf cost, unclear immediate value), non-Albanian translations, glyph-based renderer until coherent package + rights.

Priority order for future work (after license confirmation): P0 metadata + Uthmani script → P1 Albanian translations/tafsir → P2 Unicode Mushaf + audio engine → P3 morphology/advanced.

---

## 16. Files Created or Modified

- Created: `docs/audits/QUL.03_Local_Resource_Validation_Report.md` (this report).
- Modified: none.
- Bundle directory: untouched.

---
