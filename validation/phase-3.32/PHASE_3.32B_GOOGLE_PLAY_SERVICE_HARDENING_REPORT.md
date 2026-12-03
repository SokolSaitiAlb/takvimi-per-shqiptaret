# Phase 3.32B — Google Play Developer Service Hardening Report

Date: 2026-12-03
Type: **CONTROLLED IMPLEMENTATION** (backend only: `functions/src/googlePlayService.ts` + isolated
unit tests). No Android source, Gradle, Firebase config, Firestore rules, Play Console, or
deployment change.

Classification legend: **VERIFIED BY AUTOMATED TEST** · **VERIFIED ON PHYSICAL DEVICE** ·
**NOT TESTED** · **BLOCKED**.

---

## 1. Executive Summary

Hardened `GooglePlayDeveloperService` against the correctness and security issues identified in the
Phase 3.31/3.32A audits:

- Package name is now enforced against a strict allowlist (no arbitrary override).
- Purchase tokens are validated and never logged or embedded in exceptions.
- `lineItems` are validated (non-empty, allowed product, unambiguous; optional expected-product
  matching).
- `expiryTime` is validated fail-closed (missing/empty/invalid/zero/negative/non-finite rejected).
- Subscription state is modeled with a typed union (no `as any`); unknown/unspecified/missing states
  are invalid and never grant entitlement.
- Auto-renewal is read from `autoRenewingPlan.autoRenewEnabled === true` (not mere plan presence).
- Acknowledgement state is no longer defaulted to `ACKNOWLEDGED` when missing/unknown.
- Order ID prefers `lineItem.latestSuccessfulOrderId`, falling back to `data.latestOrderId`.
- `acknowledgeSubscription` propagates errors, validates package/subscription id/token, and no
  longer swallows failures.
- Logging contains only safe metadata (no tokens, no full API response, no credentials).

Backend build (`tsc`) and tests (`mocha`) pass: **46 tests, 0 failures** (8 pre-existing + 38 new).

No Android, Firestore rule, Firebase config, or deployment change was made. Android integration
remains NOT IMPLEMENTED (blocked on prerequisites documented in Phase 3.31).

---

## 2. Pre-Change State

Before this phase, `googlePlayService.ts` contained the following defects (confirmed against source):

1. `const autoRenewing = lineItem?.autoRenewingPlan != null;` — treated mere plan presence as
   auto-renewal enabled.
2. `data.acknowledgementState || "ACKNOWLEDGEMENT_STATE_ACKNOWLEDGED"` — defaulted missing/unknown
   acknowledgement to ACKNOWLEDGED.
3. `data.lineItems?.[0]` — selected the first line item without product validation or ambiguity
   check.
4. `new Date(lineItem.expiryTime).getTime()` with no validation — missing/invalid/zero expiry could
   yield `NaN` or `0` and be treated as valid.
5. `rawState as any` / `ackRaw as any` — unsafe casts; unknown states could slip through.
6. `acknowledgeSubscription` swallowed errors (only `Log.w`), so callers could not detect failure.
7. `PACKAGE_NAME` could be overridden via `GOOGLE_PLAY_PACKAGE_NAME` to any value (no allowlist).
8. `acknowledgeSubscription` did not validate package name, subscription id, or token.
9. No token validation in `getSubscriptionState` (empty/whitespace token reached the API).
10. `latestOrderId` was used unconditionally (no preference for the verified line item's
    `latestSuccessfulOrderId`).

---

## 3. Root Causes

- Auto-renewal was inferred from object presence rather than the explicit `autoRenewEnabled` boolean.
- Acknowledgement was inferred from truthiness, with a dangerous default to "acknowledged".
- Line-item selection trusted array order and did not enforce the product allowlist.
- Expiry was parsed without validity checks, allowing `NaN`/`0`/negative to reach entitlement logic.
- Subscription/acknowledgement states were cast with `as any`, bypassing the type system.
- Acknowledgement failures were swallowed, making them indistinguishable from success.
- Package name was configurable without validation (potential cross-app verification).
- No input validation on purchase tokens.

---

## 4. Files Changed

| File | Change |
|---|---|
| `functions/src/googlePlayService.ts` | Hardened: strict package allowlist + `resolvePackageName()`; token validation; line-item validation (non-empty, allowed product, unambiguous, optional expected-product match); expiry validation (missing/empty/invalid/zero/negative/non-finite rejected); typed subscription/acknowledgement states (no `as any`); `autoRenewing = autoRenewingPlan?.autoRenewEnabled === true`; acknowledgement no longer defaults to acknowledged; order ID prefers `latestSuccessfulOrderId`; `acknowledgeSubscription` validates inputs and propagates errors. Added `ALLOWED_PACKAGES`, `GooglePlaySubscriptionState`, `GooglePlayAcknowledgementState`, and response interfaces. Added DI (`clientFactory` constructor param) for testability. |
| `functions/src/__tests__/googlePlayService.spec.ts` (new) | 38 new unit tests (see §6). |

