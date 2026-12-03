# Phase 3.31 — Google Play Developer API Server-Side Integration Report

Date: 2026-12-03
Type: **audit + architecture + partial implementation** (backend source already present; Android
client integration BLOCKED on prerequisites). No production deployment, Play Console modification,
real purchase, commit, push, or release.

Classification legend: **VERIFIED** · **UNVERIFIED** · **NOT IMPLEMENTED** · **NOT TESTED** ·
**BLOCKED**.

---

## 1. Infrastructure Audit (B1)

### Android
- Billing Library: `com.android.billingclient:billing-ktx:9.1.0` (present, used).
- `BillingManager`: full lifecycle-aware Play Billing implementation (connection, product query,
  purchase flow, updates, acknowledgement, restore, lifecycle observer).
- `DefaultSupporterEntitlementVerifier`: client-side only (local expiry 30/365 days).
- `SupporterEntitlementRepository`: UID-isolated SharedPreferences cache + Firestore sync
  (zero-trust: client writes only pending/unverified state).
- `SupporterAccessController`: zero-trust entitlement gating.
- Purchase token handling: `BillingTokenSanitizer` (SHA-256 hash, redaction).
- Restore flow: `queryExistingPurchases` on startup/reconnect.
- Subscription screen + localized UI: present (supporter onboarding screen).
- Local persistence: SharedPreferences (`takvimi_supporter_entitlement_prefs`).
- Firebase SDK: Auth, Firestore, Messaging present (BOM 34.17.0). **Firebase Functions SDK is NOT
  present** (no `firebase-functions` dependency). App Check: **not configured**.
- Firestore data model/rules: `firestore.rules` present; entitlements subcollection server-authoritative.
- Package IDs: debug `com.aistudio.takvimi.kwtp` (applicationId), production `com.albkestrel.takvimi_per_shqiptaret`.
- Build variants: debug only in this repo (release signing configured via env).

### Backend
- `functions/` directory present: Firebase Cloud Functions, Node 20, TypeScript.
  - `src/index.ts`: exports `verifySupporterPurchase` (https.onCall, authenticated) and
    `playBillingRtdn` (pubsub topic `play-billing-rtdn`).
  - `src/entitlementAuthority.ts`: full server-side verification + RTDN handler.
  - `src/googlePlayService.ts`: Google Play Developer API v3 client.
  - `src/types.ts`, `src/sanitizer.ts`.
- `firebase.json`: functions (Node 20), firestore rules, storage rules.
- `firestore.rules` and `storage.rules` present.
- No `google-services.json` in repo (Firebase config injected via build/CI or manual init).
- No App Check dependency or initialization.
- No Pub/Sub configuration in repo.

### Google Play integration prerequisites (audit result)
- Google Play Developer API access: **UNKNOWN** (cannot verify from repo).
- Correct Google Cloud project: **UNKNOWN**.
- Android Publisher API enabled: **UNKNOWN**.
- Service account created/authorized: **UNKNOWN** (backend uses default application credentials).
- Play Console permissions (billing financial data): **UNKNOWN**.
- Production package mapping: backend default was **WRONG** (debug package) — fixed this phase.
- Subscription product IDs (`supporter_monthly`, `supporter_yearly`): configured in code; Play Console
  status **UNKNOWN/UNVERIFIED**.
- Base plans (P1M, P1Y): referenced in code; Play Console status **UNKNOWN**.
- Offers/offer tokens: selected deterministically in code; Play Console status **UNKNOWN**.
- Internal testing track and license testers: **UNKNOWN**.
- RTDN topic and Pub/Sub subscription: topic name hardcoded `play-billing-rtdn`; configuration
  **UNKNOWN**.

---

## 1.1 Critical Prerequisite Gaps Discovered (Deep Audit)

The following were not visible in the initial audit and are now documented:

