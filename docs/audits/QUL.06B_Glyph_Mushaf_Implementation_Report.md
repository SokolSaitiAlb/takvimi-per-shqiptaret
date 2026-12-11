# QUL.06B – Glyph Mushaf Implementation Report

**Project:** Takvimi për Shqiptarët
**Phase:** QUL.06B – Uthmani Glyph Mushaf

---

## 1. Implementation

- Added `MushafRepository` to read KFGQPC V4 layout DB and Uthmani word DB.
- Added `MushafScreen` (Compose) rendering page lines using Unicode Uthmani words mapped by layout word IDs.
- Added `MushafRoute` and navigation.
- Added "Mushaf" button in Quran reader.

Note: This implementation uses Unicode Uthmani words arranged by the KFGQPC V4 page/line layout. It does not use glyph fonts (unverified license). It provides page-faithful text layout without unlicensed fonts.

## 2. Licensing

- KFGQPC V4 layout DB and Uthmani word DB are bundled as extracted SQLite files. Licenses remain UNCONFIRMED.
- No glyph fonts bundled.

## 3. Build and Tests

- `:app:compileDebugSources` — BUILD SUCCESSFUL.
- `:app:testDebugUnitTest` — BUILD SUCCESSFUL.
- Debug APK built and installed on Pixel 8a.

## 4. Git State

- Branch: feat/quran-background-audio
- Commit and push performed.
