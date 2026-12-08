# Phase 3.30 — Supporter Subscription, Google Play Billing & Onboarding Integration Report

Date: 2026-12-03
Type: **CONTROLLED IMPLEMENTATION** (reuse of existing billing infrastructure; minimal additive
changes to HomeScreen entry card + renewal disclaimer wording + localization). No prayer
calculation, location, regional profile, or frozen-schema change.

Classification legend: **VERIFIED BY AUTOMATED TEST** · **VERIFIED ON PHYSICAL DEVICE** ·
**NOT TESTED** · **BLOCKED**.

---

## 1. Existing Billing Architecture Audit

The project already contains a complete, lifecycle-aware Google Play Billing implementation
(`data/billing/BillingManager.kt`, ~858 lines) plus supporting classes. Phase 3.30 reused it; no
duplicate billing implementation was created.

- `BillingManager`: `BillingClient` with `enablePendingPurchases` + `enableAutoServiceReconnection`,
  `PurchasesUpdatedListener`, `BillingClientStateListener`, `DefaultLifecycleObserver`. Connection,
  reconnection with backoff, product query, purchase flow, purchase updates, acknowledgement,
  existing-purchase restore, lifecycle bind.
- `BillingState.kt`: `SupporterPlan`, `SupporterProductInfo`, `SupporterPurchaseState`,
  `SupporterEntitlementState`, `BillingUiState`, `BillingConnectionState`, `EntitlementStatus`,
  `EntitlementSource`, `PurchaseStatus`.
- `BillingProductValidator`: allowed IDs `supporter_monthly`, `supporter_yearly` (+ 3 monthly
  variants); monthly/yearly classification; token sanitization.
- `SupporterEntitlementRepository`: UID-isolated SharedPreferences cache
  (`takvimi_supporter_entitlement_prefs`), grace period (3 days), Firestore sync (zero-trust:
  client writes only pending/unverified state; verified entitlements written by backend Admin SDK).
- `SupporterEntitlementVerifier` / `DefaultSupporterEntitlementVerifier`: client-side verification
  boundary; product whitelist + token format; expiry computation (30 days monthly / 365 days yearly);
  no server-side verification of the Play purchase token (see §9).
- `SupporterAccessController`: zero-trust entitlement gating (ads disabled only when
  `ACTIVE_SUPPORTER` + `isVerified`).
- Onboarding integration already present: `SetupNavHost` step 6 renders
  `SupporterOnboardingScreen` with `onContinueClicked = finishSetup` and `onSkipClicked = finishSetup`.
- HomeScreen already renders `SupportEntryCard` (section 4 of Home) wired to `onOpenSupporter` →
  `navController.navigate(SupporterOnboardingRoute)`.
- Subscription management route: `BillingManager.openSubscriptionManagement` opens Play Store
  subscription URLs (with fallbacks).

---

## 2. Exact Implementation Changes

| File | Change |
|---|---|
| `ui/screens/HomeScreen.kt` | `SupportEntryCard`: replaced hardcoded Albanian strings with `stringResource(R.string.supporter_entry_title/description)`; added `semantics { contentDescription }` for accessibility; added `import com.example.R` and `androidx.compose.ui.res.stringResource` / `semantics` imports. |
| `res/values/strings.xml`, `values-sq/`, `values-en/` | Added `supporter_entry_title` / `supporter_entry_description` (sq + en). Updated `supporter_disclaimer` to the required renewal wording (sq + en). |
| (none else) | Billing, onboarding, entitlement, and navigation logic reused unchanged. |

No duplicate billing implementation. No schema migration. No prayer/location/preference change.

---

## 3. Product IDs and Offer Configuration

- Product IDs (from `BillingProductValidator`): `supporter_monthly`, `supporter_yearly`
  (plus `takvimi_supporter_monthly_1/2/3` variants, validated but not default).