- **No `google-services.json`** exists anywhere in the repository or filesystem. Firebase is not
  configured for the Android app in this repo (no `google-services` Gradle plugin either). The app
  references `FirebaseAuth`/`Firestore`/`Messaging` but cannot initialize Firebase without this file
  or manual `FirebaseApp.initializeApp`. **BLOCKER.**
- **No `.firebaserc`** in the repo root; no Firebase project is bound. `firebase` CLI shim is
  broken in this environment (node version mismatch: active node 24.23.0, firebase provided by
  node 24.20.0). Backend deployment cannot be verified or executed here.
- **No `firebase-functions` Android SDK** in the Gradle cache; adding it breaks the offline build.
  Android client integration is therefore not implementable in this environment without network.
- **App Check** is not configured (no dependency, no init, no console config).
- **Play Console product configuration** unverified (no Play Console access).
- **Pub/Sub topic `play-billing-rtdn`** configuration unverified.
- **Service account / Google Play Developer API access** unverified.

These gaps mean the backend source exists and compiles, but end-to-end verification cannot be
performed and the Android client cannot be wired in this environment. The phase is therefore
**COMPLETED WITH LIMITATIONS / BLOCKED** for the integration stage.

## 2. Security Architecture

See `validation/phase-3.31/GOOGLE_PLAY_SERVER_SIDE_VERIFICATION_ARCHITECTURE.md`.

Summary: Android Billing → authenticated backend endpoint → Google Play Developer API validation →
Firestore authoritative write (Admin SDK) → Android observes. RTDN via Pub/Sub → backend handler →
re-verify → Firestore update. Client never calls Google Play Developer API; no service-account
credentials in Android.

---

## 3. Identity and Account-Binding Gate

- Firebase Authentication IS used (`FirebaseAuth.getInstance()` in BillingManager and repository;
  auth state listener binds UID). Identity exists and is suitable for binding purchase tokens.
- Backend enforces `context.auth.uid`; rejects unauthenticated requests.
- Token registry binds `tokenHash → uid`; cross-UID reuse rejected.
- No mandatory new accounts introduced (reuses existing Firebase Auth).
- Privacy: no unnecessary PII collection; UID + token hash + orderId stored.

Gate result: **PASSED** (identity exists and is suitable). No product-owner approval needed for
identity.

---

## 4. Google Play Developer API Mapping

See `validation/phase-3.31/GOOGLE_PLAY_SUBSCRIPTION_STATE_MAPPING.md`.

Primary endpoint: `purchases.subscriptionsv2.get` (REST:
`GET .../applications/{packageName}/purchases/subscriptionsv2/tokens/{token}`), scope
`https://www.googleapis.com/auth/androidpublisher`. Backend validates package, product, state, expiry,
acknowledgement; maps states (ACTIVE/CANCELED/GRACE_PERIOD → entitled; PAUSED/ON_HOLD/EXPIRED/
PENDING_PURCHASE_CANCELED/unknown → not entitled). Acknowledgement via `purchases.subscriptions.acknowledge`.
RTDN re-verifies on every notification.

---

## 5. Acknowledgement

Backend `acknowledgeSubscription` (v3) + client `billingClient.acknowledgePurchase` (fallback).
Both exist; reconciliation needed to avoid races. Backend acknowledgement is authoritative; client's
is a fallback. Documented in state mapping doc.

---

## 6. Backend Implementation

The backend is **already implemented** in `functions/` (TypeScript, Node 20):
- `verifySupporterPurchase` callable (authenticated, product allowlist, token validation, anti-theft,
  Google Play query, state resolution, idempotent Firestore transaction, audit event).
- `playBillingRtdn` Pub/Sub trigger (topic `play-billing-rtdn`, test-notification handling, token
  registry UID lookup, re-verify, Firestore update, RTDN audit event).
- `GooglePlayDeveloperService` (GoogleAuth, subscriptionsv2.get, acknowledge).
- `EntitlementAuthorityService` (verification + RTDN).

