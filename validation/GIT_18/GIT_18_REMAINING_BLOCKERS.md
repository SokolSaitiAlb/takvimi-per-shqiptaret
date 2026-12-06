# GIT.18 — Firebase Identity & Android Configuration Remaining Blockers

**Branch:** `agent/git-18-firebase-identity`
**Base:** `d28997223bd56ff3db8b7049ba13e332db2834e3`

## Open blockers

1. **Firebase project association (`.firebaserc` / project ID):** still missing locally; backend deploy
   association not verified. Blocks full production Firebase verification.
2. **Firebase initialization runtime verification:** requires materialized `app/google-services.json`
   (from `GOOGLE_SERVICES_JSON` secret) and a Firebase project; not yet executed (CI pending push; no
   push authorized in this mission).
3. **Local anonymous fallback identity:** `FirebaseAuthRepositoryImpl` falls back to fabricated local
   anonymous UIDs when Firebase Auth is unavailable; does not yet satisfy "no fabricated local UID
   accepted as server-side identity / fail closed". Requires broader architectural decision; not changed
   in this slice (documented per mission instruction).
4. **Beta/internal Firebase registrations:** separate Firebase applications for
   `com.albkestrel.takvimi_per_shqiptaret.beta` / `.internal` not yet available; variants fail clearly
   via Google Services task until registered (documented decision).
5. **Firebase Functions Android SDK / App Check / backend callable integration:** outside GIT.18 slice;
   tracked under Phase 3.33 backlog.
6. **CI secret availability:** `GOOGLE_SERVICES_JSON` must exist in repository secrets; if missing the
   new validation job fails with a clear, non-sensitive error (by design). Not yet exercised.

## Out of scope for GIT.18

- Prayer Engine, Qibla, Compass, Location code (not modified).
- Production Firestore data / security rules (not modified).
- Backend deployment, billing activation, RTDN changes, production backfill.

## Conclusion

GIT.18 implementation slice complete locally; production Firebase identity validation awaits CI secret
availability and CI execution; identity fail-closed work remains a documented blocker.
