# GIT.18 — Firebase Identity & Android Configuration Security Review

**Branch:** `agent/git-18-firebase-identity`
**Base:** `d28997223bd56ff3db8b7049ba13e332db2834e3`

## Scope

Review of the GIT.18 changes for secret handling, Firebase configuration safety, and identity safety.

## Findings

1. **Secret handling:** `app/google-services.json` is not present in the repository or working tree.
   New ignore entries added:
   `app/google-services.json`, `app/src/debug/google-services.json`, `app/src/release/google-services.json`,
   `app/src/internal/google-services.json`.
   Materialization in CI writes the secret via environment variable indirection (`GOOGLE_SERVICES_JSON`)
   and file write; no secret value is echoed or logged; validation prints only package identifiers and
   presence booleans, never values.
2. **CI exposure:** new `firebase-config` job is dedicated; build job materializes/cleans up; no artifact
   upload; no unrelated-job exposure.
3. **Fail-closed behavior:** build tasks fail clearly when `app/google-services.json` is missing; secret
   presence failure emits `::error::` and exits non-zero.
4. **Beta/internal safety:** production base application ID `com.albkelerik.takvimi_per_shqiptaret` with
   suffixes `.beta` / `.internal`; Google Services task will fail for suffixed variants until separately
   registered Firebase applications exist for those package IDs (documented decision; no silent use of
   production config for beta/internal).
5. **Firebase identity:** no explicit `FirebaseApp.initializeApp` in app source; relies on SDK
   auto-init once Google Services resources are present; `FirebaseAuth`/`Firestore` default instances
   used. Local anonymous fallback fabricates local UIDs — flagged as blocker, not modified here.
6. **Rules/auth weakening:** none performed in this slice. No production Firestore writes.

## Verdict

Security posture of this slice: **OK** with respect to secret handling and CI design; runtime Firebase
init and identity fail-closed behavior remain pending validation (see remaining blockers).
