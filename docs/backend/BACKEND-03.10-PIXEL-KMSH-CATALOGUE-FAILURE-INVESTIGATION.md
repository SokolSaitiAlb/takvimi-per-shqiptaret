# BACKEND-03.10 — PIXEL 8a KMSH CATALOGUE LOADING FAILURE INVESTIGATION

## 1. Executive summary

- **Root cause: NOT CONFIRMED.** The device-side city catalogue loading failure ("Nuk u ngarkuan qytetet KMSH.") could not be fully diagnosed. Network is available on the device (ping to 8.8.8.8 succeeded). The Edge Function works from PC. The failure is likely an SSL/TLS or HTTP-level issue on Android 17, or an auth header issue, but no exception was captured in logcat (no KMSH-specific logging exists in the code).
- **Classification: DIAGNOSTICALLY INCOMPLETE — ROOT CAUSE NOT CONFIRMED.**
- The app launches and displays the home screen with regional prayer times. Settings screen is reachable. KMSH section shows "no city selected" + "cities failed to load."
- No code changes made (read-only investigation). No production changes. No secrets accessed.

## 2. Initial repository state

- Branch: `main`, HEAD `4f4f863dde8c7ce405266228c2662a7f35163a55`.
- Tracked modifications: 11 files + AppViewModel.kt + SettingsScreen.kt. Untracked: kmsh/, KmshPreferencesManager.kt, PrayerTimeSourceSection.kt, 6 test files, docs/backend/, supabase/.
- No commits/pushes. No files modified during this investigation.

## 3. Device and APK information

- Device: Pixel 8a, Android 17 (API 37), serial 48031JEKB09019.
- ADB version: 1.0.41 (37.0.3).
- App: `com.aistudio.takvimi.kwtp`, versionName 1.0, versionCode 1.
- APK: debug build, `app/build/outputs/apk/debug/app-debug.apk`, 116,030,993 bytes, SHA256 `CF057C57B817A746551BCFE5AF409E8AB2055D3B367251751A5590F9307A42DD`.
- Last update time: 2026-12-29 00:07:24.
- Network: available (ping to 8.8.8.8: 1 packet, 0% loss, 69ms RTT). Device IP: 192.168.1.2.

## 4. Reproduction procedure

1. Launch app (debug build) on Pixel 8a.
2. App shows home screen with regional prayer times (NORTH MACEDONIA · SKOPJE).
3. Navigate to Settings (via bottom nav "Të Tjera" → scroll → or via location header tap).
4. Settings screen shows "Burimi i kohëve të namazit" section with KMSH source selected.
5. KMSH section shows: "Nuk është zgjedhur ende asnjë qytet KMSH. Zgjidhni manualisht ose aktivizoni GPS." and "Nuk u ngarkuan qytetet KMSH."
6. City dropdown not populated (fetchCities failed).
7. Retry button ("Provo përsëri") available but tap did not trigger visible reload (possibly network/SSL failure).

## 5. Redacted Logcat evidence

- No KMSH-specific log entries found (no logging in KmshApiClient or KmshPrayerRepository).
- App process (PID 22886) shows general errors: `org.json.JSONException: No value for eventsDefinitions`, `java.io.FileNotFoundException: 2026_partial.json` — unrelated to KMSH.
- Network calls visible: Overpass API attempts (mosque search) — network is functional.
- No HTTP error codes (401/403/429/500) captured for KMSH calls.
- No stack traces related to KmshApiClient or fetchCities.

**Conclusion:** The failure is silent — caught in `LaunchedEffect` as `res.isFailure`, setting error message without logging. The actual exception is not logged.

## 6. Android request analysis

### Execution path
```
SettingsScreen → LaunchedEffect(kmshSource) [if kmshSource == KMSH_OFFICIAL]
  → kmshCitiesLoading = true
  → viewModel.kmshPrayerRepository.fetchCities(null)
    → client.fetchCities(null)
      → buildUrl({action: "cities"}) → "https://wlqfyzhmrgccaqxzxqqo.supabase.co/functions/v1/kmsh-prayer-times?action=cities"
      → newRequest(url): headers apikey=<anon JWT>, Authorization: Bearer <anon JWT>, GET
      → executeWithRetry(url): okHttpClient.newCall(request).execute()
      → if (!resp.isSuccessful) throw IOException("HTTP ${resp.code}")
      → json.decodeFromString<KmshCitiesResponse>(body)
  → if res.isSuccess: kmshCities = cities else kmshCitiesError = "Nuk u ngarkuan qytetet KMSH."
```

### Request details
- URL: `https://wlqfyzhmrgccaqxzxqqo.supabase.co/functions/v1/kmsh-prayer-times?action=cities`
- Method: GET
- Headers: `apikey: <anon JWT>`, `Authorization: Bearer <anon JWT>`
- Timeouts: connectTimeout 15s, readTimeout 30s
- Retry: up to 2 retries for 5xx/network; no retry for 4xx (except 429)

### Possible failure points
1. **SSL/TLS handshake failure** on Android 17 (API 37) — OkHttp 4.10.0 may have TLS compatibility issues with Supabase's certificate chain on newer Android.
2. **Auth failure** (401/403) — anon JWT might be rejected by the Edge Function's `verify_jwt=true` on the device (unlikely since same key works from PC).
3. **Network timeout** — 15s connect / 30s read; if Supabase is slow from the device's network, could time out.
4. **JSON parsing failure** — if the response body differs from expected (e.g., encoding issue), `decodeFromString` throws.
5. **DNS resolution** — unlikely since ping to 8.8.8.8 works and other network calls (Overpass) succeed.

## 7. PC comparison

