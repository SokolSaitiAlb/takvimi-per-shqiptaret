# QUL.LIC.02 – Rights Holder Identification & Permission Request Plan

**Project:** Takvimi për Shqiptarët
**Phase:** QUL.LIC.02 – Rights Holder Identification & Permission Requests
**Mode:** Read-only licensing preparation (no external communication)
**Repository:** `C:\Users\AlbKe\orca\takvimi-per-shqiptaret`

---

## 1. Executive Summary

This report identifies known and unknown rights holders for QUL resources and prepares concrete permission request drafts for owner review. No emails or forms were sent. No external communication occurred.

Key outcome:
- QUL/Tarteel operates the platform/distribution layer; underlying rights holders are mostly unidentified from available evidence.
- KFGQPC (King Fahd Complex) is the identifiable source for QPC glyph fonts and KFGQPC layouts, but no contact channel or permission terms were verified.
- Ruwwad Translation Center is named for the Ruwwad Albanian translation, but no verified contact channel was found in the bundle or QUL pages.
- Reciters are named, but recording producers/masters are not identified.
- Albanian translators/publishers for Hasan Efendi Nahi, Sherif Ahmeti and the generic Albanian translation are not verified from local evidence.
- Tafsir As-Saadi Albanian translator/publisher is not identified.
- Every resource remains `UNCONFIRMED – NOT CLEARED FOR REDISTRIBUTION`.

**Number of prepared request drafts:** 5 (Albanian translation, Tafsir As-Saadi, Audio recitation, Font/Mushaf layout, QUL/Tarteel platform clarification).

---

## 2. Scope and Methodology

Evidence sources used:
- `docs/audits/QUL.LIC.01...md`, `QUL.03...md`, `QUL.03.1...md`, `QUL.04...md`.
- Local bundle `README.md` (source URLs only).
- QUL resource pages (via prior audit evidence).
- No external network requests were made in this phase.

Roles distinguished: author, translator, publisher, copyright owner, compiler/distributor, reciter, recording producer/master owner, font designer/foundry, layout creator, platform (QUL/Tarteel).

---

## 3. Resource-by-Resource Rights-Holder Identification

### 3.1 Albanian Translations

**Hasan Efendi Nahi (QUL IDs 765-788)**
- Translator: Hasan Efendi Nahi (named by QUL resource).
- Publisher: UNIDENTIFIED.
- Copyright holder: UNIDENTIFIED.
- QUL dataset variants: simple, with-footnote-tags, inline-footnotes, chunks (JSON+SQLite).
- Footnotes/editorial content: present; may have separate rights.
- Evidence: QUL resource page + bundle README URL. No license text.
- Confidence: LOW.
- Unresolved: publisher, copyright holder, whether digital edition differs from print, contact channel.

**Sherif Ahmeti (Albanian Translation, QUL IDs 303/304)**
- Translator: Sherif Ahmeti (per app `DATA_PROVENANCE.md`; code loads Hasan Efendi file — provenance mismatch unresolved).
- Publisher: UNIDENTIFIED.
- Copyright holder: UNIDENTIFIED.
- Evidence: app docs + QUL page. No license text.
- Confidence: LOW.
- Unresolved: translator identity (docs vs code), publisher, rights holder, contact channel.

**Generic Albanian (QUL IDs 249/250)**
- Translator: UNIDENTIFIED.
- Publisher: UNIDENTIFIED.
- Copyright holder: UNIDENTIFIED.
- Evidence: QUL resource page only.
- Confidence: LOW.

**Ruwwad Center Albanian (QUL IDs 755/756)**
- Translator/Publisher: Ruwwad Translation Center (named by QUL).
- Copyright holder: UNIDENTIFIED (likely Ruwwad Center, but not verified).
- Evidence: QUL resource page.
- Confidence: MEDIUM (name known, rights unverified).
- Unresolved: legal entity, contact channel, whether DB (contaminated) is part of licensed scope, whether JSON-only distribution is permitted.

### 3.2 Tafsir As-Saadi Albanian (QUL IDs 741/742)
- Original author: Abd al-Rahman ibn Nasir al-Sa'di (public domain likely due to age, but not verified here).
- Albanian translator: UNIDENTIFIED.
- Albanian publisher: UNIDENTIFIED.
- Copyright holder for Albanian translation: UNIDENTIFIED (likely translator/publisher, not the original author).
- Digital edition rights (HTML markup, grouping): UNIDENTIFIED.
- Evidence: QUL resource page + bundle.
- Confidence: LOW.
- Unresolved: translator, publisher, contact channel, whether Arabic original's public-domain status affects the translation (it does not).

