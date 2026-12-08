# GIT.17B CI Root Cause

Date: 2026-12-07 23:02:39
Branch: governance/github-hardening
Commit SHA: 097466a66179d0a90ad9cb8251fce92577ffc0c2

## Failure

Android Build & Test failed on PR #9 with:

- `P36ERepositoryLifecycleTest` > `cancellation propagates instead of being retried` — AssertionError
- `:app:validateSigningDebug` — missing `debug.keystore`

## Root cause

1. The test waited only for active collectors to reach zero, which could be true before the collector started.
2. The workflow ran `Build Debug APK` with `if: always()` while `Generate ephemeral debug keystore` did not run after a failed test step.

## Remediation

- Make the cancellation test wait for an explicit collector-start signal.
- Add `if: always()` to ephemeral debug keystore generation.

## Validation

- P36E repeated test: 10/10 PASS
- `testDebugUnitTest`: PASS
- `lintDebug`: PASS
- `validateSigningDebug`: PASS
- `assembleDebug`: PASS

Status: PASS
