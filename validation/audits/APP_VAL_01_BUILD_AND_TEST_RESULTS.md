# APP.VAL.01-D — Build & Test Results

Audit date: 2026-12-13
Repository: https://github.com/SokolSaitiAlb/takvimi-per-shqiptaret
Baseline main SHA: 793b1f0e915f3343add12b75a4f75b064a7d95fa

## Commands executed

1. `.\gradlew.bat :app:compileDebugKotlin` — BUILD SUCCESSFUL (20s)
2. `.\gradlew.bat :app:testDebugUnitTest` — BUILD SUCCESSFUL (4s, up-to-date)
3. `.\gradlew.bat :app:lintDebug` — BUILD SUCCESSFUL (1m 31s)
4. `.\gradlew.bat :app:assembleDebug` — BUILD SUCCESSFUL (3s)

All four commands passed. No failures.

## Test results

- Unit tests: up-to-date (no failures reported). Configuration cache stored.
- Instrumentation tests (connectedDebugAndroidTest): not run (no connected device at audit time; device was connected earlier but not for this specific run). Status: NOT_TESTED.
- BundleRelease: not run in this audit (verified separately in PR #34 validation: unsigned AAB verified).

## Findings

- F-BLD-01 (INFO): All four required Gradle commands pass on main HEAD. Status: VERIFIED.
- F-BLD-02 (INFO): No test failures. Status: VERIFIED.
- F-BLD-03 (LOW): Instrumentation tests not executed in this audit. Status: NOT_TESTED.
- F-BLD-04 (INFO): Build uses configuration cache (stored). Status: VERIFIED.

## Conclusion
Build and test integrity is intact on main HEAD. No compilation, lint, or unit test failures. No code or configuration changes made.
