# Phase 3.32D — Backend Safe Logging Hardening Report

Date: 2026-12-03
Type: **CONTROLLED BACKEND IMPLEMENTATION** (backend only). No Android, Gradle, Firebase config,
Firestore rules, Play Console, deployment, or historical-report change.

Classification legend: **VERIFIED BY AUTOMATED TEST** · **VERIFIED BY SOURCE INSPECTION** ·
**NOT TESTED** · **BLOCKED**.

---

## 1. Executive Result

Eliminated raw exception messages, tokens, token hashes, order IDs, product IDs, request payloads,
and Google API response bodies from backend logs in `entitlementAuthority.ts` and `index.ts`.
Introduced a small typed safe-logging module (`safeLogging.ts`) with an allowlisted category set
and a `safeLog` emitter that accepts only stable event names, an allowlisted category, and a
narrow safe context (redacted UID, notification type, status, isVerified). Unknown categories are
coerced to `INTERNAL`. `classifySafeError` maps errors to allowlisted categories without exposing
their messages.

Backend build and tests pass: **94 tests, 0 failures** (74 + 20 new).

---

## 2. Pre-Change Logging Audit

### `entitlementAuthority.ts` (13 log sites)
1. Unauthorized product ID — logged `uid` (redacted) + `productId`. (productId removed)
2. Malformed purchase token — logged `uid` (redacted). (kept)
3. Cross-UID token reuse — logged redacted `boundUid`, redacted `attemptedUid`, `tokenHash`. (tokenHash removed; boundUid removed)
4. Google Play API verification failed — logged redacted `uid`, `tokenRedacted`, `error.message`. (all sensitive/raw removed; category used)
5. Product identity mismatch — logged redacted `uid`, `tokenHash`. (tokenHash removed)
6. Verification completed (success) — logged redacted `uid`, `productId`, `status`, `isVerified`. (productId removed)
7. RTDN test notification — logged `version`. (removed; event only)
8. RTDN missing subscription payload — logged entire `data` payload. (removed — leak fixed)
9. RTDN processing — logged `notificationType`, `subscriptionId`, `tokenRedacted`, `tokenHash`. (token fields + subscriptionId removed)
10. RTDN unindexed token — logged `tokenHash`, `tokenRedacted`. (removed)
11. RTDN no UID — logged `tokenHash`. (removed)
12. RTDN re-verification failed — logged redacted `uid`, `tokenHash`, `error.message`. (tokenHash + raw message removed; category used)
13. RTDN processed (success) — logged redacted `uid`, `status`, `notificationType`. (kept, safe)

### `index.ts` (2 log sites)
1. Empty Pub/Sub message data — logged static message. (converted to safe event)
2. RTDN message processing failed — logged `error.message || error` (raw exception). (removed; category used)

### `googlePlayService.ts` (already hardened in 3.32B.1)
- Logs only `{ category }` via `classifyError`. No raw messages, tokens, URLs, or response bodies.
  Unchanged this phase.

### Reuse decision
The existing `classifyError` (googlePlayService) classifies Google Play API errors into HTTP-style
categories. It is exported and referenced by `classifySafeError` (kept as a touchstone) but the new
module maps to the phase's allowlisted categories directly. No redundant abstraction beyond the
single `safeLogging.ts` module.

---

## 3. Files Changed

- `functions/src/safeLogging.ts` — new (allowlisted categories, `isAllowedCategory`, `coerceCategory`,
  `classifySafeError`, `safeLog`, `SafeLogContext`).
- `functions/src/entitlementAuthority.ts` — all 13 log sites migrated to `safeLog`; removed
  `redactToken`/`tokenRedacted` usage and the now-unused `functions` import.
- `functions/src/index.ts` — 2 log sites migrated to `safeLog`.
- `functions/src/googlePlayService.ts` — exported `classifyError` (minimal, for reuse).
- `functions/src/__tests__/safeLogging.spec.ts` — new (20 tests).

Not changed: `types.ts`, `sanitizer.ts`, Firestore rules, Android, config, dependencies.

---

## 4. Each Unsafe Logging Path Corrected

| # | Path | Before | After |
|---|---|---|---|
| 1 | Unauthorized product | `{ uid, productId }` | event + category `VALIDATION`, `{ uid }` |
| 2 | Malformed token | `{ uid }` | event + `VALIDATION`, `{ uid }` |
| 3 | Cross-UID reuse | `{ boundUid, attemptedUid, tokenHash }` | event + `AUTHENTICATION`, `{ uid }` |
| 4 | Google Play API failure | `{ uid, tokenRedacted, error.message }` | event + `classifySafeError`, `{ uid }` |
| 5 | Product mismatch | `{ uid, tokenHash }` | event + `PRODUCT_MISMATCH`, `{ uid }` |
| 6 | Verification success | `{ uid, productId, status, isVerified }` | event + `INTERNAL`, `{ uid, status, isVerified }` |
| 7 | RTDN test notification | `{ version }` | event + `RTDN_VALIDATION` (no context) |
| 8 | RTDN missing payload | `{ data }` (full payload leak) | event + `RTDN_VALIDATION` (no context) |
| 9 | RTDN processing | `{ notificationType, subscriptionId, tokenRedacted, tokenHash }` | event + `RTDN_VALIDATION`, `{ notificationType }` |
| 10 | RTDN unindexed token | `{ tokenHash, tokenRedacted }` | event + `PURCHASE_NOT_FOUND` (no context) |
| 11 | RTDN no UID | `{ tokenHash }` | event + `PURCHASE_NOT_FOUND` (no context) |
| 12 | RTDN re-verify failure | `{ uid, tokenHash, error.message }` | event + `classifySafeError`, `{ uid }` |
| 13 | RTDN processed | `{ uid, status, notificationType }` | event + `RTDN_VALIDATION`, `{ uid, status, notificationType }` |
| 14 | index empty data | static message | event + `RTDN_PARSE` |
| 15 | index parse failure | `{ error: error.message \|\| error }` | event + `classifySafeError` |

