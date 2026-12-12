# COMMUNITY.NAV.01 — Community navigation remediation

**Project:** Takvimi për Shqiptarët  
**Phase:** COMMUNITY.NAV.01  
**Status:** Implementation committed; CI and physical-device validation pending  
**Branch:** `fix/community-navigation-phase-01`  
**Base:** `feat/activate-whatsapp-community` (PR #32)

## Problem statement

The Pixel 8a check confirmed that the Community entry is visible in **Të Tjera**, but did not verify that the expected destinations open.

Source inspection found a concrete wiring defect in `MoreScreen.kt` on the PR #32 branch:

- `MoreScreen` receives `onNavigateToCommunity`.
- `MainNavigationContainer` supplies a navigation callback for `CommunityHomeRoute` in the community implementation branch.
- `MainMenuListView` currently handles `COMMUNITY_HUB` by setting local `showCommunityHub = true` instead of invoking `onNavigateToCommunity()`.
- The local `CommunityHub` is a social-channel sheet, not the Community content/navigation screen. It only opens the verified WhatsApp invite; the other five social channels are intentionally disabled.

This means the menu item bypasses the navigation callback and opens a different UI surface. It also explains why visibility-only testing was insufficient.

## Intended behavior

1. **Komuniteti / Për ty** — open the in-app Community landing/content screen, not the social-channel-only bottom sheet.
2. **Kurani** — navigate to the existing Quran destination (`QuranRoute`).
3. **Hadithet** — navigate to the existing Hadith destination (`HadithRoute`).
4. **Sfida** — navigate to the existing Dhikr/challenge destination only after confirming the existing screen and route semantics; do not create a fake or empty challenge screen.
5. The verified WhatsApp invite remains active and opens through the existing WhatsApp/app-browser fallback.
6. Facebook Group, Facebook Fanpage, Instagram, TikTok and YouTube remain disabled and labelled “Së shpejti” until official URLs are verified.

## Implementation scope

- Correct the More → Community click path to use the navigation callback.
- Implement or restore the Community landing screen and wire its destinations to existing app routes.
- Keep the social-channel list separate from the in-app content navigation.
- Add Compose UI tests for each tap and assert the expected destination/callback.
- Add regression coverage ensuring disabled social channels do not launch intents.
- Avoid duplicate navigation graphs, placeholder destinations, and duplicate content.
- Preserve prayer calculations, settings, Room schema/data, personal progress, privacy model, and all unrelated screens.

## Validation gates

- [x] Compose UI regression tests added for tab interaction and destination callbacks (execution pending CI).
- [ ] `compileDebugKotlin`, `testDebugUnitTest`, `lintDebug`, and `assembleDebug` pass on this exact branch head.
- [ ] Pixel 8a: tap Community entry and verify the Community screen opens.
- [ ] Pixel 8a: tap Për ty, Kurani, Hadithet and Sfida; verify each reaches the intended screen and Back returns correctly.
- [ ] Pixel 8a: WhatsApp opens the verified invite; unavailable WhatsApp uses browser fallback.
- [ ] Pixel 8a: the five upcoming social channels remain visibly disabled and do not react to taps.
- [ ] Capture test evidence and update the implementation report.

## Governance

- No changes to `main`; this work is isolated on the phase branch.
- No PR merge is included in this phase.
- No Firebase/backend changes, analytics, telemetry, account requirement, cloud sync, Room migration, signing-secret changes, or production deployment.
- No new social channel is activated without a verified official URL.
- Do not claim Pixel 8a validation until the physical-device test is actually performed.


## Implementation committed

- `MoreScreen.kt`: the Community menu item now invokes `onNavigateToCommunity()` instead of opening the social-channel bottom sheet locally.
- `MainActivity.kt`: registers `CommunityHomeRoute` and supplies callbacks to the existing Quran and Hadith destinations and the existing Dhikr destination for the challenge section.
- `CommunityHomeScreen.kt`: adds interactive tabs for Për ty, Kurani, Hadithet and Sfida. Quran, Hadith and Sfida tabs expose explicit actions to their existing app destinations.
- `CommunityHomeScreenTest.kt`: covers all four tab taps and the three destination callbacks.
- WhatsApp remains the only active social channel; the five other channels remain “Së shpejti”.

**Important limitation:** the current repository does not yet contain a dedicated community challenge-list screen. The Sfida tab currently routes to the existing Dhikr screen rather than pretending a dedicated challenge backend/screen exists. A dedicated challenge experience requires a separate product/content implementation.

## Validation results (2026-12-12)

### Automated
- compileDebugKotlin: BUILD SUCCESSFUL
- testDebugUnitTest: BUILD SUCCESSFUL (CommunityHomeScreenTest included)
- lintDebug: BUILD SUCCESSFUL
- assembleDebug: BUILD SUCCESSFUL

### Physical Pixel 8a (Android 17, API 37)
- TEST 01 Community entry: PASS (Komuniteti opens Community screen)
- TEST 02 Për ty: PASS (WhatsApp button present, "Së shpejti" for 5 channels)
- TEST 03 Kurani: PASS (Quran screen opens, Back returns to Community)
- TEST 04 Hadithet: PASS (Hadith screen opens, Back returns)
- TEST 05 Sfida: PASS (Dhikr screen opens, Back returns)
- TEST 06 Social channels: PASS (WhatsApp opens AcceptInviteLinkActivityDeepLink; 5 disabled)
- TEST 07 Stability: PASS (no FATAL/AndroidRuntime exception)
- WhatsApp intent verified opening WhatsApp deep link.

### Changes in this phase
- CommunityHomeScreen: replaced uriHandler.openUri with Android ACTION_VIEW intent (WhatsApp-first + browser fallback).
- TakvimiScreen: "Diskuto me komunitetin" now navigates to CommunityHomeRoute instead of bottom sheet.
- MainActivity: pass onNavigateToCommunity to TakvimiScreen.
- CommunityHomeScreenTest: added Robolectric runner annotations.

Commit: 1960c1c