- Product type: `BillingClient.ProductType.SUBS`.
- Offer selection: `selectDeterministicOffer` — prefers base plan (offerId == null), then infinite
  recurring, then min offerToken. Offer token required to launch flow.
- Renewal: auto-renewing subscriptions; client handles `ITEM_ALREADY_OWNED`, pending, cancelled,
  expired, verification-failed states.

---

## 4. Actual Play Store Product Prices and Currency

- **Could not be retrieved on-device this phase.** The installed debug build is sideloaded (not
  distributed via Play), so Google Play Billing reports `BILLING_UNAVAILABLE` / no purchasable
  products. The supporter screen correctly displayed "Google Play nuk është i disponueshëm".
- Expected prices (from `getDefaultPreviewProducts` / `getDefaultPlans` and the task spec):
  monthly $1.99 (`P1M`), annual $19.99 (`P1Y`). Displayed on device as `$1.99 / muaj` and
  `$19.99 / vit`.
- When Play returns real product details, `queryProducts()` uses `pricingPhase.formattedPrice`
  (localized) and `billingPeriod`; `toSupporterPlan` appends " / muaj" / " / vit" only if the price
  lacks "/". No dollar sign is hardcoded for real products (only in the offline preview fallback).
- If the returned price differs from expected, the actual Play price is displayed and the
  discrepancy must be documented (none observed this phase — billing unavailable).

---

## 5. Onboarding Integration Behavior

- Already integrated in `SetupNavHost` step 6 (`SupporterOnboardingScreen`), with
  `onContinueClicked = finishSetup` and `onSkipClicked = finishSetup`.
- Skip ("Ndoshta më vonë") and close button call `markOnboardingDismissed()` (persists
  `supporter_onboarding_seen = true`) then `onFinished` (completes onboarding). Payment is never
  required; `finishSetup` runs regardless.
- `SupporterOnboardingViewModel` is constructed with `BillingManager(applicationContext)`; on a
  device without Play Billing, the unavailable state is shown in the purchase button
  ("Google Play nuk është i disponueshëm") and onboarding can still be skipped/completed.
- Repeated prompt avoidance: `supporter_onboarding_seen` persisted via `OnboardingDataStore`;
  once seen, the onboarding flow is not re-entered (first-launch gate). The supporter screen itself
  is also reachable from Home.

---

## 6. HomeScreen Integration

- `SupportEntryCard` already present in `HomeScreenContent` (section 4) with the required Albanian
  text ("Mbështet Takvimi për Shqiptarët" / "Ndihmo mirëmbajtjen dhe zhvillimin"), testTag
  `support_entry_card`, Deep Emerald/Gold/Warm Ivory styling consistent with existing cards.
- Clicking opens the existing supporter experience (`onSupportClick = onOpenSupporter` →
  `navController.navigate(SupporterOnboardingRoute)`). No duplicate dialog/destination.
- Phase 3.30 change: strings moved to resources (`supporter_entry_title`,
  `supporter_entry_description`) for SQ/EN; accessibility `semantics { contentDescription }` added.
- Card is non-obstructive (placed between prayer content and quick actions).

---

## 7. Subscription Dialog Behavior

- `SupporterOnboardingScreen` (canonical, in `com.albkestrel.takvimi_per_shqiptaret`) renders the
  required content: title "Mbështet Takvimi", description, "Zgjidhni planin e abonimit:", monthly
  "Mujore" ($1.99 / muaj), annual "Vjetore" ($19.99 / vit), renewal disclosure (updated to the
  required wording), purchase/restore/manage buttons, status banners for active/cancelled/pending/
  expired/verification-failed, and the unavailable state.
- Grammatical correction: `supporter_disclaimer` updated to the required wording in sq/en.
- No silent purchase: purchase only via explicit "Blej"/purchase button → `launchPurchaseFlow`.
- Skip/continue without subscription always available.

---

## 8. Purchase Lifecycle Implementation

