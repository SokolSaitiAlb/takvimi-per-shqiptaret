# GIT.07 — Initial Verification & Blocker Report

**Project:** Takvimi për Shqiptarët  
**Repository:** `SokolSaitiAlb/takvimi-per-shqiptaret`  
**Pull Request:** [#1 — Integrate Android and Firebase project](https://github.com/SokolSaitiAlb/takvimi-per-shqiptaret/pull/1)  
**Baseline source:** `integrate-android`  
**Baseline commit:** `5b8987361747390f3577753ae745eed8267194a5`  
**Target:** `main` (`d3dfa80b1f721218cda15374e51327e2b97cde53`)  
**Report status:** Initial evidence captured; first remediation set committed to an isolated branch; CI verification remains pending.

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

The test log reports **291 tests completed, 39 failed**. The failures share `java.lang.UnsupportedOperationException at DefaultSdkProvider.java:170`. The workflow configured JDK 17 while Robolectric 4.16 requires Java 21 to execute Android API 36 tests. Robolectric's release notes explicitly state that API 36 tests require JDK 21; its compatibility table confirms Java 21 for Android 16/API 36. This is a confirmed environment mismatch, not 39 independent application defects. Sources: [Robolectric 4.16 release notes](https://github.com/robolectric/robolectric/releases/tag/robolectric-4.16) and [Robolectric compatibility table](https://robolectric.org/compatibility_table/).

Lint completed successfully in 7m 15s. Compilation emitted numerous warnings; these are not currently treated as the cause of the CI failure.


## Remediation work committed to isolated branch

Working branch: `agent/git-07-verification`  
Base: `integrate-android` at `5b8987361747390f3577753ae745eed8267194a5`  
Current branch is ahead by 11 commits at the latest comparison; no commits were made to `main` or `integrate-android`.

### Implemented changes

1. **Billing verification now fails closed on the Android client.**
   - Removed the locally fabricated subscription expiry and synthetic order ID.
   - The client now calls the authenticated Firebase callable `verifySupporterPurchase`.
   - The client verifies that the currently authenticated Firebase UID matches the purchase owner UID.
   - Only a well-formed server response with `verified=true`, exact product identity, an active/cancelled-but-active status, a future expiry, and an explicit auto-renewing value can produce `VerificationResult.Verified`.
   - Server errors, malformed payloads, mismatched products, missing fields, and expired responses do not grant entitlement.
   - Transient function/network failures are surfaced as retryable; cancellation is propagated.

2. **Firebase Functions Android dependency added.**
   - Added the Firebase Functions artifact through the existing Firebase BoM.
   - Wired `implementation(libs.firebase.functions)` into the Android app.

3. **Billing response regression tests added.**
   - Added five plain JUnit tests covering valid server response, server rejection, product mismatch, expired entitlement, and missing authoritative fields.
   - These tests are committed but have not yet been executed in CI.

4. **Android CI corrected for API 36 Robolectric.**
   - Updated CI from JDK 17 to JDK 21.
   - Added push triggers for `integrate-android` and `agent/**` branches.
   - Debug APK build and test-report upload now run even if an earlier verification step fails.
   - Release bundle is skipped with a clear notice when release signing secrets are not configured; no signing credentials were added.

### Verification status after implementation

- Source diff reviewed against `integrate-android`.
- No modifications to `main` or PR #1's source branch.
- Draft verification PR #2 was opened from `agent/git-07-verification` into `integrate-android` solely to trigger CI on the isolated remediation branch. It is not a merge authorization and must remain unmerged.
- GitHub Actions run `47385243257` is executing against head `1ce435776f74ac69c1c64715273a1a62d9bae1ee`; JDK 21 setup passed and `lintDebug` was in progress at the last check.
- No successful build/test result is claimed until the run completes and its artifacts are inspected.

### Remaining blockers

- **P1:** Confirm the Firebase Android app is configured for the same Firebase project as the deployed callable function. Do not add credentials or guess project IDs.
- **P1:** Reconcile Android application ID `com.aistudio.takvimi.kwtp` with backend/RTDN package identity `com.albkestrel.takvimi_per_shqiptaret`. This remains intentionally untouched because package migration is outside PR #1's stated scope.
- **P2:** Correct RTDN transient failure acknowledgement/retry semantics and add tests.
- **P2:** Replace client-forgeable Firestore community counters with a server-authoritative or transactionally enforced design and rules tests.
- **Verification:** Run JDK 21 lint, all unit tests, debug APK, Functions build/tests, and Firebase rules/emulator tests. Run a signed release bundle only when the authorized signing environment is available.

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
   Firebase Auth, Firestore and Messaging dependencies are present, but the reviewed Gradle file does not apply the Google Services plugin, the Android manifest has no custom Firebase initialization, and neither root nor `app/` contains a tracked `google-services.json`. Confirm whether configuration is injected externally at build time and identify the intended Firebase project before wiring it. Do not commit service-account credentials or real secrets.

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

**BLOCK — first security remediation is implemented but unverified.**  
Do not merge. The next decision depends on successful CI evidence and resolution of the remaining P1/P2 blockers.
