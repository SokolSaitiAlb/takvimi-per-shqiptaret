# GIT.07 — Initial Verification & Blocker Report

**Project:** Takvimi për Shqiptarët  
**Repository:** `SokolSaitiAlb/takvimi-per-shqiptaret`  
**Pull Request:** [#1 — Integrate Android and Firebase project](https://github.com/SokolSaitiAlb/takvimi-per-shqiptaret/pull/1)  
**Baseline source:** `integrate-android`  
**Baseline commit:** `5b8987361747390f3577753ae745eed8267194a5`  
**Target:** `main` (`d3dfa80b1f721218cda15374e51327e2b97cde53`)  
**Report status:** First remediation set and RTDN retry hardening are committed to an isolated branch; CI run `47394571437` completed successfully for head `6ea2650a419c39af6818f6f245f9288e2c0c736e`.

## Executive decision

**GIT.07: BLOCKED. PR #1 is not ready for final review or merge authorization.**

The baseline GitHub Actions run failed because Robolectric API 36 was executed on JDK 17. The isolated remediation branch now has a complete successful CI run. PR #1 itself remains unchanged and is not approved for merge.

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
Current branch is ahead by 26 commits at the latest comparison; no commits were made to `main` or `integrate-android`.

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

- Draft verification PR #2 is open from `agent/git-07-verification` into `integrate-android`; it remains a draft and must remain unmerged.
- Latest complete run: [47394571437](https://github.com/SokolSaitiAlb/takvimi-per-shqiptaret/actions/runs/47394571437), head `6ea2650a419c39af6818f6f245f9288e2c0c736e`.
- Android lint: PASS.
- Android unit tests: PASS (Gradle restored the task result from its build cache; source/test inputs are unchanged from the preceding successful Android verification).
- Debug APK: PASS.
- Release bundle task: PASS. This does not prove that the bundle was signed with the authorized Play upload key.
- Firebase Functions TypeScript build: PASS.
- Firebase Functions tests: PASS, 208 passing.
- Android test-report artifact uploaded: `android-test-reports`, artifact ID `15870883574`.
- No modifications to `main`, `integrate-android`, or PR #1's source branch.

### Remaining blockers

- **P1 — Firebase Android runtime configuration:** No tracked `google-services.json` was found at repository root or `app/`, and the Android Gradle file does not apply the Google Services plugin. Confirm whether configuration is injected externally and identify the intended Firebase project. Do not invent project IDs or commit secrets.
- **P1 — Package identity mismatch:** Android `applicationId` is `com.aistudio.takvimi.kwtp`; backend Google Play package allowlist and RTDN validator expect `com.albkestrel.takvimi_per_shqiptaret`. This remains intentionally untouched. Changing an Android application ID can be a Play Store identity migration and requires an explicit decision.
- **P2 — Firestore community counter integrity:** authenticated clients can change `likeCount` and `commentCount` by ±1 without proving a corresponding like/comment operation. Leaderboard scores are also client-writable within permissive bounds. A server-authoritative design and rules/emulator tests remain required.
- **P2 — Dependency advisories:** `npm ci` reports 13 dependency vulnerabilities (12 moderate, 1 high). Exact advisory/package mapping has not yet been captured; do not run `npm audit fix --force` blindly.
- **Release signing:** CI built the release bundle task, but the authorized Play upload key/signature has not been validated.
- **Firebase rules/emulator tests:** Not yet present in the current CI verification path.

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

**GIT.07 CI VERIFICATION: PASS. OVERALL RELEASE READINESS: BLOCKED.**

The CI remediation and RTDN retry changes are now verified on the isolated branch. The repository is not production/release-ready while Firebase Android configuration, Play package identity, Firestore community write integrity, dependency advisories, and authorized release signing remain unresolved.

Do not merge PR #1 or PR #2. No merge authorization has been granted.