Already implemented in `BillingManager` (reused, not duplicated):
- Connection lifecycle (`startConnection`, `onBillingSetupFinished`, `onBillingServiceDisconnected`,
  `enableAutoServiceReconnection`, lifecycle observer bind).
- Product query (`queryProducts`) with deterministic offer selection.
- Purchase flow launch with offer token; handles OK / USER_CANCELED / ITEM_ALREADY_OWNED /
  SERVICE_UNAVAILABLE / BILLING_UNAVAILABLE / ITEM_UNAVAILABLE / DEVELOPER_ERROR / NETWORK_ERROR.
- `onPurchasesUpdated` → `handlePurchase`: verifies via `SupporterEntitlementVerifier`, persists
  UID-isolated cache, acknowledges if not already acknowledged, sets pending state.
- Existing-purchase restore on startup and on reconnect (`queryExistingPurchases`), with
  `isRestoreExplicit` status messages.
- Duplicate prevention: `processedTokenHashes` (ConcurrentHashMap) + product validation +
  idempotent `processPurchase`.
- Cancelled-but-active handled (`CANCELLED_BUT_ACTIVE` until expiry + 3-day grace).
- Pending purchase handled (`PURCHASE_PENDING` / `VERIFICATION_PENDING`).
- Subscription management route via `openSubscriptionManagement` (Play Store URLs + fallbacks).

Security limitation: verification is client-side (`DefaultSupporterEntitlementVerifier` computes
expiry locally; Firestore sync writes only unverified pending state; verified entitlements are
supposed to be written by a backend Cloud Function Admin SDK). **No server-side purchase-token
verification is implemented in this client** — documented as a limitation; do not claim server-side
verification exists.

---

## 9. Security and Verification Limitations

- Client-side verification only; a determined attacker could forge entitlement locally, but the
  zero-trust boundary (`SupporterAccessController`) gates privileges on `isVerified &&
  ACTIVE_SUPPORTER`, and verified entitlements are intended to be written by the backend. The client
  verifier currently marks purchases `Verified` locally without server confirmation — a known
  limitation to address before production (server-side verification endpoint required).
- No advertisements are introduced; `shouldShowAds` returns true unless verified active.
- No analytics or account registration added.

---

## 10. Automated Test Results

Existing supporter tests (all pass in the full suite):
- `SupporterBillingLifecycleUnitTest` — billing lifecycle, products, purchase, restore, etc.
- `SupporterComposeUiUnitTest` — compose UI rendering.
- `SupporterEntitlementSecurityUnitTest` — entitlement security.
- `SupporterOnboardingUnitTest` — onboarding seen persistence.

No new tests were added this phase: the changes are localization (entry card + disclaimer) and an
accessibility semantics addition, which do not alter billing logic or onboarding state. The existing
tests cover billing initialization, product retrieval, purchase cancellation, pending purchase,
successful processing, acknowledgement, duplicate prevention, existing-subscription restoration,
expiration, disconnection/reconnection, onboarding skip/completion, dialog opening/closing, and
unavailable state.

Full suite: **524 tests / 78 classes, 0 failures, 0 errors, 0 skipped**; `assembleDebug` **BUILD
SUCCESSFUL**.

---

## 11. Physical-Device Results

Device: Pixel 8a (`akita`), Android 17/API 37, debug APK (lastUpdateTime 2026-12-03, Phase 3.30
build). App data preserved (`install -r` only).

