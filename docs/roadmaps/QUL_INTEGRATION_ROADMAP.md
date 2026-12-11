# QUL Integration Roadmap

**Project:** Takvimi për Shqiptarët  
**Repository:** SokolSaitiAlb/takvimi-per-shqiptaret  
**Execution model:** Implement → Build → Fix errors → Retest → Commit → Merge → Push  
**Primary device target:** Google Pixel 8a

## Objective

Deliver a complete, usable Quran Reader powered by the actual QUL resources available in the local `qul-bundle`, including canonical Quran text, Albanian translations, Tafsir, word-by-word study and audio recitation.

This roadmap describes planned work. It does not claim that any phase is already complete. Integrate only resources actually present in the bundle; never fabricate missing Quran text, translations, Tafsir, word metadata, audio URLs or segment timings.

## Phase overview

| Phase | Name | Target outcome |
|---|---|---|
| QUL.05A | Core Quran Data | Local canonical Surah/Ayah data integrated with the existing Reader |
| QUL.05B | Albanian Translations | Selectable Albanian translations with available footnotes |
| QUL.05C | Tafsir Integration | Tafsir As-Saadi Albanian content linked to its Surah/Ayah |
| QUL.05D | Word-by-Word Quran | Arabic word segmentation and available Albanian word meanings |
| QUL.05E | Quran Audio Integration | Reciter selection and reliable Quran playback |
| QUL.05F | Advanced Quran Reader UI | Unified reading and study experience |
| QUL.05G | Pixel 8a Stabilization | Installed and tested functionality on the physical device |
| QUL.05H | Git Delivery & Release | Verified commits, merge, push and installable APK |

---

## QUL.05A — Core Quran Data

### Implementation
- Integrate the available canonical Quran datasets.
- Implement Surah and Ayah models.
- Implement local data sources and repositories.
- Preserve correct Surah/Ayah numbering, ordering and stable identifiers.
- Integrate the data with the existing Quran Reader.
- Handle missing or malformed records safely.
- Keep canonical Quran content separate from user-specific data.
- Preserve Room v20 and existing user data; avoid unnecessary migrations.

**Expected result:** The Reader loads canonical Quran content from local integrated data.

## QUL.05B — Albanian Translations

### Resources to integrate when present in the bundle
- Hasan Efendi Nahi.
- Sherif Ahmeti.
- Ruwwad Albanian Translation.
- Other available Albanian translations.

### Implementation
- Translation models, metadata, local data sources and repositories.
- Correct Surah/Ayah mapping.
- Translation selector.
- Display selected translation under the corresponding Ayah.
- Footnotes where supplied by the dataset.
- Preserve the current reading position when switching translations.
- Persist the selected translation using the existing settings architecture.
- Keep the existing Albanian translation available; do not overwrite it.

**Expected result:** Users can select and compare the Albanian translations actually integrated.

## QUL.05C — Tafsir Integration

### Implementation
- Integrate the available Albanian Tafsir As-Saadi dataset.
- Map Tafsir records to the correct Surah and Ayah.
- Implement Tafsir models, data source and repository.
- Add a Tafsir detail screen, sheet or equivalent Reader entry point.
- Support long-form text and correct Unicode rendering.
- Handle Ayahs without Tafsir without generating replacement content.
- Preserve the Reader position when returning from Tafsir.

**Expected result:** Users can open the available Tafsir for the selected Ayah.

## QUL.05D — Word-by-Word Quran

### Implementation
- Implement word-level data models and repository.
- Parse the actual available QUL word-by-word resources.
- Preserve Surah number, Ayah number and word position.
- Display original Arabic words in the correct order and RTL layout.
- Display Albanian word meanings where supplied.
- Display transliteration, roots, grammar and word audio metadata only when supplied.
- Implement interactive word selection and available word details.
- Provide normal-reading and word-by-word modes.
- Preserve reading position when switching modes.
- Handle incomplete word-level coverage honestly and fall back to normal reading.

**Expected result:** Users can study each Ayah word by word using the metadata actually available.

## QUL.05E — Quran Audio Integration

### Target reciters, subject to actual bundle availability
- Mishari Rashid al-Afasy.
- Mahmoud Khalil Al-Husary.
- Abdur-Rahman al-Sudais.

