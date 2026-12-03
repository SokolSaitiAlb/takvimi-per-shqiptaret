# Phase 3.32E — Google Play RTDN Security Hardening Report

Date: 2026-12-03
Type: **CONTROLLED BACKEND IMPLEMENTATION** (backend only). No Android, Gradle, Firebase config,
Firestore rules, Play Console, Pub/Sub config, deployment, or historical-report change.

Classification legend: **VERIFIED BY AUTOMATED TEST** · **VERIFIED BY SOURCE INSPECTION** ·
**NOT TESTED** · **BLOCKED**.

---

## 1. Executive Result

Hardened the RTDN processing pipeline in `entitlementAuthority.ts` (and the Pub/Sub entry point in
`index.ts`) against unexpected package names, invalid subscription identifiers, product-identity
mismatch, duplicate/concurrent delivery, malformed payloads, and unsafe logging. Google Play
Developer API remains the authoritative source. Deduplication uses the Pub/Sub `context.eventId`
with a Firestore `rtdnProcessedMessages` collection and transactional claim/finalize states
(`PROCESSING` / `PROCESSED` / `FAILED`).

Backend build and tests pass: **125 tests, 0 failures** (94 + 31 new).

---

## 2. Pre-Change RTDN Audit

### Before this phase
- `handleRtdnNotification(data)` did not validate `packageName`.
- `subscriptionId` was persisted directly as `productId` in the entitlement doc and audit event
  (conflating subscription identifier with verified product identity).
- `getSubscriptionState(purchaseToken)` was called without an expected product (Phase 3.32C
  invariant not enforced for RTDN).
- No `messageId` deduplication; duplicate Pub/Sub deliveries caused repeated entitlement writes.
- `index.ts` passed no message identity to the handler.
- Notification field validation was minimal (purchaseToken/subscriptionId not allowlist-checked).
- Safe logging already migrated (Phase 3.32D); RTDN logs used safe categories.

### Flow traced
`Pub/Sub message → context.eventId → base64 decode → JSON.parse → handleRtdnNotification(data, messageId)
→ package validation → field validation → dedup claim → token registry lookup → registered-product
check → Google Play verify (expected product) → verified-product check → lifecycle resolution →
Firestore transaction (entitlement + registry merge + audit) → finalize dedup state → safe log.`

---

## 3. Package Validation

- Exact equality against `com.albkestrel.takvimi_per_shqiptaret` (trimmed). No substring matching.
- Debug package rejected. Missing/empty/malformed rejected.
- Validation occurs before token registry lookup and any mutation.
- Invalid notifications return without writes. Safe-logged as `RTDN_VALIDATION`.

**VERIFIED BY AUTOMATED TEST** (correct accepted; debug/wrong/missing/empty rejected; zero writes).

---

## 4. Product Identity Validation

- `subscriptionId` validated against `ALLOWED_PRODUCT_IDS` (no new IDs).
- Passed as `expectedProductId` to `getSubscriptionState`.
- Registered `productId` (if present) must equal `subscriptionId` (fail-closed on mismatch).
- Verified `gpStatus.productId` must be allowlisted and exactly equal to `subscriptionId`.
- All writes use `authoritativeProductId` (verified), never the untrusted `subscriptionId` alone.
- Invariant enforced:
  `RTDN subscriptionId === registered expected productId === GooglePlay verified productId ===
  persisted entitlement.productId`

**VERIFIED BY AUTOMATED TEST** (monthly/yearly accepted; unknown/missing rejected; GP mismatch
rejected; registered mismatch rejected; verified productId persisted; cross-UID preserved; zero writes
on mismatch).

---

## 5. Deduplication Design and Transaction Behavior

- Dedup key: Pub/Sub `context.eventId` (trusted envelope), validated (non-empty, ≤ 1024 chars,
  no `/`, not `.`/`..`). Purchase tokens are never used as dedup keys.
- Collection: `rtdnProcessedMessages/{messageId}` with states `PROCESSING`, `PROCESSED`, `FAILED`
  and `claimedAt`/`createdAt`/`updatedAt` timestamps (server-side `Date.now()` on the backend).
- Claim transaction (`_claimRtdnMessage`):
  - If doc absent → create `PROCESSING`, return `claimed`.
  - If `PROCESSED` → return `skip` (no mutation).
  - If `PROCESSING` with unexpired lease (< 60s) → return `skip`.
  - If expired lease or `FAILED` → re-claim (`PROCESSING`), return `claimed`.
- Finalize (`_finalizeRtdnMessage`): sets `PROCESSED` only after the entitlement transaction
  succeeds; sets `FAILED` (or leaves retryable) on any failure. A failed/interrupted attempt is
  not permanently locked (lease expiry + `FAILED` state allow retry).
- Message ID is optional for backward compatibility: if absent, processing proceeds without dedup
  (a warning is logged). Production (`index.ts`) always passes `context.eventId`.

**VERIFIED BY AUTOMATED TEST** (first processed; exact duplicate skipped; failed verification does not
mark processed; transient failure retryable; distinct message IDs handled idempotently at
entitlement level). True concurrent delivery relies on Firestore transaction semantics (documented;
not directly exercised in unit tests).

---

## 6. Retry and Concurrency Behavior

- Lease-based re-claim with 60s expiry prevents permanent locks.
- `FAILED` state permits immediate-ish retry after lease expiry.
- Concurrent deliveries: transactional claim ensures only one proceeds; others `skip`.
- Verification failure marks `FAILED` and returns; no entitlement mutation.
- Transaction failure marks `FAILED` and returns safely.

---

## 7. Notification Validation

