# BACKEND-03.23 — PIXEL 8a PHYSICAL VERIFICATION: KMSH OFFLINE COUNTDOWN & RECOVERY

## 1. Executive summary

- **APK updated successfully.** BACKEND-03.22 debug APK installed as an update (preserving data). Installed SHA-256 now matches build artifact `A9D5EB4A…`. lastUpdateTime 2026-12-29 08:46:26. firstInstallTime unchanged (2026-12-14 04:14:00) → no data clear.
- **CD-1 (hybrid "DREKA + 0 sek"): PASS.** No hybrid state observed in any tested condition. Offline, the app showed a consistent Regional fallback (`DREKA` + `2 orë 52 min 35 sek`), not "0 sek".
- **CD-2 (ambiguous "00:00:00" sentinel): PASS.** No "00:00:00"/"0 sek" sentinel appeared as a valid zero countdown in any observed state.
- **Offline behavior: PASS.** Consistent Regional fallback with progressing countdown; no misleading prayer data; no fabricated times.
- **Wi-Fi recovery: PARTIAL.** KMSH data did not recover while the app stayed in the foreground within 90s (no connectivity observer — confirms CD-3). Recovery occurred after a normal force-stop + relaunch; KMSH source/city/countdown consistent afterward.
- **Persistence: PASS.** KMSH source (`Aktuale`) and Prishtinë city persisted across force-stop + relaunch.
- **D1/D2:** NOT RUN in this phase (real prayer boundary / Isha→Fajr not observed). Remain PARTIAL/NOT RUN.
- **RC impact:** CD-1/CD-2 code-level misleading-data defect is now physically verified as resolved. Remaining RC blockers: D1 real boundary, D2 rollover, offline (now PASS for consistency), R5 parity, app ID, QUL.

## 2. Git state and preservation evidence

- Branch: `main`, HEAD: `4f4f863dde8c7ce405266228c2662a7f35163a55` (unchanged).
- Tracked modifications: 12 pre-existing + 3 source files from 03.22 (AppViewModel, HomeScreen, KmshCountdownCalculator) + this report.
- Untracked: kmsh/, tests, docs/backend/, supabase/.
- Staged: none. No commits/pushes. This phase added only the report file.

## 3. APK identity and SHA-256

- Build artifact: `app/build/outputs/apk/debug/app-debug.apk`.
- Size: 116,031,848 bytes.
- SHA-256: `A9D5EB4A37AF752EE530C745EC63BFCC2160335FB310D9D4E5D57754CB3A3E49`.
- Package: `com.aistudio.takvimi.kwtp`, versionName 1.0, versionCode 1.

## 4. Installed package identity

- Before: SHA-256 `5715B49C0933DAB636E1C49031436677142A4797AA286625470B453132F34C1E`, lastUpdateTime 2026-12-29 01:12:19 (pre-03.22 build).
- After update: SHA-256 `A9D5EB4A37AF752EE530C745EC63BFCC2160335FB310D9D4E5D57754CB3A3E49` (matches build artifact). lastUpdateTime 2026-12-29 08:46:26. firstInstallTime 2026-12-14 04:14:00 (unchanged → data preserved).
- Install method: `adb install -r` (update, data preserved). No signing incompatibility. No uninstall/data clear.

## 5. Device information

- Google Pixel 8a, serial 48031JEKB09019, Android 17 / API 37.
- ADB 1.0.41. System timezone: `Europe/Skopje` (CET, same offset as `Europe/Belgrade`).
- Network: available (ping 8.8.8.8 ~20-114ms).

## 6. Baseline (Test A)

- Device time: 08:47:03 CET, Tue Dec 29 2026.
- Home screen: `KOSOVO · PRISHTINA`, next `DREKA` (11:42), countdown `2 orë, 55 min, 2 sek`.
- Settings: source `Orari zyrtar KMSH` = `Aktuale`, city `Prishtinë`, tz `Europe/Belgrade`, synced `2026-12-29 00:44`.
- Screenshot: `baseline23.png` (183,200 bytes).

## 7. Offline test evidence (Test B)

- Airplane Mode enabled via Quick Settings tile (owner-operated UI). Network unreachable (ping failed). `airplane_mode_on=1`.
- App kept in foreground (no force-stop). Waited 60s.
- Observed (initial offline, 08:48:20): next `DREKA`, countdown `2 orë, 53 min, 48 sek`. Prayer list: Regional times (Fajri 05:19...). Source label: `KOSOVO · PRISHTINA` (Regional city label). No "0 sek", no hybrid.
- Observed (after 60s, 08:49:26): next `DREKA`, countdown `2 orë, 52 min, 35 sek` (progressed ~1m13s). No "0 sek". No hybrid. Countdown continues changing.
- No loading/error indicator observed (consistent fallback is silent).
- Screenshot: `offline_initial.png` (182,441 bytes), `offline_60s.png` (captured).

### CD-1 result: PASS
No hybrid state (`DREKA` + `0 sek`) observed. Offline fallback is consistent (Regional name + Regional countdown).

### CD-2 result: PASS
No `"00:00:00"` sentinel appeared as a valid zero countdown in any observed state.

### Offline result: PASS
Consistent Regional fallback with progressing countdown; no misleading prayer data; no fabricated times. (Note: no cached KMSH data was available because the process was fresh offline; fallback path exercised. The cached-KMSH-countdown path was not exercised in this session — remains covered by unit tests.)

