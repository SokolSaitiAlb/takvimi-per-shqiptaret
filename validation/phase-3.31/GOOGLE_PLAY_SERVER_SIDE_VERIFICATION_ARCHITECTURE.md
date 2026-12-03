# Google Play Server-Side Subscription Verification — Architecture

**Project:** Takvimi për Shqiptarët
**Phase:** 3.31 (Google Play Developer API integration)
**Status:** Backend source implemented; Android client integration BLOCKED (prerequisites not verified)
**Production package:** `com.albkestrel.takvimi_per_shqiptaret`
**Debug/audit package:** `com.aistudio.takvimi.kwtp`

## 1. Intended architecture

```
Android Billing Library (client)
  -> Android app submits purchase token to authenticated backend endpoint
  -> Backend validates caller identity and request
  -> Backend calls Google Play Developer API (purchases.subscriptionsv2.get)
  -> Backend validates package, product, purchase state, expiry, acknowledgement
  -> Backend writes authoritative entitlement to Firestore (Admin SDK)
  -> Android app observes / read-only consumes verified entitlement

RTDN:
Google Play -> Cloud Pub/Sub -> authenticated backend notification handler
  -> deduplicate notification -> call purchases.subscriptionsv2.get
  -> reconcile authoritative subscription state -> update Firestore entitlement
  -> Android app observes updated entitlement
```

The Android client must NEVER call the Google Play Developer API directly and must NEVER embed
service-account credentials.

## 2. Existing backend (functions/)

The repository already contains a Firebase Cloud Functions backend (`functions/`, Node 20, TypeScript)
implementing the intended architecture:

- `functions/src/index.ts` — exports `verifySupporterPurchase` (https.onCall, authenticated) and
  `playBillingRtdn` (pubsub topic `play-billing-rtdn`).
- `functions/src/entitlementAuthority.ts` — `EntitlementAuthorityService`:
  - Product ID whitelist (`ALLOWED_PRODUCT_IDS`: supporter_monthly, supporter_yearly +
    takvimi_supporter_monthly_1/2/3).
  - Token format validation.
  - Anti-theft: `purchaseTokenRegistry` lookup; rejects cross-UID token reuse.
  - Authoritative Google Play query via `GooglePlayDeveloperService.getSubscriptionState`.
  - Lifecycle/state resolution (active / canceled-but-active / expired / verification-failed).
  - Idempotent Firestore transaction: token registry + entitlement doc + supporter cosmetics +
    billing audit event.
  - RTDN handler: token-registry lookup by UID, re-verify via Google Play, Firestore update,
    RTDN audit event.
- `functions/src/googlePlayService.ts` — `GooglePlayDeveloperService`: GoogleAuth with scope
  `https://www.googleapis.com/auth/androidpublisher`, `purchases.subscriptionsv2.get`, plus
  `acknowledgeSubscription` via `purchases.subscriptions.acknowledge`.
- `functions/src/sanitizer.ts` — token/UID redaction for logs.
- `functions/src/types.ts` — enums and interfaces.

Backend build: `npm run build` (tsc) succeeds. Backend tests: `npm test` (mocha) — 8 passing
(sanitizer + product whitelist + status enums). No integration tests for the Cloud Function itself.

## 3. Critical findings / blockers

1. **Package name misconfiguration (FIXED this phase).** `googlePlayService.ts` defaulted
   `PACKAGE_NAME` to the debug package `com.aistudio.takvimi.kwtp`. Production is
   `com.albkestrel.takvimi_per_shqiptaret`. Fixed to default to the production package (env var
   `GOOGLE_PLAY_PACKAGE_NAME` still overrides). This is a source-only fix; no deployment performed.
2. **Android client does NOT invoke the backend.** `BillingManager` uses `DefaultSupporterEntitlementVerifier`
   (client-side, local expiry). No `FirebaseFunctions`/`getHttpsCallable` usage exists in
   `app/src/main`. Server-side verification is NOT wired into the Android flow.
3. **firebase-functions Android SDK is not available in the offline build cache.** Adding the
   dependency breaks `assembleDebug` offline. Android client integration is therefore BLOCKED in
   this environment.
4. **No App Check configuration** in Android or backend. Recommended for production.
5. **RTDN topic name hardcoded** (`play-billing-rtdn`); Pub/Sub topic/subscription configuration
   in Play Console/Cloud is unverified.
6. **Backend deployment status unknown** — no deployment evidence in the repo; cannot confirm the
   function is live.
7. **Play Console product configuration unverified** — `supporter_monthly` / `supporter_yearly`
   may not exist; cannot validate real billing.
8. **Service account / Google Play Developer API access** unverified.

## 4. Security architecture (as implemented in backend)

- Firebase Auth identity: `context.auth.uid` enforced in `verifySupporterPurchase` (unauthenticated
  requests rejected).
- Product allowlist enforced server-side (`ALLOWED_PRODUCT_IDS`).
- Token anti-theft: `purchaseTokenRegistry` lookup; cross-UID reuse rejected.
- Authoritative Google Play query: `purchases.subscriptionsv2.get` with package name, token.
- State mapping: ACTIVE / CANCELED (but active until expiry) / EXPIRED / VERIFICATION_FAILED.
- Idempotent Firestore transaction: token registry + entitlement doc + supporter cosmetics +
  billing audit event.