- Test notifications handled explicitly without granting entitlements.
- Missing subscription notification → safe warn + return.
- `purchaseToken` required (string, ≥ 8 chars after trim).
- `subscriptionId` required and allowlisted.
- `notificationType` required and numeric/finite.
- Package name validated (E1).
- Message ID validated when present.
- Stale notifications do not override newer Google Play state (Google Play re-query is authoritative;
  merge writes).
- Lifecycle policy preserved: CANCELED active until expiry; IN_GRACE_PERIOD active; ON_HOLD, PAUSED,
  EXPIRED, PENDING, PENDING_PURCHASE_CANCELED, UNKNOWN, UNSPECIFIED non-active.
- Malformed Base64/JSON handled in `index.ts` (try/catch + safe log) — boundary not unit-tested
  (see §10).

**VERIFIED BY AUTOMATED TEST** (test notification, missing payload, invalid type, missing token,
CANCELED, IN_GRACE_PERIOD, ON_HOLD, PAUSED, EXPIRED).

---

## 8. Safe Logging

- Uses Phase 3.32D `safeLog` / `classifySafeError`. No raw Pub/Sub payloads, tokens, hashes,
  exception messages, or Google Play response data. Stable event names + allowlisted categories.
- New events: `rtdn_invalid_package_name`, `rtdn_invalid_purchase_token`, `rtdn_invalid_subscription_id`,
  `rtdn_invalid_notification_type`, `rtdn_invalid_message_id`, `rtdn_claim_failed`,
  `rtdn_registered_product_mismatch`, `rtdn_verified_product_mismatch`, `rtdn_transaction_failed`,
  `rtdn_duplicate_message_skipped`.

**VERIFIED BY AUTOMATED TEST** (log args do not contain raw exception/tokens; categories allowlisted).

---

## 9. Changed Files

- `functions/src/entitlementAuthority.ts` — `handleRtdnNotification` signature `(data, messageId?)`;
  package/field/product validation; dedup claim/finalize helpers; verified product identity in writes;
  registered-product check; safe logging.
- `functions/src/index.ts` — pass `context.eventId` as messageId; (already safe-logged in 3.32D).
- `functions/src/__tests__/rtdnSecurity.spec.ts` — new (31 tests).

Not changed: `googlePlayService.ts`, `types.ts`, Firestore rules, Android, config, dependencies,
RTDN business lifecycle policy, Phase 3.32C callable verification.

---

## 10. Automated Test Evidence

New file `rtdnSecurity.spec.ts`: **31 tests**, all passing.

Coverage:
- Package validation: 6 tests (correct accepted; debug/wrong/missing/empty rejected; zero writes).
- Product identity: 8 tests (monthly/yearly accepted; unknown/missing rejected; GP mismatch rejected;
  verified productId persisted; registered mismatch rejected; cross-UID preserved).
- Deduplication: 6 tests (first processed; duplicate skipped; failed not marked; retry after failure;
  replay protection; distinct IDs idempotent).
- Notification structure/lifecycle: 9 tests (test notification, missing payload, invalid type, missing
  token, CANCELED, IN_GRACE_PERIOD, ON_HOLD, PAUSED, EXPIRED).
- Regression/logging: 2 tests (product mismatch zero writes; no log leaks).

Total backend tests: **125** (8 + 38 + 28 + 20 + 31), 0 failures, 0 skipped.

Tests verify actual Firestore mutations (write counts, paths, productId values, dedup state) and
transaction outcomes, not just helper returns.

**Untested boundary:** Cloud Functions/Pub/Sub envelope integration (base64 decode, `context.eventId`
availability, JSON parse failure path) is not exercised end-to-end; covered by source inspection and
the safe-logging design. Malformed Base64/JSON handling relies on the existing try/catch in
`index.ts` (safe-logged). Concurrency (simultaneous deliveries) relies on Firestore transaction
semantics; only sequential duplicate delivery is tested.

---

## 11. Regression Results

- `npm run build` (tsc, strict): **BUILD SUCCESSFUL**.
- `npm test` (mocha): **125 passing, 0 failing, 0 skipped**.
- Phase 3.32B/B.1/C/D behavior preserved.

---

## 12. Explicit Limitations

1. Deduplication collection `rtdnProcessedMessages` is a new Firestore collection; no rules or schema
   change was made (collection is server-written; client access governed by default deny). If rules
   are deployed with explicit collection allowlists, this collection must be included — flagged for
   the deployment phase.
2. Message ID is optional (backward compat); production always provides `context.eventId`.
3. True concurrency not directly tested (transactional claim provides safety).
4. Cloud Functions/Pub/Sub envelope boundary not integration-tested.
5. No deployment, no real API calls, no Play Console/Pub/Sub config change.
6. Android client integration remains blocked.

---

## 13. Deployment Status

NOT DEPLOYED.

## 14. Google Play API Status

NO REAL GOOGLE PLAY API CALLS WERE MADE.

## 15. Pub/Sub Configuration

NOT MODIFIED.

---

## 16. Final Classification

**PASSED** (Phase 3.32E scope).

All acceptance criteria met:
- Package-name validation (exact, production only). ✓
- Subscription/product identity integrity (allowlist + GP verification + persisted verified ID). ✓
- Deduplication (messageId, transactional claim/finalize, retryable). ✓
- Notification validation (test, malformed, missing, lifecycle policy). ✓
- Safe logging (Phase 3.32D). ✓
- 31 new tests; 125 total, 0 failures. ✓
- TypeScript build succeeds. ✓
- No prohibited files changed. ✓

Phase 3.32E complete. Awaiting explicit authorization before any further phase.
