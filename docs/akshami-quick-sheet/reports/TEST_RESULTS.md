# Test Results — AKSHAMI Quick Sheet

## Unit tests (JVM, Robolectric)
- Command: `.\gradlew.bat :app:testDebugUnitTest --offline`
- Result: BUILD SUCCESSFUL
- Total: 603 | Passed: 603 | Failed: 0 | Skipped: 0 | Errors: 0 | Classes: 85

### AKSHAMI-specific tests
| Test file | Tests | Result |
|---|---|---|
| GeoDistanceTest | 8 | PASS |
| NearestMosqueSnapshotTest | 3 | PASS |
| NearestMosqueCacheTest | 4 | PASS |
| AkshamiQuickViewModelTest | 4 | PASS |
| AkshamiQuickSheetTest (Compose, androidTest) | 1 | NOT RUN (device unavailable) |

## Build
- `:app:compileDebugKotlin`: BUILD SUCCESSFUL
- `:app:assembleDebug`: BUILD SUCCESSFUL

## Lint
- `:app:lintDebug`: BUILD SUCCESSFUL
- 476 issues (13 Hint, 402 Warning, 61 Error) — all pre-existing, 0 new in akshami files.

## Instrumentation tests
- `:app:connectedDebugAndroidTest`: NOT RUN (device unavailable this session).

## Known untested scenarios
GPS permission denial, GPS disabled, stale location, poor accuracy, no internet, first-run empty cache, navigation fallback, performance, MosqueRepositoryImpl, LocationProvider, HomeScreen integration, Compose empty/loading/error states.