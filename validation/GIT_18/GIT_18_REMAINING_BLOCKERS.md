# GIT.18 — Firebase Identity & Android Configuration Remaining Blockers

**Branch:** `agent/git-18-firebase-identity`
**Base:** `d28997223bd56ff3db8b7049ba13e332db2834e`

## Resolved in the CI correction

1. **Fork/Dependabot secret handling:** fork PR Android builds use an ephemeral non-production Google Services fixture. The production Firebase configuration job is skipped for fork PRs and remains enabled for pushes and same-repository PRs. No `pull_request_target` execution of untrusted code is used.
2. **Firebase project identity validation:** the trusted configuration job now checks the expected Firebase project ID, project number, Android App ID, package name, and API-key presence.
3. **Beta configuration ignore:** `app/src/beta/google-services.json` is now excluded from Git.

## Open blockers

1. **Fresh CI validation:** corrective workflow and documentation commits must pass a new GitHub Actions run. The earlier run `47619418845` predates these corrections.
2. **Firebase initialization runtime verification:** requires a device/emulator build using the real production configuration; not yet verified.
3. **Local anonymous fallback identity:** `FirebaseAuthRepositoryImpl` still contains fabricated local anonymous UID fallback behavior. It must be addressed through a deliberate architecture decision; this correction does not alter authentication behavior.
4. **Beta/internal Firebase registrations:** separate Firebase applications for `com.albkestrel.takvimi_per_shqiptaret.beta` and `.internal` remain to be verified.
5. **Firebase Functions Android SDK / App Check / backend callable integration:** outside this GIT.18 correction.
6. **Production Firebase deployment / billing / data changes:** intentionally not performed.

## Out of scope

- Prayer Engine, Qibla, Compass, and Location code.
- Production Firestore data and security rules.
- Firebase deployment, billing activation, RTDN changes, migrations, or backfills.
- Merge of PR #10 until the corrective CI run passes and remaining review findings are cleared.

## Conclusion

The identified CI and configuration-validation defects have been corrected in source. They are not considered closed until the corrective head passes CI. Runtime identity and authentication remain separate blockers.
