# Phase 3.27 — Regional Prayer Methodology Decision & Specification Report

Date: 2026-12-03
Type: **methodology research, evaluation, and specification** (READ-ONLY with respect to application
source). No Kotlin/Compose/XML/Gradle/database/DataStore change, no calculation parameter change,
no regional profile activation, no BIK/NamazVakti integration, no commit/push/deploy/publish.

Every regional parameter below is either an evidence-backed decision or an explicit
`UNVERIFIED` / `UNAVAILABLE` status with a documented reason. No undocumented value is fabricated.

Classification legend: **VERIFIED** · **UNVERIFIED** · **UNAVAILABLE** · **APPROXIMATION_ONLY** ·
**BLOCKED**.

---

## 1. Executive Decision Summary

1. **Kosovo** is the only region with an official primary source (BIK annual Takvim, 2025/2026).
   BIK explicitly documents: reference coordinate 42.5° N / 21.0° E, Temkin 1.5° (6 min), Imsak 20
   minutes before Sabah, a 12-minute longer day (sunrise 6 min earlier, sunset 6 min later, highest
   mountains of Kosovo as criterion), and city-specific minute offsets (Sharri +2, Ferizaj −1,
   Gjilan −1, Prishtina −1, Podujeva −1, Vushtrri −1, Presheva −2, base 0). BIK does **not**
   document Fajr/Isha depression angles, the Asr juristic convention, Maghrib/Isha precaution
   margins, or high-latitude handling.
2. **The current app is an astronomical approximation** (Adhan 1.2.1, MWL 18°/17° with a Kosovo
   variant 18°/16.5°, Hanafi Asr, 10-min Imsak, pure astronomical sunrise/sunset without Temkin).
   It is labelled `APPROXIMATION_ONLY` / `INDEPENDENT_ASTRONOMICAL_CALCULATION`. It is **not** the
   official BIK table.
3. **Mismatched parameters (app vs BIK):** Imsak 10 min (app) vs 20 min (BIK); Maghrib/sunrise
   without the 12-min longer-day adjustment; Temkin and city offsets are metadata only, not applied.
4. **No Fajr/Isha angle or Asr convention is officially verified** for any region. All profiles are
   `UNVERIFIED` (`RegionalProfileVerificationStatus.UNVERIFIED`); no profile may be labelled official.
5. **BIK redistribution/integration authorization is BLOCKED** — no written authorization obtained;
   no BIK-derived dataset may be bundled without it.
6. **NamazVakti** is a secondary comparison source only; its XML endpoint is undocumented and its
   redistribution rights are unverified. It is not bundled.
7. **Adhan 1.2.1 (Apache 2.0)** is verified and suitable as the astronomical fallback engine for
   diaspora and regions without a verified official table, with transparent approximation labelling.
8. **No regional profile is production-eligible** until both methodology and licensing are verified.
   The Phase 3.21/3.22 proposal/confirmation mechanism remains the only authorized path, and
   `accept()` remains VERIFIED-only with no parameter activation in this phase.
9. **D1 (regional confirmation persistence loss)** remains unresolved and is carried forward
   (Phase 3.26.1/3.26.2).

---

## 2. Region-by-Region Methodology Matrix

Status column uses: `UNVERIFIED`, `APPROXIMATION_ONLY`, `UNAVAILABLE`, `VERIFIED` (none is VERIFIED).

### Kosovo (XK)

