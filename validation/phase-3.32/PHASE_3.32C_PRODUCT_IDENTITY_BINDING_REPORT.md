# Phase 3.32C — End-to-End Google Play Product Identity Binding Report

Date: 2026-12-03
Type: **CONTROLLED BACKEND IMPLEMENTATION** (backend only: `functions/src/entitlementAuthority.ts`,
`functions/src/googlePlayService.ts`, plus new isolated test file). No Android, Gradle, Firebase
config, Firestore rules, Play Console, deployment, or historical-report change.

Classification legend: **VERIFIED BY AUTOMATED TEST** · **VERIFIED BY SOURCE INSPECTION** ·
**NOT TESTED** · **BLOCKED**.

---

## 1. Original F14 Finding

Phase 3.32A (F14) identified that `GooglePlayDeveloperService.getSubscriptionState()` already
accepted an optional `expectedProductId` and compared it against the unique allowed Google Play
line item, but `EntitlementAuthorityService.verifySupporterPurchase()` never passed the requested
product ID. Consequently, a valid token for one allowed product could be submitted in a request
claiming another allowed product, and the entitlement would still be granted.

Invariant required and now enforced:

`request.productId === GooglePlay verified lineItem.productId === persisted entitlement.productId`

---

## 2. Pre-Change Inspection Summary

Traced the complete flow:

1. **Origin of `productId`:** client-supplied in `VerificationRequest.productId`, received by the
   authenticated callable `verifySupporterPurchase` (`index.ts`), forwarded unchanged to
   `EntitlementAuthorityService.verifySupporterPurchase(uid, request)`.
2. **Arbitrary client values:** yes, accepted as a string; validated only against
   `ALLOWED_PRODUCT_IDS` (with `.trim()`).
3. **Allowlist validation:** in `verifySupporterPurchase` step 1 (`ALLOWED_PRODUCT_IDS.has(...)`).
4. **Requested product retained:** yes, in the `productId` variable, used in all writes.
5. **Google Play returns matching product ID:** yes, via `lineItems[].productId`, but it was never
   compared to the request.
6. **Entitlement product ID assigned:** `productId` (request value) in the Firestore transaction.
7. **Registry product ID assigned:** `productId` (request value).
8. **Writes before product matching:** the only matching was allowlist membership; no
   request-vs-Google-Play comparison existed, so all allowlisted requests proceeded to the
   transaction.
9. **Failed verification overwriting active entitlement:** no — failures returned before the
   transaction; existing design preserved.
10. **Monthly vs yearly path:** identical validation path (same allowlist, same flow); only the
    string value differed. Asymmetry in `ALLOWED_PRODUCT_IDS` (no `takvimi_supporter_yearly_*`)
    documented, not changed (see §10).

---

## 3. Request-to-Google-Play Product Identity Flow (post-change)

```
Client request.productId
  -> index.verifySupporterPurchase (context.auth.uid)
  -> EntitlementAuthorityService.verifySupporterPurchase(uid, request)
     1. requestedProductId = trim(request.productId); allowlist check (fail closed)
     2. token format check
     3. purchaseTokenRegistry cross-UID check
     4. GooglePlayDeveloperService.getSubscriptionState(token, requestedProductId)
        -> validateToken
        -> purchases.subscriptionsv2.get(packageName, token)
        -> lineItems: non-empty, allowed, unambiguous
        -> expectedProductId (requestedProductId) exact match check  [throws on mismatch]
        -> expiry strict RFC 3339
        -> state typed; isValid policy
        -> returns GooglePlaySubscriptionStatus { ..., productId: lineItem.productId }
     5. Defense in depth: verifiedProductId must be allowlisted and === requestedProductId
        -> mismatch returns VERIFICATION_FAILED before any write
     6. Lifecycle resolution (unchanged)
     7. Firestore transaction (merge):
        purchaseTokenRegistry.productId = authoritativeProductId (verified)
        users/{uid}/entitlements/supporter.productId = authoritativeProductId
        billingEvents/{id}.productId = authoritativeProductId
        supporter cosmetics granted only if verified
     8. Return VerificationResponse { productId: authoritativeProductId }
```

