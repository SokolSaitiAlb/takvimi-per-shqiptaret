# QUL.05D – Word-by-Word Implementation Report

**Project:** Takvimi për Shqiptarët
**Phase:** QUL.05D – Word-by-Word Quran Integration

---

## 1. Features Implemented

- Word-by-word reading mode toggle in Quran Reader.
- Individual Arabic words rendered in a FlowRow (RTL) with clickable selection.
- Word selection dialog showing Arabic word and Surah/Ayah/Word identifiers.
- Fallback to normal reading when word-level data is unavailable.
- Uthmani word-by-word data loaded from QUL assets (83,668 records).
- Selection does not interfere with scrolling (clickable per word).

## 2. Limitations

- QUL Uthmani dataset provides Arabic words only; no Albanian word meanings or morphology are available in the bundle. No meanings are fabricated.
- QPC V2 glyph rendering not implemented.

## 3. Build and Tests

- `:app:compileDebugSources` — BUILD SUCCESSFUL.
- `:app:testDebugUnitTest` — BUILD SUCCESSFUL.
- Debug APK built and installed on Pixel 8a.

## 4. Git State

- Commit and push performed.
