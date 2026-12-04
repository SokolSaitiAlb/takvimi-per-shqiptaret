# GIT.15 — Server-Verifiable Activity Event Architecture

**Project:** Takvimi për Shqiptarët  
**Repository:** `SokolSaitiAlb/takvimi-per-shqiptaret`  
**Branch:** `agent/git-15-activity-event-architecture`  
**Base:** `agent/git-13-leaderboard-authority` (PR #7)  
**Status:** Architecture decision / implementation gate  
**Date:** 2026-12-04

## 1. Decision summary

Adopt an append-only, server-ingested activity event model for future community contribution features. Do not equate a server-accepted request with proof that a religious act occurred.

The backend can verify:
- authenticated UID and authorization;
- request schema and challenge eligibility;
- server receipt time and server-derived period boundaries;
- idempotency and replay prevention;
- per-user rate and volume limits;
- deterministic score calculation from accepted event records;
- event provenance and audit history.

The backend cannot independently prove that a person actually recited dhikr, read Quran, prayed, or fasted. Those acts remain **self-reported** unless a genuinely authoritative and privacy-appropriate evidence source exists. Device attestation can establish app/device integrity signals, not the religious act itself.

Therefore no activity type in this phase is authorized to produce a badge named "verified religious activity" or an objective claim that an act occurred.

## 2. Existing trust gap

The current Android dhikr challenge repository:
- updates local Room totals immediately;
- writes client-selected `count`, `target`, `completed`, and `syncedAt` into Firestore daily documents;
- writes client-calculated `totalCount`, `currentStreak`, `longestStreak`, and `lastActivityDate` into participant documents;
- permits participants to create/update their own participant and daily records under current Firestore rules.

These values are user-controlled. A malicious or modified client can submit arbitrary totals and timestamps. A server-side trigger on these writes would not make the underlying values trustworthy.

## 3. Trust and evidence taxonomy

| Evidence class | Meaning | Eligible for public score? |
|---|---|---|
| `SELF_REPORTED` | User states that an activity occurred; server validates structure, bounds, timing and replay | Only if product explicitly labels score self-reported and user consents |
| `DEVICE_ATTESTED` | Platform attestation/App Check indicates an app/device integrity signal | Not proof of the activity; may be an abuse signal |
| `EXTERNAL_AUTHORITY` | An independently authoritative provider confirms a transaction/state (e.g. verified Play purchase) | Only for the exact provider-backed fact; not for worship activity |
| `SERVER_DERIVED` | Deterministic aggregate derived from accepted immutable events | Inherits the evidence class of its inputs; does not upgrade trust |

**Invariant:** A derived total never has stronger evidence than its weakest contributing event.

## 4. Canonical event envelope

Future accepted events use this logical schema:

```typescript
type ActivityType = "DHIKR_SESSION" | "QURAN_READING" | "FASTING_SELF_REPORT";

type EvidenceClass =
  | "SELF_REPORTED"
  | "DEVICE_ATTESTED"
  | "EXTERNAL_AUTHORITY";

interface ActivityEvent {
  schemaVersion: 1;
  eventId: string;              // Client-generated UUID; unique within UID.
  uid: string;                  // Always derived from Firebase Auth context.
  activityType: ActivityType;
  source: "ANDROID_APP";
  evidenceClass: EvidenceClass;
  challengeId?: string;
  quantity?: number;            // Bounded integer; unit is activity-specific.
  unit?: "COUNT" | "AYAH" | "MINUTE" | "DAY";
  clientOccurredAt?: string;    // Advisory only; never authoritative.
  receivedAt: FirebaseTimestamp; // Server timestamp.
  periodKey: string;            // Derived by server using approved timezone policy.
  appCheck: "PRESENT" | "ABSENT";
  disposition: "ACCEPTED" | "REJECTED" | "QUARANTINED";
  rejectionCode?: string;
}
```

The stored document must not accept `uid`, `receivedAt`, `periodKey`, `evidenceClass`, `disposition`, score, or aggregate fields from the client. These fields are assigned by trusted backend code.

## 5. Ingestion and idempotency contract

1. Client authenticates with Firebase Auth.
2. App Check is enforced on callable endpoints where supported and enabled for the deployed app.
3. Client submits only the minimal activity claim: type, optional challenge ID, bounded quantity, and a random request ID.
4. Backend derives UID from callable auth context; it ignores client-supplied identity.
5. Backend validates challenge state, participant membership, supported units, quantity bounds and request ID syntax.
6. A Firestore transaction checks the event ID, daily aggregate and rate-limit state.
7. Duplicate event IDs return the original accepted result without incrementing totals.
8. Server receipt timestamp and approved period key are assigned by the backend.
9. Accepted event is immutable; corrections use a compensating event, never mutation of the original.
10. Aggregates are updated transactionally or by an idempotent event processor. Public rankings are a separate projection and remain disabled until policy approval.

### Suggested initial abuse controls (must be tuned and tested)

- One unique event ID per submission; 128-bit random UUID minimum.
- Dhikr claim quantity per request: 1–500, subject to UI interaction semantics.
- Per-user request rate: bounded sliding window, initially 30 submissions per 10 minutes.
- Per-user daily self-reported quantity: configurable, hard cap and quarantine above threshold.
- Duplicate/replayed IDs: no-op; conflicting reuse of an ID: reject and log safe metadata.
- Never trust client clock for period boundaries or ordering.
- No IP address, precise location, contacts, or sensitive device identifiers in event documents.

Thresholds are abuse-control defaults, not religious judgments or proof of behavior.

## 6. Timezone and calendar policy

The product serves Kosovo, Albania, North Macedonia, Montenegro, Presheva and diaspora. A single UTC day is not an acceptable universal definition of a user's devotional day.

Before daily scoring is enabled:
- select an explicit IANA timezone from the user's approved app profile;
- store the timezone identifier and timezone-policy version with the event;
- derive day boundaries server-side using that timezone;
- define behavior for travel/timezone changes and daylight-saving transitions;
- do not silently change an existing user's prayer calculation profile or timezone;
- do not derive religious dates from untrusted client timestamps.

Until this policy exists, activity events must not be aggregated into daily streaks or rankings.

## 7. Activity-specific evidence

### Dhikr
- Quantity is a self-report from a user-operated counter.
- A server can enforce maximum increments, idempotency, challenge membership and receipt-time limits.
- Neither App Check nor Play Integrity proves recitation.
- Any public score must be labeled "self-reported" and opt-in.

### Quran reading
- A client can claim surah/ayah progress, but the server cannot prove reading or comprehension.
- Quran content navigation events are product telemetry, not proof of worship.
- Do not upload reading history by default; privacy consent and data minimization are required.

### Fasting
- A fasting day is a personal self-report.
- Prayer times, location, calendar date or device sensors do not prove fasting.
- Do not collect health, biometric or location evidence for scoring.

### Prayer
- Local prayer reminders, prayer-time notifications, and app opens do not prove prayer performance.
- Do not infer prayer completion from location, device state, or notification interaction.
- Exclude prayer from objective public scoring unless a defensible, consent-based evidence model is approved.

## 8. Data model

Proposed collections (server-only writes):
- `activityEvents/{uid}_{eventId}` — immutable accepted/rejected event ledger; UID and ID are hashed or encoded safely for document IDs.
- `activityDailyAggregates/{uid}_{periodKey}_{activityType}` — server-derived totals with evidence class and policy version.
- `activityRateLimits/{uid}_{windowKey}` — bounded abuse-control counters with TTL.
- `activityEventAudit/{eventId}` — minimal safe processing outcome, with retention policy.

Public projection (future only):
- `communityLeaderboards/{boardKey}/rankings/{uid}` — server-only projection, explicitly labeled self-reported if it includes self-reported events.

All collections are denied to client writes. Reads are limited to the minimum required by product behavior and user privacy preferences.

## 9. Privacy, retention and user control

- No public ranking without explicit opt-in.
- Opt-out removes public projection promptly; it does not automatically delete private event history unless the user requests account-data deletion or retention policy requires it.
- Provide an account deletion path that removes or anonymizes event data consistently with legal obligations.
- Store no raw religious text, free-form reflections, or detailed devotional timelines in score events.
- Use short retention for rate-limit and abuse metadata.
- Do not expose individual event histories to other users.

## 10. Rollout gates

No production scoring until all are true:
1. Evidence class is visible in product copy and ranking UI.
2. User consent covers the exact data and public projection.
3. Timezone policy is approved.
4. App Check enforcement and abuse limits are configured.
5. Event ingestion has unit, emulator, replay, race, quota and boundary tests.
6. Existing client writes are removed and Firestore rules deny them.
7. Backfill/migration strategy is reviewed; untrusted historical totals are never silently promoted.
8. Privacy deletion and opt-out paths are tested end-to-end.
9. Product owner explicitly approves whether self-reported scores belong in public rankings.

## 11. Decision

**APPROVED FOR ARCHITECTURE; NOT APPROVED FOR PRODUCTION SCORING.**

GIT.15 establishes a trustworthy distinction between server-validated submissions and verified real-world activity. GIT.16 may implement a Dhikr self-report ingestion prototype only after the timezone policy and UX disclosure are defined. No event should produce public points by default.
