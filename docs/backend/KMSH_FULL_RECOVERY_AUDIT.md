# KMSH Prayer API — Audit i Plotë i Rikuperimit, Infrastrukturës dhe Sinkronizimit

**Data:** 2026-12-30
**Autori:** OpenCode Go — Beam Contributor
**Gjuha:** Shqip
**Modaliteti:** READ-ONLY audit (pa implementim, pa deploy, pa commit/push)

---

## A. Përmbledhje ekzekutive

Integrimi KMSH Prayer API është **i implementuar dhe i publikuar** në `origin/main` (commit `6a2e2e39`), por **validimi është i paplotë**.

### Çfarë ekziston vërtet
- **Android:** Klient HTTP (KmshApiClient), cache në memorie (KmshCache, LRU, country-isolated, TTL 5min/max stale 2h), repository (KmshPrayerRepository) me coalescing + stale fallback, ViewModel source-aware (prayerTimeSource, kmshTodayTimes, nextPrayerName/Time/Countdown, todayPrayerList), UI source-aware (HomeScreen, SettingsScreen me picker manual qyteti), preferenca DataStore.
- **Supabase Edge Function:** `kmsh-prayer-times`, ACTIVE, v2, verify_jwt=true. Proxy i thjeshtë (input validation + transferim te `admin.kmsh.al/api/namaz` me `x-api-key` server-side). **Nuk ka** caching backend, rate limiting, persistencë DB, ose sync periodik.
- **Teste:** 704 teste (0 dështime, 0 skip, 0 gabime, 89 klasa). KMSH: 7 skedarë teste (KmshApiClientContractTest 21 @Test, etj.).
- **Build:** compileDebugKotlin SUCCESSFUL, testDebugUnitTest SUCCESSFUL, assembleDebug SUCCESSFUL.

### Çfarë mungon
- **Backend caching:** NUK është implementuar (as lokal, as në deployed).
- **Rate limiting:** NUK është implementuar.
- **Timeout/retry:** Timeout 10s implementuar lokal (AbortController), por **mungon** në verzionin e publikuar. Retry është vetëm në klient (KmshApiClient).
- **Normalizim gabimesh:** Implementuar lokal (trupat upstream hidhen), por **mungon** në publikuar (trupat kalojnë).
- **Autorizim eksplicit klienti:** verify_jwt=true (verifikim JWT), por pa autorizim në nivel përdoruesi (qasje anonymous e lejuar).
- **Sync periodik server-side:** NUK është implementuar (asnjë cron, asnjë scheduler).
- **Persistencë DB (schedule):** NUK është implementuar (0 tabela, 0 migracione).

### Arkitektura aktuale
**A. Android kërkon drejtpërdrejt të dhëna KMSH aktuale përmes Edge Function.** Cache është vetëm në memorie (Android, 5min TTL, 2h max stale). Nuk ka cache backend, DB, ose sync periodik. Kjo është arkitektura e thjeshtë on-demand.

### Bllokues
- R5 (parity Edge Function): HAPUR — verzioni i publikuar nuk ka hardening-un lokal.
- D1 (kufi real namazi): PARTIAL — llogaritja verifikuar, vëzhgimi fizik i kufirit jo.
- D2 (Isha→Fajr rollover): NOT RUN.
- Offline/recovery: PARTIAL (CD-3: nuk ka observer konektiviteti).
- QUL licencim: I pakonfirmuar.
- ID aplikacioni: mismatch (com.aistudio.takvimi.kwtp vs intended).
- Backup/PITR: Free plan, pa backup, pa PITR.

---

## B. Rikuperimi GitHub dhe lokal

### Degë dhe commit-e

| Degë | HEAD | Lidhja me main |
|---|---|---|
| `main` | `6a2e2e39` (database implementation) | — |
| `origin/main` | `6a2e2e39` | Sinonim |
| `feat/prayer-sources-methodology-kmsh` | `8983b0ba` | 2 commit-e përpara main; përmban vetëm raportin phase-3.33 (jo API integration). **E izoluar — nuk u prek.** |
| `origin/feat/akshami-quick-sheet` | `380079ea` | 19 commit-e përpara main (pre-KMSH base). |

### Skedarë KMSH të zbuluar

**Android (13 skedarë në `app/src/main/java/com/example/data/kmsh/`):**
KmshApiClient, KmshApiModels, KmshCache, KmshCity, KmshCityCoordinates, KmshCitySelection, KmshCountdownCalculator, KmshFailureClassifier, KmshGpsCityResolver, KmshPrayerRepository, KmshPrayerTimes, KmshRequestCoalescer, PrayerTimeSource.