### 3.3 Audio Recitations

**Mishari Rashid al-Afasy (QUL IDs 209/210)**
- Reciter: Mishari Rashid al-Afasy (named).
- Recording producer/studio: UNIDENTIFIED.
- Master-recording owner: UNIDENTIFIED.
- Distributor/CDN: `audio-cdn.tarteel.ai` (QUL platform infrastructure), not proof of rights.
- Timing metadata rights: UNIDENTIFIED.
- Evidence: QUL resource page + bundle README.
- Confidence: LOW.

**Mahmoud Khalil Al-Husary (QUL IDs 199/200)**
- Reciter: Mahmoud Khalil Al-Husary (named).
- Recording producer/studio: UNIDENTIFIED.
- Master-recording owner: UNIDENTIFIED.
- Evidence: QUL resource page.
- Confidence: LOW.

**Abdur-Rahman as-Sudais (QUL IDs 1135/1136)**
- Reciter: Abdur-Rahman as-Sudais (named).
- Recording producer/studio: UNIDENTIFIED.
- Master-recording owner: UNIDENTIFIED.
- Evidence: QUL resource page.
- Confidence: LOW.

### 3.4 Fonts, Mushaf Scripts and Layouts

**QPC V2 Font (QUL IDs 616-618)**
- Font designer: King Fahd Complex (KFGQPC), calligraphy by Usman Taha (per QUL page).
- Foundry: King Fahd Complex for the Printing of the Holy Quran.
- License: Not yet confirmed (QUL page).
- Rights holder: KFGQPC (likely), but embedding/redistribution terms not verified.
- Evidence: QUL resource page.
- Confidence: MEDIUM (source identified, terms unverified).

**KFGQPC V4 Layout (QUL ID 27)**
- Creator: KFGQPC.
- Rights holder: KFGQPC (likely).
- License: Not yet confirmed.
- Evidence: QUL resource page.
- Confidence: MEDIUM.

**QPC V2 Glyph Word-by-Word (QUL IDs 589/590)**
- Compiler: QUL (likely), underlying calligraphy KFGQPC.
- Rights: UNCONFIRMED.
- Confidence: LOW.

**Uthmani Word-by-Word (QUL IDs 93/94)**
- Compiler: QUL.
- Rights: UNCONFIRMED.
- Confidence: LOW.

### 3.5 Other QUL Datasets (metadata, morphology, topics, etc.)
- Creator/compiler: QUL/Tarteel (platform), possibly derived from third parties.
- Rights holder: UNIDENTIFIED for underlying content and compilation.
- Evidence: QUL resource pages.
- Confidence: LOW.

---

## 4. Evidence and Source Register

| Source | Type | Finding |
|---|---|---|
| QUL resource pages | Primary (via prior audits) | "Licence: Not yet confirmed" for all resources |
| QUL FAQ | Primary | Each resource has its own license; unconfirmed = not cleared |
| QUL repo LICENSE | Primary | MIT = source code only |
| Bundle README.md | Supporting | Source URLs only |
| App DATA_PROVENANCE.md | Supporting | Provenance mismatch (Hasan Efendi vs Sherif Ahmeti/Feti Mehdiu) |
| Local bundle | Primary | No license/attribution files |

No authoritative contact channels (email/phone/official form) were found in the bundle or previous reports. QUL platform channels (GitHub issues, Discord) are support channels, not verified licensing contacts for underlying rights holders.

---

## 5. Unresolved Ownership and Provenance Issues

1. Albanian translator identity mismatch in app docs vs code.
2. Ruwwad Center DB contains 3 languages without language column.
3. Recitation DB uses global verse index in `ayah_number`.
4. Mushaf package version incoherence (V4 layout + V2 glyphs/font).
5. No verified contact channels for any underlying rights holder.
6. Whether QUL has written distribution authorization for any resource — unknown.

---

## 6. Draft Permission Requests

### A. Albanian Translation Permission Request

**Subject:** Permission Request – Use of Albanian Quran Translation in "Takvimi për Shqiptarët" Android Application

Dear [Rights Holder / Publisher],

We are the developers of "Takvimi për Shqiptarët", a privacy-focused Islamic application for Albanian-speaking users, distributed via Google Play.

We are requesting written permission to use the following translation in our application:
- Resource: [Exact translation name, e.g. "Hasan Efendi Nahi" / "Albanian Translation (Sherif Ahmeti)" / "Ruwwad Center (Albanian)"]
- Source: QUL resource page: [URL]
- Local dataset: [file name]

