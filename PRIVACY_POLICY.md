# Privacy Policy

**Last updated:** December 13, 2026

## Introduction

Takvimi për Shqiptarët ("the App") is designed to work primarily on your device. The Android application does not require you to create an account and does not provide an in-app Firebase account, cloud synchronization, or application-managed cloud backup service.

This policy explains what information the App stores, when information may be sent to third-party services, and the choices available to you.

## Information Stored by the App

Depending on the features you use and the information you enter, the App may create or store the following data locally on your device:

- Prayer preferences, locally recorded prayer activity and related statistics
- Quran bookmarks, reading progress and locally saved preferences
- Dhikr progress and locally stored activity
- Favorites, saved places and app preferences
- Cached content and other data needed for offline features

The App does not send this locally stored activity to an App-operated user account or analytics backend.

## Location Data

If you grant location permission, the App can use your device location to calculate prayer times, determine the Qibla direction and find nearby mosques or halal places. You can deny or revoke location permission in Android settings; some location-dependent features will then be unavailable or may require manual location selection.

When you use nearby-place search, the location or search area needed for that request may be sent to the relevant map or place-data service to return nearby results. Those requests are subject to the respective service provider's privacy practices. The App developer does not sell your location data.

## Local Storage and Android Device Backup

Application data is stored on your device, including through Android's Room database and other app storage mechanisms. The App does not offer its own account-based cloud synchronization or a separate in-app cloud backup feature.

Android's system backup is a separate operating-system feature. The current Android manifest permits Android backup, and the app's backup-rule files do not define custom exclusions. Depending on your Android version, device manufacturer, Google account and system backup settings, some app data may therefore be included in Android-managed backup or device transfer. You can review the backup controls available in your device settings. This system feature is not Firebase synchronization operated by the App.

## Third-Party Services

The App uses or may connect to the following third-party technologies and data services for map display, nearby-place functionality, prayer-time data and Quran audio playback:

- MapLibre for map rendering
- OpenStreetMap data and contributors
- Overpass API for geographic place queries
- A Supabase-hosted prayer-times backend that the App queries to fetch official prayer-time data for supported cities and dates. The request contains the requested date and city, not your precise device location.
- The alquran.cloud CDN, which serves Quran audio recitation files when you choose to play recitation.

When you use features that contact these services, they may receive technical request information such as your IP address and the location or search query needed to fulfil the request. Review the providers' own privacy notices and usage policies for details about their processing and retention practices.

The current Android application does not integrate Firebase Authentication, Firebase Cloud Firestore, Firebase Cloud Messaging, Firebase Analytics or Google Play Billing.

## Analytics and Advertising

The current Android application does not include an integrated analytics or advertising SDK and does not intentionally transmit your in-app reading, prayer or Dhikr activity to an analytics service. This statement concerns the Android app code; it does not describe independent analytics or logs that a third-party service may generate when you access that service.

## Permissions

Depending on the features you use and your Android version, the App may request:

- Location access for prayer-time location, Qibla-related features and nearby-place search
- Notification permission for prayer and app notifications
- Internet access for map/place requests and online content or services you choose to use

You can manage or revoke permissions through Android settings. Revoking a permission may limit the related feature.

## Children's Privacy

The App is designed as a general-purpose Islamic utility and does not require an account. The developer does not knowingly collect children's personal information through an App-operated account or analytics service. Parents or guardians should supervise device permissions and Android backup settings.

## Data Security and Retention

Locally stored app data remains on the device unless it is removed by you, the operating system, or another process with access to the device. Protect your device with an appropriate screen lock and keep Android updated. No storage or transmission method can be guaranteed to be completely secure.

## Your Choices

- Manage or revoke location and notification permissions in Android settings.
- Remove locally stored app data using Android app settings or uninstall the App.
- Review and manage Android system backup separately in your device settings.
- Choose whether to use features that contact external map, place or online-content services.

Because the current App does not provide an App-operated account or cloud-sync service, there is no in-app cloud account or synchronized profile for the developer to delete.

## Changes to This Policy

This policy may be updated when the App's functionality, data processing or third-party integrations change. The latest version will be available in this repository.

## Contact

For privacy questions or data-related requests, use the project's [Support page](https://github.com/SokolSaitiAlb/takvimi-per-shqiptaret/tree/main/docs/support) or [GitHub issue tracker](https://github.com/SokolSaitiAlb/takvimi-per-shqiptaret/issues).

**Developer:** Sokol Saiti (Alb Kestrel)

**Project:** https://github.com/SokolSaitiAlb/takvimi-per-shqiptaret

---

© 2026 Takvimi për Shqiptarët. All rights reserved.
