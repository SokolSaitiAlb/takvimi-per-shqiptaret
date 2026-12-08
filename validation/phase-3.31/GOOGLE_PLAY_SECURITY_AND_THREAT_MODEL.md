# Google Play Subscription Security & Threat Model

**Project:** Takvimi për Shqiptarët
**Phase:** 3.31

## 1. Assets

- Supporter subscription entitlement (ads disabled, supporter cosmetics/badge/theme).
- Purchase tokens (sensitive; must not be logged or exposed).
- Firebase UID (identity).
- Firestore entitlement documents.
- Google Play Developer API credentials (service account — backend only).

## 2. Threats and mitigations

| # | Threat | Mitigation | Status |
|---|---|---|---|
| T1 | Client forges entitlement locally (SharedPreferences/StateFlow) | Firestore rules restrict client writes to unverified/pending; `SupporterAccessController` gates privileges on `isVerified && ACTIVE_SUPPORTER`; backend is authoritative source | Partially mitigated (client local view can be tampered but not persisted as verified) |
| T2 | Client submits fabricated purchase token | Backend validates token via Google Play Developer API; product allowlist; package name check; token registry UID binding | Mitigated (if backend deployed) |
| T3 | Cross-user token claiming | `purchaseTokenRegistry` UID binding; backend rejects `boundUid !== uid` | Mitigated (if backend deployed) |
| T4 | Replay attack (re-submit same token) | Idempotent transaction (token hash registry); duplicate requests return same result | Mitigated |
| T5 | RTDN spoofing / forged notification | Pub/Sub topic configured in Play Console → Cloud; backend validates message; re-verifies via Google Play (never trusts payload alone) | Depends on Pub/Sub config (unverified) |
| T6 | Duplicate/out-of-order RTDN | Re-verify via Google Play; Firestore merge writes; dedup by messageId (intended) | Implemented in backend source |
| T7 | Service account leakage | Credentials via Google Cloud default application credentials (IAM), never in Android app/source control/logs | Mitigated (no secrets in repo) |
| T8 | Client reveals sensitive backend errors | Android should show generic messages (existing pattern) | To verify |
| T9 | Unauthenticated verification endpoint | `context.auth.uid` enforced; unauthenticated requests rejected | Mitigated |
| T10 | Arbitrary product IDs from client | Server-side allowlist (`ALLOWED_PRODUCT_IDS`) | Mitigated |
| T11 | Entitlement based on client expiry | Backend computes expiry from Google Play; client never sets authoritative expiry | Mitigated (if backend used) |
| T12 | UID spoofing | Firebase ID token verification in backend | Mitigated (if Firebase Auth configured) |
| T13 | Cross-environment (debug vs production) crossover | Package name must be production; debug package is `com.aistudio.takvimi.kwtp`, production `com.albkestrel.takvimi_per_shqiptaret`. Backend default fixed to production this phase. | Partially mitigated (env var override still possible) |
| T14 | Client-side expiry calculation as authoritative | Backend replaces it; client-side verifier becomes fallback only | Not yet wired (Android integration blocked) |
| T15 | No App Check | App Check not configured (no dependency, no init). Recommended before production. | Not mitigated |
| T16 | No server-side purchase verification active | Backend source exists but Android client does not call it; deployment unverified | **BLOCKER** |

## 3. Residual risks

- Client-side local entitlement (SharedPreferences) can be tampered on a rooted/modified device,
  unlocking client-only cosmetic/UX affordances. Mitigated by zero-trust Firestore rules (verified
  entitlements written only by backend) and `SupporterAccessController` gating on `isVerified`.
- No App Check → backend relies on Firebase Auth ID token only; replay/abuse harder to prevent.
- Backend deployment and Pub/Sub/Play Console configuration unverified → end-to-end untested.
- No server-side verification currently active in the Android flow → entitlements remain
  client-verified (30/365-day local expiry) in practice.
- `DefaultSupporterEntitlementVerifier` is a fallback/test boundary, not server verification; must
  not be described as server-side verification.

## 4. Controls verified in repository

- `firestore.rules`: `entitlements/{entitlementId}` client can only write unverified/pending;
  `purchaseTokenRegistry` and `billingEvents` server-only.
- `SupporterEntitlementRepository`: UID-isolated prefs, grace period, Firestore sync writes only
  pending/unverified state; `syncToFirestore` returns early when `isVerified`.
- `SupporterAccessController`: privileges gated on `isVerified && ACTIVE_SUPPORTER`/`CANCELLED_BUT_ACTIVE`.
- `BillingTokenSanitizer`: token redaction for logs.
- Backend: token registry UID binding, product allowlist, package name, idempotent transaction,
  audit events, RTDN re-verification.

## 5. Controls NOT verified / missing

- App Check (not configured).
- Backend deployment (unknown).
- Play Console product configuration (unknown).
- Pub/Sub topic/subscription (unknown).
- Service account authorization (unknown).
- Android client invocation of backend (not implemented).
- Firestore rules deployment (unknown).