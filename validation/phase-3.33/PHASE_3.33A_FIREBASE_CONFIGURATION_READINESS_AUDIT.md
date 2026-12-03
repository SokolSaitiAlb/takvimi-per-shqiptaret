# Phase 3.33A — Firebase Configuration Readiness Audit

Date: 2026-12-03
Type: **STRICT READ-ONLY AUDIT**. No source, test, config, rule, or roadmap file was modified.
No Firebase commands, authentication, deployment, Google Play API calls, or Git operations.

---

## 1. Executive Summary

- **Overall Firebase configuration readiness:** NOT VERIFIED / NOT READY. Repository has local
  configuration files but no Firebase project association (no `.firebaserc`), no Android
  `google-services.json`, no Google Services Gradle plugin, no firebase-functions Android SDK,
  and no App Check. Cloud-side configuration cannot be verified from the repository.
- **Android Firebase initialization:** NOT VERIFIED — Firebase Auth/Firestore/Messaging SDKs are
  declared, but the Google Services Gradle plugin and `google-services.json` are absent, and no
  manual `FirebaseApp.initializeApp` exists in source. Initialization mechanism is unverified.
- **Backend Firebase configuration:** PARTIALLY VERIFIED — `firebase.json` declares functions
  source and runtime nodejs20; functions SDK and Admin SDK are declared; no Firebase project ID
  is configured locally; no `.firebaserc`.
- **Android-to-backend integration:** NOT READY — Android does not invoke `verifySupporterPurchase`;
  no firebase-functions SDK; local client-side verification remains the active path.
- **Top blockers:** A33A-B01 (project association), A33A-B02 (Android init/config), A33A-B03
  (Functions SDK/callable integration), A33A-B04 (backend config), A33A-B05 (rules deployment),
  A33A-B06 (Play Developer API), A33A-B07 (Pub/Sub RTDN), A33A-B08 (Play Console products),
  A33A-B09 (App Check).

---

## 2. Repository Configuration Inventory

| File/configuration item | Exists? | Relevant evidence | Status | Notes |
|---|---|---|---|---|
| `.firebaserc` | No | `cat .firebaserc` → NOT PRESENT | MISSING | No project association locally |
| `firebase.json` | Yes | functions source `functions`, runtime `nodejs20`, firestore rules `firestore.rules`, storage rules `storage.rules` | VERIFIED | Local config only; not deployed evidence |
| `.env.example` | Yes | `GEMINI_API_KEY` placeholder | VERIFIED | Not Firebase-related |
| `functions/package.json` | Yes | `firebase-admin ^12.0.0`, `firebase-functions ^5.0.0`, `googleapis ^140.0.0`, node 20 | VERIFIED | Backend deps present |
| `functions/tsconfig.json` | Yes | strict, target es2021, module commonjs | VERIFIED | Build config |
| `functions/src/index.ts` | Yes | exports `verifySupporterPurchase`, `playBillingRtdn` | VERIFIED | Callable + Pub/Sub trigger |
| `firestore.rules` | Yes | server-only `purchaseTokenRegistry`, `billingEvents`; client unverified-only entitlement writes | VERIFIED (source) | Deployment status unknown |
| `storage.rules` | Yes | present | VERIFIED (source) | Deployment unknown |
| `firestore.indexes.json` | No | `ls` → exit 2 | MISSING | No composite indexes declared |
| `app/google-services.json` | No | `find` → none | MISSING | No Firebase auto-init config |
| `app/build.gradle.kts` | Yes | firebase BOM 34.17.0, auth/firestore/storage/analytics/crashlytics/messaging; no functions, no appcheck, no google-services plugin | VERIFIED | Android Firebase partial |
| `gradle/libs.versions.toml` | Yes | firebase BOM 34.17.0; no firebase-functions, no firebase-appcheck, no google-services plugin | VERIFIED | Missing Functions/AppCheck |
| Root `build.gradle.kts` | Yes | plugins: android.application, kotlin.compose, ksp, roborazzi, secrets; **no google-services plugin** | VERIFIED | No auto-init plugin |
| `settings.gradle.kts` | Yes | includes `:app` | VERIFIED | |
| AndroidManifest.xml | Yes | Firebase Messaging service declared; no FirebaseApp init | VERIFIED | |
| `Application` subclass | No | grep `FirebaseApp`/`initializeApp` → none | MISSING | No manual init |
| `google-services` Gradle plugin | No | not in catalog/root build | MISSING | |
| Git working tree | N/A | Not a git repository | NOT APPLICABLE | No Git history |