- RTDN: dedup by notification, token-registry UID lookup, re-verify via Google Play, Firestore update,
  RTDN audit event. Linked purchase tokens handled.
- Secrets: service account via default application credentials (Google Cloud IAM), never in Android
  app or source control.
- Firestore rules: client may only write unverified/pending state; verified fields server-only;
  `purchaseTokenRegistry` and `billingEvents` server-only (`allow read, write: if false`).

## 5. Android client integration (NOT IMPLEMENTED)

The Android client (`BillingManager`, `SupporterEntitlementRepository`) does not call the backend.
`DefaultSupporterEntitlementVerifier` computes expiry locally (30-day monthly / 365-day annual) and
marks purchases `Verified` without server confirmation. `syncToFirestore` writes only unverified/pending
state (zero-trust: verified entitlements written by backend). The client observes entitlement via
`syncRemoteEntitlement` (one-shot read on auth change), not a real-time listener.

Required Android changes (not implemented — blocked on prerequisites):
- Add `firebase-functions` dependency (not in offline cache).
- Implement a service calling `verifySupporterPurchase` with the Firebase ID token.
- Route completed purchase tokens through the backend; treat backend result as authoritative.
- Remove local expiry as authoritative; keep pending purchases non-entitled.
- Observe Firestore `users/{uid}/entitlements/supporter` for backend/RTDN-driven updates.
- Keep client-side verifier as offline fallback only (documented limitation).
- Preserve existing UI, localization, restore behavior.

## 6. Firestore authoritative entitlement model (as implemented)

Collections/fields (backend writes; client reads):
- `users/{uid}/entitlements/supporter`: isActive, isVerified, productId, purchaseTokenHash, orderId,
  expiryTimeMillis, autoRenewing, status, source, subscriptionState, rtdnNotificationType (RTDN),
  lastVerifiedAt, updatedAt.
- `purchaseTokenRegistry/{tokenHash}`: uid, productId, tokenHash, lastVerifiedAt, orderId, status
  (server-only).
- `billingEvents/{eventId}`: uid, productId, tokenHash, orderId, status, isVerified, eventType,
  timestamp (server-only).
- `users/{uid}/cosmetics/{cosmeticId}`: supporter cosmetics (server-granted on verified active).

Client-readable: entitlement doc only (read). Registry/events server-only.

## 7. RTDN (as implemented)

- Cloud Pub/Sub trigger on topic `play-billing-rtdn`.
- Validates message envelope; parses RTDN payload.
- Test notifications logged and acked.
- Subscription notifications: token-registry UID lookup → re-verify via Google Play → Firestore update
  (transaction) + RTDN audit event.
- Handles linked purchase tokens (field present).
- Duplicate/out-of-order: re-verify is idempotent; Firestore writes use merge.

Configuration required (unverified): Pub/Sub topic `play-billing-rtdn` must be created and connected to
Play Console RTDN; service account must have Pub/Sub subscriber + Play Developer API access.

## 8. Android client integration status

**NOT IMPLEMENTED.** The Android client does not call the backend. Reasons:
- `firebase-functions` SDK not available in the offline build cache.
- Backend deployment status unverified.
- Play Console product configuration unverified.
- No App Check (recommended, not configured).

The existing client-side verification remains the active path, with its documented limitations
(client-side expiry computation; SharedPreferences cache). Firestore rules prevent client writes of
verified state, so server-authoritative data is not compromised, but the client's local entitlement
view can be manipulated on a modified device.

## 9. Privacy and security

- No service-account credentials in Android resources/BuildConfig (verified: none in repo).
- No private keys in source control (verified).
- Purchase tokens redacted in logs (sanitizer).
- UID isolation enforced (repository + rules).
- No client-writable authoritative fields (rules).
- No unauthenticated verification endpoint (context.auth.uid enforced).
- No arbitrary product IDs (allowlist).
- No entitlement based on client expiry (backend authoritative when implemented).
- UID spoofing / cross-user token claiming: prevented by token registry UID binding.
- Duplicate/replay: idempotent transaction + token hash registry.
- RTDN duplicate/out-of-order: re-verify + merge writes.
- Residual risks: client-side local entitlement can be tampered (mitigated by zero-trust rules);
  no server-side verification active; no App Check; backend deployment unverified; no RTDN
  configuration verified.

## 10. What was changed this phase

- Backend: fixed `PACKAGE_NAME` default from debug package `com.aistudio.takvimi.kwtp` to production
  `com.albkestrel.takvimi_per_shqiptaret` (env var `GOOGLE_PLAY_PACKAGE_NAME` still overrides).
- Workstream A: reconciled the master roadmap (duplicate 3.26.1 row removed, task counts corrected,
  Phase 3.31 entries added, missing-reports/evidence updated).
- No Android source change (integration blocked).
- No schema, preference, prayer, location, or regional profile change.