| Parameter | Selected value (runtime) | Evidence / source | Confidence | Status | Licensing |
|---|---|---|---|---|---|
| Calculation approach | Astronomical approximation (Adhan MWL variant) | `AstronomicalPrayerProvider`, `PrayerCalculationProfile.REGIONAL_REFERENCE_KOSOVO` | Medium | APPROXIMATION_ONLY | Adhan Apache 2.0 (engine) |
| Fajr angle | 18.0° (provisional) | App convention; BIK does not document Fajr angle | Medium | UNVERIFIED | N/A (calculated) |
| Isha angle | 16.5° (provisional) | App convention; BIK does not document Isha angle | Medium | UNVERIFIED | N/A (calculated) |
| Asr convention | Hanafi (shadow factor 2) | App convention; BIK does not document Asr | Medium | UNVERIFIED | N/A (calculated) |
| Imsak offset | 10 min (app convention) | `AstronomicalPrayerProvider` default 10; BIK documents 20 min | Medium | UNVERIFIED (mismatch vs BIK 20) | N/A |
| Maghrib | Pure astronomical sunset (−0.833°) | `AstronomicalPrayerProvider` | Medium | UNVERIFIED (BIK applies 12-min longer day + Temkin) | N/A |
| Temkin | 1.5° / 6 min documented; **not applied** | `KosovoRegionalPrayerProfile.temkinMinutes` (metadata only); BIK §C | High (documented) | UNVERIFIED (not applied) | BIK (unauthorized) |
| City offsets | Sharri +2, Ferizaj −1, Gjilan −1, Prishtina −1, Podujeva −1, Vushtrri −1, Presheva −2, base 0; **not applied** | `KosovoRegionalPrayerProfile.regionalOffsetMinutes` (metadata only); BIK §C | High (documented) | UNVERIFIED (not applied) | BIK (unauthorized) |
| High-latitude rule | Middle of the night (configurable) | `PrayerCalculationProfile`, `PrayerPreferencesManager` | Low | UNVERIFIED (only one high-latitude location tested) | N/A |
| Timezone / DST | Europe/Belgrade (IANA); DST delegated to `ZoneId` | `TimezoneDefaults`, `CanonicalPrayerContext` | High | Provisional default | N/A |
| Rounding | HH:mm (half-up, monotonic order) | `CanonicalPrayerCalculator` spec §4 | High | Provisional default | N/A |
| Source provenance | Adhan MWL (astronomical) + BIK reference metadata (not applied) | `CalculationMetadata.calculationSource = INDEPENDENT_ASTRONOMICAL_CALCULATION` | High | APPROXIMATION_ONLY | Adhan Apache 2.0; BIK unverified |
| Licensing | Adhan Apache 2.0 verified; BIK redistribution unverified | `docs/LICENSE_REVIEW.md`, `THIRD_PARTY_NOTICES.md` | High (Adhan) / none (BIK) | BLOCKED for BIK bundling | — |
| Verification status | APPROXIMATION_ONLY (regional reference) / UNVERIFIED (neutral resolver) | `KosovoRegionalProfile`, `RegionalPrayerProfile` | — | UNVERIFIED | — |

### Presheva (RS, Presheva Valley)

| Parameter | Selected value (runtime) | Evidence / source | Confidence | Status | Licensing |
|---|---|---|---|---|---|
| Calculation approach | Astronomical approximation (Adhan MWL) | same as Kosovo | Medium | APPROXIMATION_ONLY | Adhan Apache 2.0 |
| Fajr angle | 18.0° (provisional) | App convention; BIK does not document | Medium | UNVERIFIED | N/A |
| Isha angle | 17.0° (MWL default, provisional) | App convention | Medium | UNVERIFIED | N/A |
| Asr convention | Hanafi (provisional) | App convention | Medium | UNVERIFIED | N/A |
| Imsak offset | 10 min (app convention) | `AstronomicalPrayerProvider` default 10 | Medium | UNVERIFIED (BIK 20 min for Kosovo/Presheva) | N/A |
| Maghrib | Pure astronomical sunset | `AstronomicalPrayerProvider` | Medium | UNVERIFIED (BIK Temkin) | N/A |
| Temkin | 1.5° / 6 min documented; **not applied** | BIK §C; `KosovoRegionalPrayerProfile` (Presheva −2 min) | High (documented) | UNVERIFIED (not applied) | BIK (unauthorized) |
| City offsets | Presheva −2 min (documented, not applied) | BIK §C | High (documented) | UNVERIFIED (not applied) | BIK (unauthorized) |
| High-latitude rule | Middle of the night (configurable) | `PrayerCalculationProfile` | Low | UNVERIFIED | N/A |
| Timezone / DST | Europe/Belgrade | `TimezoneDefaults` (rs) | High | Provisional default | N/A |
| Rounding | HH:mm | `CanonicalPrayerCalculator` | High | Provisional default | N/A |
| Source provenance | Adhan MWL (astronomical) | `CalculationMetadata` | High | APPROXIMATION_ONLY | Adhan Apache 2.0 |
| Licensing | Adhan verified; BIK unverified | `docs/LICENSE_REVIEW.md` | High (Adhan) / none (BIK) | BLOCKED for BIK bundling | — |
| Verification status | UNVERIFIED (neutral resolver) | `RegionalPrayerProfile` | — | UNVERIFIED | — |

