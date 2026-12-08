# Independent Prayer Calculation Engine — Technical & Astronomical Specification

**Project:** Takvimi për Shqiptarët  
**Phase:** P3 — Independent Prayer Engine, Asset Provenance & Licensing Audit  
**Extended by:** P3.6D — Timezone Resolution, Diaspora Fallback & Location Transitions  
**Status:** SPECIFICATION APPROVED  

---

## 1. Architectural Principles

1. **Pure Astronomical Derivation:**  
   Every prayer time displayed by the application is calculated mathematically from first principles of solar geometry or via verified, open-source astronomical routines (`com.batoulapps.adhan:adhan:1.2.1`, Apache 2.0).
2. **Deterministic & Self-Contained:**  
   Given the identical inputs (latitude, longitude, date, timezone, calculation profile), the engine produces the exact same canonical prayer times deterministically, offline, without external network calls or reliance on annual static schedule tables.
3. **Canonical Distinction:**  
   The application strictly distinguishes between:
   - A mathematically calculated solar time (`INDEPENDENT_ASTRONOMICAL_CALCULATION`)
   - An external published timetable (`LEGACY_REFERENCE_TIMETABLE`)

---

## 2. Astronomical Formulas & Geometric Pipeline

### 2.1 Inputs
* **Coordinates:** Latitude $\phi \in [-90^\circ, +90^\circ]$, Longitude $\lambda \in [-180^\circ, +180^\circ]$ (positive East).
* **Calendar Date:** Gregorian year $Y$, month $M$, day $D$.
* **Time Zone:** Local timezone $\mathcal{Z}$ (e.g. `Europe/Tirane`, `Europe/Belgrade`, `Europe/Skopje`, `Europe/Podgorica`, `Europe/Berlin`), evaluated with Daylight Saving Time (DST) on the specific date. The zone always comes from the canonical location context described in §5; `Europe/Pristina` is not a valid IANA identifier and is never used.
* **Calculation Profile:** Method parameters defining twilight angles and juristic conventions.

### 2.2 Solar Position & Ephemeris
1. **Day of Year ($N$):**  
   Day count from January 1st ($1 \le N \le 366$).
2. **Fractional Year ($\gamma$):**  
   $$\gamma = \frac{2\pi}{365.25} (N - 1 + \frac{\text{hour} - 12}{24})$$
3. **Equation of Time ($EoT$ in minutes):**  
   $$EoT = 229.18 \cdot (0.000075 + 0.001868 \cos \gamma - 0.032077 \sin \gamma - 0.014615 \cos 2\gamma - 0.040849 \sin 2\gamma)$$
4. **Solar Declination ($\delta$ in radians):**  
   $$\delta = 0.006918 - 0.399912 \cos \gamma + 0.070257 \sin \gamma - 0.006758 \cos 2\gamma + 0.000907 \sin 2\gamma - 0.002697 \cos 3\gamma + 0.00148 \sin 3\gamma$$
5. **Solar Noon Transit ($T_{\text{noon}}$ in UTC hours):**  
   $$T_{\text{noon}} = \frac{720 - 4\lambda - EoT}{60}$$

### 2.3 Solar Altitude & Hour Angle ($H$)
For any target solar altitude $\alpha$ (degrees above/below the horizon):
$$\cos H(\alpha) = \frac{\sin \alpha - \sin \phi \sin \delta}{\cos \phi \cos \delta}$$

* **Normal Geometric Condition:** If $-1 \le \cos H(\alpha) \le 1$, the hour angle in hours is:
  $$H(\alpha) = \frac{1}{15} \arccos(\cos H(\alpha)) \cdot \frac{180}{\pi}$$
* **Polar / Extreme Latitude Condition:** If $\cos H(\alpha) > 1$ or $\cos H(\alpha) < -1$, the sun never reaches altitude $\alpha$. The engine activates high-latitude fallback rules (Middle of Night, Seventh of Night, or Twilight Angle).

