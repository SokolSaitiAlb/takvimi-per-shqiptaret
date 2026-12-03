# Google Play Subscription State Mapping

**Project:** Takvimi për Shqiptarët
**Phase:** 3.31

## 1. Backend state mapping (from `entitlementAuthority.ts`)

| Google Play `subscriptionState` | `isValid` (expiry > now) | Resolved `EntitlementStatus` | Entitlement active? | Notes |
|---|---|---|---|---|
| `SUBSCRIPTION_STATE_ACTIVE` | true | `ACTIVE_SUPPORTER` | yes | Normal active subscription |
| `SUBSCRIPTION_STATE_CANCELED` (autoRenewing=false) | true | `CANCELLED_BUT_ACTIVE` | yes | User canceled auto-renew; remains active until expiry |
| `SUBSCRIPTION_STATE_IN_GRACE_PERIOD` | true | `ACTIVE_SUPPORTER` | yes | Payment grace period; still entitled |
| `SUBSCRIPTION_STATE_PAUSED` | false (not in isValid set) | `EXPIRED_SUPPORTER` (if expired) / `VERIFICATION_FAILED` | no | Paused subscriptions not entitled |
| `SUBSCRIPTION_STATE_ON_HOLD` | false (not in isValid set) | `EXPIRED_SUPPORTER` / `VERIFICATION_FAILED` | no | Account hold; not entitled |
| `SUBSCRIPTION_STATE_EXPIRED` | false | `EXPIRED_SUPPORTER` | no | Entitlement removed |
| `SUBSCRIPTION_STATE_PENDING_PURCHASE_CANCELED` | false | `EXPIRED_SUPPORTER` / `VERIFICATION_FAILED` | no | Not entitled |
| (unknown) | false | `VERIFICATION_FAILED` | no | Fail-closed |
| expiry <= now (any state) | false | `EXPIRED_SUPPORTER` | no | Expired |

`isValid = (ACTIVE or CANCELED or IN_GRACE_PERIOD) && expiryTimeMillis > now`.

## 2. Entitlement policy

- **Pending purchases** (`PURCHASE_PENDING`, `VERIFICATION_PENDING`): never entitled. Client shows
  pending state; no supporter privileges.
- **Active:** full supporter privileges (ads disabled, badge, theme, cosmetics).
- **Canceled but active:** privileges retained until expiry (autoRenewing=false). Do not revoke
  prematurely.
- **Grace period:** privileges retained (isValid includes grace period).
- **Account hold / paused / on hold:** not entitled (fail-closed).
- **Expired:** entitlement removed; re-purchase required.
- **Revoked:** not explicitly handled in current backend mapping; treated as expired/verification-failed
  (expiry <= now or unknown state). Documented limitation — explicit revocation handling should be
  added if Play reports `SUBSCRIPTION_STATE_EXPIRED` with a revocation reason.

## 3. RTDN notification type handling

The backend logs `notificationType` and re-verifies via `purchases.subscriptionsv2.get` for every
notification; it does not grant entitlement from the payload alone. Notification types include (but
are not limited to): SUBSCRIPTION_PURCHASED, SUBSCRIPTION_RENEWED, SUBSCRIPTION_CANCELED,
SUBSCRIPTION_EXPIRED, SUBSCRIPTION_REVOKED, SUBSCRIPTION_ON_HOLD, SUBSCRIPTION_IN_GRACE_PERIOD,
SUBSCRIPTION_RESTARTED, SUBSCRIPTION_PRICE_CHANGE_CONFIRMED, SUBSCRIPTION_RECOVERED,
SUBSCRIPTION_PAUSED, SUBSCRIPTION_PAUSE_SCHEDULE_CHANGED, SUBSCRIPTION_DEFERRED,
SUBSCRIPTION_PURCHASED (test). All are handled by re-querying authoritative state.

## 4. Client-side mapping (existing, to be replaced)

`BillingManager.resolvePurchaseState` maps `EntitlementStatus` → `SupporterPurchaseState`:
NOT_SUPPORTER→Idle, PURCHASE_PENDING→Pending, VERIFICATION_PENDING→VerificationPending,
ACTIVE_SUPPORTER→Active, EXPIRED_SUPPORTER→Expired, CANCELLED_BUT_ACTIVE→Cancelled,
VERIFICATION_FAILED→Error, BILLING_UNAVAILABLE→Error. This mapping is retained; only the source of
the entitlement status changes (backend-authoritative instead of client-computed).

## 5. Acknowledgement

- Backend: `acknowledgeSubscription` calls `purchases.subscriptions.acknowledge` (v3). Logged as
  warn on failure (non-fatal).
- Client: `BillingManager` acknowledges via `billingClient.acknowledgePurchase` if not already
  acknowledged, after a verified purchase.
- Responsibility reconciliation: both exist; the backend's acknowledgement is authoritative; the
  client's is a fallback. Ensure no double-acknowledgement races (idempotent on Play side).

## 6. Limitations

- No explicit handling of `SUBSCRIPTION_STATE_PENDING_PURCHASE_CANCELED` beyond the generic expired/
  verification-failed path.
- No explicit revocation-reason handling beyond state mapping.
- Grace period duration is delegated to Google's state (`IN_GRACE_PERIOD`); the client's 3-day
  `OFFLINE_GRACE_PERIOD_MILLIS` is a separate offline cache policy, not the Play grace period.
- RTDN topic/subscription configuration is unverified.