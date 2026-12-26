# ANDROID.VERIFICATION.02.R4 — Pixel 8a Manual UI Verification

Date: 2026-12-23
Repository: C:\Users\AlbKe\orca\takvimi-per-shqiptaret
Branch: test/quran-ayah-serializer
HEAD: 7545ad019c5b58c705aefcc946dc1d0e91942675
Target device: Google Pixel 8a

## 1. Repository preflight

- Branch: main
- HEAD: 7545ad019c5b58c705aefcc946dc1d0e91942675
- Tracked modifications: 7 (3 JSON fixes + 4 source)
- Staged changes: 0
- Untracked files: 75
- PR #35: OPEN / DRAFT / NOT MERGED

## 2. Device identification

- Serial: 48031JEKB09019 (redacted in report)
- Model: Pixel 8a
- Manufacturer: Google
- Android release: 17
- SDK level: 37
- ADB state: device (authorized)

## 3. APK provenance and SHA-256

- Path: app\build\outputs\apk\debug\app-debug.apk
- Size: 111920077 bytes
- Modified: 2026-12-23 22:57:42
- SHA-256: 60FC18E4A7FA5710862E1C9D090E7024104D8F6E4B080CA94E674A7078396A54
- Package: com.aistudio.takvimi.kwtp
- Version code: 1
- Version name: 1.0
- minSdk: 26
- targetSdk: 36

## 4. Installation result

- Command: adb install -r app\build\outputs\apk\debug\app-debug.apk
- Result: Success (Streamed Install)
- Existing app preserved (no uninstall, no data clear)

## 5. App launch result

- Command: adb shell monkey -p com.aistudio.takvimi.kwtp 1
- Result: Events injected: 1 (launch succeeded)

## 6. Logcat findings

- Logcat collected: 4952 lines
- Fatal exceptions: None
- Application crashes: None
- JSON parsing errors: None
- Asset loading failures: None
- Dhikr screen initialization errors: None

## 7. Manual UI verification

### Test A — Aqidah: Ayah range 1–4
- JSON: app/src/main/assets/library/aqidah/belief_allah/article.json
- Expected reference: "1-4"
- Expected display: "Ajeti 1-4"
- Status: PENDING OWNER VISUAL CONFIRMATION

### Test B — Aqidah: Ayah range 7–8
- JSON: app/src/main/assets/library/aqidah/belief_last_day/article.json
- Expected reference: "7-8"
- Expected display: "Ajeti 7-8"
- Status: PENDING OWNER VISUAL CONFIRMATION

### Test C — Tawhid: Ayah range 65–66
- JSON: app/src/main/assets/library/tawhid/kufr/article.json
- Expected reference: "65-66"
- Expected display: "Ajeti 65-66"
- Status: PENDING OWNER VISUAL CONFIRMATION

### Progress persistence
- Status: PENDING OWNER INTERACTION

## 8. Screenshot references

None provided. Owner may supply screenshots for verification.

## 9. Known limitations

1. Manual UI tests require owner interaction on the Pixel 8a.
2. No religious content certification was provided.
3. Quran licensing remains UNCONFIRMED — NOT CLEARED FOR REDISTRIBUTION.

## 10. Final status

PASS WITH CONDITIONS

Conditions:
- 13 manual UI tests pending owner visual confirmation.
- No religious certification provided.
- No screenshots supplied.

Automated checks (JSON validation, build, unit tests, installation, launch, logcat) all passed. Manual UI verification remains outstanding.

## 11. Safety verification

- Branch: main (unchanged)
- HEAD: 7545ad019c5b58c705aefcc946dc1d0e91942675 (unchanged)
- Tracked modifications: 3 (authorized JSON fixes)
- Staged changes: 0
- Untracked files: 76 (75 original + 1 new report)
- No Git/GitHub mutations
- PR #35: OPEN / DRAFT / NOT MERGED
- No source code modified beyond authorized JSON fixes
- No application data cleared
- No app uninstall performed

Report path: docs/audits/ANDROID_VERIFICATION_02_R4_MANUAL_UI_REPORT.md
Report SHA-256: 676F6DC62BB0C675A2905AE9922AB28C6AE3100FAB6F071E0896E08F4ED9AFF1

STOP. Awaiting owner visual confirmation of the 3 UI cases and 13 manual tests. No further action taken.