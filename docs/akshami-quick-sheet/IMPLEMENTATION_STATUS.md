# AKSHAMI Quick Sheet — Implementation Status

**Branch:** `feat/akshami-quick-sheet`  
**Base:** `main` at `4f4f863dde8c7ce405266228c2662a7f35163a55`  
**Status:** IN PROGRESS — NOT RELEASE CANDIDATE

## Implemented on this branch

- Added `GeoDistance` as the shared validated Haversine implementation.
- Added unit tests for identical coordinates, a known Prishtina coordinate pair, invalid coordinates, and upward-rounded walking estimates.
- Added a batch Room query for favorite place IDs; offline mosque mapping no longer performs one favorite lookup per row.
- Corrected the bundled dataset initialization threshold to 1,940 records (1,902 canonical records plus 38 supplemental Skopje records) and retained the Skopje sentinel check. This avoids the previous `count < 1950` condition repeatedly reparsing the bundled assets for a complete 1,940-row dataset.
- Added a DataStore-backed nearest-mosque snapshot containing mosque identity/coordinates, origin coordinates, distance, GPS accuracy, location timestamp, and calculation timestamp.
- Added raw last-known and balanced-current location methods to the existing `LocationProvider`.
- Updated mosque discovery to use the `LocationProvider` API, preferring a recent/accurate cached fix before requesting a balanced fix.
- Added `AkshamiQuickViewModel` and `AkshamiQuickSheet`; the Home prayer integration card opens the sheet immediately, while cache/GPS/Room work runs asynchronously.
- Reused the existing `PersonalTrackerCard` and added walking navigation using exact mosque coordinates with `mode=w`; a Google Maps web walking URL is used as fallback.
- Added unit tests for cache timestamp freshness and GPS accuracy metadata.

## Important semantics

- Haversine output is straight-line distance, not road distance.
- Walking minutes are an approximate estimate based on straight-line distance; they are not a route ETA.
- The cached snapshot is always paired with its origin coordinates and location metadata. A cached distance must not be represented as a fresh GPS measurement unless its timestamp/accuracy checks pass.
- No network request is required to open the sheet. The first run may show an empty nearest-mosque state until the offline Room dataset is initialized in the background.
- The 38 supplemental Skopje records overlap geographically with records in the North Macedonia dataset. The current implementation preserves existing record IDs and does not silently delete or rewrite dataset records.

## Not yet verified

- No Gradle build or unit test execution was possible from the GitHub-only execution environment.
- No Room instrumentation test or Compose UI test has been run.
- No physical Pixel 8a test has been performed.
- No CI workflow run was created for this branch; GitHub reports no workflow run/status for the current branch head.
- GPS permission denial, GPS disabled, stale location, poor accuracy, no internet, first-run empty cache, and navigation fallback still require device-level verification.
- The user’s local working tree and unpushed/untracked changes are not visible through the remote GitHub connection. This branch was created from the current remote `main`; those local changes have not been imported.

## Next engineering steps

1. Reconcile any local uncommitted work with this branch without overwriting either side.
2. Run `./gradlew :app:testDebugUnitTest`, then the project’s Android/Compose test tasks and a debug build.
3. Add Room repository and Compose UI tests for cache-first sheet opening and refresh behavior.
4. Verify the walking intent and exact destination coordinates on Pixel 8a.
5. Capture performance evidence for first open, subsequent cached opens, dataset initialization, and refresh.
6. Update this document with actual test results before considering an RC.

## Release gate

This branch is not approved for production release. No signing, Play Console upload, production deployment, or religious-content publication decision is made by this work.
