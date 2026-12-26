# QUL Resource Inventory

Audit date: 2026-12-13
Repository: https://github.com/SokolSaitiAlb/takvimi-per-shqiptaret
Baseline main SHA: a1d40856219e8c10abf2bb3cefd56f4951b25977

## Source location
All QUL resources are under `app/src/main/assets/qul/` plus legacy `app/src/main/assets/Quran/`.

## Resource groups (from QUL.03/QUL.LIC.01)

1. Quran metadata (ayah, hizb, juz, rub, sajda, surah-names) — QUL IDs 113-118, 103-106
2. Uthmani word-by-word (QPC v2 glyph, Uthmani) — QUL IDs 93/94
3. Mushaf layout (KFGQPC V4 1441h print) — QUL ID 27
4. Recitation audio:
   - Abdur-Rahman As-Sudais
   - Mahmoud Khalil Al-Husary (Murattal)
   - Mishari Rashid Al-Afasy (ayah-by-ayah)
5. Tafsir: Tafsir As-Saadi (Albanian)
6. Translations (Albanian):
   - Hasan Efendi Nahi (simple/footnote-tags/inline/chunks)
   - Sherif Ahmeti
   - Generic Albanian
   - Ruwwad Center Albanian
7. Saheeh International (English)
8. Morphology/advanced (124-126, 1184-1186, etc.)
9. Fonts (KFGQPC productions) — QUL IDs 616-618
10. Legacy Quran assets under `app/src/main/assets/Quran/` (asbab, tafsir, word_by_word)

## Status of every resource
All QUL resources: **UNCONFIRMED — NOT CLEARED FOR REDISTRIBUTION**.

No LICENSE, NOTICE, COPYRIGHT or attribution files found in the bundle. QUL resource pages mark every resource as "Not yet confirmed". QUL FAQ states each resource has its own license; unconfirmed = not cleared.

## Count summary
- APPROVED: 0
- PENDING_PERMISSION: all QUL content resources (translations, tafsir, audio, word-by-word, mushaf layout, metadata, fonts)
- REPLACEMENT_REQUIRED: none yet (alternatives not verified)
- REVIEW_REQUIRED: all (license terms unclear)
- BLOCKED: none individually; collectively all QUL content is blocked for release

## Evidence
- docs/audits/QUL.LIC.01_Resource_Licensing_and_Rights_Clearance_Report.md
- docs/audits/QUL.03_Local_Resource_Validation_Report.md
- docs/audits/QUL.03.1_Report_Consistency_Verification.md
- docs/audits/QUL.LIC.02_Rights_Holder_Identification_and_Permission_Request_Plan.md
- docs/audits/QUL.LIC.03_Official_Contact_Verification_and_Permission_Outreach_Report.md

Conclusion: No Quran-related resource is cleared for redistribution. License verification (QUL.LIC.03) and replacement (QUL.LIC.04) remain mandatory release gates.