---

## 3. Firebase Project Association

- `.firebaserc` exists? **No** (MISSING).
- `firebase.json` exists? **Yes** (VERIFIED).
- Firebase project ID configured anywhere? **No** — no `.firebaserc`, no project ID in `firebase.json`,
  no project ID in source (VERIFIED ABSENCE in repo).
- Consistency: **NOT VERIFIED** (no project ID to compare).
- Production/staging/dev/unknown: **Unknown** (NOT VERIFIED).
- Functions source directory configured: **Yes** (`functions`, VERIFIED).
- Functions runtime/Node compatibility: **nodejs20** in `firebase.json` matches `functions/package.json`
  engines node 20 (VERIFIED).
- Multiple/conflicting projects: **No evidence** (NOT VERIFIED either way).
- Project association status: **NOT VERIFIED** (missing `.firebaserc`; no project ID anywhere).

Classification: **NOT VERIFIED** (PARTIALLY VERIFIED at best for local config; cloud project unknown).

---

## 4. Android Firebase Initialization

- Google Services Gradle plugin declared? **No** (MISSING — not in catalog or root build).
- Applied to app module? **No** (MISSING).
- Firebase BOM declared? **Yes** — `firebase-bom = "34.17.0"` (VERIFIED).
- Firebase Android SDKs present: Auth, Firestore, Storage, Analytics, Crashlytics, Messaging
  (VERIFIED). Not present: Functions, App Check, AI (commented).
- Firebase Auth present? **Yes** (VERIFIED).
- Firebase Firestore present? **Yes** (VERIFIED).
- Firebase Functions SDK present? **No** (MISSING).
- Firebase App Check present? **No** (MISSING).
- Initialization mechanism: **No explicit init found** — no `FirebaseApp.initializeApp`, no
  `FirebaseInitProvider` resource, no `google-services.json`. Initialization is unverified
  (NOT VERIFIED; likely fails at runtime without config).
- Explicit Firebase project config in app code? **No** (MISSING).
- Application IDs match production/debug package IDs? **No** — default `applicationId =
  "com.aistudio.takvimi.kwtp"` (debug). Production package `com.albkestrel.takvimi_per_shqiptaret`
  is not an applicationId; build variants add `.beta`/`.internal` suffixes only (INCONSISTENT with
  backend production package).
- Configuration for all build variants? **No** — no product flavors; only build types (release, beta,
  internal, debug). google-services.json absent for all.
- Initialization before Firebase-dependent services? **NOT VERIFIED** (no init found).
- Possible risks: Firebase auto-init would fail without `google-services.json`/plugin; app likely
  crashes on first Firebase use or Firebase calls fail at runtime. NOT VERIFIED on device.

Classification: **NOT READY**.

---

## 5. Backend Functions Configuration

- Firebase Functions SDK version: **^5.0.0** (VERIFIED).
- v1/v2/mixture: **v1-style** (`functions.https.onCall`, `functions.pubsub.topic(...).onPublish`,
  `functions.logger`). VERIFIED.
- Node.js runtime explicitly configured: **Yes** — `nodejs20` in `firebase.json` and engines
  `node 20` in `package.json` (VERIFIED).
- Callable functions exported: **Yes** — `verifySupporterPurchase` (VERIFIED).
- `verifySupporterPurchase` correctly initialized: **Yes** — authenticated, delegates to
  `EntitlementAuthorityService` (VERIFIED BY SOURCE INSPECTION).
- `playBillingRtdn` exported/initialized: **Yes** — pubsub topic `play-billing-rtdn`, parses
  message, calls handler with `context.eventId` (VERIFIED BY SOURCE INSPECTION).
- Region settings: **Inherited/default** (not explicit in code) — VERIFIED (no region specified).
- Required env vars/secrets: **`GOOGLE_PLAY_PACKAGE_NAME`** (optional override, production-only
  allowlist). No Secret Manager references. VERIFIED.
- Secret names declared without values: N/A (no secrets declared). VERIFIED.
- Evidence backend expects missing project config: **Yes** — `admin.initializeApp()` with no
  options (relies on ADC / deployed project); no `.firebaserc` locally. NOT VERIFIED cloud-side.

