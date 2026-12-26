# APP.VAL.01-E — Application Behavior Audit

Audit date: 2026-12-13
Repository: https://github.com/SokolSaitiAlb/takvimi-per-shqiptaret
Baseline main SHA: 793b1f0e915f3343add12b75a4f75b064a7d95fa

## Navigation and entry points

- Bottom navigation: Kreu, Takvimi, Kurani, Kibla, Të Tjera (5 tabs).
- MoreScreen (Të Tjera) with categories: Adhurimi, Dituria, Koha & Historiku, Komuniteti, Aplikacioni.
- Community entry: navigates to CommunityHomeRoute (full screen, not bottom sheet).
- About Us entry: opens AboutUsScreen overlay with BackHandler.
- Quran Learning entry (PR #35): Mëso Kuranin under Dituria (not yet merged to main at audit time? Actually merged via PR #36).

## Prayer times and methodology

- Prayer engine: CanonicalPrayerCalculator with regional profiles (Kosovo, North Macedonia, Serbia).
- Methodology: Muslim World League (MWL) base, Fajr 18°, Isha 16.5°, Hanafi Asr.
- Prayer times displayed in OfficialPrayerTimesSection with Albanian names (Sabahu, Dreka, Ikindia, Akshami, Jacia).
- No modifications to prayer calculations in this audit.

## Quran and assets

- Quran reader with QUL-integrated content (Arabic text, translations, tafsir, word-by-word, audio).
- All QUL resources UNCONFIRMED for licensing (see QUL.LIC reports).
- Assets preserved per owner decision (Closed Testing).

## Qibla, Dhikr, Community

- Qibla: compass view with distance to Kaaba (PR #21).
- Dhikr: digital counter + sessions.
- Community: CommunityHomeScreen with 4 tabs (Për ty, Kurani, Hadithet, Sfida), WhatsApp active, 5 channels "Së shpejti".
- Place reporting, mosque discovery (OSM) — PR #24, #28.

## Permissions and privacy

- 9 permissions declared (see structure audit).
- Privacy policy: local-first, no analytics/telemetry, no cloud sync of worship data.
- Backup/restore: JSON backup/restore (PR #20).
- allowBackup=true in manifest.

## Crash-prone or incomplete flows

- No fatal crashes observed in prior Pixel 8a validations.
- Android Auto (PR #29): licensing BLOCKED, no DHU host available.
- Quran Learning content: DRAFT placeholders, requires religious review.
- Backup/restore scope: not full DB backup (some tables excluded).

## Findings

- F-BEH-01 (INFO): Navigation architecture uses Compose Navigation with type-safe routes. Status: VERIFIED.
- F-BEH-02 (INFO): Prayer times use regional profiles with Kosovo defaults. Status: VERIFIED.
- F-BEH-03 (MEDIUM): Quran content licensing unconfirmed (release blocker). Status: OPEN (QUL.LIC phases).
- F-BEH-04 (LOW): Backup scope not full database. Status: VERIFIED (documented).
- F-BEH-05 (INFO): Community navigation restored and validated on Pixel 8a (PR #36). Status: VERIFIED.

## Conclusion
Application behavior is coherent and functional. No crash-prone flows identified beyond known licensing and content-review gaps. No changes made.
No code or configuration modified.