### Albania (AL)

| Parameter | Selected value (runtime) | Evidence / source | Confidence | Status | Licensing |
|---|---|---|---|---|---|
| Calculation approach | Astronomical (Adhan MWL) | `AstronomicalPrayerProvider` (default MWL) | Medium | UNVERIFIED | Adhan Apache 2.0 |
| Fajr angle | 18.0° | MWL default (`PrayerCalculationProfile.MWL`) | Medium | UNVERIFIED (no KMSH angle documented) | N/A |
| Isha angle | 17.0° | MWL default | Medium | UNVERIFIED | N/A |
| Asr convention | Hanafi (user-selectable; default Hanafi) | `PrayerPreferencesManager` default Hanafi | Medium | UNVERIFIED | N/A |
| Imsak offset | 10 min (app convention) | `AstronomicalPrayerProvider` default 10 | Medium | UNVERIFIED (KMSH 2026 calendar uses Tirana reference + city offsets; no Imsak interval documented) | N/A |
| Maghrib | Pure astronomical sunset | `AstronomicalPrayerProvider` | Medium | UNVERIFIED | N/A |
| Temkin | Not applied (none documented for Albania) | — | — | UNAVAILABLE | — |
| City offsets | KMSH 2026 calendar uses Tirana reference + city offsets (not integrated) | methodology audit §I | Medium | UNVERIFIED (not integrated) | KMSH (unverified) |
| High-latitude rule | Middle of the night (configurable) | `PrayerCalculationProfile` | Low | UNVERIFIED | N/A |
| Timezone / DST | Europe/Tirane | `TimezoneDefaults` (al) | High | Provisional default | N/A |
| Rounding | HH:mm | `CanonicalPrayerCalculator` | High | Provisional default | N/A |
| Source provenance | Adhan MWL (astronomical) | `CalculationMetadata` | High | UNVERIFIED | Adhan Apache 2.0 |
| Licensing | Adhan verified; KMSH unverified | `docs/LICENSE_REVIEW.md` | High (Adhan) / none (KMSH) | BLOCKED for KMSH bundling | — |
| Verification status | UNVERIFIED | `RegionalPrayerProfile` | — | UNVERIFIED | — |

### North Macedonia (MK)

| Parameter | Selected value (runtime) | Evidence / source | Confidence | Status | Licensing |
|---|---|---|---|---|---|
| Calculation approach | Astronomical (Adhan MWL) | `AstronomicalPrayerProvider` | Medium | UNVERIFIED | Adhan Apache 2.0 |
| Fajr angle | 18.0° | MWL default | Medium | UNVERIFIED (BFI does not publish documented machine-readable annual dataset) | N/A |
| Isha angle | 17.0° | MWL default | Medium | UNVERIFIED | N/A |
| Asr convention | Hanafi (user-selectable; default Hanafi) | `PrayerPreferencesManager` | Medium | UNVERIFIED | N/A |
| Imsak offset | 10 min (app convention) | `AstronomicalPrayerProvider` default 10 | Medium | UNVERIFIED | N/A |
| Maghrib | Pure astronomical sunset | `AstronomicalPrayerProvider` | Medium | UNVERIFIED | N/A |
| Temkin | Not applied (none documented) | — | — | UNAVAILABLE | — |
| City offsets | None integrated | — | — | UNAVAILABLE | — |
| High-latitude rule | Middle of the night (configurable) | `PrayerCalculationProfile` | Low | UNVERIFIED | N/A |
| Timezone / DST | Europe/Skopje | `TimezoneDefaults` (mk) | High | Provisional default | N/A |
| Rounding | HH:mm | `CanonicalPrayerCalculator` | High | Provisional default | N/A |
| Source provenance | Adhan MWL (astronomical) | `CalculationMetadata` | High | UNVERIFIED | Adhan Apache 2.0 |
| Licensing | Adhan verified; BFI unverified | `docs/LICENSE_REVIEW.md` | High (Adhan) / none (BFI) | BLOCKED for BFI bundling | — |
| Verification status | UNVERIFIED | `RegionalPrayerProfile` | — | UNVERIFIED | — |