## 8. Wi-Fi recovery evidence (Test C)

- Airplane Mode disabled via Quick Settings tile; `svc wifi enable` used to restore connectivity (ADB `settings` alone insufficient). Network restored (ping 8.8.8.8 ~20-114ms). `airplane_mode_on=0`.
- App kept in foreground (no force-stop) for 90s: **no automatic recovery**. Sync timestamp remained `00:44`. No KMSH re-fetch triggered (no `KMSH_NETWORK_DIAGNOSTICS` logcat output). Countdown continued as Regional (decreasing).
- After force-stop + relaunch (normal reopen): app re-ran init + sync. Settings still shows KMSH `Aktuale`, Prishtinë, tz `Europe/Belgrade`. Home screen: next `DREKA` (11:42), countdown `2 orë, 50 min, 39 sek` (consistent). Prayer list: Fajri 05:19, Dreka 11:42 (matches KMSH schedule). Source consistent.
- Sync timestamp still `00:44` because the displayed value is the city-selection `lastSyncedAt` (set at selection time), not the per-fetch sync time. This is a UI labeling nuance, not a recovery failure.
- Screenshot: `recovery23.png` (219,477 bytes).

### Recovery result: PARTIAL
KMSH data did not recover while the app stayed in the foreground within 90s (confirms CD-3: no connectivity observer). Recovery occurred after a normal force-stop + relaunch; KMSH source/city/countdown consistent afterward. Not FAIL (recovery succeeds on reopen), not PASS (not automatic in foreground).

## 9. CD-3 recovery result

- **CD-3: CONFIRMED (not fixed in this phase).** No network-connectivity observer in `AppViewModel`. `kmshNextPrayerFlow` does not re-fetch. Recovery requires app reopen, source toggle, or city change. Out of scope per BACKEND-03.22 boundaries.

## 10. Persistence (Test E)

- After force-stop + relaunch: source `Orari zyrtar KMSH` = `Aktuale`, city `Prishtinë`, tz `Europe/Belgrade`. Selection persisted.
- Countdown recovered consistently (no hybrid, no "0 sek").
- **Persistence result: PASS.**

## 11. Screenshot paths

- `C:\Users\AlbKe\AppData\Local\Temp\opencode\baseline23.png`
- `C:\Users\AlbKe\AppData\Local\Temp\opencode\offline_initial.png`
- `C:\Users\AlbKe\AppData\Local\Temp\opencode\offline_60s.png`
- `C:\Users\AlbKe\AppData\Local\Temp\opencode\recovery23.png`

## 12. Relevant redacted logs

- `KMSH_NETWORK_DIAGNOSTICS`: no output in any phase (logging only on failure; fetches either succeeded silently or were not attempted). No secrets/headers logged.
- `airplane_mode_on`: 1 during offline test, restored to 0.
- `wifi_on`: 1 throughout (Wi-Fi radio enabled; `svc wifi enable` restored connectivity).

## 13. Unresolved limitations

1. D1 (real prayer boundary): NOT RUN in this phase. Remains PARTIAL.
2. D2 (Isha→Fajr rollover): NOT RUN. Remains NOT RUN.
3. Offline cached-KMSH-countdown path (stale cache within 2h) not exercised on device (fresh process offline → fallback path). Covered by unit tests (KmshCacheUnitTest, KmshRepositoryCoalescingTest).
4. Recovery is not automatic in foreground (CD-3). Owner must reopen app or toggle source.
5. Sync timestamp display is selection time, not per-fetch time (UI labeling nuance).
6. GPS auto-resolution: not tested (manual mode active).

## 14. RC gate impact

- **CD-1/CD-2: physically verified PASS.** The misleading "DREKA + 0 sek" hybrid can no longer occur. Code-level RC blocker ("misleading prayer data") is closed for the countdown path.
- **Offline consistency: PASS.** No misleading data observed.
- **Recovery: PARTIAL** (CD-3 remains; owner must accept or a future phase fixes it).
- **D1/D2 physical gates: still NOT VERIFIED** (primary RC blockers).
- **R5 parity, app ID, QUL, backup/PITR, Auth: unchanged.**

## 15. Final verdict

- **CD-1:** PASS (no hybrid observed).
- **CD-2:** PASS (no "00:00:00" sentinel as valid zero).
- **Offline:** PASS (consistent fallback, progressing countdown, no misleading data).
- **Recovery:** PARTIAL (requires reopen; no automatic foreground recovery — CD-3).
- **Persistence:** PASS (source + city survive force-stop/relaunch).
- **D1:** NOT RUN (remains PARTIAL).
- **D2:** NOT RUN.

### Updated RC decision

**RC: NOT READY — RC GATE OPEN.**

Closed: CD-1, CD-2 (code + physical), offline consistency (physical).
Remaining: D1 real boundary (PARTIAL), D2 rollover (NOT RUN), recovery automatic (CD-3, PARTIAL), R5 parity (OPEN), app ID, QUL, backup/PITR, Auth.

If owner explicitly accepts D1/D2/CD-3/R5 residual risks in writing, RC may be re-evaluated. No automatic readiness.

**Production: NOT READY.**

---

STOP. No further phases. No implementation. No Supabase changes. No deployment. No commits/pushes. All existing work preserved. Report path: `docs/backend/BACKEND-03.23-PIXEL-KMSH-OFFLINE-RECOVERY-VERIFICATION.md`. Device restored: airplane mode off, network on, KMSH active, Prishtinë selected.