| Scenario | Result | Evidence |
|---|---|---|
| HomeScreen supporter entry card (localized) | VERIFIED ON PHYSICAL DEVICE | Card renders "Support Takvimi për Shqiptarët" / "Help maintenance and development"; opens supporter screen on tap |
| Supporter screen opens from Home | VERIFIED ON PHYSICAL DEVICE | Navigates to `SupporterOnboardingRoute`; renders title, description, plans, buttons, disclaimer |
| Product retrieval via Google Play | NOT TESTED (billing unavailable on sideloaded debug) | Screen shows "Google Play nuk është i disponueshëm" (unavailable state) |
| Localized price display | NOT TESTED (no products returned) | Preview prices $1.99 / $19.99 displayed; real localized price not retrievable without Play Console products |
| Billing-unavailable behavior | VERIFIED ON PHYSICAL DEVICE | Unavailable message shown only when billing unavailable; no crash |
| Subscription management navigation | NOT TESTED | No active subscription (manage button not shown); `openSubscriptionManagement` code path present |
| Onboarding navigation / skip | NOT TESTED this phase | Onboarding already completed on device (isFirstLaunch=false); skip path covered by automated tests |
| No preference mutation | VERIFIED ON PHYSICAL DEVICE | `prayer_settings` and `location_settings` byte-identical before/after |
| No crash | VERIFIED ON PHYSICAL DEVICE | 0 `FATAL EXCEPTION` |

Screenshots: `/tmp/opencode/p330-supporter.png`.

---

## 12. Licensing and Play Policy Considerations

- Adhan 1.2.1 (Apache 2.0) and all other dependencies verified (LICENSE_REVIEW.md).
- Google Play Billing Library (`com.android.billingclient:billing-ktx:9.1.0`) under Google Play SDK
  Terms; used via official API.
- No advertisements, analytics, or unnecessary account registration introduced.
- No real purchase was made during validation.
- Play Console product configuration (`supporter_monthly`, `supporter_yearly`) must be created and
  verified in Play Console before billing can be tested; not verified this phase (BLOCKED for
  real-product validation).
- Billing unavailable state is shown only when billing is actually unavailable (verified on device).

---

## 13. Remaining Blockers

1. **Play Console product configuration** (`supporter_monthly`, `supporter_yearly`) not verified — real
   product retrieval and localized pricing cannot be validated without it. **BLOCKED.**
2. **Server-side purchase verification** not implemented — client-side verification only; production
   entitlement should be verified by a backend Cloud Function. **BLOCKED** for production-grade
   security.
3. **Supporter screen localization** — the onboarding supporter screen strings exist only in
   `values/` (Albanian default); English users see Albanian strings. Full EN translation of ~85
   strings is a follow-up (the entry card + disclaimer are now localized).
4. **Subscription management navigation** not device-tested (no active subscription).
5. **Onboarding integration** not re-validated on device (isFirstLaunch=false; covered by automated tests).

---

## 14. Final Assessment

Phase 3.30 completion criteria:
- Optional onboarding entry: **YES** (already integrated in `SetupNavHost` step 6; skip/continue
  available; no payment required).
- HomeScreen supporter entry: **YES** (card present, localized, opens existing experience, non-obstructive).
- Subscription experience works with actual Play Billing product info: **PARTIAL** — billing
  unavailable on sideloaded debug; product IDs configured in code (`supporter_monthly`,
  `supporter_yearly`); Play Console configuration not verified. **BLOCKED** for real-product validation.
- Tests: existing supporter tests pass (full suite 524/0/0); no new tests added (changes are
  localization + accessibility only).
- Build: `assembleDebug` **BUILD SUCCESSFUL**.
- Device validation: entry card + supporter screen + unavailable state + invariants verified;
  product retrieval/pricing/management/onboarding NOT TESTED on device.

**Final status: COMPLETED WITH LIMITATIONS** — existing billing/onboarding infrastructure reused and
improved (entry card localized, disclaimer corrected, accessibility semantics added); HomeScreen
supporter entry and unavailable state verified on Pixel 8a; real Play Billing product retrieval and
localized pricing not verifiable without Play Console configuration (BLOCKED). No advertisements,
analytics, or account registration introduced. No prayer/location/preference changes. No commit/push/
deploy/publish. Historical reports unmodified. No Phase 3.31 started. Device left usable.