Plus: `KmshPreferencesManager.kt`, `PrayerTimeSourceSection.kt`, modifikime në `HomeScreen.kt`, `SettingsScreen.kt`, `AppViewModel.kt`.

**Supabase (4 skedarë):** `supabase/.gitignore`, `README.md`, `config.jsonc`, `functions/kmsh-prayer-times/index.ts`.

**Dokumentacion (23 skedarë):** `docs/backend/BACKEND-02`, `03.6.3`, `03.7`–`03.24`, `BACKEND_IMPLEMENTATION_ROADMAP`, `KMSH_API_INTEGRATION`.

**Teste (8 skedarë):** KmshApiClientContractTest (21 @Test), KmshCacheUnitTest, KmshConcurrencyUnitTest, KmshFailureClassifierTest, KmshParsingUnitTest, KmshRepositoryCoalescingTest, KmshViewModelIntegrationTest, BackupRestoreRepositoryTest (backup/restore, jo KMSH).

### Statusi Git
- Të gjitha skedarët KMSH janë të komituar në `main` (6a2e2e39) dhe të publikuar në `origin/main`.
- Asnjë punë e pako mituar nuk mbetet për KMSH (u komitua në commit-in "database implementation").
- Degët `feat/prayer-sources-methodology-kmsh` dhe `feat/akshami-quick-sheet` mbeten të izoluara (nuk u prekën).

---

## C. Audit Supabase

### Projekti i saktë

| Elementi | Vlera |
|---|---|
| Emri | Takvimi-per-shqiptaret. |
| Project ref | `wlqfyzhmrgccaqxzxqqo` |
| Region | `eu-west-1` |
| Status | ACTIVE_HEALTHY |
| Postgres | 17.12.0.012 |
| Organizata | `tfcrzzhyznljrjjtbhvo` |

**Zgjidhja e diskrepancës:** Projekti `jnocavueyspoqsqerjcw` (Albkestrel Studio Project) nuk është në listën e projekteve të aksesueshme. Vetëm `wlqfyzhmrgccaqxzxqqo` është i disponueshëm. Ky është projekti i saktë i Takvimit.

### Edge Function

| Elementi | Vlera |
|---|---|
| Slug | `kmsh-prayer-times` |
| Status | ACTIVE |
| Version | 2 |
| verify_jwt | true |
| Bundle hash (ezbr) | `b4b7182c09a10e5dc365b6dcfe32e6b48cd9235e5657fa684fbd38818738d442` |
| Krijuar | 1798424616099 (ms) |
| Përditësuar | 1798585436140 (ms) |

### Hash i publikuar (i shkarkuar)

- **Hash i skedarit index.ts:** `3CB6681FFC52F35CC51ABB44E970565A21BCCF24004B55CA14152538AECF6268`
- **Hash lokal (i komituar):** `6DE30E927F097738DB3811A82CA0FB7CC3417B50506B87B0BED7C0BD0FDDD580`
- **Parity gap:** HAPUR. Verzioni i publikuar nuk përmban:
  - Timeout 10s (AbortController).
  - Validim strikt të datës (rollover calendar).
  - Normalizim të trupave të gabimeve (trupat upstream kalojnë).

### Baza e të dhënave

| Elementi | Vlera |
|---|---|
| Tabela publike | 0 |
| View | 0 |
| Trigger (public) | 0 |
| RLS politika | 0 |
| Migracione | 0 (schema_migrations absent) |
| Extension (5) | pg_stat_statements, pgcrypto, plpgsql, supabase_vault, uuid-ossp |
| Funksion | `rls_auto_enable()` (SECURITY DEFINER, PUBLIC EXECUTE) |
| Event trigger | `ensure_rls` (ddl_command_end) |
| Storage buckets | 0 |
| Storage politika | 0 |
| Auth përdorues | 0 |
| Auth identitete | 0 |

### Jobs të planifikuar (Cron)

- **Asnjë.** Nuk ka `pg_cron`, asnjë trigger, asnjë scheduled job në databazë.

### Konfigurimi i autentikimit (owner-confirmed, aktual)

