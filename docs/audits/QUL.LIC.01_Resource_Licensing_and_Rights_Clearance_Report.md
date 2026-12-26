# QUL.LIC.01 – Resource Licensing & Rights Clearance Audit

**Project:** Takvimi për Shqiptarët
**Phase:** QUL.LIC.01 – Licensing and Rights Clearance Audit
**Mode:** Read-only licensing/provenance audit
**Repository:** `C:\Users\AlbKe\orca\takvimi-per-shqiptaret`
**QUL bundle:** `C:\Users\AlbKe\OneDrive\Documents\qul-bundle`
**Acquisition matrix:** `C:\Users\AlbKe\OneDrive\Documents\QUL_Resource_Acquisition_Matrix.xlsx`

---

## 1. Executive Summary

This audit examined the local QUL bundle and acquisition matrix for explicit licensing evidence. No explicit license file, copyright notice, attribution requirement, or redistribution permission was found in the bundle. The acquisition matrix marks every resource as `NOT CONFIRMED` and QUL resource pages mark every resource as `Not yet confirmed`.

Therefore, **no QUL resource is cleared for redistribution, commercial use, offline bundling, or modification**. All resources remain `UNCONFIRMED – NOT CLEARED FOR REDISTRIBUTION`.

The application is intended for public Google Play distribution with possible commercial features. Under that model, every resource requires explicit permission covering commercial use, redistribution, offline packaging, and attribution.

This audit is evidence-gathering, not legal certification.

---

## 2. Audit Methodology

Evidence was searched in this order:
1. Explicit license file in the bundle.
2. QUL resource page license/attribution fields (via QUL.01/QUL.03 evidence).
3. Original publisher/translator/reciter/author.
4. Official terms of use/redistribution statement.
5. Written permission from rights holder.
6. README/secondary documentation (supporting only).

No license or permission text was found in the bundle. QUL pages consistently state "Not yet confirmed". No written permissions have been obtained.

No assumptions were made. Missing evidence is recorded as `UNCONFIRMED`.

---

## 3. Repository Baseline

- Branch: `feat/permanently-free-open-source`
- HEAD: `d34c995684a1d259e114208cba998505644a6a52`
- `git status --short`: only untracked reports (`QUL.02...md`, `docs/audits/`).
- `app/google-services.json`: not present (removed/absorbed by external commit).
- Previous QUL reports: present (`QUL.02`, `QUL.03`, `QUL.03.1`, `QUL.04`).

---

## 4. Complete Resource Inventory

All 62 bundle files enumerated in `docs/audits/QUL.03_Local_Resource_Validation_Report.md` (SHA-256 included). Resource groups:
- Albanian translations (Hasan Efendi Nahi, Sherif Ahmeti, generic Albanian, Ruwwad Center JSON/DB).
- Tafsir As-Saadi Albanian.
- Arabic text (Uthmani WbW, QPC V2 glyph WbW).
- Mushaf/fonts (QPC V2 font, KFGQPC V4 layout).
- Recitations (Mishari, Husary, Sudais).
- Quran metadata (surah names, ayah, juz, hizb, rub, sajda).
- Morphology and advanced (roots/lemmas/stems, topics, themes, similar ayah, mutashabihat).

---

## 5. Evidence Register

| Source | Type | Finding |
|---|---|---|
| `qul-bundle/README.md` | Supporting | Source URLs only; no license text |
| `qul-bundle/` (recursive search) | Primary | No LICENSE/NOTICE/COPYRIGHT files found |
| QUL resource pages (QUL.01 evidence) | Primary | Every resource page shows "Licence: Not yet confirmed" |
| QUL FAQ (`https://qul.tarteel.ai/docs/faq`) | Primary | "Each resource has its own licence... Many resources still show 'Licence not yet confirmed': treat those as not cleared until the licence is added." |
| QUL acquisition matrix | Secondary | Every row: `NOT CONFIRMED` / `UNVERIFIED` |
| QUL repo LICENSE | Primary | MIT applies to Rails CMS source code only, not datasets |

No explicit permission text was found for any resource.

---

## 6. Resource-by-Resource Permission Analysis

For every resource, all permission fields are `UNCONFIRMED – INSUFFICIENT EVIDENCE` unless noted:

| Permission | Status for all QUL resources |
|---|---|
| Personal use | UNCONFIRMED |
| Religious study | UNCONFIRMED |
| Modification | UNCONFIRMED |
| Redistribution | UNCONFIRMED |
| Commercial use | UNCONFIRMED |
| Mobile application inclusion | UNCONFIRMED |
| Offline bundling (APK/AAB) | UNCONFIRMED |
| Network delivery | UNCONFIRMED |
| Attribution | UNCONFIRMED (no stated requirements) |
| Derivatives | UNCONFIRMED |
| Share-alike | UNCONFIRMED |

No resource has explicit permission for any of the above.

---

