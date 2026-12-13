# FIX-02 — Privacy Policy Local-First Alignment Report

**Date:** 2026-12-13  
**Base:** `main`  
**Branch:** `fix/privacy-policy-local-first-alignment`  
**Status:** IMPLEMENTED — awaiting CI and owner review

## Summary

Updated the public HTML privacy policy and repository Markdown policy to reflect the Android application's current local-first architecture after PR #15 was merged.

## Main-branch evidence inspected

- PR #15, `feat: complete local-first refactoring and Firebase removal`, is merged. Its scope states that Firebase Auth, Firestore, Firebase Messaging/FCM integration, Android Firebase dependencies and Google Play Billing were removed from the Android app.
- Current `app/build.gradle.kts` comments that Firebase dependencies were removed for the permanently free, local-first build.
- Current Android manifest declares location, notification and internet permissions, and references Android backup configuration.
- `app/src/main/res/xml/backup_rules.xml` contains no active custom include/exclude rules.
- `app/src/main/res/xml/data_extraction_rules.xml` contains no active custom cloud-backup/device-transfer exclusions.
- The manifest currently sets `android:allowBackup="true"`.

## Changes made

1. `docs/privacy-policy/index.html`
   - Removed claims about Firebase Authentication, Firestore, Firebase Messaging and Firebase Analytics.
   - Removed app-provided cloud sync/backup claims.
   - Removed unsupported analytics collection claims.
   - Clarified local app storage and locally maintained user activity.
   - Listed MapLibre, OpenStreetMap, Overpass API and Nominatim as map/place-related technologies.
   - Explained that nearby-place requests may transmit the relevant location/search area and technical request data to the respective services.
   - Explicitly distinguished Android OS backup/device transfer from app-operated Firebase/cloud synchronization.
   - Updated policy date to December 13, 2026.

2. `PRIVACY_POLICY.md`
   - Synchronized the repository Markdown policy with the public HTML policy.

## Important backup disclosure

The App does not provide its own account-based cloud synchronization or Firebase cloud backup. However, Android system backup remains permitted by the current manifest, and the backup XML files do not define custom exclusions. Therefore the policy does not claim that all app data is guaranteed to remain exclusively on-device. Android-managed backup/device transfer may include app data depending on the OS, device and user settings.

## Validation and limitations

- Source review: completed for the current main-branch policy, app Gradle configuration, Android manifest and backup-rule XML files.
- Text consistency: both policy documents updated to describe the same data-processing model.
- Android build/tests: not run; these changes are documentation-only.
- Runtime network behavior and all third-party endpoint payloads were not independently instrumented in this task. The policy uses qualified language for nearby-place requests.
- This report is an engineering consistency review, not a legal opinion or a substitute for jurisdiction-specific privacy counsel.

## Remaining verification

- Run link/HTML validation and repository CI.
- Confirm that map/place providers and online Quran/audio endpoints in the shipped build match the published third-party disclosures.
- Review Android Auto Backup behavior against the intended product privacy decision. If the product requirement is strictly no Android-managed cloud backup, implement and test explicit backup exclusions in a separate approved change; do not silently change backup behavior as part of this policy-only fix.
- Review the final wording before publishing the website policy and before completing Google Play Data Safety declarations.

## Completion criteria

The stale Firebase, analytics and app-operated cloud-sync statements have been removed from both policy documents. FIX-02 should be marked fully closed only after CI/link validation and the remaining third-party/backup behavior review are complete.