- Email provider: ENABLED. Allow new users: ON. Allow manual linking: ON.
- Anonymous sign-ins: ON.
- Confirm email: ON.
- Phone, SAML, Web3, OAuth: DISABLED.
- Site URL: `http://localhost:3000`. Redirect URLs: NONE.
- CAPTCHA: DISABLED.
- Leaked password protection: UNAVAILABLE (Free plan).
- Secure email/password change: ON. Require current password: ON.
- Password min length: 6 (lower/upper/digit/symbol).
- Magic links + OTP: ON (3600s, 8 digits).
- MFA: ENABLED (max 10 factors). SMS MFA: DISABLED (Pro).
- AAL1 session limit: ON (15 min window).
- Custom SMTP: DISABLED (default service).

### Backup/PITR (owner-confirmed, aktual)

- Plan: FREE.
- Scheduled backups: NOT INCLUDED.
- PITR: NOT AVAILABLE (Pro add-on, $100/month).
- Restore to new project: Pro + physical backups required.

---

## D. Matrica e aftësive backend

| Aftësia | Statusi | Evidenca | Punë e mbetur |
|---|---|---|---|
| Cache backend | **NOT IMPLEMENTED** | Asnjë Map/Set/cache në index.ts. Asnjë tabela cache. | Opsionale. Arkitektura A (on-demand) nuk e kërkon. |
| Rate limiting | **NOT IMPLEMENTED** | Asnjë counter, asnjë middleware. | Opsionale për production. |
| Timeout (10s) | **IMPLEMENTED (lokal) / NOT DEPLOYED** | Lokal ka AbortController + setTimeout. Publikuar nuk ka. | Deploy i autorizuar për të mbyllur parity gap. |
| Retry policy | **CLIENT-SIDE (Android)** | KmshApiClient: 429 (1x), 5xx (2x), network (2x). Edge Function nuk ka retry. | Mjaftueshëm për klientin. |
| Normalizim gabimesh | **IMPLEMENTED (lokal) / NOT DEPLOYED** | Lokal hidh trupat upstream. Publikuar i kalon. | Deploy i autorizuar. |
| Autorizim klienti | **VERIFY_JWT=TRUE** | verify_jwt=true. Anon JWT publik. Pa autorizim në nivel përdoruesi. | E mjaftueshme për qasje publike (pa të dhëna përdoruesi). |
| Sync periodik | **NOT IMPLEMENTED** | Asnjë cron, asnjë scheduler, asnjë trigger. | Nuk nevojitet për arkitekturën A (on-demand). |
| Persistencë DB (schedule) | **NOT IMPLEMENTED** | 0 tabela publike, 0 migracione. | Opsionale. Cache Android (2h stale) mjafton për offline. |

---

## E. Audit Android

### API Client (`KmshApiClient.kt`)
- Endpoint: `https://wlqfyzhmrgccaqxzxqqo.supabase.co/functions/v1/kmsh-prayer-times`
- Metoda: GET. Header: `apikey` (anon JWT), `Authorization: Bearer` (anon JWT).
- Timeout: connect 15s, read 30s.
- Retry: 429 (1x me Retry-After, cap 30s), 5xx (2x backoff), network (2x backoff), anulim propagohet.
- Parsing: `@Serializable` me `ignoreUnknownKeys`, `isLenient`, `coerceInputValues`.
- Error mapping: `KmshFailureClassifier` klasifikon dështimet.
- **Status:** IMPLEMENTED AND VERIFIED (21 teste @Test, të gjitha kalojnë).

### Parser dhe modele (`KmshApiModels.kt`, `KmshPrayerTimes.kt`, `KmshCity.kt`)
- `KmshTodayResponse`, `KmshTimesResponse`, `KmshMonthlyResponse`, `KmshTodayAllResponse`, `KmshCitiesResponse`.
- `KmshCity`: name, country, key, countryCode, lat, lng. `resolvedCountryCode()`, `resolvedTimezone()`.
- `KmshPrayerTimes`: date, countryCode, cityKey, cityName, timezone, fajr, sunrise, dhuhr, asr, maghrib, isha, syncedAt.
- `KmshCitiesResponse.authoritativeCities()`: përdor `cityList` nëse jo bosh, përndryshe `cities`.
- **Status:** IMPLEMENTED AND VERIFIED.