## 7. Licensing Clearance Matrix

| Resource | QUL ID | Local path | Creator/Publisher | Rights holder | Evidence source | License/permission | Commercial | Redistribution | Offline bundle | Modification | Attribution | Missing evidence | Next action | Clearance |
|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|
| Hasan Efendi Nahi | 765-788 | `translation/hasan-efendi-nahi/` | Hasan Efendi Nahi (translator) | Unknown | QUL page + bundle README | Not yet confirmed | Unconfirmed | Unconfirmed | Unconfirmed | Unconfirmed | None stated | Written permission from translator/publisher | Contact rights holder | UNCONFIRMED |
| Sherif Ahmeti (Albanian Translation) | 303/304 | `translation/albanian-translation/` | Sherif Ahmeti (per app docs) | Unknown | App docs + QUL page | Not yet confirmed | Unconfirmed | Unconfirmed | Unconfirmed | Unconfirmed | None stated | Written permission; resolve provenance mismatch | Contact rights holder | UNCONFIRMED |
| Generic Albanian | 249/250 | `translation/albanian/` | Unknown | Unknown | QUL page | Not yet confirmed | Unconfirmed | Unconfirmed | Unconfirmed | Unconfirmed | None stated | Translator identity + written permission | Identify rights holder | UNCONFIRMED |
| Ruwwad Center Albanian | 755/756 | `translation/ruwwad-center-albanian/` | Ruwwad Translation Center | Unknown | QUL page | Not yet confirmed | Unconfirmed | Unconfirmed | Unconfirmed | Unconfirmed | None stated | Written permission | Contact Ruwwad Center | UNCONFIRMED |
| Tafsir As-Saadi Albanian | 741/742 | `tafsir/tafsir-as-saadi-albanian/` | Abdurrahman As-Sa'di (author); Albanian translator unknown | Unknown | QUL page | Not yet confirmed | Unconfirmed | Unconfirmed | Unconfirmed | Unconfirmed | None stated | Original author (public domain possible) + translation rights | Identify Albanian translator/publisher | UNCONFIRMED |
| Uthmani WbW | 93/94 | `quran-script/uthmani-word-by-word/` | QUL (compilation) | Unknown | QUL page | Not yet confirmed | Unconfirmed | Unconfirmed | Unconfirmed | Unconfirmed | None stated | Source terms for Uthmani text | Contact QUL | UNCONFIRMED |
| QPC V2 Glyph | 589/590 | `quran-script/qpc-v2-glyph-word-by-word/` | KFGQPC (calligraphy) | King Fahd Complex | QUL page | Not yet confirmed | Unconfirmed | Unconfirmed | Unconfirmed | Unconfirmed | None stated | KFGQPC redistribution terms | Contact KFGQPC | UNCONFIRMED |
| QPC V2 Font | 616-618 | `font/qpc-v2-font/` | KFGQPC (Usman Taha) | King Fahd Complex | QUL page + font metadata | Not yet confirmed | Unconfirmed | Unconfirmed | Unconfirmed | Unconfirmed | None stated | Font license and embedding permission | Contact KFGQPC | UNCONFIRMED |
| KFGQPC V4 Layout | 27 | `mushaf-layout/kfgqpc-v4-layout-1441h-print/` | KFGQPC | King Fahd Complex | QUL page | Not yet confirmed | Unconfirmed | Unconfirmed | Unconfirmed | Unconfirmed | None stated | Layout terms + matching glyphs | Contact KFGQPC | UNCONFIRMED |
| Mishari Recitation | 209/210 | `recitation/mishari-rashid-al-afasy-ayah-by-ayah/` | Mishari Rashid al-Afasy (reciter) | Unknown publisher | QUL page | Not yet confirmed | Unconfirmed | Unconfirmed | Unconfirmed | Unconfirmed | None stated | Recording/master rights + CDN terms | Contact reciter/publisher | UNCONFIRMED |
| Husary Recitation | 199/200 | `recitation/mahmoud-khalil-al-husary-murattal/` | Mahmoud Khalil Al-Husary | Unknown publisher | QUL page | Not yet confirmed | Unconfirmed | Unconfirmed | Unconfirmed | Unconfirmed | None stated | Recording/master rights | Contact publisher | UNCONFIRMED |
| Sudais Recitation | 1135/1136 | `recitation/abdur-rahman-as-sudais-recitation/` | Abdur-Rahman as-Sudais | Unknown publisher | QUL page | Not yet confirmed | Unconfirmed | Unconfirmed | Unconfirmed | Unconfirmed | None stated | Recording/master rights | Contact publisher | UNCONFIRMED |
| Quran Metadata | 103-118 | `quran-metadata/` | QUL (compilation) | Unknown | QUL page | Not yet confirmed | Unconfirmed | Unconfirmed | Unconfirmed | Unconfirmed | None stated | Compilation terms | Contact QUL | UNCONFIRMED |
| Morphology/Advanced | 74, 121-128, 124-126, 1184-1186 | `morphology/`, `ayah-topics/`, etc. | QUL (compilation) / third parties | Unknown | QUL page | Not yet confirmed | Unconfirmed | Unconfirmed | Unconfirmed | Unconfirmed | None stated | Source provenance + compilation terms | Contact QUL | UNCONFIRMED |

