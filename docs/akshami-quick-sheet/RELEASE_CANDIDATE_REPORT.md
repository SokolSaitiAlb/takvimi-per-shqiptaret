# AKSHAMI Quick Sheet — Release Candidate Report

**Branch:** `feat/akshami-quick-sheet` (HEAD `380079ea` + uncommitted Phase 4 fixes + Phase 5 tests + Phase 7 docs)
**Base:** `main` (now `6a2e2e39`, was `4f4f863d` at branch creation)
**Date:** 2026-12-30
**Status:** RC NOT READY (see RC Decision)

## 1. Feature overview
- **Scope:** Cache-first, offline-capable bottom sheet opened from the Home prayer integration card. Shows next-prayer countdown ("KOHA PËR AKSHAMI"), nearest mosque (name, straight-line distance, approximate walking time, GPS accuracy/freshness), "Navigo në këmbë" button (Google Maps walking + web fallback), refresh button, and existing `PersonalTrackerCard`.
- **Architecture:** UI (`AkshamiQuickSheet`, `SmartPrayerIntegrationCard`) → ViewModel (`AkshamiQuickViewModel`) → cache (`NearestMosqueCache`, DataStore) + repository (`MosqueRepositoryImpl`/`MosqueRepository`, Room) → `LocationProvider` (FusedLocation).
- **UX:** Sheet opens immediately using cached state; cache/GPS/Room work runs asynchronously. No blocking spinner while valid cached data exists.
- **Offline-first:** No network required to open. First run may show empty nearest-mosque state until offline Room dataset initializes. Cached snapshot (with origin coords + timestamps) shown if fresh/usable. No silent substitution of live GPS for cached data.

## 2. Implementation summary

### Files created (feature branch)
- `app/src/main/java/com/example/util/GeoDistance.kt`
- `app/src/main/java/com/example/data/cache/NearestMosqueCache.kt`
- `app/src/main/java/com/example/ui/viewmodels/AkshamiQuickViewModel.kt`
- `app/src/main/java/com/example/ui/components/AkshamiQuickSheet.kt`
- `app/src/main/java/com/example/ui/components/places/SmartPrayerIntegrationCard.kt`
- `app/src/test/java/com/example/util/GeoDistanceTest.kt` (8 tests)
- `app/src/test/java/com/example/data/cache/NearestMosqueSnapshotTest.kt` (3 tests)
- `app/src/androidTest/java/com/example/ui/components/AkshamiQuickSheetTest.kt` (1 test)
- `docs/akshami-quick-sheet/IMPLEMENTATION_STATUS.md`

### Files modified (feature branch)
- `MosqueRepository.kt`, `MosqueRepositoryImpl.kt`, `PlaceDao.kt`, `LocationProvider.kt`, `MosqueViewModel.kt`, `HomeScreen.kt`

### Phase 4 fixes (uncommitted, applied this run)
- `AkshamiQuickViewModel.kt`: cancel/replace refreshJob; 10s timeout on balanced fix (H2/H3).
- `NearestMosqueCache.kt`: accuracy range-check in decodeSnapshot (M3).
- `HomeScreen.kt`: dismiss sheet on navigate; Toast on no-app fallback (M6/M7).

### Phase 5 tests (uncommitted, applied this run)
- `GeoDistanceTest.kt`: +4 tests (NaN/infinite, negative distance, invalid speed, antipodal).
- New: `NearestMosqueCacheTest.kt` (4 tests).
- New: `AkshamiQuickViewModelTest.kt` (4 tests).

### Main architectural decisions
- Cache-first sheet open. DataStore snapshot with origin coords + timestamps.
- Haversine as single source of truth (`GeoDistance`), straight-line distance labeled as approximation.
- Walking minutes = ceil(distance/80 m/min), coerced ≥1.
- `LocationProvider` reused (shared from AppViewModel).
- Asset-based offline dataset (1,940 records).

### Cache and location strategy
- `NearestMosqueCache`: DataStore-backed, atomic `edit`, validation on save (incl. Phase 4 accuracy range-check), freshness (30 min) + accuracy (≤200m) helpers.
- Location: cached fix first if fresh+accurate; else balanced fix (10s timeout) with fallback to last-known.

### Navigation behavior
- Google Maps walking URI with web fallback; Toast if neither resolves. Sheet dismissed on navigate.

## 3. Build evidence
- Environment: Windows 11, JDK 21 (Android Studio JBR), Android SDK, Gradle wrapper.
- `:app:compileDebugKotlin`: BUILD SUCCESSFUL.
- `:app:testDebugUnitTest`: BUILD SUCCESSFUL — 603 tests, 603 passed, 0 failed, 0 skipped, 0 errors, 85 classes.
- `:app:assembleDebug`: BUILD SUCCESSFUL.
- `:app:lintDebug`: BUILD SUCCESSFUL — 476 issues (13 Hint, 402 Warning, 61 Error), all pre-existing, 0 new in akshami files.
- No dependency upgrades.