---

## 5. Safe Logging Design and Allowed Categories

Allowlisted categories (exactly the phase-suggested set):
`AUTHENTICATION`, `VALIDATION`, `PRODUCT_MISMATCH`, `PURCHASE_NOT_FOUND`, `GOOGLE_PLAY_API`,
`FIRESTORE`, `RTDN_PARSE`, `RTDN_VALIDATION`, `INTERNAL`.

- `isAllowedCategory` validates membership.
- `coerceCategory` returns `INTERNAL` for any unknown value (no arbitrary category can be emitted).
- `safeLog(level, event, category, context?)` emits `functions.logger[level](event, { category, ...safeFields })`.
  Safe fields: `uid` (caller must pass already-redacted), `notificationType`, `status`, `isVerified`.
  No raw messages, tokens, hashes, order IDs, product IDs, response bodies, or arbitrary metadata.
- `classifySafeError` maps errors to a category without returning their message text.

---

## 6. Error Response Safety

- Callable endpoint `verifySupporterPurchase` returns `VERIFICATION_FAILED` with the generic reason
  `"Google Play API verification failed. Please try again."` on any failure; no internal details,
  tokens, or identifiers exposed. Unauthenticated requests throw `HttpsError("unauthenticated")`
  with a generic localized message (unchanged).
- RTDN parse failure is logged safely and acked; no payload content returned.
- Firestore errors are not surfaced to callers; classified as `FIRESTORE` in logs only.
- Google API messages are not propagated (googlePlayService throws only generic messages).

---

## 7. Automated Test Evidence

New file `safeLogging.spec.ts`: **20 tests**, all passing.

Coverage:
- Each allowlisted category accepted (`isAllowedCategory`).
- Unknown categories rejected and coerced to `INTERNAL`.
- `safeLog` emits event + category + safe context only (asserted on captured logger args).
- Unknown category coerced in emitted payload.
- `classifySafeError` mapping for Google Play, product mismatch, validation, RTDN parse,
  Firestore, unknown → INTERNAL.
- Authority integration with stubbed `functions.logger`: asserted captured log args do not contain
  raw messages, tokens, token hashes, order IDs, or product IDs; category is allowlisted.
  Paths covered: allowlist rejection, malformed token, Google API failure, product mismatch,
  success, RTDN (no token/hash/payload leak).
- Callable failure returns generic reason.
- Product identity mismatch still rejected with zero writes (regression).

Tests assert actual emitted log arguments (stubbed logger), not just helper return values.

---

## 8. Regression Results

- `npm run build` (tsc, strict): **BUILD SUCCESSFUL**.
- `npm test` (mocha): **94 passing, 0 failing, 0 skipped** (8 + 38 + 28 + 20).
- All Phase 3.32B/B.1/C behavior preserved (product identity, cross-UID, idempotency, expiry,
  states, acknowledgement, order ID, package allowlist).

---

## 9. Explicit Limitations

1. `googlePlayService.ts` logging was already safe (3.32B.1); unchanged this phase.
2. `redactToken`/`redactUid` remain in `sanitizer.ts` and are still used for any residual
   redacted logging; no change.
3. Logging in Android client is out of scope.
4. No deployment, no real API calls.
5. RTDN business logic unchanged (only logging).
6. `classifySafeError` uses keyword matching on `error.message` internally for categorization but
   never emits the message; acceptable because the message is consumed, not logged.

---

## 10. Deployment Status

NOT DEPLOYED.

## 11. Google Play API Status

NO REAL GOOGLE PLAY API CALLS WERE MADE.

---

## 12. Final Classification

**PASSED** (Phase 3.32D scope).

All acceptance criteria met:
- Centralized typed safe-logging abstraction with allowlisted categories. ✓
- Raw exception messages, tokens, hashes, order IDs, response bodies removed from
  `entitlementAuthority.ts` and `index.ts`. ✓
- Stable event names + safe categories preserved. ✓
- Error responses remain generic/safe. ✓
- 20 new tests pass; 94 total, 0 failures. ✓
- TypeScript build succeeds. ✓
- No prohibited files changed. ✓

Phase 3.32D complete. Awaiting explicit authorization before any further phase.