Backend build: `npm run build` (tsc) **succeeds**. Backend tests: `npm test` (mocha) — **8 passing**
(sanitizer + product whitelist + status enums). No integration tests for the Cloud Function.

### Fix applied this phase
- `functions/src/googlePlayService.ts`: `PACKAGE_NAME` default changed from debug package
  `com.aistudio.takvimi.kwtp` to production `com.albkestrel.takvimi_per_shqiptaret` (env var
  `GOOGLE_PLAY_PACKAGE_NAME` still overrides). This is a source-only correctness fix; no deployment
  performed.

---

## 7. Firestore Authoritative Entitlement Model

As implemented (backend writes; client reads):
- `users/{uid}/entitlements/supporter`: isActive, isVerified, productId, purchaseTokenHash, orderId,
  expiryTimeMillis, autoRenewing, status, source, subscriptionState, rtdnNotificationType (RTDN),
  lastVerifiedAt, updatedAt.
- `purchaseTokenRegistry/{tokenHash}`: uid, productId, tokenHash, lastVerifiedAt, orderId, status
  (server-only).
- `billingEvents/{eventId}`: audit (server-only).
- `users/{uid}/cosmetics/{cosmeticId}`: supporter cosmetics (server-granted on verified active).

Firestore rules: client may only write unverified/pending state; verified fields server-only;
registry/events server-only. Rules are already correctly restrictive. No rule change made.

---

## 8. RTDN

As implemented in backend (`playBillingRtdn`): topic `play-billing-rtdn`, dedup by notification,
token-registry UID lookup, re-verify via Google Play, Firestore merge writes, RTDN audit event,
linked purchase token handling. Configuration (Pub/Sub topic/subscription in Play Console/Cloud) is
**unverified** — blocker for end-to-end RTDN.

---

## 9. Android Client Integration

**NOT IMPLEMENTED.** The Android client does not call the backend `verifySupporterPurchase`. Reasons:
- `firebase-functions` SDK is not available in the offline build cache (no cached version), so the
  dependency cannot be added and the project cannot be built offline with it.
- Backend deployment status unverified.
- Play Console product configuration unverified.
- App Check not configured.

The existing client-side verifier (`DefaultSupporterEntitlementVerifier`) remains the active path,
with its documented limitation (local 30/365-day expiry, client-side only). Firestore rules prevent
client writes of verified state, so server-authoritative data is not compromised, but the client's
local entitlement view can be manipulated on a modified device.

**No Android source change was made for backend integration.** The `firebase-functions` dependency
was NOT added (to keep the build working). The backend package-name fix (§6) is the only source
change this phase.

---

## 10. Privacy and Security

- No service-account credentials in Android resources/BuildConfig (verified: none in repo).
- No private keys in source control.
- Purchase tokens redacted in logs (sanitizer).
- UID isolation enforced (repository + rules).
- No client-writable authoritative fields (rules).
- No unauthenticated verification endpoint (context.auth.uid enforced).
- No arbitrary product IDs (allowlist).
- No entitlement based on client expiry (backend authoritative when implemented).
- Residual risks: client-side local entitlement tampering (mitigated by zero-trust rules);
  no server-side verification active in Android flow; no App Check; backend deployment unverified;
  no RTDN configuration verified; no Play Console product verification.

Threat model: `validation/phase-3.31/GOOGLE_PLAY_SECURITY_AND_THREAT_MODEL.md`.

---

## 11. Architecture Documentation

- `validation/phase-3.31/GOOGLE_PLAY_SERVER_SIDE_VERIFICATION_ARCHITECTURE.md` — intended + existing
  backend architecture, critical findings/blockers, security architecture, Android integration status.
- `validation/phase-3.31/GOOGLE_PLAY_SUBSCRIPTION_STATE_MAPPING.md` — backend state mapping,
  entitlement policy, RTDN types, acknowledgement, limitations.
- `validation/phase-3.31/GOOGLE_PLAY_SECURITY_AND_THREAT_MODEL.md` — threats, mitigations, residual
  risks, verified/missing controls.

