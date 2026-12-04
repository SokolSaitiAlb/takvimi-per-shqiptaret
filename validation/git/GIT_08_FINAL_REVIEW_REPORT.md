# GIT.08 — Final Pull Request Review

**Project:** Takvimi për Shqiptarët  
**Repository:** `SokolSaitiAlb/takvimi-per-shqiptaret`  
**Review target:** PR #1 — Integrate Android and Firebase project  
**PR URL:** https://github.com/SokolSaitiAlb/takvimi-per-shqiptaret/pull/1  
**PR base:** `main` at `d3dfa80b1f721218cda15374e51327e2b97cde53`  
**PR head:** `integrate-android` at `5b8987361747390f3577753ae745eed8267194a5`  
**Review mode:** READ-ONLY  
**Working remediation branch:** `agent/git-07-verification`  
**Remediation PR:** #2 (DRAFT), targeting `integrate-android`  
**Review date:** 2026-12-04

## Decision

**REQUEST CHANGES — PR #1 is not approved and must not be merged.**

PR #1 remains open, not merged, and its head commit remains unchanged. The successful CI run belongs to the isolated remediation branch / draft PR #2, not PR #1. PR #2 has not been merged into `integrate-android`; therefore its fixes are not present in PR #1.

## Verified PR state

- PR #1: OPEN, non-draft, not merged.
- Base: `main`.
- Head: `integrate-android`.
- Head SHA: `5b8987361747390f3577753ae745eed8267194a5`.
- Changed files: 1,298.
- Additions: 265,775.
- Deletions: 0.
- GitHub mergeable flag: true. This is only a GitHub mergeability result and is not an approval or correctness signal.
- One review submission exists from the automated Codex review; five inline findings remain relevant.
- PR #2: OPEN, DRAFT, base `integrate-android`, head `agent/git-07-verification`. Do not merge or mark ready without a separate review decision.

## Findings

### F1 — P1: Client billing verification can grant supporter access without authoritative verification

**Original review thread:** `4792738416`  
**PR #1 file:** `app/src/main/java/com/example/data/billing/SupporterEntitlementVerifier.kt`

The PR #1 implementation calculates a future expiry locally and returns `VerificationResult.Verified` after only client-side product/token checks. This allows fabricated purchase tokens to become supporter entitlements.

**Remediation status:** Implemented on `agent/git-07-verification` only. The verifier now requires authenticated Firebase UID ownership and a successful authenticated callable response from `verifySupporterPurchase`; malformed, mismatched, missing, or expired server responses fail closed. Five response-validation unit tests were added.

**PR #1 status:** UNRESOLVED until the remediation is integrated through an approved change.

### F2 — P1: Android application ID conflicts with backend Google Play package identity

**Original review thread:** `4792738421`  
**PR #1 file:** `app/build.gradle.kts`

Android `applicationId` is `com.aistudio.takvimi.kwtp`. Backend Google Play package allowlist and RTDN validation expect `com.albkestrel.takvimi_per_shqiptaret`.

**Remediation status:** NOT CHANGED. This is a Play Store application identity decision, not a safe incidental refactor. Changing the application ID can create a different Play application and break existing listing, signing, billing, and update continuity.

**Required decision:** Confirm the canonical Play Console package ID and whether this repository should build that exact identity. Then align Android, Firebase Android app registration, Play Developer API, RTDN, and release tracks in a dedicated migration/change set. Do not guess or silently change the ID.

### F3 — P2: Firebase Android client configuration is not demonstrated

**Original review thread:** `4792738435`  
**PR #1 file:** `app/build.gradle.kts`, `app/src/main/AndroidManifest.xml`

Firebase Auth, Firestore, Functions, and Messaging dependencies are present, but the reviewed Android build does not apply the Google Services plugin and no tracked `google-services.json` was found in repository root or `app/`. No explicit Firebase app initialization was found in the manifest.

**Remediation status:** NOT RESOLVED. CI compilation does not prove Firebase runtime configuration. The production callable cannot be used reliably until the intended Firebase project and Android app registration are confirmed.

