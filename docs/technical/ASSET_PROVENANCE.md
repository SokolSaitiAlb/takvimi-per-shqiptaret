# Asset Provenance & Media Licensing Policy

**Project:** Takvimi për Shqiptarët  
**Phase:** P3 — Independent Prayer Engine, Asset Provenance & Licensing Audit  
**Status:** AUDITED & POLICY ENFORCED  

---

## 1. Asset Inventory & Provenance Verification

| Asset Path | Type | Purpose | Provenance & Origin | License / Rights | Verification Status | Action |
| :--- | :--- | :--- | :--- | :--- | :--- | :--- |
| `app/src/main/assets/Rabeh Ibn Darah Al Jazairi - Adan Al Jazaer.mp3` | Audio (MP3) | Adhan audio playback for prayer notification alarms | Public audio recording attributed to Algerian Muezzin Rabeh Ibn Darah | **UNVERIFIED** (No written open-source license grant or CC-BY found) | `DELETED_IN_P3.2` | **Removed from repository**. All references removed; production playback replaced with standard Android system notification sound (`RingtoneManager.TYPE_NOTIFICATION`). |
| `app/src/main/res/drawable/custom_app_icon_1781947138559.jpg` | Raster Image | App Launcher Icon artwork | Designed specifically for Takvimi application | Project Proprietary / All Rights Reserved to Project | `ORIGINAL_PROJECT_ASSET` | **Retain**. Fully verified original project asset. |
| `app/src/main/res/drawable/bg_prayer_rug.jpg` | Raster Image | Decorative background for prayer details and cards | Custom textured pattern created for application | Project Proprietary | `ORIGINAL_PROJECT_ASSET` | **Retain**. |
| `app/src/main/res/drawable/img_onboarding_illustration.jpg` | Raster Image | Welcome & onboarding illustration | Authored for Takvimi user onboarding flow | Project Proprietary | `ORIGINAL_PROJECT_ASSET` | **Retain**. |
| `app/src/main/res/drawable/ic_praying_silhouette.xml` | Vector XML | Icon representing prayer posture | Original vector graphic | Project Proprietary | `ORIGINAL_PROJECT_ASSET` | **Retain**. |
| `app/src/main/res/drawable/ic_notification.xml` | Vector XML | Status bar notification icon | Clean monochrome Android notification icon | Project Proprietary | `ORIGINAL_PROJECT_ASSET` | **Retain**. |
| `app/src/main/res/drawable/ic_launcher_foreground.xml` | Vector XML | Foreground vector layer for adaptive launcher icon | Custom crescent and geometric motif | Project Proprietary | `ORIGINAL_PROJECT_ASSET` | **Retain**. |
| `app/src/main/res/drawable/bg_widget_*.xml` | Vector XML | Android home screen widget backgrounds (white, dark, transparent) | M3 styled shapes with rounded corners | Project Proprietary | `ORIGINAL_PROJECT_ASSET` | **Retain**. |
| `app/src/main/assets/timezone/timezone_boundaries.tzbin` | Binary timezone boundary index | Offline coordinate-to-IANA timezone resolution for live GPS | Generated offline from timezone-boundary-builder release 2026f (`timezones.geojson.zip`, land zones), simplified with Douglas–Peucker ε = 0.002 | **ODbL-1.0** (data); generator tooling MIT | `THIRD_PARTY_ODBL` | **Retain**. Attribution and license text shipped in `app/src/main/assets/timezone/NOTICE.txt`. No network dependency. |

---

## 2. Audio Asset Removal & Android System Notification Audio Architecture

To ensure strict compliance with open-source and commercial mobile distribution policies:
1. In Phase P3.2, the unverified MP3 recording was permanently removed from `app/src/main/assets/` and all code paths.
2. The runtime notification engine now uses the Android system notification tone API (`RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)` and `builder.setSound(defaultSoundUri)`).
3. Notification channels created on Android 8.0+ (Oreo) retain their initially assigned sound properties at the OS level; users on existing installs can customize or change the channel sound in system notification settings. Fresh installs or newly registered channels use the Android system notification sound.
