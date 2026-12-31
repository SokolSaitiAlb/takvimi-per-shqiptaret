# Issues and Fixes — AKSHAMI Quick Sheet

## Issue register

| ID | Severity | Area | Description | Status | Fix |
|---|---|---|---|---|---|
| H2 | Medium | Location | No timeout on `getCurrentBalancedLocation()` — could hang refresh job indefinitely | FIXED (Phase 4) | `withTimeoutOrNull(10_000L)` + fallback to lastKnown |
| H3 | Medium | ViewModel | `refreshJob` silently dropped on concurrent refresh — no retry after hang | FIXED (Phase 4) | `refreshJob?.cancel()` before launching (cancel/replace) |
| M3 | Low | Cache | `decodeSnapshot` trusted any persisted Float (NaN/Infinity/negative) for accuracy | FIXED (Phase 4) | Range-check: reject non-finite or negative |
| M6 | Low | UI | Navigation silently did nothing if no Maps/browser | FIXED (Phase 4) | Toast "Nuk u gjet aplikacion për navigim." |
| M7 | Low | UI | Sheet stayed open after "Navigo" | FIXED (Phase 4) | `showAkshamiQuickSheet = false` on navigate |
| M1 | Medium | Data | Duplicate Skopje records (38 supplemental overlap N. Macedonia) | OPEN | Deferred — needs data decision |
| M2 | Medium | Cache | No dataset version in `NearestMosqueCache` | OPEN | Deferred — needs schema change |
| M4 | Medium | Performance | Full-table load + sort (1940 records) in memory | OPEN | Deferred — needs profiling |
| M5 | Medium | Architecture | `MosqueViewModel` creates own `LocationProvider` (inconsistent) | OPEN | Deferred |
| L5 | Low | Tests | Missing test coverage (repository, LocationProvider, HomeScreen, Compose states) | PARTIAL | +12 tests added (Phase 5); gaps remain |

## Phase 4 changed files
- `app/src/main/java/com/example/ui/viewmodels/AkshamiQuickViewModel.kt` (H2, H3)
- `app/src/main/java/com/example/data/cache/NearestMosqueCache.kt` (M3)
- `app/src/main/java/com/example/ui/screens/HomeScreen.kt` (M6, M7)

## Phase 5 added tests
- `app/src/test/java/com/example/util/GeoDistanceTest.kt` (+4 tests)
- `app/src/test/java/com/example/data/cache/NearestMosqueCacheTest.kt` (4 tests, new)
- `app/src/test/java/com/example/AkshamiQuickViewModelTest.kt` (4 tests, new)

## Verification
- `:app:compileDebugKotlin`: BUILD SUCCESSFUL
- `:app:testDebugUnitTest`: 603/603 pass, 0 fail/skip/err
- `:app:assembleDebug`: BUILD SUCCESSFUL