**Required input:** Confirm the Firebase project / Android app registration and provide configuration through the approved secret/configuration channel. Never commit service-account credentials or private keys. A client `google-services.json` is project configuration, not a service-account private key, but it must still correspond to the correct Firebase Android app.

### F4 — P2: RTDN failures were acknowledged instead of retried

**Original review thread:** `4792738440`  
**PR #1 file:** `functions/src/entitlementAuthority.ts`, `functions/src/index.ts`

The original handler caught Google Play API failures, marked the event failed, and returned normally. Pub/Sub therefore acknowledged a transient failure, potentially leaving entitlement state stale.

**Remediation status:** Implemented and verified on `agent/git-07-verification`:
- Pub/Sub trigger uses failure retry policy.
- Malformed JSON is treated as permanent invalid input and acknowledged safely.
- Operational failures escape the handler and request retry.
- An unregistered token is retried because RTDN may arrive before client-side token registration.
- Active processing leases are not acknowledged as completed duplicates.
- Only messages already marked `PROCESSED` are skipped as duplicates.
- Failed and expired-lease messages can be reclaimed.
- Deterministic lease-policy tests and RTDN regression tests were added.

**CI evidence:** Firebase Functions build and all 208 Functions tests passed on commit `6ea2650a419c39af6818f6f245f9288e2c0c736e`.

**PR #1 status:** UNRESOLVED until the remediation is integrated.

### F5 — P2: Firestore community counters and leaderboard values are client-forgeable

**Original review thread:** `4792738448`  
**PR #1 file:** `firestore.rules`

Authenticated users can increment/decrement `likeCount` and `commentCount` without proving a matching like/comment operation. Community leaderboard contribution scores are also client-writable within permissive bounds.

**Remediation status:** NOT CHANGED. The correct implementation requires a server-authoritative or transactionally validated interaction path, plus Firestore Rules Emulator tests and client integration. Simply denying writes without implementing the replacement path could silently break community functionality; no destructive rule change was made during this review.

## CI evidence and scope

### Isolated remediation branch

Latest complete run: https://github.com/SokolSaitiAlb/takvimi-per-shqiptaret/actions/runs/47394571437  
Head: `6ea2650a419c39af6818f6f245f9288e2c0c736e`

| Check | Result |
|---|---|
| Android Lint | PASS |
| Android Unit Tests | PASS (Gradle restored the valid task result from build cache) |
| Android Debug APK | PASS |
| Android Release Bundle task | PASS |
| Firebase Functions TypeScript build | PASS |
| Firebase Functions tests | PASS — 208 passing |
| Android test report artifact | Uploaded |

**Important:** A successful `bundleRelease` Gradle task is not proof that the resulting bundle was signed with the authorized Play upload key or is ready for Play Console upload.

### PR #1

PR #1's source branch was not modified by the remediation. The successful CI run above must not be attributed to PR #1. The original baseline CI failure and the five review findings remain relevant to PR #1 until its head changes through an approved integration.

## Additional release blockers

1. Firebase Android runtime configuration and project identity are unconfirmed.
2. Android application ID and backend package identity conflict.
3. Firestore community counter and leaderboard write paths are not authoritative.
4. `npm ci` reports 13 dependency advisories (12 moderate, 1 high); exact package/advisory mapping still needs a controlled audit and remediation.
5. Authorized Play release signing and upload-key continuity have not been verified.
6. Firebase Rules Emulator/security regression tests are not part of the current successful CI run.

## Governance and preservation

- This review is READ-ONLY with respect to PR #1.
- No commit, push, or merge was made to `main` or `integrate-android`.
- PR #1 remains open.
- PR #2 remains a draft and unmerged.
- No package ID, Firebase project ID, signing key, or secret was fabricated.
- Prayer Engine, Qibla, Compass, and Location code were not modified.

## Final review outcome

**REQUEST CHANGES. Do not merge PR #1.**

The isolated branch proves that the billing verifier, RTDN retry remediation, Android CI, and Functions tests can pass. It does not resolve the Firebase app configuration, production package identity, Firestore write integrity, dependency advisories, or signing continuity. Those items require explicit decisions and implementation evidence before merge authorization can be considered.