Intended use:
- Display the translation text in the Quran reader.
- Offline inclusion in the APK/AAB.
- Technical conversion into application database format (SQLite/JSON).
- Multi-translation selection (one translation at a time, with attribution).
- Network delivery from our own infrastructure if needed.

Requested permissions:
- Commercial use in a free Android app distributed on Google Play.
- Redistribution and offline bundling.
- Modification/conversion into app-specific formats.
- Caching and local storage on user devices.
- Display in the application UI with attribution.
- Coverage for future app updates.

Attribution: We will display the translator name and source as required by you.

Questions:
1. Do you grant permission for the above uses?
2. What exact attribution wording and placement do you require?
3. Does permission cover the translation text, footnotes and editorial content separately?
4. Does permission cover future app updates and new releases?
5. Are there territorial or duration limitations?
6. Is permission revocable? If so, under what conditions?
7. Are there any fees or additional requirements?

We will not use the translation until written authorization is received.

Sincerely,
[Project Owner Name]
Takvimi për Shqiptarët

---

### B. Tafsir As-Saadi Permission Request

**Subject:** Permission Request – Use of Albanian Tafsir (As-Saadi) in "Takvimi për Shqiptarët"

Dear [Rights Holder / Publisher],

We request written permission to use the Albanian translation of Tafsir As-Saadi (QUL resource: [URL], file: sq-saadi.json/db) in our Android application.

We understand that the original Arabic work by Abd al-Rahman ibn Nasir al-Sa'di and the Albanian translation may have separate rights. We specifically request permission for the Albanian translation and its digital edition, including HTML-tagged text and ayah-grouping metadata.

Intended use: display tafsir in a dedicated section and/or Quran reader; offline bundling; format conversion; attribution.

Requested permissions: same as above (commercial, offline, conversion, caching, attribution, updates, territory, duration, revocation).

Questions: same as above, plus whether the Albanian translator/publisher can be identified for attribution.

---

### C. Audio Recording Permission Request

**Subject:** Permission Request – Use of Quran Recitation Audio in "Takvimi për Shqiptarët"

Dear [Recording Owner / Publisher],

We request written permission to use the recitation recordings of [Reciter Name] (QUL IDs: [...]) in our Android application.

We understand that recitation performance, recording/master rights, and timing metadata may have separate owners. We request permission covering:
- Offline playback and caching.
- Streaming from our own infrastructure.
- Ayah-level and word-level segmentation playback.
- Repeat and range playback.
- Technical processing (format conversion, indexing).
- Google Play distribution.

Questions: same as above, plus whether recording/master rights are available for redistribution and whether timing metadata may be used independently.

---

### D. Font and Mushaf Layout Permission Request

**Subject:** Permission Request – Use of KFGQPC Quran Fonts and Mushaf Layout Data

Dear King Fahd Complex for the Printing of the Holy Quran (KFGQPC),

We request written permission to use:
- QPC V2 font (QUL IDs 616-618) and associated glyph data (QUL IDs 589-590).
- KFGQPC V4 Tajweed layout database (QUL ID 27).

In our Android application, for:
- Font embedding in APK/AAB.
- Offline rendering of Quran text.
- Technical conversion and subsetting if needed.
- Display of Mushaf pages.
- Google Play distribution.

Questions: same as above, plus whether the font license permits mobile app embedding and whether the layout database has separate terms.

---

### E. QUL/Tarteel Platform Clarification Request

**Subject:** Clarification Request – Resource Rights and Distribution Authorization

Dear QUL/Tarteel team,

We are preparing licensing clearance for resources hosted on QUL for use in "Takvimi për Shqiptarët" (Google Play Android app).

Please clarify:
1. Who owns or administers the rights for each of the following resources: [list]?
2. Does QUL have written distribution authorization from the rights holders?
3. Does the QUL license/status apply to the underlying work or only to the platform/database compilation?
4. Can you introduce us to the relevant rights holders?
5. May a commercial Android application use these resources under the current terms?
6. What attribution is required for each resource?
7. Are there any resources with confirmed licenses that we may have missed?

We will not use any resource until rights are verified.

---

## 7. Response and Authorization Register

