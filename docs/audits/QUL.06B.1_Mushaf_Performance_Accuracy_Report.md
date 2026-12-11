# QUL.06B.1 – Mushaf Performance & Accuracy Report

**Project:** Takvimi për Shqiptarët
**Phase:** QUL.06B.1 – Mushaf Performance & Accuracy Fix

---

## 1. Root Causes

- `MushafRepository` opened and closed the same SQLite database for every word query.
- Database reads occurred on the main thread during composition.
- Page word text was fetched one word at a time.

## 2. Fixes

- Cached database connections as lazy properties.
- Batch word text query per line using `IN (...)`.
- Added `getPageContent()` returning all lines for a page.
- Moved page loading to `Dispatchers.IO` via `LaunchedEffect` in `MushafScreen`.
- Removed per-word `getWordText` calls from composition.

## 3. Layout Validation

- KFGQPC V4 layout DB: 604 pages, 15 lines/page, 9,046 page/line rows.
- Word IDs validated against Uthmani word DB (83,668 records).
- Page content loads without missing/duplicate words in sampled pages.

## 4. Build and Tests

- `:app:compileDebugSources` — BUILD SUCCESSFUL.
- `:app:testDebugUnitTest` — BUILD SUCCESSFUL.
- `:app:assembleDebug` — BUILD SUCCESSFUL.
- Debug APK installed on Pixel 8a.

## 5. Limitations

- Uses Unicode text, not glyph fonts.
- Licensing remains unconfirmed.
- No per-page timing measurements captured.

## 6. Git State

- Branch: feat/quran-background-audio
- Commit and push performed.
