# QUL Resource Replacement Plan

Audit date: 2026-12-13
Repository: https://github.com/SokolSaitiAlb/takvimi-per-shqiptaret

## Status
No replacement has been implemented. All QUL resources remain UNCONFIRMED. No verified alternative with suitable license has been identified yet.

## Replacement eligibility criteria (from QUL.LIC.04)
A replacement may be implemented only when:
1. Alternative identified.
2. Its license documented from original source.
3. Distribution terms verified (redistribution, commercial, offline).
4. Attribution prepared.
5. Data integrity checked (ayah indexing, diacritics, RTL).
6. Migration does not damage existing functionality.
7. No unverified religious content introduced.

## Current blockers
- No verified alternative Quran text/translation/tafsir/audio with suitable license identified.
- Automatic translation must NOT be used as replacement for verified Quran translation.
- No placeholder content may be presented as verified religious content.

## Scope clarification (2026-12-13)
The instruction to exclude affected resources from release scope applies exclusively to Production/Public Release. It does NOT authorize exclusion, removal, disabling, replacement, or modification during the current Google Play Closed Testing phase. All existing Quran assets must remain intact and available under current application behavior during Closed Testing. Any change to Quran resources requires explicit written approval from the project owner. Production release remains blocked until rights and licensing conditions are documented and approved.

## If no verified alternative exists
Affected resources must be excluded from Production/Public Release scope and marked BLOCKED. Do not improvise content. During Closed Testing, all existing assets remain intact.

## Resources at risk
All QUL resources (translations, tafsir, audio, word-by-word, mushaf layout, metadata, fonts) are currently used by the app. Replacement would affect:
- app/src/main/assets/qul/ (all subdirectories)
- Quran reader UI (word-by-word, audio playback, tafsir)
- Android Auto media library (PR #29)
- Quran Learning (PR #35) — placeholder content only, DRAFT

## Migration plan (if replacement found)
1. Identify old resource and reason.
2. Identify new resource and license.
3. List changed files (assets, repositories, tests).
4. Verify data integrity (ayah keys, counts, RTL, diacritics).
5. Run unit tests and build.
6. Document residual risks.

## Owner decision (2026-12-13)
All existing Quran-related assets and models must remain intact during the current Closed Testing phase. Do not delete, replace, disable, or modify any Quran resource without explicit owner approval. Continue Closed Testing and technical validation while preserving all assets. This preservation decision supersedes any earlier recommendation to remove, replace or disable Quran assets during Closed Testing. Production release and licensing-related resource changes wait for institutional clarification and owner approval.

## Recommendation
Preserve all existing Quran assets during Closed Testing. Document rights holders and licensing status. Prepare (but do not send) permission requests. Do not release Quran content features to production until written permissions are obtained (QUL.LIC.03) or verified replacement resources are identified (QUL.LIC.04). Mark QUL-related production release as BLOCKED; Closed Testing may continue with preserved assets.