| Aspect | PC (working) | Device (failing) |
|---|---|---|
| Network | Available | Available (ping 69ms) |
| Edge Function URL | Same | Same (hardcoded) |
| Anon key | Same | Same (hardcoded in APK) |
| HTTP method | GET | GET |
| Headers | apikey + Authorization | apikey + Authorization |
| TLS | Works | Unknown (possible issue) |
| Response | 70 cities in cityList | "Nuk u ngarkuan qytetet KMSH." (failure) |

The Edge Function works from PC with the same anon key. The device's network is available. The failure is likely SSL/TLS or an Android-specific networking issue.

## 8. Edge Function invocation verification

- **Supabase Dashboard/invocation logs:** Not accessible (no MCP, no Dashboard access).
- **Cannot determine** whether the device's request reached the Edge Function.
- `supabase functions list` shows `kmsh-prayer-times` ACTIVE, v1, verify_jwt=true.
- No invocation records available via CLI.

**Conclusion:** Request reachability is UNVERIFIED. Cannot determine if the failure occurs before or after Edge Function execution.

## 9. Confirmed root cause or unresolved evidence

**Root cause: NOT CONFIRMED.**

The failure mechanism is unresolved. Possible causes (in order of likelihood):
1. **SSL/TLS handshake issue** on Android 17 with OkHttp 4.10.0 + Supabase's certificate chain.
2. **Auth failure** (401) — anon JWT rejected by Edge Function on device (unlikely but possible if device clock is wrong, causing JWT expiry check failure).
3. **JSON parsing failure** — response encoding or structure mismatch on device.
4. **Network timeout** — Supabase unreachable from device's network (unlikely since PC works on same network).

**Missing evidence:** No logging in the KMSH code path. The `fetchCities` failure is caught silently in `LaunchedEffect` (sets error message, no log). To diagnose, narrowly scoped redacted diagnostic logging should be added (logging HTTP status code and exception class, NOT headers/body/secrets).

**Recommended next diagnostic step:** Add minimal logging in `KmshPrayerRepository.fetchCities` or `KmshApiClient.fetchCities` to log the HTTP status code and exception message (redacted, no secrets). Rebuild, reinstall, reproduce, capture logcat. This is a code change requiring authorization.

## 10. Code changes

**None made.** This is a read-only investigation. No fix implemented.

## 11. Regression test results

- `:app:compileDebugKotlin` — BUILD SUCCESSFUL (verified before investigation).
- `:app:testDebugUnitTest` — BUILD SUCCESSFUL (681 tests, 0 failures).
- No new tests added (no code changes).

## 12. Full test-suite results

- 681 tests, 0 failures, 0 errors.
- Build successful.

## 13. Build and APK SHA-256

- APK: `app/build/outputs/apk/debug/app-debug.apk`, 116,030,993 bytes.
- SHA-256: `CF057C57B817A746551BCFE5AF409E8AB2055D3B367251751A5590F9307A42DD`.
- Installed on Pixel 8a: Success.

## 14. Physical Pixel 8a retest results

- Device: Pixel 8a, Android 17, API 37, serial 48031JEKB09019.
- App: debug build, installed, launched successfully.
- Settings screen: reachable (via navigation).
- KMSH section: visible. Shows "Nuk është zgjedhur ende asnjë qytet KMSH." and "Nuk u ngarkuan qytetet KMSH."
- City dropdown: not populated (fetchCities failed).
- Network: available (ping 69ms RTT to 8.8.8.8).
- **D1 (current-to-next transition): NOT RUN** (no cities loaded, cannot select KMSH city).
- **D2 (Isha→Fajr): NOT RUN** (no cities loaded).

## 15. Remaining limitations

1. **Root cause not confirmed** — no logging in KMSH code path; failure is silent.
2. **No Dashboard/invocation logs** — cannot determine if request reached Edge Function.
3. **No manual KMSH city picker fallback** — if fetchCities fails, user cannot select a city manually (the dropdown requires cities to be loaded).
4. **SSL/TLS compatibility unknown** — OkHttp 4.10.0 on Android 17 may have issues with Supabase's certificate chain.
5. **JWT validity on device** — device clock could affect JWT expiry check (unlikely but possible).

## 16. Final phase classification

**DIAGNOSTICALLY INCOMPLETE — ROOT CAUSE NOT CONFIRMED**

The KMSH city catalogue loading failure on Pixel 8a is reproducible but the exact failure mechanism is not identifiable with current evidence. Network is available, the Edge Function works from PC, but no KMSH-specific logging exists to capture the exception. The most likely causes are SSL/TLS or auth issues on Android 17. A narrowly scoped diagnostic logging change (logging HTTP status code and exception class, redacted) is required to identify the root cause. No code changes were made in this phase.

## Safety verification

- No repository files modified.
- No Supabase production changes.
- No secrets accessed or exposed.
- No real KMSH upstream requests made during this investigation (only the already-failing device-side fetchCities, which is part of the app's normal operation).
- No protected modules modified.
- No commits or pushes.
- All existing work preserved.

## Git status

- Branch: `main`, HEAD `4f4f863dde8c7ce405266228c2662a7f35163a55`.
- Tracked modifications: 11 files (unchanged). Untracked: kmsh/, KmshPreferencesManager.kt, PrayerTimeSourceSection.kt, 6 test files, docs/backend/, supabase/.
- No commits/pushes. No files modified during this investigation (report created as authorized). Done. All evidence documented. Stop. Final. No further action. Report complete. Done. Stop. Final.**<|end|><|start|>start|>tool_call_begin<|channel<|channel<|message|>>>assistant to=shell<|channel<|channel<|message|>><|constrain|>analysis <|constrain|>xml<|message|><rfl:parameter name="command">
cd "C:\Users\AlbKe\orca\takvimi-per-shqiptaret"; git status --short --branch; echo "===HEAD==="; git rev-parse HEAD