On any mismatch, the function returns before step 7: no registry write, no entitlement write,
no cosmetic grant, no audit event, no success log.

---

## 4. Implementation Details

### `functions/src/googlePlayService.ts` (minimal adjustment)

- Added `productId?: string` to `GooglePlaySubscriptionStatus` (narrowest safe typed field exposing
  the verified Google Play line-item product ID). Documented as authoritative product identity.
- `getSubscriptionState` now returns `productId: lineItem.productId`.
- Existing `expectedProductId` comparison retained (no removal of ambiguity check).
- No change to subscription-state semantics, expiry, logging, or package allowlist.

### `functions/src/entitlementAuthority.ts`

- `request.productId` destructured as `rawProductId`; normalized to `requestedProductId` via trim
  (consistent with the existing allowlist check) and validated for non-empty exact allowlist
  membership.
- Early-return paths (malformed token, cross-UID, API failure) now report `requestedProductId`.
- `getSubscriptionState(purchaseToken, requestedProductId)` — expected product passed.
- Defense-in-depth check after verification: `verifiedProductId = gpStatus.productId` must be
  allowlisted and exactly equal to `requestedProductId`; otherwise returns `VERIFICATION_FAILED`
  with the generic reason, before any transaction.
- `authoritativeProductId = verifiedProductId` used consistently in:
  - `purchaseTokenRegistry/{tokenHash}.productId`
  - `users/{uid}/entitlements/supporter.productId`
  - `billingEvents/{eventId}.productId`
  - response `productId`
  - success log `productId`
- RTDN handler (`handleRtdnNotification`) was **not modified** (out of scope).

---

## 5. Transaction Write Ordering

1. Product ID validated (allowlist) — before any DB read/write.
2. Token format validated.
3. `purchaseTokenRegistry` read (cross-UID check) — read only.
4. Google Play authoritative query with expected product — throws on mismatch.
5. Defense-in-depth product identity check — returns before transaction on mismatch.
6. Lifecycle resolution.
7. Single Firestore transaction (registry + entitlement + cosmetics-if-verified + audit event).

No write occurs on any rejection path. Cosmetic grants and audit events only occur inside the
transaction after all checks pass.

---

## 6. Monthly/Yearly Product Matrix

Tested against `ALLOWED_PRODUCT_IDS`:
`supporter_monthly`, `supporter_yearly`, `takvimi_supporter_monthly_1/2/3`.

| Scenario | Result |
|---|---|
| Matching monthly request + monthly Google Play line item | VERIFIED, writes agree |
| Matching yearly request + yearly Google Play line item | VERIFIED, writes agree |
| Matching `takvimi_supporter_monthly_1/2/3` | VERIFIED, writes agree |
| Monthly request with yearly verified productId | Rejected, no writes |
| Yearly request with monthly verified productId | Rejected, no writes |
| One allowlisted product submitted as a different allowlisted product | Rejected, no writes |
| Missing request product ID | Rejected (Invalid product identifier), no writes |
| Unallowlisted request product ID | Rejected, no writes |
| Missing Google Play product ID (defense in depth) | Rejected, no writes |
| Unallowlisted Google Play product ID (defense in depth) | Rejected, no writes |
| Service throws "Subscription product mismatch" | Rejected, no writes |
| Multiple allowed line items (service-level) | Rejected (covered by googlePlayService tests) |
| No allowed line item (service-level) | Rejected (covered by googlePlayService tests) |
| Google Play response missing product ID (service-level) | Rejected (covered by defense-in-depth) |

---

## 7. Negative Test Cases

