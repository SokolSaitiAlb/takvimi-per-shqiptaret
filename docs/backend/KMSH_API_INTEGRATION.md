# KMSH Prayer Times API Integration

**Project:** Takvimi për Shqiptarët
**Supabase project:** `wlqfyzhmrgccaqxzxqqo` (eu-west-1)
**Edge Function:** `kmsh-prayer-times` (ACTIVE, verify_jwt=true)
**Status:** Backend implemented & deployed; client integration partial (month grid + today list source-aware; countdown/widgets remain regional).

---

## 1. Authorization provenance
- KMSH (Komuniteti Mysliman i Shqipërisë) granted API access via email, providing an API key and official PDF documentation.
- The API key is stored exclusively as Supabase Edge Function Secret `KMSH_API_KEY` (server-side). It is never in client code, Git, or docs.
- This integration is a separately authorized workstream and does not complete BACKEND-02.

## 2. Supported geographic coverage
Verified via live calls to `/cities` (authoritative field: `cityList`):

| Country | Code | Timezone | Cities (count) | Verified |
|---|---|---|---|---|
| Albania | `al` | Europe/Tirane | 20 | Yes (live) |
| Kosovo | `xk` | Europe/Belgrade | 15 | Yes (live) |
| North Macedonia | `mk` | Europe/Skopje | 35 | Yes (live) |

Total supported cities: 70. GPS auto-selection covers a subset with bundled approximate coordinates; others require manual selection.

## 3. Official API endpoints (via Edge Function proxy)
Base upstream (fixed server-side): `https://admin.kmsh.al/api/namaz`

| Action | Upstream path | Params |
|---|---|---|
| cities | `/cities` | `country` (optional) |
| today | `/today` | `country`, `city` |
| times | `/times` | `country`, `city`, `date=YYYY-MM-DD` |
| monthly | `/monthly` | `country`, `city`, `month=YYYY-MM` |
| yearly | `/yearly` | `country`, `city`, `year=YYYY` |
| today-all | `/today-all` | (none) |

Auth header (server-side only): `x-api-key: <KMSH_API_KEY>`.

## 4. Authentication design
- Client → Edge Function: Supabase anon JWT (`apikey` + `Authorization: Bearer`).
- Edge Function → KMSH: `x-api-key` from `Deno.env.get("KMSH_API_KEY")`.
- `verify_jwt=true` enabled. No arbitrary upstream URL forwarding (fixed base URL).
- Input validation: country, city, date, month, year, action.

## 5. Request/response contract
Edge Function returns upstream JSON (validated). Key shapes:
- `today`: `{ city, country, date, timezone, times: { fajr, sunrise, dhuhr, asr, maghrib, isha }, ... }` — times already `HH:mm`.
- `times`: `{ country, city, date, day: { prayerDate, fajr, sunrise, ... } }` — time fields are `1970-01-01T05:26:00Z` time-of-day strings; client extracts `HH:mm` (first 5 chars after `T`). Never converted as UTC instants.
- `monthly`: `{ country, city, month, count, days: [...] }` — `prayerDate` first 10 chars = date.
- `cities`: `{ count, cities: [...], cityList: [...] }` — **authoritative field is `cityList`**.

Android model: `KmshPrayerTimes` (date, countryCode, cityKey, cityName, timezone, fajr, sunrise, dhuhr, asr, maghrib, isha, syncedAt). No Imsak invented. No regional angles/Hanafi/Temkin applied.

## 6. Caching behavior
- `/today-all` is the preferred daily synchronization endpoint (one request for all 70 cities). Client method `syncTodayAll()` available.
- In-memory cache in `KmshPrayerRepository` keyed by city key; last valid times preserved on failed refresh.
- Monthly grid fetches per month from API and caches in-memory.
- No persistent Room table added (no migration). City/source selection persisted via DataStore.

## 7. Offline fallback
- KMSH requires network; on failure, cached in-memory times retained; month grid shows empty if no cache.
- Regional calculation remains the default source and is untouched; switching back restores regional behavior.
- KMSH never silently falls back to regional; source stays visible.

## 8. Error handling
- GPS permission denied / disabled: retain last city; manual selection allowed.
- Empty city list / no nearby city: transparent fallback, manual selection.
- API errors (401/404/429/500/timeout/malformed): preserve cached data; surface error.
- 429: Retry-After preserved.
- Date rollover / DST: handled via timezone string; monthly fetch uses city timezone.

## 9. Security model
- `KMSH_API_KEY` only in Supabase Edge Function Secrets; never in APK/IPA/BuildConfig/source/Git/logs/docs.
- Client uses publishable anon JWT only.
- No arbitrary URL forwarding; fixed upstream base.
- `verify_jwt=true`.
- No secret value disclosed in any artifact.

## 10. Test results
- `:app:compileDebugKotlin` — BUILD SUCCESSFUL.
- `KmshParsingUnitTest` — BUILD SUCCESSFUL (source default + monthly time parsing).
- Live API verification: cities (al/xk/mk), today, times, monthly all succeeded.
- Edge Function deployed and responding (verify_jwt=true).

## 11. Deployment status
- Function `kmsh-prayer-times` deployed to project `wlqfyzhmrgccaqxzxqqo` (production), version 1, ACTIVE.
- Secret `KMSH_API_KEY` configured (presence verified by name only).

## 12. Known limitations
- Countdown/next-prayer/adhan scheduling/widgets remain regional-only (protected components untouched).
- GPS auto-selection covers only cities with bundled coordinates; others manual.
- No persistent on-disk cache for KMSH times (in-memory only).
- No mocked upstream unit tests for the Edge Function.
- Full onboarding source step is via Settings; transparency declaration present in onboarding PrivacyPage.
- Official PDF documentation was not available as a local file; API contract derived from task spec + live verification.