**Not modified:** `entitlementAuthority.ts`, `index.ts`, `types.ts`, `sanitizer.ts`, Firestore rules,
Android sources, Gradle, Firebase config, `package.json`/lock. No schema, dependency, or unrelated
change.

---

## 5. Description of Corrections

### B1 — Package name enforcement
`ALLOWED_PACKAGES = {com.albkestrel.takvimi_per_shqiptaret, com.aistudio.takvimi.kwtp}`. `resolvePackageName()`
returns the env value only if it is in the allowlist; otherwise defaults to the production package;
an env value outside the allowlist throws at module load (fail-closed). `acknowledgeSubscription`
also rejects any `packageName` not equal to the resolved `PACKAGE_NAME`.

### B2 — Purchase token validation
`validateToken()` rejects `undefined`/`null`/empty/whitespace tokens with a generic
`"Invalid purchase token"` error (no token value in the message). Applied in both
`getSubscriptionState` and `acknowledgeSubscription`.

### B3 — Line-item validation
`lineItems` must be a non-empty array. Items are filtered to those with a `productId` in
`ALLOWED_PRODUCT_IDS`. Exactly one allowed item is required (0 → "No allowed product in subscription
line items"; >1 → "Ambiguous subscription line items"). An optional `expectedProductId` must match
the resolved item. No arbitrary first-item selection; no new allowlist (reuses `ALLOWED_PRODUCT_IDS`
from `types.ts`).

### B4 — Subscription state validation
`subscriptionState` is typed as `GooglePlaySubscriptionState` (union of 9 known states + UNKNOWN).
Unknown/unspecified/missing → `SUBSCRIPTION_STATE_UNKNOWN` / `SUBSCRIPTION_STATE_UNSPECIFIED`, which
are **not** in the valid set → `isValid = false`. `SUBSCRIPTION_STATE_PENDING_PURCHASE_CANCELED`
explicitly handled (invalid). No `as any` casts.

Validity policy: ACTIVE / CANCELED / IN_GRACE_PERIOD with future expiry ⇒ valid; everything else
(including unknown) ⇒ invalid.

### B5 — Expiry validation
Missing/empty/non-string → "Missing subscription expiry". `new Date(...).getTime()` must be finite
and > 0, else "Invalid subscription expiry". Zero/negative/invalid timestamps rejected.

### B6 — Auto-renewal
`autoRenewing = lineItem.autoRenewingPlan?.autoRenewEnabled === true`. Missing plan or missing
`autoRenewEnabled` ⇒ `false`.

### B7 — Acknowledgement state
No default to ACKNOWLEDGED. Missing/unknown ⇒ `undefined` (treated as not acknowledged by consumers).
Known values preserved as-is.

### B8 — Order ID
Prefers `lineItem.latestSuccessfulOrderId` when present and non-empty; falls back to
`data.latestOrderId`.

### B9 — Acknowledgement error handling
`acknowledgeSubscription` now **throws** on failure (package mismatch, invalid subscription id,
invalid token, API error). Success resolves normally. Errors are logged with safe metadata only
(no token). Callers can distinguish success from failure.

### B10 — Logging and sensitive data
- `getSubscriptionState` logs only `error.message`/`code` on failure (no token, no full response).
- `acknowledgeSubscription` logs only `error.message`.
- Token validation throws a generic error with no token value.
- No service-account credentials, access tokens, or purchase tokens appear in logs.

---

## 6. Test Results

### Backend

Command: `cd functions && npm run build` → **BUILD SUCCESSFUL** (tsc, no errors).

Command: `cd functions && npm test` →
```
46 passing (18ms)
```
(8 pre-existing + 38 new, 0 failures.)

New tests (`googlePlayService.spec.ts`) cover:
- Token validation: undefined/null/empty/whitespace rejected with "Invalid purchase token".
- Line items: missing, empty, no allowed product, ambiguous, expected-product mismatch.
- Expiry: missing, invalid, zero.
- Subscription states: ACTIVE (valid), CANCELED (valid, autoRenew false), IN_GRACE_PERIOD (valid),
  ACTIVE+past expiry (invalid), ON_HOLD, PAUSED, EXPIRED, PENDING, PENDING_PURCHASE_CANCELED,
  unknown, missing → all invalid/unspecified as specified.
- Auto-renewal: true, false, missing plan.
- Acknowledgement: ACKNOWLEDGED, PENDING, missing (undefined), unknown (undefined).
- Order ID: prefers latestSuccessfulOrderId, falls back to latestOrderId.
- Package name: production package used by default.
- Google API errors: 403, 404, empty response propagated (no entitlement, no token exposure).
- acknowledgeSubscription: package mismatch, invalid subscription id, invalid token, success, failure
  propagation.

### Android

No Android source, test, or configuration was changed in this phase. The Android baseline remains
**524 tests / 78 classes / 0 failures / 0 errors / 0 skipped** and `assembleDebug` **BUILD
SUCCESSFUL** (unchanged from Phase 3.26.2). No Android build was required or run for this phase
beyond confirming the project still builds (verified earlier in the session).

---

## 7. Compatibility Assessment for Existing Callers

- `entitlementAuthority.ts` calls `getSubscriptionState(purchaseToken)` (no `expectedProductId`) and
  `acknowledgeSubscription` is **never called** anywhere (grep confirmed). Therefore:
  - The added optional `expectedProductId` parameter is backward-compatible.
  - Changing `acknowledgeSubscription` to throw on failure does not break any caller (none exist).
- `getSubscriptionState` now throws on invalid input/API errors instead of returning a possibly-invalid
  status. `entitlementAuthority.ts` already wraps the call in try/catch and returns a
  `VERIFICATION_FAILED` result on throw — compatible, no change needed (and none made).
- `isValid` is now stricter (unknown states invalid). `entitlementAuthority` already treats
  `!isValid` as not-entitled. Compatible.
- `autoRenewing` is now correct (was inflated). `entitlementAuthority` uses it for
  `CANCELLED_BUT_ACTIVE` vs `ACTIVE_SUPPORTER`. Compatible and more correct.
- `acknowledgementState` is now optional/undefined when missing. `entitlementAuthority` does not
  read it. Compatible.
- `orderId` now prefers the verified line item's `latestSuccessfulOrderId`. `entitlementAuthority`
  uses `gpStatus.orderId` for the entitlement/audit records. Compatible and more accurate.

No caller changes were required or made.

---

## 8. Known Limitations

1. **Product matching against the request's productId is not enforced inside `getSubscriptionState`**
   because the method does not receive the expected product ID from `entitlementAuthority.ts`
   (which calls it with token only). The optional `expectedProductId` parameter exists and is
   validated when supplied, but wiring it into `entitlementAuthority.ts` requires a change outside
   this phase's scope. Documented as a blocker/limitation; no entitlementAuthority change made.
2. **`SUBSCRIPTION_STATE_PENDING_PURCHASE_CANCELED`** is handled as invalid (not entitled), but
   there is no distinct status mapping; it collapses into the generic invalid path. Acceptable per
   the policy table.
3. **Revocation** is not explicitly distinguished from expiry; both yield `EXPIRED_SUPPORTER` or
   `VERIFICATION_FAILED`. Explicit revocation handling is a follow-up.
4. **Acknowledgement** success/failure is now propagated, but no retry logic was added (per scope:
   "do not create a new retry system").
5. **Package-name enforcement** allows both production and debug packages (allowlist). Arbitrary
   values are rejected. Production verification uses the production default unless
   `GOOGLE_PLAY_PACKAGE_NAME` is set to an allowed value.
6. **No integration test** for the full `verifySupporterPurchase` flow against a mocked Google API;
   only `googlePlayService` unit tests were added. Integration tests remain a follow-up.
7. **No real Google Play API calls** were made. All tests use mocked responses.
8. **No deployment** was performed. The backend source is corrected and builds, but is not deployed.
9. **Android integration** remains unimplemented (blocked on prerequisites).
10. **RTDN topic/subscription configuration** remains unverified.

---

## 9. Remaining Blockers

- Play Console product configuration (`supporter_monthly`, `supporter_yearly`) — UNVERIFIED.
- Google Play Developer API access / service account — UNVERIFIED.
- Pub/Sub topic `play-billing-rtdn` — UNVERIFIED.
- Backend deployment — UNVERIFIED (source builds, not deployed).
- App Check — not configured.
- Android client integration — not implemented (firebase-functions SDK not available offline).
- Product matching in `entitlementAuthority.ts` — requires scope expansion (documented, not done).
- RTDN integration tests — not present.

---

## 10. Final Status

**AUDIT PASSED WITH LIMITATIONS** (Phase 3.32B scope).

- All 10 mandatory corrections (B1–B10) implemented in `googlePlayService.ts`.
- 38 new unit tests added; total backend tests **46 passing, 0 failing**.
- `npm run build` (tsc) succeeds with no errors.
- No tests weakened, deleted, or skipped.
- No external API calls, deployment, Play Console changes, or Android changes.
- Package name enforcement, token validation, line-item validation, expiry validation, subscription
  state modeling (no `as any`), auto-renewal correctness, acknowledgement non-defaulting, order ID
  preference, acknowledgement error propagation, and safe logging are all implemented and tested.
- Limitations documented (§8); remaining blockers documented (§9).
- No critical security issue introduced; package-name enforcement is fail-closed; token never logged.