Classification: **READY WITH LIMITATIONS** (code-level config sound; cloud project unverified).

---

## 6. Android-to-Backend Integration

- Android invokes `verifySupporterPurchase`? **No** (MISSING — grep found no references).
- Firebase Functions Android SDK declared? **No** (MISSING).
- Backend client abstraction implemented? **No** (MISSING).
- Current purchase flow relies on `DefaultSupporterEntitlementVerifier` / local expiry? **Yes**
  (VERIFIED BY SOURCE INSPECTION — client-side 30/365-day expiry; documented).
- Existing Firebase Auth identity available at purchase verification? **Auth SDK present, but no
  backend call** (NOT VERIFIED end-to-end).
- Anonymous authentication configured/used? **NOT VERIFIED** (no anonymous auth references found
  in inspected billing code; auth repository exists but not audited for anonymous flow).
- Distinguishes pending/unverified/active/expired/failed? **Yes** (`EntitlementStatus`,
  `SupporterPurchaseState`) — VERIFIED BY SOURCE INSPECTION.
- Existing backend-first entitlement flow? **No** (MISSING).

Classification: **NOT READY**.

---

## 7. Firestore Security Configuration

- Rules files present? **Yes** — `firestore.rules`, `storage.rules` (VERIFIED).
- Referenced by `firebase.json`? **Yes** — `firestore.rules`, `storage.rules` (VERIFIED).
- Prevent client-side writes to authoritative entitlement fields? **Yes** — rules require
  `isVerified == false`, source in `['NONE','PENDING']`, status in pending set for client writes;
  verified fields server-only (VERIFIED BY SOURCE INSPECTION).
- Token registry / billing events / RTDN records protected? **Yes** — `allow read, write: if false`
  (VERIFIED BY SOURCE INSPECTION). Note: `rtdnProcessedMessages` collection is not explicitly
  listed in rules; server SDK bypasses rules anyway, but if explicit allowlists are used in
  deployment, this collection must be included (NOT VERIFIED).
- Default-deny for unmatched paths? **Yes** — Firestore rules default deny (VERIFIED BY SOURCE
  INSPECTION).
- Client read permissions broader than necessary? **Partially** — `users/{userId}` read allowed to
  any authenticated user (`allow read: if isAuthenticated()`), which may be broader than owner-only
  (VERIFIED BY SOURCE INSPECTION). Not a blocker for billing.
- App Check configured in source/build? **No** (MISSING).
- Enforcement status verifiable from repo? **No** (NOT VERIFIED — cloud-side).
- Rules deployed? **NOT VERIFIED** (local file only; deployment status unknown).

Classification: **READY WITH LIMITATIONS** (source rules strong; deployment and App Check unverified).

---

## 8. Tooling and Credentials

- `firebase` CLI: **NOT AVAILABLE** in active environment (mise error: node@24.23.0 mismatch;
  `firebase --version` failed) (VERIFIED).
- `node`: v24.23.0 (local dev); functions target node 20 (INCONSISTENT local tooling vs runtime
  target, but runtime is set in firebase.json).
- `npm`: 11.21.3 (VERIFIED).
- `firebase projects:list`: **NOT EXECUTED** (CLI unavailable; would require auth anyway).
  NOT VERIFIED.
- Google Play service account: **No credential references in source** — backend uses Application
  Default Credentials (googleapis `GoogleAuth` with no key file) (VERIFIED BY SOURCE INSPECTION).
- Credential file present? **Not checked** (would require filesystem inspection of secret paths;
  no path referenced in source). NOT VERIFIED.
- Google Play authorization confirmed from source? **No** — cannot be confirmed without a real
  authorized call (NOT VERIFIED). No real API calls made.

---

## 9. Blocker Register