### Implementation
- Audio metadata models and repository.
- Reciter selector.
- Play and pause.
- Playback progress and seeking.
- Ayah navigation and supported repeat behavior.
- Network error and interruption handling.
- Background playback using the appropriate Android service architecture.
- Audio caching/offline playback only where source files and storage design support it.
- Use real source URLs and metadata; never invent audio assets or segment timings.

**Expected result:** Users can listen to available Quran recitations from the app.

## QUL.05F — Advanced Quran Reader UI

### Implementation
- Unify Arabic Quran text, selectable translations, Tafsir and word-by-word mode.
- Integrate reciter selection and the audio player.
- Preserve existing bookmarks, highlights, notes and reading progress.
- Provide Surah/Ayah navigation.
- Ensure correct Arabic shaping, RTL behavior and readable typography.
- Support text-size preferences and existing app themes.
- Optimize responsive layouts for Pixel 8a.
- Preserve existing Reader behavior and user data.

**Expected result:** One cohesive Quran reading and study experience rather than disconnected features.

## QUL.05G — Pixel 8a Stabilization

### Device verification
- Build the complete Android application.
- Install the debug APK on the physical Pixel 8a.
- Test Surah Al-Fatiha and Al-Baqarah.
- Test Arabic text and Surah/Ayah navigation.
- Test every integrated Albanian translation and available footnotes.
- Test Tafsir navigation and long-text scrolling.
- Test word-by-word ordering, meanings and selection.
- Test audio playback, seeking, interruptions and background behavior.
- Test bookmarks, highlights and reading progress.
- Check crashes, memory use, responsiveness and UI behavior.
- Fix discovered defects and repeat the relevant tests.

If the physical device is unavailable, produce the APK and clearly report which device checks remain outstanding. Do not claim physical-device verification without performing it.

**Expected result:** Integrated functionality is installable and verified on the target device, with any remaining device-only checks explicitly identified.

## QUL.05H — Git Delivery & Release

### Implementation and delivery
- Inspect the current branch, HEAD and working tree before Git operations.
- Preserve unrelated work, including FREE.03B changes.
- Run the relevant tests and build before delivery.
- Stage only files belonging to the completed implementation.
- Create descriptive commits.
- Merge completed work into `main` when the branch state and integration are safe.
- Push to GitHub and verify the remote branch head.
- Generate and retain the final installable APK.
- Produce a concise delivery report with implemented features, test/build results, commit SHAs and merge/push status.

**Expected result:** Completed implementation is integrated into GitHub and an installable APK is available.

---

## Mandatory implementation pipeline

Every phase follows this execution cycle:

1. **IMPLEMENT** — Write and integrate working code.
2. **BUILD** — Run the relevant Gradle build and tests.
3. **FIX ERRORS** — Diagnose root causes and fix failures; do not hide or suppress them.
4. **RETEST** — Repeat the failing tests and relevant build until successful.
5. **COMMIT** — Commit only the completed phase's relevant changes.
6. **MERGE** — Merge into `main` when safe.
7. **PUSH** — Push and verify the GitHub remote state.
8. **NEXT PHASE** — Continue with the next independent implementation phase.

Do not stop after repository inspection or produce another planning/audit phase instead of implementation. When a failure occurs, fix it and continue.

## Git safety rules

- Never discard existing user changes.
- Do not reset, clean, or overwrite unrelated work.
- Do not use force-push.
- Do not stage unrelated files.
- Preserve FREE.03B and other independent work.
- Resolve conflicts while retaining all valid changes.
- If a safe merge is not possible, keep the completed work on its feature branch and report the concrete blocker; do not force integration.

## Final product acceptance criteria

The completed Quran Reader should provide, to the extent supported by the actual integrated datasets:

- Complete canonical Quran text: 114 Surahs and their Ayahs.
- Selectable Albanian translations.
- Ayah-linked Tafsir.
- Word-by-word Arabic and available Albanian meanings.
- Quran recitation playback and controls.
- Existing bookmarks, highlights and reading progress.
- Correct Arabic RTL rendering and responsive Pixel 8a UI.
- A tested Android build and installable APK.

## Current execution checkpoint

The next implementation phase in the sequence is **QUL.05D — Word-by-Word Quran**. After it, proceed to QUL.05E, QUL.05F, QUL.05G and QUL.05H without inserting additional planning or audit phases.

**Status:** Roadmap recorded; phase completion must be tracked separately and must reflect actual implementation and test evidence.
