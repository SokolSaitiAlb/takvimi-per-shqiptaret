# Facebook Fanpage Activation Report

**Project:** Takvimi për Shqiptarët  
**Date:** 2026-12-29  
**Branch:** feat/community-facebook-fanpage  
**Base:** main  
**Status:** Implemented on feature branch; build, CI and Pixel 8a verification pending.

## User-provided official destination

- Platform: Facebook Fanpage
- Label in app: Faqja jonë në Facebook
- Description: Lajme dhe njoftime
- URL: https://www.facebook.com/profile.php?id=61597982642594
- Activation: Enabled
- UI status: Aktiv

The URL is the exact URL supplied by the project owner. Automated access to Facebook's page content was unavailable, so the app does not claim independent ownership verification beyond the owner's supplied official link.

## Channel activation matrix

| Channel | Status | URL |
|---|---|---|
| WhatsApp | Aktiv | Existing verified invite retained |
| Facebook Group | Së shpejti | null |
| Facebook Fanpage | Aktiv | https://www.facebook.com/profile.php?id=61597982642594 |
| Instagram | Së shpejti | null |
| TikTok | Së shpejti | null |
| YouTube | Së shpejti | null |

## Implementation

- Updated the shared `defaultCommunityChannels()` configuration.
- Activated the Facebook Fanpage using the supplied URL.
- Kept Facebook Group, Instagram, TikTok and YouTube disabled with null URLs.
- Updated the full Community screen to render the shared six-channel configuration instead of a separate hard-coded list.
- Kept the WhatsApp join button and existing invite URL.
- Reused a generic ACTION_VIEW browser/app-link handler so Facebook URLs are not incorrectly forced into the WhatsApp package.
- Exposed channel rows with stable Compose test tags.
- Added unit and Compose tests for activation and disabled-channel behavior.

## Validation

- Source changes committed on the feature branch.
- Gradle build: NOT RUN in this GitHub-only editing environment.
- Unit tests: NOT RUN.
- Compose tests: NOT RUN.
- Pixel 8a physical verification: PENDING.
- Facebook app/browser deep-link behavior: PENDING device verification.

## Safety

- No changes to main.
- No merge or release created.
- No other social channels activated.
- No WhatsApp invite URL changed.
- No prayer, Quran, Dhikr or other protected feature modified.

## Required next verification

1. Run `:app:compileDebugKotlin`.
2. Run `:app:testDebugUnitTest`.
3. Run `:app:lintDebug` if configured.
4. Run `:app:assembleDebug`.
5. Install the debug APK on Pixel 8a.
6. Open Të Tjera → Komuniteti and verify the Facebook Fanpage row opens the supplied page.
7. Verify WhatsApp still opens its invite.
8. Verify Facebook Group, Instagram, TikTok and YouTube remain disabled.
9. Capture screenshots and attach test evidence.