### Repository (`KmshPrayerRepository.kt`)
- `fetchCities(country)`: mapon `authoritativeCities()`.
- `syncToday(country, cityKey, cityName, timezone)`: cache-first (fresh 5min), fetch, stale fallback (2h), coalescing.
- `syncTodayAll()`: fetch all cities' today times, cache each.
- `syncMonth()`, `syncDate()`: fetch monthly/date-specific.
- `cachedTimes()`: fresh-or-stale.
- `saveCitySelection()`, `setSource()`: DataStore persistence.
- `citySelectionFlow`: Flow<KmshCitySelection?>.
- **Status:** IMPLEMENTED AND VERIFIED (teste coalescing, cache).

### Cache Android (`KmshCache.kt`)
- LRU (today max 200, month max 50). TTL 5min (today), 1h (month). Max stale 2h (today), 24h (month).
- Country-isolated keys (`today:$country:$cityKey`).
- Dështimet nuk ruhen (caller vendos).
- **Status:** IMPLEMENTED AND VERIFIED (teste cache).

### ViewModel (`AppViewModel.kt`)
- `prayerTimeSource`: StateFlow (Eagerly, default REGIONAL_CALCULATION).
- `_kmshTodayTimes`: MutableStateFlow nullable.
- `kmshNextPrayerFlow()`: while(true) { computeNext(times) ose sentinel; delay(1000) }.
- `nextPrayerName`, `nextPrayerTime`, `nextPrayerCountdown`: flatMapLatest on source.
- `todayPrayerList`: source-aware (KMSH lista nëse jo bosh, përndryshe regional).
- Init: sync today kur KMSH + qytet. GPS observer (vetëm në manual mode).
- **Status:** IMPLEMENTED AND VERIFIED (teste ViewModel).

### UI (`HomeScreen.kt`, `SettingsScreen.kt`)
- HomeScreen: source-aware next prayer, time, countdown, prayer list. KMSH countdown përdoret vetëm kur `kmshNextName.isNotBlank()`.
- SettingsScreen: seksioni KMSH (zgjedhje burimi, picker manual qyteti me loading/error/empty/dropdown, retry button, sync timestamp).
- **Status:** IMPLEMENTED AND VERIFIED (teste UI, verifikim fizik).

### Teste (`Kmsh*.kt`, 8 skedarë, 704 teste gjithsej)
- KmshApiClientContractTest: 21 @Test (retry, 429/Retry-After, parsing, fetchYearly, cancellation).
- KmshCacheUnitTest, KmshConcurrencyUnitTest, KmshFailureClassifierTest, KmshParsingUnitTest, KmshRepositoryCoalescingTest, KmshViewModelIntegrationTest, KmshCountdownConsistencyTest (8 teste).
- **Status:** IMPLEMENTED AND VERIFIED (704/704 pass).

---

## F. Arkitektura end-to-end

### Arkitektura aktuale: **A — Android kërkon drejtpërdrejt të dhëna KMSH aktuale përmes Edge Function**

```
Android (KmshApiClient)
  → Supabase Edge Function (kmsh-prayer-times, verify_jwt=true)
    → KMSH API (admin.kmsh.al/api/namaz, x-api-key server-side)
  ← JSON response
  → KmshPrayerRepository (cache LRU 5min/2h stale, coalescing)
  → AppViewModel (StateFlow, 1s ticker)
  → HomeScreen (source-aware display)
```

- **Cache:** Vetëm në memorie (Android, 5min TTL, 2h max stale). Nuk është persistent në disk.
- **Backend:** Proxy i thjeshtë (validim + transferim). Asnjë cache, rate limiting, DB, ose sync periodik.
- **Offline:** Cache stale (≤2h) përdoret; përtej 2h, fallback në regional (me fix 03.22: jo hibrid "0 sek").
- **Autorizim:** verify_jwt=true (JWT anon publik). Pa autorizim në nivel përdoruesi (pa përdorues).

### Rekomandim arkitekture

Arkitektura A është **e përshtatshme për fazën aktuale** (RC). Aftësitë backend (cache, rate limiting, DB persistence, sync periodik) **nuk janë të nevojshme** për arkitekturën A, sepse:
- Cache Android mjafton për offline (2h stale).
- Coalescing parandalon kërkesat duplikat.
- Upstream quota (10 req/min, 1000/day, 10000/month) respektohet nga cache + coalescing.
- Pa të dhëna përdoruesi në backend, rate limiting dhe DB persistence nuk janë kritike.

**Rekomandim:** Mbajtja e arkitekturës A për RC. Aftësitë backend të shtohen vetëm nëse:
- Quota upstream tejkalohet (monitorim i nevojshëm).
- Kërkohet persistence e orareve për offline të zgjeruar (>2h).
- Kërkohet sync periodik për të reduktuar ngarkesën në klient.