### Montenegro (ME)

| Parameter | Selected value (runtime) | Evidence / source | Confidence | Status | Licensing |
|---|---|---|---|---|---|
| Calculation approach | Astronomical (Adhan MWL) | `AstronomicalPrayerProvider` | Medium | UNVERIFIED | Adhan Apache 2.0 |
| Fajr angle | 18.0° | MWL default | Medium | UNVERIFIED (no documented annual methodology found) | N/A |
| Isha angle | 17.0° | MWL default | Medium | UNVERIFIED | N/A |
| Asr convention | Hanafi (user-selectable; default Hanafi) | `PrayerPreferencesManager` | Medium | UNVERIFIED | N/A |
| Imsak offset | 10 min (app convention) | `AstronomicalPrayerProvider` default 10 | Medium | UNVERIFIED | N/A |
| Maghrib | Pure astronomical sunset | `AstronomicalPrayerProvider` | Medium | UNVERIFIED | N/A |
| Temkin | Not applied (none documented) | — | — | UNAVAILABLE | — |
| City offsets | None integrated | — | — | UNAVAILABLE | — |
| High-latitude rule | Middle of the night (configurable) | `PrayerCalculationProfile` | Low | UNVERIFIED | N/A |
| Timezone / DST | Europe/Podgorica | `TimezoneDefaults` (me) | High | Provisional default | N/A |
| Rounding | HH:mm | `CanonicalPrayerCalculator` | High | Provisional default | N/A |
| Source provenance | Adhan MWL (astronomical) | `CalculationMetadata` | High | UNVERIFIED | Adhan Apache 2.0 |
| Licensing | Adhan verified; Montenegro Islamic community unverified | `docs/LICENSE_REVIEW.md` | High (Adhan) / none | BLOCKED for official-data bundling | — |
| Verification status | UNVERIFIED | `RegionalPrayerProfile` | — | UNVERIFIED | — |

### Presheva (RS, Presheva Valley)

See Kosovo matrix above (Presheva uses the Kosovo regional profile with a −2 min city offset and
`Europe/Belgrade`). Status UNVERIFIED; BIK city offset documented but not applied; no BIK
authorization.

### Diaspora (DE, CH, AT, US, …)