### 2.4 Prayer Time Definitions
1. **Fajr (Agimi / Sabahu):**  
   Occurs when the center of the sun is at depression angle $\alpha_{\text{fajr}}$ below the eastern horizon.  
   Default MWL: $\alpha_{\text{fajr}} = -18.0^\circ$.  
   $$T_{\text{fajr}} = T_{\text{noon}} - H(\alpha_{\text{fajr}})$$
2. **Sunrise (Lindja e Diellit):**  
   Geometric sunrise accounting for standard atmospheric refraction ($34'$) and solar semidiameter ($16'$), giving altitude $\alpha_{\text{sunrise}} = -0.833^\circ$ (or $-50'$).  
   $$T_{\text{sunrise}} = T_{\text{noon}} - H(-0.833^\circ)$$
3. **Dhuhr (Dreka):**  
   Occurs immediately after the sun passes the meridian (solar transit). Standard practice applies a safety margin of $1\text{ to }2$ minutes past solar noon:  
   $$T_{\text{dhuhr}} = T_{\text{noon}} + \Delta_{\text{noon\_safety}}$$
4. **Asr (Ikindia):**  
   Occurs when the shadow of a vertical object equals the object's noon shadow plus $S$ times the object's height, where $S$ is the juristic shadow factor:  
   - $S = 1$: Standard juristic convention (Shafi'i, Maliki, Hanbali, Ja'fari).  
   - $S = 2$: Hanafi juristic convention (predominant in Albanian-speaking regions: Kosovo, Albania, North Macedonia, Presheva Valley, Sandzak).  
   $$\alpha_{\text{asr}} = \operatorname{arccot}(S + \tan |\phi - \delta|)$$  
   $$T_{\text{asr}} = T_{\text{noon}} + H(\alpha_{\text{asr}})$$
5. **Sunset / Maghrib (Akshami):**  
   Occurs when the sun's upper limb disappears below the western horizon ($\alpha_{\text{sunset}} = -0.833^\circ$).  
   $$T_{\text{maghrib}} = T_{\text{noon}} + H(-0.833^\circ)$$
6. **Isha (Jacia):**  
   Occurs when astronomical twilight ends (disappearance of red/white twilight).  
   Default MWL: $\alpha_{\text{isha}} = -17.0^\circ$.  
   Regional Reference: $\alpha_{\text{isha}} = -16.5^\circ \text{ or } -17.0^\circ$.  
   $$T_{\text{isha}} = T_{\text{noon}} + H(\alpha_{\text{isha}})$$
7. **Imsak (Syfyri / Koha e Ndalimit të Ushqimit):**  
   Imsak is the fasting cutoff time prior to Fajr. It is **not** an independent celestial twilight event, nor does it reuse the Fajr value.  
   The engine models Imsak explicitly as:  
   $$T_{\text{imsak}} = T_{\text{fajr}} - \Delta_{\text{imsak}}$$  
   Where $\Delta_{\text{imsak}}$ defaults to $10\text{ minutes}$ (600 seconds) in standard Albanian practice. The interval is configurable, transparently documented, and visible to users.

---

## 3. Canonical Profiles & Regional Conventions

| Profile Identifier | Display Name | Fajr Angle | Isha Angle | Default Asr Factor | Intended Community / Region |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `MWL_HANAFI` | Muslim World League (Hanafi) | $18.0^\circ$ | $17.0^\circ$ | $S = 2$ (Hanafi) | Standard recommended baseline across Balkan communities |
| `MWL_STANDARD` | Muslim World League (Standard) | $18.0^\circ$ | $17.0^\circ$ | $S = 1$ (Shafi'i) | International standard baseline |
| `REGIONAL_KOSOVO` | Regional Reference (Kosova) | $18.0^\circ$ | $16.5^\circ$ | $S = 2$ (Hanafi) | Calibrated solar baseline for Kosovo municipalities |
| `REGIONAL_MACEDONIA` | Regional Reference (North Macedonia) | $18.0^\circ$ | $17.0^\circ$ | $S = 2$ (Hanafi) | Calibrated solar baseline for Skopje and Western Macedonia |
| `REGIONAL_SERBIA` | Regional Reference (Presheva / Sandzak) | $18.0^\circ$ | $17.0^\circ$ | $S = 2$ (Hanafi) | Calibrated solar baseline for Presheva Valley & Sandzak |
| `EGYPTIAN` | Egyptian General Authority | $19.5^\circ$ | $17.5^\circ$ | $S = 1$ | Africa & parts of Middle East |
| `ISNA` | Islamic Society of North America | $15.0^\circ$ | $15.0^\circ$ | $S = 1$ | North America diaspora |

---

## 4. Rounding & Precision Policy

1. **Floating-point time calculation:** Conducted in double-precision floating-point arithmetic.
2. **Second-level accuracy:** Converted to UNIX timestamp milliseconds relative to the local midnight of the target date.
3. **Minute rounding:** Half-up rounding to nearest integer minute ($+30\text{s}$ threshold), ensuring monotonic order:
   $$T_{\text{imsak}} < T_{\text{fajr}} < T_{\text{sunrise}} < T_{\text{dhuhr}} < T_{\text{asr}} < T_{\text{maghrib}} < T_{\text{isha}}$$
4. **Timezone Conversion:** Formatted to string `HH:mm` using the canonical IANA timezone of the active location (`Europe/Tirane`, `Europe/Belgrade`, `Europe/Skopje`, `Europe/Podgorica`, `Europe/Berlin`, or the zone resolved from a live GPS position). See §5.

---

## 5. Location, Timezone & Diaspora Resolution (P3.6D)

This section describes how the engine decides *where* and *in which zone* the calculation runs. It does not change any formula, Adhan parameter, or regional offset from §2–§4.

### 5.1 Canonical timezone source

The canonical prayer context (`CanonicalPrayerContextResolver`) supplies one coherent record: coordinates, timezone, profile, and location source. The timezone is never read independently from the coordinates that belong with it.

| Location source | Timezone source |
| :--- | :--- |
| Bundled city (manual selection) | The `timezone` declared by the dataset (`assets/datasets/index.json` and the city's `metadata.json`). |
| Regional profile (e.g. Kosovo municipalities) | The profile's timezone, persisted with the profile's coordinates. |
| Live GPS / automatic location | The bundled coordinate-to-IANA resolver, stored together with the GPS coordinates that produced it. |
| Explicit offline city | That city's dataset metadata. |

Bundled city zones are:

| City id | Country | Timezone |
| :--- | :--- | :--- |
| `prishtina` | XK | `Europe/Belgrade` |
| `tirane` | AL | `Europe/Tirane` |
| `skopje` | MK | `Europe/Skopje` |
| `beograd` | RS | `Europe/Belgrade` |
| `hamburg` | DE | `Europe/Berlin` |
| `katun` | ME | `Europe/Podgorica` |

Kosovo uses `Europe/Belgrade`, the IANA zone that contains Pristina. `Europe/Pristina` is neither a valid IANA identifier nor a configured default.

### 5.2 GPS coordinate resolution

`TimezoneResolver.resolve(latitude, longitude): ZoneId?` is the single coordinate-to-zone contract.

* **Implementation:** `BundledTimezoneResolver`, backed by `assets/timezone/timezone_boundaries.tzbin`.
* **Data:** timezone-boundary-builder 2026f land zones, ODbL-1.0, with the required attribution in `assets/timezone/NOTICE.txt`.
* **Offline:** the lookup is fully offline and uses no network or Android geocoder timezone.
* **Caching:** the asset is decoded lazily once per process and shared by every resolver instance.
* **Lookup:** bounding-box rejection followed by a point-in-polygon test; the work is performed off the main thread.
* **Validation:** latitude must be in $[-90, 90]$ and longitude in $[-180, 180]$; invalid coordinates return `null`.
* **No guessing:** the resolver never infers a zone from a country code and never invents an identifier. An ambiguous position (for example open sea) or an unavailable asset returns `null`, and the caller keeps its existing valid zone.

### 5.3 Manual precedence

* A manual city selection persists the dataset timezone with provenance `MANUAL`.
* A manual timezone keeps precedence over non-live writes: an automatic update cannot silently replace it.
* Enabling live location is an explicit hand-back of timezone control: a GPS fix may replace the manual zone with the zone resolved from the actual coordinates.
* Only a valid IANA identifier may be persisted. An invalid or blank value never overwrites a previously valid zone.

### 5.4 Diaspora dataset policy

Dataset resolution is deterministic and ordered:

1. exact country + city id;
2. country + documented city alias;
3. first bundled city of the requested country, marked as a **country fallback**;
4. the **diaspora marker**, marked as a fallback.

Rules:

* An unrecognized country is **never** mapped to Kosovo. It resolves to the diaspora marker.
* A fallback city is never displayed as the user's actual city, and its coordinates are never persisted as the user's position. Live prayer times always use the real GPS coordinates.
* The diaspora marker is not a city: it carries no coordinates, is not selectable, and the `0,0` sentinel is never persisted as a location.
* Existing Kosovo profiles, their coordinates, and their documented regional offsets are preserved unchanged.

### 5.5 Failure behavior

* A failed or ambiguous timezone resolution returns `null`; the previously persisted valid zone is retained. No guessed zone is written.
* Setup uses the documented country default (`defaultTimezoneFor`) only as a configuration default, with `Europe/Belgrade` as the final fallback. This is a declared fallback, not a coordinate-derived result.
* If the platform geocoder cannot name a place, the app keeps the real GPS coordinates and uses the honest label “Pozita Live (GPS)” instead of inventing a country or city.

### 5.6 Location transitions

When the canonical location changes (manual selection or a new GPS fix):

* the canonical context, the month/calendar data, the Islamic events, and the home-screen widgets are refreshed together;
* only the alarms whose trigger depends on location are recreated — prayer alerts (request codes 8000–8004), Ramadan suhoor/iftar (8020–8021), the Friday reminder (8080), and the daily reload (8999);
* daily-content alarms (8100–8102) and Islamic-event alarms (8300+) keep their existing PendingIntents and request codes;
* no duplicate PendingIntents are created, and the P3.6C notification date/Friday semantics are unchanged.

### 5.7 Repository ownership and lifecycle (P3.6E)

Location settings have exactly one owner for the whole process:

* **Application graph.** `AppDependencies` owns one `CoroutineScope(SupervisorJob + Dispatchers.Default)` and one `LocationRepository`. The scope lives as long as the process and is never recreated by a screen, receiver, or engine.
* **One collector.** The shared repository is the only component that collects the location DataStore. `distinctUntilChanged()` suppresses duplicate snapshots; a manual refresh of the same settings does not re-resolve the dataset.
* **Non-blocking initialization.** Construction only starts the collector. `awaitInitialized()` suspends callers until the first snapshot has been applied (bounded at 10 s with a logged warning), so the engine and UI never calculate with the repository's placeholder record. There is no `runBlocking` in the repository or dataset-resolution flow path.
* **Error recovery.** A recoverable `IOException` is retried with exponential backoff (1 s → 30 s). `CancellationException` is always rethrown. Unexpected failures are logged and stop the collector instead of failing silently.
* **Cached resolution.** Settings are published before dataset resolution. The resulting `DatasetMatch` is cached with the settings that produced it, so the synchronous name/path helpers do not perform disk I/O.
* **Engine initialization.** `EngineLocator` uses double-checked locking. Concurrent first access creates exactly one `PrayerEngine` graph and reuses the application repository; the engine scope is process-lifetime.
* **ViewModel lifetime.** ViewModels consume the shared repository and collect it on `viewModelScope`. Clearing a ViewModel cancels only its own work; it never cancels the application scope or the shared collector. `LocationProvider` owns a bounded scope that is closed from `AppViewModel.onCleared`.
* **One-shot access.** `AppNotificationScheduler` and `NotificationPublisherReceiver` use the shared repository through suspend operations. The receiver runs each broadcast in a `SupervisorJob` scope that is cancelled in `finally`; the scheduler serializes runs with a `Mutex` and executes fire-and-forget calls on the application scope. Neither creates a repository or a permanent collector.

The unit tests expose read-only counters (`activeSettingsCollectors`, `settingsCollectorStarts`, `engineCreations`, `activeReceiverScopes`) so ownership can be asserted without weakening production behavior.