---

## G. Validimi fetar dhe i të dhënave

### Burimi
- KMSH data identifikohet qartë si burim zyrtar (etiketa "Orari zyrtar KMSH" / "Aktiv").
- Llogaritja regjionale (astronomike) mbetet burim i veçantë (etiketa "Llogaritja rajonale" / "Alternativë").
- **Nuk ka përzierje të heshtur.** Source selection është eksplicit (enum PrayerTimeSource, StateFlow, flatMapLatest).
- Ndryshimi i burimit ruan etiketën dhe orarin e saktë (testuar fizikisht: Regional↔KMSH, Aktivë/Alternativë).

### Hartëzimi i qytetit
- `KmshCity.resolvedCountryCode()`: countryCode → country.take(2) → "al" (default).
- `resolvedTimezone()`: defaultTimezone(countryCode) → Europe/Belgrade (xk), Europe/Tirane (al), Europe/Skopje (mk).
- Prishtinë: key `xk-746-prishtine-15126`, tz `Europe/Belgrade`. Verifikuar në pajisje.

### Data dhe koha
- `KmshPrayerTimes`: date "YYYY-MM-DD", timezone IANA, kohë "HH:mm" lokale.
- `KmshCountdownCalculator`: përdor `ZoneId.of(times.timezone)` dhe `ZonedDateTime.now(zone)`. Rollover Isha→Fajr: `plusDays(1)` me kohën e Fajrit të sotëm.
- **Kufizim:** Fajri i nesërm përdor kohën e Fajrit të sotëm (syncToday merr vetëm të dhënat e sotme). Aproximim për ndryshime sezonale/DST.

### Kohët e namazit
- Fajri, Lindja, Dreka, Ikindia, Akshami, Jacia → fajr, sunrise, dhuhr, asr, maghrib, isha.
- KMSH data është authoritative (pa kënde, pa Hanafi, pa Temkin). Pa përzierje me vlerat regjionale.

### Cache dhe stale data
- Cache 5min fresh, 2h max stale. Përtej 2h, fallback në regional (pa hibrid "0 sek" pas fix 03.22).
- Pa indikator stale në UI (kufizim i dokumentuar).
- Pa përzierje KMSH/regjionale (source-aware flows).

### Nuk u bënë gjykime fetare. Vetëm verifikim teknik i hartëzimit dhe izolimit të burimeve.

---

## H. Validimi

### Kaluar
- `:app:compileDebugKotlin`: BUILD SUCCESSFUL
- `:app:testDebugUnitTest`: 704 teste, 0 dështime, 0 skip, 0 gabime, 89 klasa
- `:app:assembleDebug`: BUILD SUCCESSFUL
- `:app:lintDebug`: BUILD SUCCESSFUL (0 gabime të reja KMSH)
- Supabase Edge Function: ACTIVE, v2, verify_jwt=true
- Supabase DB/RLS/Storage/Auth: verifikuar via CLI (0 tabela, 0 bucket, 0 politika, 5 extension, 0 përdorues)
- APK SHA-256: `A9D5EB4A37AF752EE530C745EC63BFCC2160335FB310D9D4E5D57754CB3A3E49`
- Verifikim fizik (Pixel 8a): KMSH aktiv, Prishtinë e zgjedhur dhe e ruajtur. D1 (llogaritje verifikuar, kufi jo i vëzhguar), D2 (jo i ekzekutuar), offline (PARTIAL/PASS për consistency), GPS (PARTIAL).

### Dështuar
- Asnjë dështim kritik i kompilimit ose testeve.

### Të paekzekutuara
- Deno type-check (Deno nuk është i instaluar).
- Instrumentation tests (pajisja nuk ishte e lidhur).
- D1 kufi real namazi (kërkon pritje deri në 11:42).
- D2 rollover Isha→Fajr (kërkon vëzhgim gjatë natës).
- Offline Airplane Mode (bllokuar nga lock screen).

### Të bllokuara
- Parity Edge Function deployment (kërkon autorizim pronari).
- Licencimi QUL (kërkon konfirmim pronari).
- Vendim ID aplikacioni (pronari).
- Backup/PITR upgrade (pronari).

---

## I. Plani i implementimit (prioritet)