| ID | Blocker | Status | Evidence | Risk | Required verification/action | Blocks 3.33D/deployment? |
|---|---|---|---|---|---|
| A33A-B01 | Firebase project association | OPEN | No `.firebaserc`; no project ID in repo | Backend cannot be deployed/associated; config ambiguity | Create/verify `.firebaserc` and project ID | Blocks deployment |
| A33A-B02 | Android Firebase initialization/configuration | OPEN | No google-services plugin/json; no manual init; applicationId is debug package | Firebase calls may fail at runtime; config invalid for production package | Add google-services plugin + `google-services.json` for all variants; verify init | Blocks Android integration |
| A33A-B03 | Firebase Functions Android SDK and callable integration | OPEN | No `firebase-functions` dep in `app/build.gradle.kts`; no `verifySupporterPurchase` invocation | Backend not invoked; verification client-side only | Add SDK (resolve offline availability), implement callable client | Blocks Android integration |
| A33A-B04 | Backend Firebase Functions configuration | PARTIALLY RESOLVED | `firebase.json` present with source/runtime; no project association | Deploy config unverified | Verify project + deploy config | Blocks deployment |
| A33A-B05 | Firestore rules and deployment verification | PARTIALLY RESOLVED | Rules source strong; deployment unknown; `rtdnProcessedMessages` not listed | Rules may not be deployed; RTDN collection access unverified | Deploy rules; add collection if needed | Blocks deployment |
| A33A-B06 | Google Play Developer API authorization | NOT VERIFIED | No service-account/Play Console evidence; ADC used | Backend cannot verify purchases in production | Create service account, grant Play Developer API, verify via test call (no real billing) | Blocks deployment |
| A33A-B07 | Pub/Sub RTDN configuration | NOT VERIFIED | Topic name hardcoded `play-billing-rtdn`; no topic/subscription evidence | RTDN inactive; entitlements not updated by server | Create topic, connect to Play Console RTDN, grant subscriber | Blocks deployment |
| A33A-B08 | Play Console product configuration | NOT VERIFIED | No evidence `supporter_monthly`/`supporter_yearly` exist | Billing cannot be tested | Verify/create products in Play Console | Blocks deployment |
| A33A-B09 | App Check and abuse protection | OPEN (MISSING) | No App Check dependency/init/enforcement anywhere | Backend relies on Auth ID token only; abuse risk | Add App Check (Android + backend enforcement) | Recommended before production |

---

## 10. Readiness Matrix

| Area | Classification |
|---|---|
| Android Firebase initialization | NOT READY |
| Firebase project association | NOT VERIFIED |
| Backend Functions configuration | READY WITH LIMITATIONS |
| Google Play API authorization | NOT VERIFIED |
| RTDN configuration | NOT VERIFIED |
| Firestore rules | READY WITH LIMITATIONS |
| Android callable integration | NOT READY |
| Deployment readiness | NOT READY |
| Production readiness | NOT READY |

---

## 11. Recommended Next Steps (strictly ordered)

1. Verify/create Firebase project association (`.firebaserc`, project ID) — A33A-B01.
2. Add `google-services.json` + Google Services Gradle plugin for all build variants; verify
   Firebase init — A33A-B02.
3. Resolve `firebase-functions` Android SDK availability (offline cache or online) — A33A-B03.
4. Verify Google Play Developer API authorization (service account + test call) — A33A-B06.
5. Verify/create Play Console products — A33A-B08.
6. Create Pub/Sub topic and connect to Play Console RTDN — A33A-B07.
7. Deploy Firestore rules (include `rtdnProcessedMessages`) — A33A-B05.
8. Add App Check (Android + backend) — A33A-B09.
9. Implement Android callable integration (Phase 3.33B) — only after steps 1–4.
10. Deploy backend (Phase 3.33C/D) — only after steps 1–7.

Do not implement any step in this phase.

---

## 12. Explicit Non-Actions

- No source files changed.
- No dependencies changed.
- No Firebase project changes.
- No credentials or secrets accessed or printed.
- No Google Play API calls.
- No Pub/Sub or Play Console changes.
- No Android integration.
- No deployment.
- No tests added or modified.

---

## 13. Final Audit Verdict

**NOT READY — CONFIGURATION PREREQUISITES REQUIRED**

The repository's backend source and tests are strong, but Firebase configuration is not verifiable
from local files: no `.firebaserc`, no `google-services.json`, no Google Services Gradle plugin,
no Firebase Functions Android SDK, no App Check, and cloud-side configuration (project, Play
Developer API, Pub/Sub, rules deployment) cannot be confirmed. The exact evidence required to
proceed is: a verified `.firebaserc`/project ID, `google-services.json` + plugin for all variants,
Play Developer API authorization, Play Console product existence, and Pub/Sub topic configuration.

---

## 14. Confirmation

- Exactly one report file created:
  `validation/phase-3.33/PHASE_3.33A_FIREBASE_CONFIGURATION_READINESS_AUDIT.md`
- No project files modified except the permitted report.
- Git working tree: not a git repository (no status to report); no files were modified.