- Monthly/yearly mismatch → rejected, zero writes.
- Two different allowlisted products → rejected, zero writes.
- Missing request product → rejected, zero writes.
- Unallowlisted request product → rejected, zero writes.
- Missing/unallowlisted Google Play product ID → rejected, zero writes.
- Product mismatch → no active entitlement write (asserted).
- Product mismatch → no verified purchase-token registry ownership write (asserted).
- Product mismatch → no supporter cosmetic grant (asserted).
- Product mismatch → no successful billing event (asserted, zero writes).
- Google API failure → fail-closed, zero writes.
- Malformed token → rejected, zero writes.
- Cross-UID token reuse → rejected, zero writes (preserved).
- Expired subscription → `EXPIRED_SUPPORTER`, not verified.
- ON_HOLD / PAUSED / PENDING / EXPIRED / UNKNOWN → not verified.
- CANCELED → `CANCELLED_BUT_ACTIVE` only with future expiry.
- IN_GRACE_PERIOD → verified per existing policy.

---

## 8. Firestore Write Assertions

On successful matching verification, tests assert that:
- `purchaseTokenRegistry/{tokenHash}.productId` === requested product ID.
- `users/{uid}/entitlements/supporter.productId` === requested product ID.
- `billingEvents/{id}.productId` === requested product ID.
- Supporter cosmetics are granted (writes present).

On any mismatch/rejection, tests assert `writes.length === 0` (no transaction executed).

Idempotency preserved: repeated verification with the same token succeeds and writes.

---

## 9. Build and Test Results

- `cd functions && npm run build` (tsc, strict): **BUILD SUCCESSFUL** (no errors).
- `cd functions && npm test` (mocha): **74 passing, 0 failing, 0 skipped**.
  - `entitlementBackend.spec.ts`: 8
  - `googlePlayService.spec.ts`: 38
  - `productIdentity.spec.ts`: 28 (new)
- New test count: **28**.
- Total test count: **74**.
- No real Google Play API calls. No deployment.

---

## 10. Final Diff Scope

Changed files (allowed scope only):
- `functions/src/googlePlayService.ts` — added `productId?: string` to `GooglePlaySubscriptionStatus` and populated it in `getSubscriptionState`.
- `functions/src/entitlementAuthority.ts` — request product validation/normalization, pass expected product to service, defense-in-depth product identity check, use `authoritativeProductId` in all transaction writes and response.
- `functions/src/__tests__/productIdentity.spec.ts` — new (28 tests).

Not changed: `index.ts`, `types.ts`, `sanitizer.ts`, Firestore rules, Android sources, Gradle, Firebase config, `package.json`/lock, historical reports (except new report + roadmap). No dependency or lockfile change. No RTDN changes.

---

## 11. Remaining Limitations

1. RTDN handler not updated (out of scope): no `packageName` validation, uses `subscriptionId` as
   `productId`, no `messageId` deduplication. Deferred to Phase 3.32E.
2. `entitlementAuthority.ts` still logs `error.message` at two sites (out of scope). Deferred to
   Phase 3.32D.
3. `ALLOWED_PRODUCT_IDS` asymmetry: yearly variants exist only for `supporter_yearly`, not
   `takvimi_supporter_yearly_*`. Documented, not changed.
4. No integration tests for the Cloud Function itself (only unit tests with mocked db/service).
5. Android client integration remains blocked (prerequisites).
6. Backend deployment, Pub/Sub, Play Console, App Check remain unverified.
7. D1 remains unresolved. Phase 3.28 remains blocked.

---

## 12. Confirmation

- No Android source/test/config change.
- No Firebase config change.
- No Firestore rules or schema change.
- No Play Console change.
- No deployment.
- No real Google Play API call.
- No commit, push, or Git operation.
- No new dependencies or lockfile changes.
- Historical reports unmodified (new report + roadmap update only).

---

## 13. Final Status

**PASSED** (Phase 3.32C scope).

All acceptance criteria met:
- Requested product ID validated against existing allowlist. ✓
- Expected product ID passed to Google Play verification. ✓
- Google Play verified line-item product ID compared exactly. ✓
- Mismatch rejected before authoritative writes. ✓
- All persisted product identity fields agree on success. ✓
- Monthly/yearly matching and mismatch tests pass. ✓
- Existing 46 tests continue to pass (74 total). ✓
- New tests pass (28). ✓
- TypeScript build succeeds. ✓
- No prohibited files changed. ✓

Phase 3.32C complete. Awaiting explicit authorization before any further phase. Android is not
integrated and the backend is not deployed.