1. **Rikuperim dhe ruajtje** (BËRË): KMSH i komituar në `main` (6a2e2e39), i publikuar në `origin/main`.
2. **Identifikim i projektit Supabase** (BËRË): `wlqfyzhmrgccaqxzxqqo`, ACTIVE_HEALTHY.
3. **Siguria backend dhe autorizimi** (BËRË pjesërisht): verify_jwt=true, sekrete server-side, input validation. Mbetet: parity deployment, revokim SF-01 (opsionale).
4. **Normalizim i përgjigjeve** (IMPLEMENTUAR lokal, NOT DEPLOYED): timeout, validim strikt, normalizim gabimesh. Mbetet: deploy i autorizuar.
5. **Timeout dhe retry i kufizuar** (IMPLEMENTUAR): klient 15s/30s, retry 429/5xx/network. Edge Function 10s (lokal).
6. **Cache backend** (JO I NEVOJSHËM): Arkitektura A (on-demand) + cache Android mjafton. Opsionale për të ardhmen.
7. **Rate limiting** (JO I NEVOJSHËM): Coalescing + cache parandalon abuzimin. Opsionale për production.
8. **Persistencë e orareve** (JO I NEVOJSHËM): Cache Android (2h stale) + fallback regional. Opsionale për offline të zgjeruar.
9. **Sync periodik** (JO I NEVOJSHËM): Arkitektura A (on-demand). Opsionale për reduktim ngarkese.
10. **Integrimi Android dhe consistency cache** (BËRË): Source-aware flows, coalescing, stale fallback, manual city picker, fix 03.22 (no hybrid).
11. **Validim automatik dhe në pajisje** (PJE SËRISH): 704 teste kalojnë. D1/D2/offline fizik mbetet.
12. **Dokumentacion dhe konsolidim GitHub** (BËRË): 23 raporte, 1 commit në main, pushed.

---

## J. Strategjia e konsolidimit GitHub

- **Një implementim authoritative:** Ekziston një implementim KMSH (në `main`, commit `6a2e2e39`). Nuk ka implementim paralel.
- **Degë e izoluar:** `feat/prayer-sources-methodology-kmsh` (2 commit-e përpara main) përmban vetëm një raport (phase-3.33), jo API integration. Mbahet e izoluar siç kërkohej.
- **Rekomandim:** Mbajtja e implementimit aktual në `main`. Integrimi i degëve të tjera (akshami, facebook-fanpage) kërkon rebase/merge të kujdesshëm për të shmangur konfliktet në `HomeScreen.kt`.
- **Nuk u krye asnjë commit/push i ri** gjatë kësaj faze (punimi ishte tashmë i publikuar).

---

## K. Klasifikimi final

### `INTEGRATION COMPLETE — VALIDATION INCOMPLETE`

**Arsyetimi:**

Integrimi KMSH Prayer API është **i plotë** për arkitekturën A (Android kërkon drejtpërdrejt të dhëna aktuale KMSH përmes Edge Function):
- Kod Android: i implementuar dhe i testuar (704 teste, 0 dështime).
- Edge Function: deployed (ACTIVE, v2, verify_jwt=true), proxy me validim.
- Kredenciale: server-side, pa ekspozim.
- Source selection: eksplicit, transparent, pa përzierje të heshtur.
- Cache Android: funksional (5min/2h stale, coalescing, fallback).
- UI: source-aware, manual city picker, loading/error states.

Megjithatë, **validimi është i paplotë**:
- Kufiri real i namazit (D1) nuk është vëzhguar.
- Rollover Isha→Fajr (D2) nuk është vëzhguar.
- Parity Edge Function (R5) është HAPUR (verzioni i publikuar nuk ka hardening-un lokal).
- Verifikim fizik (offline, GPS) mbetet pjesërisht.
- Licencim QUL i pakonfirmuar.
- ID aplikacioni mismatch.
- Backup/PITR dhe Auth misconfiguration (production).

**Nuk është production-ready.** Nuk autorizohet deployment i production-it.

---

### Konfirmim final

- Asnjë commit, push, merge, ose deployment i ri nuk u krye.
- Asnjë modifikim i kodit burimor.
- Asnjë ndryshim i Supabase.
- Asnjë sekret i aksesuar ose i shfaqur.
- Të gjitha punët ekzistuese të ruajtura.
- Raporti i krijuar: `docs/backend/KMSH_FULL_RECOVERY_AUDIT.md`
- Worktree: `C:\Users\AlbKe\orca\kmsh-audit-worktree` (main, 6a2e2e39, clean).