---

## 12. Testing

### Backend
- `npm run build` (tsc): **succeeds** (no errors).
- `npm test` (mocha): **8 passing** (sanitizer determinism/redaction, product whitelist, status
  enums). No integration tests for the Cloud Function itself (uses mocked Google API — not present).

### Android
- No new Android tests (integration blocked).
- Existing baseline preserved: full suite **524 tests / 78 classes, 0 failures, 0 errors, 0 skipped**;
  `assembleDebug` **BUILD SUCCESSFUL** (verified after reverting the dependency addition).

---

## 13. Physical Device Validation

Not performed this phase (no Android integration to validate; billing remains client-side). Prior
device evidence (Phase 3.30) covers the supporter screen and unavailable state. Real Play Billing
validation requires Play Console products + an internal testing track + license testers — **BLOCKED**.

---

## 14. Files Changed

| File | Change | Why |
|---|---|---|
| `functions/src/googlePlayService.ts` | `PACKAGE_NAME` default: debug `com.aistudio.takvimi.kwtp` → production `com.albkestrel.takvimi_per_shqiptaret` (env var still overrides) | Correctness: production verification must use the production package. |
| `validation/roadmap/POST_PHASE_3.23_MASTER_ROADMAP_TODO.md` | Reconciled: removed duplicate 3.26.1 row, updated task counts, added Phase 3.31 entries, updated missing-reports/evidence, next phase. | Workstream A. |
| `validation/phase-3.31/*` (new) | Phase report + 3 architecture docs. | Deliverables. |

No Android source change for backend integration (blocked). No Gradle dependency added (firebase-functions
not cached; reverted to keep build working). No schema, preference, prayer, location, or regional
profile change.

---

## 15. Unresolved Decisions, Infrastructure Dependencies, and Security Limitations

- **Play Developer API access** — unverified (no service account / API enablement evidence).
- **Service account authorization** — unverified.
- **Pub/Sub topic `play-billing-rtdn`** — configuration unverified.
- **Backend deployment** — unverified (source exists, not confirmed deployed).
- **Play Console products** (`supporter_monthly`, `supporter_yearly`) — unverified.
- **App Check** — not configured (recommended, not implemented).
- **firebase-functions Android SDK** — not in offline cache (blocks Android client integration in
  this environment).
- **Server-side verification** — backend source exists but Android client does not invoke it; not
  end-to-end validated.
- **RTDN** — backend handler exists; Pub/Sub/Play Console wiring unverified.
- **Acknowledgement** — both client and server paths exist; reconciliation not validated.
- **Client-side verification** remains the active path (local 30/365-day expiry) — documented
  limitation; not server-side verification.
- **D1** regional confirmation persistence — still NOT RESOLVED.

---

## 16. Final Status

**Phase 3.31: COMPLETED WITH LIMITATIONS.**

- Workstream A (roadmap reconciliation): COMPLETED.
- Backend audit + architecture documentation: COMPLETED.
- Backend package-name correctness fix: COMPLETED (source-only).
- Android client integration: **NOT IMPLEMENTED** (blocked on firebase-functions SDK availability +
  unverified backend deployment/Play Console configuration). Backend source exists but is not wired
  into the Android flow and is not end-to-end validated.
- RTDN: backend handler implemented in source; configuration unverified.
- No production deployment, Play Console modification, real purchase, commit, push, or release.

**Do not mark Google Play Developer API integration as complete.** The integration is complete only
when the backend successfully retrieves and validates the real Google Play subscription state,
enforces ownership, writes the authoritative entitlement, and the Android application consumes that
verified state correctly. None of these have been verified. The backend source exists and compiles;
the Android client does not invoke it; end-to-end validation is BLOCKED on infrastructure
prerequisites (Play Console products, service account, Pub/Sub topic, deployed function, App Check).

No Phase 3.32 or implementation work was started. Historical reports unmodified. Device left usable.