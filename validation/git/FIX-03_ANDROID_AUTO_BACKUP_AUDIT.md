# FIX-03 — Android Auto Backup Audit and Remediation

**Date:** 2026-12-13  
**Target:** PR #19 — `fix/privacy-policy-local-first-dec-2026`  
**Status:** Implemented on PR branch; post-change CI/device validation pending.

## Findings on main before this change

- `AndroidManifest.xml` set `android:allowBackup="true"`.
- The manifest referenced both `@xml/backup_rules` and `@xml/data_extraction_rules`.
- `backup_rules.xml` contained only a sample template; all example exclusions were commented out.
- `data_extraction_rules.xml` contained only a sample template; no active exclusions existed for cloud backup or device transfer.
- Therefore, the manifest permitted backup and neither XML file restricted the data domains.

## Remediation on PR #19 branch

1. The PR already changes the manifest to `android:allowBackup="false"`.
2. Replaced the legacy full-backup template with explicit exclusions for:
   - root
   - file
   - database
   - sharedpref
   - external
3. Replaced the Android 12+ extraction template with explicit exclusions for the same domains under both:
   - `cloud-backup`
   - `device-transfer`

The intent is defense in depth: disable app backup at manifest level and make both supported XML rule sets explicitly deny app-data extraction. The user-controlled JSON export remains the intended transfer mechanism for supported records.

## Release/privacy implications

- Android Auto Backup is not the same as Firebase synchronization.
- The app must not claim that the developer provides cloud backup.
- With backup disabled, users should be told that reinstall/device migration will not automatically restore app-local records; they must use the app's supported export/import workflow where available.
- Android/OEM device-to-device behavior should still be tested on representative Android versions because some manufacturers may implement migration behavior differently.

## Validation status

- Main-branch source inspection: completed.
- Manifest and both XML files updated on PR #19 branch.
- XML syntax and Android resource-merger/build validation: pending CI after this commit.
- Physical Android backup/restore and device-to-device migration tests: pending; no claim of device-level validation is made.
- JSON export/import must be tested separately to confirm it remains functional.

## Acceptance criteria

- Manifest has `android:allowBackup="false"`.
- Legacy backup rules explicitly exclude every app-data domain listed above.
- Android 12+ cloud-backup and device-transfer rules explicitly exclude every app-data domain listed above.
- CI validates resource processing and the app still builds.
- Physical device tests confirm expected behavior on Android 11 and Android 12+ where available.
- Privacy policy accurately explains that system backup is disabled and user-controlled export/import is the supported transfer path.

## Scope boundary

No signing keys, credentials, app data schemas, Room migrations, JSON backup implementation, or production Play Console settings were changed.