## 4. Test evidence
- Unit tests: 603/603 pass (85 classes).
- AKSHAMI-specific: GeoDistanceTest (8), NearestMosqueSnapshotTest (3), NearestMosqueCacheTest (4), AkshamiQuickViewModelTest (4) = 19 akshami tests, all pass.
- Compose: AkshamiQuickSheetTest (1) — NOT RUN (device unavailable).
- Instrumentation: NOT RUN (device unavailable).
- Known untested: GPS permission denial, GPS disabled, stale location, poor accuracy, no internet, first-run empty cache, navigation fallback, performance, MosqueRepositoryImpl, LocationProvider, HomeScreen integration, Compose empty/loading/error states.

## 5. Device validation
No physical device validation performed for this feature. Pixel 8a was not connected during this autonomous run. Do not claim physical device validation.

## 6. Security and data integrity
- Location permissions checked via ContextCompat. Permission-denied path sets error message.
- Cache: DataStore-backed, atomic edit, validation on save (Phase 4 accuracy range-check). No secrets stored.
- Coordinate validation: GeoDistance.isValidCoordinate (finite + range). Used in cache save and repository mapping.
- Existing data preservation: initializeDatabaseFromAssets only inserts if count < 1940 || skopjeSample == null. No deletion.
- No exposed secrets: no API keys/JWTs in akshami code. Navigation uses public Google Maps URIs.
- Straight-line vs walking: Haversine labeled as straight-line; walking minutes labeled approximate with disclaimer.

## 7. Regression assessment
- HomeScreen: feature adds quick sheet integration; does not remove existing prayer display/countdown/tracker. KMSH source-awareness (on main) is NOT in this branch → merge conflict expected on integration.
- Personal Tracker: reused in sheet. Functional by source inspection.
- Mosque features: MosqueViewModel/MosqueRepository unchanged in behavior. SmartPrayerIntegrationCard opens quick sheet.
- Prayer functionality: no changes to Prayer Engine/calculations. Verified by diff.
- Protected modules: no changes to Qibla, Adhan, Quran/WBW/Tafsir/Hifz, Dhikr. Verified by diff file list.

## 8. Known issues
1. H1 (High): HomeScreen.kt merge conflict with KMSH work. Branch is pre-KMSH main.
2. M1 (Medium): Duplicate Skopje records (38 supplemental overlap).
3. M2 (Medium): No dataset version in cache.
4. M4 (Medium): Full-table load + sort (1940 records), unprofiled.
5. M5 (Medium): MosqueViewModel creates own LocationProvider (inconsistent).
6. Test coverage gaps: MosqueRepositoryImpl, LocationProvider, HomeScreen integration, Compose states, navigation intent.
7. No instrumentation test run (device unavailable).
8. No CI run for branch.
9. 61 pre-existing lint errors (strings.xml, QiblaOnboardingScreen, PrayerAlarmTime, local.properties).
10. No physical device validation.

## 9. RC decision

**RC NOT READY.**

### Evidence
- Build: PASS. Unit tests: 603/603 pass. Compose/instrumentation: NOT RUN.
- Physical device validation: NONE.
- Branch integration: H1 unresolved.
- Open design issues: M1, M2, M4, M5.
- Test coverage gaps: 15 listed.
- No CI run.

### Blocking conditions
1. Branch integration with KMSH work (H1).
2. Instrumentation tests on device/emulator.
3. Physical device verification (GPS permission denial, GPS disabled, stale/poor location, no internet, first-run empty cache, navigation fallback, performance).
4. Missing tests (MosqueRepositoryImpl, LocationProvider, HomeScreen integration, Compose states).
5. Pre-existing lint cleanup (61 errors).

### Non-blocking but recommended
- M1 (Skopje dedup), M2 (dataset version), M4 (performance), M5 (LocationProvider ownership).
- Migrate AkshamiQuickSheetTest to v2 Compose test rule.

## Final metadata
- Current branch: feat/akshami-quick-sheet (detached HEAD 380079ea + uncommitted changes).
- Main branch HEAD: 6a2e2e39 (KMSH work committed).
- Changed files (Phase 4+5): 3 modified source + 2 new test files.
- Build/test evidence: compile SUCCESSFUL, 603/603 pass, assemble SUCCESSFUL, lint SUCCESSFUL (0 new akshami errors).
- Outstanding blockers: H1, no instrumentation test run, no device verification, missing tests, M1/M2/M4/M5.
- RC decision: RC NOT READY.
- Recommended next actions:
  1. Preserve KMSH work on branch; rebase akshami onto KMSH-inclusive main; resolve HomeScreen.kt conflict.
  2. Reconnect device; run connectedDebugAndroidTest.
  3. Device-verify GPS permission denial, GPS disabled, stale/poor location, no internet, first-run empty cache, navigation fallback, performance.
  4. Add missing tests.
  5. Clean 61 pre-existing lint errors.
  6. Address M1/M2/M4/M5.

---

**No release created. No merge. No deployment. No signing changes. No production readiness claim. No religious review approval. Documentation only. All existing work preserved. Main workspace: HEAD `6a2e2e39` (KMSH committed). Worktree/branch: `feat/akshami-quick-sheet` detached HEAD `380079ea` + uncommitted changes. Device: not connected this session.**