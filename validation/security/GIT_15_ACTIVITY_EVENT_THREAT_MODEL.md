# GIT.15 — Activity Event Threat Model

## Assets
- User identity and consent.
- Private devotional activity claims.
- Challenge participation and progress.
- Public leaderboard integrity.
- Backend event ledger and derived aggregates.

## Trust boundaries
1. Android client / local Room: untrusted.
2. Firebase Auth: trusted identity assertion, not proof of activity.
3. Firebase App Check / Play Integrity: app/device integrity signal, not proof of activity.
4. Cloud Functions Admin SDK: trusted enforcement boundary, subject to code and IAM correctness.
5. Firestore Rules: client access control; Admin SDK bypasses rules.
6. Public leaderboard: derived projection, never client-authoritative.

## Threats and required controls

| Threat | Attack | Control |
|---|---|---|
| Forged quantity | Modified client submits arbitrary count | Bounded quantity, daily cap, explicit SELF_REPORTED label |
| Replay | Re-submit same request | UID-scoped immutable event ID + transaction |
| ID collision | Reuse ID with different payload | Store canonical payload hash; reject conflicting reuse |
| Clock manipulation | Client backdates or future-dates activity | Server receipt time for all ordering/period assignment |
| Race condition | Parallel submissions exceed cap | Transaction reads/writes aggregate and rate-limit state |
| Cross-user write | Submit event for another UID | UID derived only from auth context |
| Challenge spoofing | Submit against inactive/nonexistent challenge | Backend reads canonical challenge and participant membership |
| Bot/automation | Scripted callable requests | App Check, auth quotas, rate limiting, anomaly quarantine |
| App tampering | Modified APK | App Check / Play Integrity signal; never treat as proof of recitation |
| Aggregate tampering | Direct write to totals/rankings | Firestore Rules deny client writes; Admin SDK projection |
| Privacy leak | Public devotional history | Private event ledger; minimal aggregate projection; explicit opt-in |
| Historical poisoning | Promote old client-controlled totals | No automatic backfill into trusted events; legacy data marked untrusted |

## Residual risks
- A real user can honestly or dishonestly self-report activity. No technical control can establish that recitation, reading, prayer or fasting actually happened.
- Device attestation can be unavailable or bypassed in some environments; absence must not block private offline worship functionality.
- Rate limits reduce abuse but do not make self-reported data objectively true.
- Public rankings may create unhealthy competition or religious pressure; product review is required before launch.

## Security invariants
- Never derive UID from request payload.
- Never trust client timestamps for ordering, period assignment or streaks.
- Never accept client-provided scores or aggregate totals.
- Never upgrade evidence class during aggregation.
- Never publish self-reported activity without explicit disclosure and consent.
- Never infer religious performance from location, sensors, app opens or notifications.
- Keep private worship features fully usable if online scoring is unavailable.
