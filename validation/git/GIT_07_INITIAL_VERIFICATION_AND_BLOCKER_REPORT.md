# GIT.07 — Initial Verification & Blocker Report

**Project:** Takvimi për Shqiptarët  
**Repository:** `SokolSaitiAlb/takvimi-per-shqiptaret`  
**Pull Request:** [#1 — Integrate Android and Firebase project](https://github.com/SokolSaitiAlb/takvimi-per-shqiptaret/pull/1)  
**Baseline source:** `integrate-android`  
**Baseline commit:** `5b8987361747390f3577753ae745eed8267194a5`  
**Target:** `main` (`d3dfa80b1f721218cda15374e51327e2b97cde53`)  
**Report status:** Initial evidence captured; remediation not yet complete.

## Executive decision

**GIT.07: BLOCKED. PR #1 is not ready for final review or merge authorization.**

The GitHub Actions run associated with the baseline commit failed. The Android lint task passed, but the unit-test task failed and caused the debug APK and release bundle steps to be skipped.

## Verified GitHub state

- PR #1 is open and targets `main`.
- Source branch is `integrate-android`.
- PR head: `5b8987361747390f3577753ae745eed8267194a5`.
- PR base: `d3dfa80b1f721218cda15374e51327e2b97cde53`.
- GitHub reports 1,298 changed files, 265,775 additions, 0 deletions.
- GitHub reports the PR as mergeable, but mergeability is not evidence of correctness.
- Both `main` and `integrate-android` are currently unprotected according to the branch metadata returned by GitHub.
- No combined commit status entries were returned.
- One Android CI workflow run was found for the baseline PR commit: run `47221628352`, conclusion `failure`.

## CI evidence

Workflow: **Android CI**  
Run: [47221628352](https://github.com/SokolSaitiAlb/takvimi-per-shqiptaret/actions/runs/47221628352)  
Job: **Build & Test** (`144665077680`)

| Step | Result |
|---|---|
| Checkout | PASS |
| JDK 17 setup | PASS |
| `lintDebug` | PASS |
| `testDebugUnitTest` | FAIL |
| `assembleDebug` | SKIPPED |
| `bundleRelease` | SKIPPED |

The test log reports **291 tests completed, 39 failed**. The failures share the reported exception `java.lang.UnsupportedOperationException at DefaultSdkProvider.java:170`. The current log excerpt identifies the common exception but does not yet establish its root cause. It must not be “fixed” by guessing or by suppressing tests. Retrieve the XML/HTML test report or reproduce the failing task to identify the precise SDK/provider mismatch.

Lint completed successfully in 7m 15s. Compilation emitted numerous warnings; these are not currently treated as the cause of the CI failure.

## Open PR review findings

Five unresolved, non-outdated inline review threads were returned:

1. **P1 — Client billing verifier grants entitlement without server verification.**  
   File: `app/src/main/java/com/example/data/billing/SupporterEntitlementVerifier.kt`.  
   The implementation currently fabricates an expiry and returns `Verified` after local product/token checks. Production must fail closed unless the authoritative backend confirms the purchase.

2. **P1 — Android application ID differs from the production package identity.**  
   File: `app/build.gradle.kts`.  
   Current value: `com.aistudio.takvimi.kwtp`; backend allowlist/RTDN identity: `com.albkestrel.takvimi_per_shqiptaret`.  
   **Governance constraint:** the PR explicitly says production package/flavor migration is not included. Do not silently change this identity as a drive-by fix. Resolve via an explicit, documented compatibility decision and verify all build variants and Play listing constraints before changing it.

3. **P2 — Firebase Android client configuration appears incomplete.**  
   File: `app/build.gradle.kts`.  
   Firebase Auth, Firestore and Messaging dependencies are present, but the reviewed Gradle file does not apply the Google Services plugin or show Firebase Android configuration. Confirm intended Firebase project ownership and safe configuration strategy; do not commit service-account credentials or real secrets.

4. **P2 — RTDN transient verification failure may be acknowledged rather than retried.**  
   File: `functions/src/entitlementAuthority.ts`.  
   Inspect the full notification processing and Pub/Sub handler contract before changing retry semantics. Distinguish transient Google API/network failures from permanent invalid payloads.

5. **P2 — Community interaction counters can be forged.**  
   File: `firestore.rules`.  
   Current rules permit authenticated users to increment/decrement `likeCount` or `commentCount` by one without proving the matching like/comment action. Design and test a server-authoritative or transactionally validated update path.

## Scope and preservation constraints

- Do not merge PR #1.
- Do not push changes to `main`.
- Do not change prayer calculation, Qibla, compass, or location behavior unless a verified defect requires it and regression evidence is added.
- Do not silently alter the production package identity.
- Do not add Firebase credentials, signing keys, local properties, or real secrets.
- Do not represent source-project local build claims as CI evidence.
- Keep all remediation isolated to a working branch and record every material change.

## Next actions

1. Obtain detailed test failure evidence for the 39 Robolectric/unit-test failures and establish root cause.
2. Inspect full RTDN call path and existing tests before modifying retry behavior.
3. Inspect client billing call sites and entitlement persistence; implement fail-closed behavior with regression tests.
4. Design Firestore counter integrity enforcement with corresponding emulator/rules tests.
5. Resolve Firebase Android configuration without introducing secrets or changing project association without evidence.
6. Treat application ID migration as a separately documented decision because it is explicitly excluded from PR #1's stated scope.
7. Re-run Android lint, unit tests, debug build, release bundle (with appropriate signing configuration), Firebase Functions build/tests, and security/rules tests.
8. Produce a fresh verification report with commit-specific evidence.

## Current outcome

**BLOCK — remediation and repeatable verification required.**  
This report records the initial GitHub baseline only. It does not claim that any blocker has been fixed.