| Parameter | Selected value (runtime) | Evidence / source | Confidence | Status | Licensing |
|---|---|---|---|---|---|
| Calculation approach | Astronomical (Adhan MWL) | `AstronomicalPrayerProvider` | Medium | UNVERIFIED (calculated approximation) | Adhan Apache 2.0 |
| Fajr angle | 18.0° | MWL default | Medium | UNVERIFIED (no official source) | N/A |
| Isha angle | 17.0° | MWL default | Medium | UNVERIFIED | N/A |
| Asr convention | Hanafi or Standard (user-selectable) | `PrayerPreferencesManager` | Medium | UNVERIFIED | N/A |
| Imsak offset | 10 min (app convention) | `AstronomicalPrayerProvider` default 10 | Medium | UNVERIFIED | N/A |
| Maghrib | Pure astronomical sunset | `AstronomicalPrayerProvider` | Medium | UNVERIFIED | N/A |
| Temkin | Not applied (none documented) | — | — | UNAVAILABLE | — |
| City offsets | None (user's actual GPS coordinates) | Location canonical context | High | N/A (coordinate-based) | N/A |
| High-latitude rule | Configurable (default Middle of the night) | `PrayerCalculationProfile` | Low | UNVERIFIED | N/A |
| Timezone / DST | Resolved from GPS via `BundledTimezoneResolver` (ODbL 1.0); country default (single-zone) or global fallback `Europe/Belgrade` | `TimezoneResolver`, `TimezoneDefaults` | High (resolved) / Medium (default) | Provisional default for unresolved | N/A |
| Rounding | HH:mm | `CanonicalPrayerCalculator` | High | Provisional default | N/A |
| Source provenance | Adhan MWL (astronomical) | `CalculationMetadata` | High | UNVERIFIED (calculated) | Adhan Apache 2.0 |
| Licensing | Adhan verified; location/timezone data verified | `docs/LICENSE_REVIEW.md`, `docs/ASSET_PROVENANCE.md` | High | VERIFIED (engine + tz data) | Apache 2.0 / ODbL 1.0 |
| Verification status | UNVERIFIED | `RegionalPrayerProfile` | — | UNVERIFIED | — |

---

## 3. Evidence and Source Register

Primary evidence used (all read, none modified):

- `validation/prayer-methodology-audit/FINAL_REPORT.md` (§A–§M) — BIK, NamazVakti, Adhan, comparison matrix, licensing notes.
- `validation/prayer-methodology-audit/phase-2.2/SOURCE_REGISTER.md`, `DECISION_MATRIX.md`,
  `BIK_CLARIFICATION_REQUEST_SQ.md`.
- `validation/phase-3.1/…`, `phase-3.2/…`, `phase-3.3/…`, `phase-3.4/…`, `phase-3.5/…` reports
  (parameter evidence register, acceptance criteria, religious methodology reviews, decision matrices).
- `docs/PRAYER_CALCULATION_SPEC.md` (§1–§5) — technical specification, formulas, rounding, location/timezone policy.
- `docs/LICENSE_REVIEW.md`, `docs/DATA_PROVENANCE.md`, `docs/ASSET_PROVENANCE.md`,
  `PRODUCTION_README.md`, `THIRD_PARTY_NOTICES.md`.
- Source: `engine/profiles/RegionalPrayerProfile.kt`, `KosovoRegionalPrayerProfile.kt`,
  `KosovoRegionalProfileResolver.kt`, `CanonicalPrayerContext.kt`, `AstronomicalPrayerProvider.kt`,
  `AdhanExtensions.kt`, `CanonicalPrayerCalculator.kt`, `PrayerEngine.kt`, `PrayerCalculationProfile.kt`,
  `data/preferences/PrayerPreferencesManager.kt`, `data/preferences/TimezoneDefaults.kt`,
  `data/repository/LocationRepository.kt`.
- UI: `ui/screens/HomeScreen.kt` (`CalculationMethodBottomSheet`), `ui/screens/SettingsScreen.kt`,
  `ui/components/RegionalProfileProposalCard.kt`, `ui/screens/setup/CalculationMethodScreen.kt`.

---

## 4. BIK Documentation and Licensing Assessment

### What BIK explicitly documents (2025/2026 Takvim)
- Reference coordinate: 42.5° N, 21.0° E.
- Temkin: 1.5° = 6 minutes.
- Imsak to Sabah: 20 minutes (30 minutes preferable).
- Day 12 minutes longer (sunrise 6 min earlier, sunset 6 min later; highest mountains of Kosovo).
- City offsets: Sharri +2, Ferizaj −1, Gjilan −1, Prishtina −1, Podujeva −1, Vushtrri −1, Presheva −2, base 0.
- Prepared and approved by BIK; official document for Kosovo and Presheva.

### What BIK does NOT document (in inspected text)
- Fajr depression angle.
- Isha depression angle.
- Asr juristic convention (Hanafi vs Shafi'i).
- Maghrib/Isha precaution margins.
- High-latitude rule.
- Machine-readable dataset or API.

### Licensing assessment
- BIK Takvim is an official document; **redistribution/integration authorization is NOT verified**.
- No written authorization has been obtained.
- **No BIK-derived dataset may be bundled** without explicit authorization.
- The drilonjaha/kohet-e-namazit-kosove-json repository (MIT) is third-party derived, cites BIK
  PDFs, claims identical yearly times (unverified), and is **not** an authoritative source; it is not
  bundled (classified `SYNTHETIC_TEST_DATA` / `UNVERIFIED_LEGACY_DATA`, retired from production).

---

## 5. NamazVakti API and Licensing Assessment

- Endpoint: `https://www.namazvakti.com/Main.php?cityID=20888` (Prishtina).
- Available: daily/monthly/yearly tables, yearly XML (365 rows), daily RSS, explanation PDFs.
- Methodology: NamazVakti's 1 Jan 2026 Fajr 05:24 matches Adhan MWL 18°; Maghrib 16:20 matches BIK
  published Maghrib (after Prishtina −1). It is an **astronomical calculation service**, not the
  official BIK table.
- **Redistribution rights: NOT verified.** The XML endpoint is undocumented and must not be assumed
  to be a stable public API. No offline storage or APK bundling is authorized.
- Role: comparison/secondary source only. Not bundled.

---

## 6. Adhan Fallback Assessment

Engine: Adhan 1.2.1 (`com.batoulapps.adhan:adhan:1.2.1`), Apache 2.0 (verified, attributed in
`THIRD_PARTY_NOTICES.md`).

- Supported methods: MWL (18/17), Egyptian (19.5/17.5), Karachi (18/18), Umm Al-Qura (18.5/19),
  ISNA (15/15), custom `OTHER` with configurable angles.
- Asr: Shafi'i/Standard (factor 1) or Hanafi (factor 2).
- High-latitude rules: middle of night, seventh of night, twilight angle.
- Coordinates + timezone support; offline; no network.
- Limitations: cannot reproduce BIK's Temkin, city offsets, or 12-min longer day without custom
  post-processing; does not know BIK's unpublished Fajr/Isha angles or Asr convention; calculates
  user coordinates (not official city tables); Imsak only via offset (BIK 20 min vs app 10); cannot
  represent official Hijri announcements.
- Suitability: Kosovo = fallback/comparison only, not authoritative; Albania/North Macedonia =
  appropriate where no official table; Montenegro/Presheva/diaspora = appropriate with clear
  approximation labelling; high latitudes must be explicitly configured and tested.

---

## 7. Explicitly Unresolved Parameters

The following remain unresolved and must **not** be fabricated or silently activated:

| Parameter | Status | Reason |
|---|---|---|
| Fajr depression angle | UNVERIFIED | BIK does not document; third-party fitted values (18°, 18.5°) are not authoritative |
| Isha depression angle | UNVERIFIED | BIK does not document; third-party fitted values (16.5°, 17°) are not authoritative |
| Asr convention | UNVERIFIED | BIK does not document Hanafi vs Shafi'i |
| Maghrib/Isha precaution margins | UNVERIFIED | BIK does not document exact margins |
| Imsak interval | MISMATCH (10 app vs 20 BIK) | BIK documents 20 min; app uses 10 min convention |
| Temkin application | UNVERIFIED (documented 1.5°/6 min but not applied) | BIK documents; app stores as metadata only |
| City offsets application | UNVERIFIED (documented but not applied) | BIK documents; app displays but does not apply |
| High-latitude rule | UNVERIFIED (low confidence) | Only one high-latitude location tested |
| BIK redistribution authorization | BLOCKED | No written authorization |
| NamazVakti redistribution rights | BLOCKED | Undocumented endpoint |
| North Macedonia official annual dataset | UNAVAILABLE | No documented machine-readable annual dataset found |
| Montenegro official annual methodology | UNAVAILABLE | No documented annual methodology found |
| Albania Fajr/Isha angles in KMSH text | UNVERIFIED | KMSH 2026 calendar uses Tirana reference + city offsets but does not document angles |

---

## 8. Recommended Implementation Specification (future, authorized phase only)

No implementation is authorized by this report. If and when authorized (after methodology + licensing
verification), the recommended sequence is:

1. Verify and extract official BIK data directly from BIK PDFs (year-specific).
2. Define dataset schema + provenance metadata (document title, publisher, URL, publication date,
   extraction method, schema version, verification date, checksums).
3. Integrate Kosovo official data as `EXACT_PUBLISHED_TABLE` (year-specific, labelled official).
4. Tune astronomical profiles for other regions against their official sources where available.
5. Add fallback + approximation labelling for missing data.
6. Keep Temkin/city offsets as documented BIK values (stored, not recalculated).
7. Correct Imsak to the BIK 20-min interval (or document why 10 min is retained).
8. Preserve all manual preferences; regional proposal/confirmation remains the only activation path;
   no profile labelled official without verified evidence.

Constraints for any future implementation: no unverified parameters activated; no unauthorized data
bundled; no silent preference changes; no profile labelled official without verified evidence.

---

## 9. Risks and User-Facing Transparency Requirements

- **Risk:** users may assume the current times are official BIK times. The app already labels the
  regional profile `APPROXIMATION_ONLY` and the neutral resolver profiles `UNVERIFIED`, and Phase 3.25
  added a transparency section disclosing the 10-min Imsak, non-applied Temkin/city offsets, and
  source provenance. This is the minimum acceptable disclosure; further transparency (PROP-001..008)
  is proposed but optional.
- **Risk:** changing Imsak from 10 to 20 min would visibly shift Imsak and could confuse users;
  requires authorization + user-facing explanation.
- **Risk:** applying Temkin/city offsets would change every prayer time for Kosovo users; requires
  authorization + verification + disclosure.
- **Risk:** D1 (regional confirmation persistence loss) remains unresolved; decisions may not be
  durable on all devices. Carried forward.
- **Transparency requirement:** never present an approximation as an official BIK value; never label
  an unverified profile as verified/official; always show the active method, angles, Asr, Imsak,
  high-lat, location, timezone, and source provenance (as Phase 3.25 now does, with the documented
  gaps T1–T5).

---

## 10. D1 Persistence Risk Carried Forward

Phase 3.26.1 investigated and found the root cause **not established**; Phase 3.26.2 added
observability (logging + corruption handler returning empty prefs) and 9 regression tests, but did
**not** resolve D1. D1 remains **NOT RESOLVED**. Any future authorized implementation phase must
address on-device persistence durability before relying on recorded regional decisions. No regional
profile may be activated based on a decision that is not durably persisted.

---

## 11. Final List of Decisions Requiring Product-Owner Approval

1. Whether to pursue written BIK authorization for bundling BIK-derived datasets (METH-SRC-002/003).
2. Whether to pursue NamazVakti redistribution rights or treat it strictly as comparison-only
   (METH-SRC-007/008).
3. Whether to change Imsak from 10 to 20 minutes (METH-004) and how to communicate it.
4. Whether to apply BIK Temkin (1.5°/6 min) and city offsets (METH-005, METH-007, METH-010).
5. Whether to adopt BIK's (undocumented) Fajr/Isha angles once a reliable source is found, or retain
   the provisional 18°/16.5° with clear approximation labelling (METH-001, METH-002).
6. Whether to retain Hanafi Asr as the default or make it explicitly user-selected (METH-003).
7. Whether to address high-latitude handling for diaspora locations (METH-006).
8. Whether to authorize any Prayer Engine integration at all, given the UNVERIFIED status of all
   profiles (ENGINE-001 gate).
9. Whether to promote any PROP-001..015 transparency improvement to mandatory (currently PROPOSED).
10. Whether to allocate effort to resolve D1 (regional confirmation persistence) before or after
    methodology verification.

No implementation is authorized by this report. All regional profiles remain UNVERIFIED. No profile
is labelled official. No calculation parameter was changed. No dataset was bundled. No commit, push,
deploy, publish, or release was performed. No Phase 3.28 or implementation work was started.