| Resource ID | Resource name | Rights holder | Contact channel | Request doc | Status | Response date | Auth doc | Scope granted | Restrictions | Expiry | Verification | Integration |
|---|---|---|---|---|---|---|---|---|---|---|---|---|
| TR-HEN | Hasan Efendi Nahi | UNIDENTIFIED | UNKNOWN | A | PREPARED – AWAITING OWNER APPROVAL | — | — | None | — | — | UNVERIFIED | BLOCKED |
| TR-AHM | Sherif Ahmeti | UNIDENTIFIED | UNKNOWN | A | PREPARED – AWAITING OWNER APPROVAL | — | — | None | — | — | UNVERIFIED | BLOCKED |
| TR-GEN | Generic Albanian | UNIDENTIFIED | UNKNOWN | A | PREPARED – AWAITING OWNER APPROVAL | — | — | None | — | — | UNVERIFIED | BLOCKED |
| TR-RUW | Ruwwad Center Albanian | Ruwwad Translation Center (unverified) | UNKNOWN | A | PREPARED – AWAITING OWNER APPROVAL | — | — | None | — | — | UNVERIFIED | BLOCKED |
| TAF-SAADI | Tafsir As-Saadi Albanian | UNIDENTIFIED | UNKNOWN | B | PREPARED – AWAITING OWNER APPROVAL | — | — | None | — | — | UNVERIFIED | BLOCKED |
| AUD-MISH | Mishari Recitation | UNIDENTIFIED (reciter named) | UNKNOWN | C | PREPARED – AWAITING OWNER APPROVAL | — | — | None | — | — | UNVERIFIED | BLOCKED |
| AUD-HUS | Husary Recitation | UNIDENTIFIED | UNKNOWN | C | PREPARED – AWAITING OWNER APPROVAL | — | — | None | — | — | UNVERIFIED | BLOCKED |
| AUD-SUD | Sudais Recitation | UNIDENTIFIED | UNKNOWN | C | PREPARED – AWAITING OWNER APPROVAL | — | — | None | — | — | UNVERIFIED | BLOCKED |
| FNT-QPCV2 | QPC V2 Font | KFGQPC (unverified) | UNKNOWN | D | PREPARED – AWAITING OWNER APPROVAL | — | — | None | — | — | UNVERIFIED | BLOCKED |
| LAY-V4 | KFGQPC V4 Layout | KFGQPC (unverified) | UNKNOWN | D | PREPARED – AWAITING OWNER APPROVAL | — | — | None | — | — | UNVERIFIED | BLOCKED |
| SCR-UTH | Uthmani WbW | QUL (unverified) | UNKNOWN | E | PREPARED – AWAITING OWNER APPROVAL | — | — | None | — | — | UNVERIFIED | BLOCKED |
| META | Quran Metadata | QUL (unverified) | UNKNOWN | E | PREPARED – AWAITING OWNER APPROVAL | — | — | None | — | — | UNVERIFIED | BLOCKED |
| MORPH | Morphology/Advanced | QUL (unverified) | UNKNOWN | E | PREPARED – AWAITING OWNER APPROVAL | — | — | None | — | — | UNVERIFIED | BLOCKED |

No resource is marked CLEARED.

---

## 8. Risk Classification and Blockers

- **Critical:** No verified licensing contact for any underlying rights holder.
- **High:** Reciter recording/master rights unknown; font redistribution terms unknown; provenance mismatch unresolved.
- **Medium:** Ruwwad DB contamination; recitation DB keying.
- **Low:** Mushaf package incoherence; metadata compilation terms.

---

## 9. Recommended Contact Sequence

1. QUL/Tarteel platform clarification (Request E) — to identify rights holders.
2. Albanian translation rights holders (Request A) — once identified.
3. Tafsir As-Saadi Albanian rights holder (Request B).
4. Audio recording owners (Request C).
5. KFGQPC for fonts/layouts (Request D).
6. Metadata/morphology compilation terms via QUL.

No contact may be made without owner approval.

---

## 10. Repository Integrity Verification

- Branch: `feat/permanently-free-open-source`
- HEAD: `d34c995684a1d259e114208cba998505644a6a52`
- `git status --short`: only untracked reports (`QUL.02...md`, `docs/audits/`).
- No pre-existing file modified.
- Only new artifact: `docs/audits/QUL.LIC.02_Rights_Holder_Identification_and_Permission_Request_Plan.md`.
- `app/google-services.json`: not present (unchanged).
- FREE.03B: preserved.
- No emails or requests sent.
- No commits, pushes, stashes, resets or branch switches.

---

## 11. Final Verdict

`RIGHTS IDENTIFICATION COMPLETE – PERMISSION REQUESTS PREPARED – AWAITING OWNER APPROVAL`

QUL integration remains blocked pending verified authorization.
