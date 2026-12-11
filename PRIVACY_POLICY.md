# Privacy Policy

**Last updated:** December 11, 2026  
**Application:** Takvimi për Shqiptarët

## 1. Introduction

Takvimi për Shqiptarët (the “App”) is designed to keep personal app data on the user's device wherever practical. This policy describes the data the current Android application processes, when information is sent to external services, and the choices available to users.

This policy reflects the Android source and dependencies currently present in the repository. Features may change in later versions; this policy must be reviewed before any feature that introduces a new data recipient or remote data processing is released.

## 2. Data Stored on Your Device

The App stores feature data locally in its Room database and device preferences. Depending on the features you use, this may include:

- Prayer tracking and fasting records
- Quran bookmarks, notes, highlights, reading progress, study plans, and reflections
- Dhikr sessions, custom dhikr, and progress
- Saved places and favorites
- App preferences and notification settings

These records are intended to remain on your device. The current Android app does not provide account-based cloud synchronization or automatic cloud backup. Android Auto Backup is disabled for the app (`android:allowBackup=false`); the explicit JSON export is the supported way to transfer the supported records. The backup/export feature creates files that you choose to export or share; exporting a file does not itself upload it to the developer.

Local records remain on the device until you delete them through the App (where supported), clear the App's storage, or uninstall the App. Exported files may remain wherever you save or share them.

## 3. Location

The App may request approximate or precise location permission. You can deny or revoke this permission in Android settings; features that depend on location may then be limited.

- Prayer-time and Qibla calculations use location on the device.
- The mosque and nearby-place experience can use the local place dataset.
- When you request a live nearby-place search, the App sends the selected search coordinates and radius in a query to a public OpenStreetMap Overpass service. That service may also receive standard connection information such as your IP address.

The developer does not sell your location data. External map and data providers process requests under their own terms and privacy policies. Avoid live nearby-place searches if you do not want coordinates sent to the external Overpass service.

## 4. Network Features and Third-Party Services

The App requires internet access for selected features. Depending on what you use:

- **OpenStreetMap data and Overpass API:** used to retrieve map/place information, including live nearby-place results when requested.
- **MapLibre:** used as the map-rendering library. Map styles or tile providers configured by the application may receive tile requests and standard network metadata.
- **Quran audio provider:** when you stream a recitation, the configured audio host receives the request and may process standard connection information, such as your IP address and the requested audio resource.
- **In-app purchases:** the current Android build does not include Google Play Billing integration and does not currently offer in-app purchases. If this changes in a future release, this policy will be updated before that release; Google would process payments under its own terms.

External providers have their own privacy policies. Their handling of network requests is not controlled by the developer.

## 5. Firebase, Cloud Sync, and Analytics

The current Android application module does not include Firebase Android SDK dependencies, Firebase Cloud Messaging, or an analytics/tracking SDK. The current Android client does not implement Firebase-based account sync, cloud backup, or upload of Quran, prayer, dhikr, or location history to Firebase.

The repository contains separate server-side Firebase Functions source code associated with a possible purchase-verification workflow. The current Android client is not integrated with those functions. Their presence in the source repository does not mean that the App currently synchronizes personal app content to Firebase.

No advertising SDK or personalized-ad tracking feature is included in the current Android application module.

## 6. Permissions

Depending on the feature and Android version, the App may request:

- Approximate or precise location
- Notifications
- Internet access
- Vibration for supported alerts

Permissions are used for the corresponding feature. You can manage or revoke them in Android settings.

## 7. Children's Privacy

The App does not require a user account to use its local features. Personal records created while using the App are stored locally on the device. The developer does not knowingly collect children's personal information through the current Android client.

## 8. Data Security

The App uses Android application storage and the Room database for local records. You are responsible for protecting access to your device and any backup files you export or share. No electronic storage or internet transmission can be guaranteed to be completely secure.

## 9. Your Choices and Data Rights

You can:

- Deny or revoke location and notification permissions
- Use local features without enabling location-dependent functionality
- Delete local App data through Android settings
- Export supported local records and manage exported copies yourself
- Contact the developer with privacy questions or requests

The current Android application does not offer cloud synchronization; therefore, there is no in-App cloud-synced profile or cloud backup to disable or delete.

## 10. Changes to This Policy

This policy will be updated when the App's data processing, permissions, network providers, or account and billing integrations materially change. The latest version will be published in the repository and on the project website.

## 11. Contact

For privacy questions or data-related requests:

**Takvimi për Shqiptarët**  
Email: takvimipershqiptaret@gmail.com

Project: https://github.com/SokolSaitiAlb/takvimi-per-shqiptaret

---

© 2026 Takvimi për Shqiptarët. All rights reserved.