All clearance statuses: `UNCONFIRMED – NOT CLEARED FOR REDISTRIBUTION`.

---

## 8. Provenance Discrepancies

1. **Existing app Quran asset provenance mismatch:** `docs/technical/DATA_PROVENANCE.md` states Quran assets use "Sherif Ahmeti / Feti Mehdiu" translations, but `AssetRepository.getQuranJSON()` loads `Quran/al-hasan-efendi-inline-footnotes Kurani.json`. The actual translator is Hasan Efendi Nahi. **Unresolved** — do not guess.
2. **Ruwwad Center DB contamination:** SQLite DB contains Vietnamese, Sinhala and Albanian with no language column; JSON is Albanian-only.
3. **Recitation DB keying:** `ayah_number` is global index, not per-surah; URL parsing required.
4. **Mushaf package incoherence:** V4 layout + V2 glyphs/fonts (version mismatch).

---

## 9. Rights-Holder Contact Questions

For resources without adequate evidence, the following questions must be sent to the rights holder (not sent in this phase):

1. May the resource be used in a free Android application distributed via Google Play?
2. May the resource be included offline in an APK/AAB?
3. May the resource be modified/converted into app-specific formats (JSON/SQLite)?
4. May the resource be delivered from our own infrastructure/CDN?
5. May users cache or download the resource within the app?
6. What exact attribution wording and placement is required?
7. Is commercial use permitted (including future paid features)?
8. What territories and durations apply? Is permission revocable?
9. Are derivative works permitted? Are share-alike obligations imposed?
10. For fonts: is embedding in a mobile app permitted? Is subsetting permitted?
11. For audio: are recording/master rights available for redistribution? Are timing metadata rights separate?

---

## 10. Priority Recommendations (Licensing Does Not Change)

- **P0 (minimum reader):** Uthmani text, surah/ayah metadata, Juz/Hizb/Rub/Sajda.
- **P1 (Albanian content):** Hasan Efendi Nahi, Sherif Ahmeti, generic Albanian, Ruwwad JSON, Tafsir As-Saadi.
- **P2 (audio/Mushaf):** Recitations, QPC V2 glyph+font, KFGQPC V4 layout.
- **P3 (advanced):** Morphology, topics, themes, similar ayah, mutashabihat.

All remain blocked until licensing is resolved.

---

## 11. Explicit Resource Status Summary

- **Cleared:** none.
- **Conditional:** none.
- **Prohibited:** none explicitly.
- **Unconfirmed:** all resources in the bundle and acquisition matrix.

---

## 12. Overall Implementation Readiness

Technical readiness and licensing readiness are separate:
- Technical: data is structurally valid and compatible (per QUL.03/QUL.03.1/QUL.04).
- Licensing: no resource is cleared for redistribution, commercial use, offline bundling or modification.

---

## 13. Final Verdict

`LICENSING BLOCKED – PERMISSIONS REQUIRED`

No resource may be implemented until explicit licensing evidence is obtained.

---

## 14. Repository Integrity Verification

- Branch: `feat/permanently-free-open-source`
- HEAD: `d34c995684a1d259e114208cba998505644a6a52`
- `git status --short`: only untracked reports (`QUL.02...md`, `docs/audits/`).
- No pre-existing file modified.
- Only new artifact: `docs/audits/QUL.LIC.01_Resource_Licensing_and_Rights_Clearance_Report.md`.
- `app/google-services.json`: not present (unchanged from current baseline).
- FREE.03B: preserved.
- No commits, pushes, stashes, resets or branch switches performed.

---

## 15. Owner Decision Update (2026-12-26)

**Decision ID:** OWNER.DECISION.RELIGIOUS.QUL.01
**Decision date:** 2026-12-26

The project owner has issued a decision that supersedes the historical UNCONFIRMED status for release-gating purposes:

- QUL use and redistribution are **owner-confirmed as permitted**, subject to attribution.
- This is an **owner-provided confirmation**, not an independent legal audit.
- Attribution is **mandatory** at the relevant point of use and in third-party/legal notices.
- Resource-specific license verification has **not** been performed. The owner's declaration covers intended use, not individual resource verification.
- Historical audit findings in Sections 1-14 remain preserved as records of the state at the time of the original audit (2026-12-13).

**Status update:** Historical UNCONFIRMED -- NOT CLEARED FOR REDISTRIBUTION -> Owner-confirmed PERMITTED_WITH_ATTRIBUTION (for release-gating purposes). Attribution implementation remains pending.
