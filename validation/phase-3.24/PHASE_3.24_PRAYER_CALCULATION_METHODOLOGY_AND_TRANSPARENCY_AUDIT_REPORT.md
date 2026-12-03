# Phase 3.24 — Prayer Calculation Methodology & User-Facing Transparency Audit Report

Date: 2026-12-03
Type: **READ-ONLY audit** (documentation only). No source code, configuration, dependency, test,
resource, schema, build, or existing report was modified. No commit/push/deploy/publish.

Scope: audit the current prayer calculation methodology against the Phase 3.5 methodology audit and
the Phase 3.17 resolver, and audit how that methodology is (and is not) surfaced to users. Consolidate
methodology-verification and transparency work into an evidence-based status.

Classification legend: **VERIFIED** · **UNVERIFIED / PROVISIONAL** · **NOT IMPLEMENTED** ·
**NOT TESTED** · **BLOCKED**.

---

## 1. Continuity Inspection

Inspected (read-only):
- `validation/phase-3.17/PHASE_3.17_REGIONAL_PRAYER_CONFIGURATION_RESOLVER_REPORT.md`
- `validation/phase-3.20/…RECOVERY_REPORT.md`, `phase-3.21`, `phase-3.22`, `phase-3.23`
- `validation/prayer-methodology-audit/FINAL_REPORT.md` (§A–§M)
- `docs/PRAYER_CALCULATION_SPEC.md`, `docs/LICENSE_REVIEW.md`, `docs/DATA_PROVENANCE.md`,
  `docs/ASSET_PROVENANCE.md`, `PRODUCTION_README.md`, `THIRD_PARTY_NOTICES.md`
- `engine/profiles/RegionalPrayerProfile.kt`, `KosovoRegionalPrayerProfile.kt`,
  `KosovoRegionalProfileResolver.kt`, `CanonicalPrayerContext.kt`, `AstronomicalPrayerProvider.kt`,
  `AdhanExtensions.kt`, `CanonicalPrayerCalculator.kt`, `PrayerEngine.kt`
- `ui/screens/HomeScreen.kt` (`CalculationMethodBottomSheet`), `ui/screens/SettingsScreen.kt`,
  `ui/components/RegionalProfileProposalCard.kt`, `ui/screens/setup/CalculationMethodScreen.kt`
- `data/preferences/PrayerPreferencesManager.kt`, `data/preferences/TimezoneDefaults.kt`
- `res/values/`, `values-en/`, `values-sq/strings.xml`

No Phase 3.24 audit existed before this run (no `validation/phase-3.24/` directory).

---

## 2. Current Calculation Methodology (as implemented)

Engine: Adhan 1.2.1 (`com.batoulapps.adhan:adhan:1.2.1`, Apache 2.0) via
`AstronomicalPrayerProvider` + `CanonicalPrayerCalculator`. Deterministic, offline, no network.

| Element | Implemented value | Source in code | BIK 2026 (official) | Status |
|---|---|---|---|---|
| Fajr angle | 18.0° (Kosovo regional) / 18.0° (MWL) | `PrayerCalculationProfile`, `KosovoRegionalPrayerProfile` | Not explicitly documented | **UNVERIFIED / PROVISIONAL** |
| Isha angle | 16.5° (Kosovo regional) / 17.0° (MWL) | same | Not explicitly documented | **UNVERIFIED / PROVISIONAL** |
| Asr | Hanafi (shadow factor 2) default, Shafi'i/Standard selectable | `AstronomicalPrayerProvider` (`Madhab`) | Not explicitly documented | **UNVERIFIED / PROVISIONAL** (Hanafi provisional) |
| Imsak | 10 minutes before Fajr (`imsakIntervalMinutes = 10`) | `AstronomicalPrayerProvider`, `AdhanExtensions.getImsak(offsetMinutes=10)`, `CanonicalDayPrayerTimes.imsakOffsetMinutes=10` | **20 minutes** before Sabah | **MISMATCH — app 10 vs BIK 20** |
| Maghrib | Pure astronomical sunset (−0.833°) | `AstronomicalPrayerProvider` | Sunset 6 min earlier + Temkin (12-min longer day) + city offsets | **MISMATCH — no Temkin/mountain-horizon applied** |
| Sunrise | Pure astronomical (−0.833°) | same | 6 min earlier than standard astronomical | **MISMATCH — no Temkin applied** |
| Temkin (1.5° = 6 min) | Defined as metadata (`temkinDegrees=1.5`, `temkinMinutes=6`) on `KosovoRegionalPrayerProfile` | profile model only | Documented by BIK | **NOT IMPLEMENTED in calculation** (metadata only) |
| City-specific offsets (Sharri +2, Ferizaj −1, Gjilan −1, Prishtina −1, Podujeva −1, Vushtrri −1, Presheva −2, base 0) | Stored on `KosovoRegionalPrayerProfile.regionalOffsetMinutes` | profile model only; used in `SettingsScreen` display | Documented by BIK | **NOT IMPLEMENTED in calculation** (display only) |
| High-latitude rule | Configurable (default "Middle of the night"); passed to Adhan `HighLatitudeRule` | `AstronomicalPrayerProvider`, `PrayerCalculationProfile` | Not addressed by BIK | IMPLEMENTED (configurable) |
| Timezone / DST | IANA `ZoneId` from canonical location context; DST delegated to `ZoneId` | `CanonicalPrayerContext`, `TimezoneResolver` | `Europe/Belgrade` for Prishtina | IMPLEMENTED; DST not independently tested in audit |
| Rounding | Half-up to nearest minute; monotonic order enforced | `CanonicalPrayerCalculator` / spec §4 | Not documented by BIK | IMPLEMENTED (app policy) |
| Isha Thani / second Isha | Not provided | — | Not in app | N/A |
| Hijri calendar | Tabular algorithm (2026 asset) | `assets/2026.json` | BIK official Hijri | Separate concern (not in scope) |

**Conclusion:** the app is an **astronomical approximation** (Adhan MWL 18/17 with a Kosovo variant 18/16.5) labelled `APPROXIMATION_ONLY` / `INDEPENDENT_ASTRONOMICAL_CALCULATION`. It does **not** apply BIK's Temkin, city offsets, or the 12-minute longer day, and uses a 10-minute Imsak instead of BIK's 20 minutes. No Fajr/Isha angle or Asr convention is officially verified by BIK.

---

## 3. User-Facing Transparency (as implemented)

### 3.1 Where methodology is shown
- `CalculationMethodBottomSheet` (HomeScreen ℹ️ button): shows active location (country • city, timezone), base method ("Muslim World League (MWL), with Takvimi custom config: Fajr 18° / Isha 16.5°"), technical summary (method, Fajr, Isha, Asr, timezone, coordinates, calculation source "Offline / canonical dataset"), and Kosovar methodology breakdown. **Does not show:** Imsak interval, Temkin/city offset application (they are not applied), source provenance (BIK vs Adhan), verification status, or the 10 vs 20 minute Imsak discrepancy.
- `SettingsScreen`: location card shows "Referencë Rajonale", `Statusi: APPROXIMATION_ONLY (Llogaritje Kosovë 18°/16.5° · Hanefi)", regional profile, city offset (displayed, not applied), GPS settings. **No** calculation-method editor in Settings (method is fixed at onboarding).
- `RegionalProfileProposalCard` (Phase 3.21): shows proposed profile name, region, **verification badge (UNVERIFIED/VERIFIED)**, the unverified note ("has not been verified and cannot be activated as an official regional calculation profile"), and the active method. This is the strongest transparency surface and correctly distinguishes active vs proposed.
- `CalculationMethodScreen` (onboarding): shows selected method, angles, Asr, high-lat, corrections, and the APPROXIMATION_ONLY status.
- `MoreScreen`: shows "Sabahu / Imsaku offset" slider (manual correction ±10 min) and other manual correction sliders — this is the only place an Imsak-related value is user-visible, and it is a manual correction, not the engine's 10-min interval.

### 3.2 What is transparent vs opaque
| Element | Transparent to user? | Notes |
|---|---|---|
| Calculation method name | Yes | Shown in bottom sheet + settings |
| Fajr/Isha angles | Yes (Kosovo) | Shown; labelled as approximation |
| Asr madhhab | Yes | Shown |
| High-latitude rule | Yes (technical summary) | Shown |
| Timezone / coordinates | Yes | Shown |
| Regional profile + offsets | Partially | Offset shown in settings; **not applied** to times (misleading) |
| Verification status (UNVERIFIED) | Yes (proposal card + settings) | Correctly labelled |
| Imsak interval (10 min) | **No** | Only in internal `CalculationMetadata` / debug log |
| Temkin (6 min) | **No** (metadata only) | Not applied; not shown |
| Source provenance (BIK vs Adhan MWL) | **No** | Only "Offline / canonical dataset" and "APPROXIMATION_ONLY" |
| BIK 20-min Imsak discrepancy | **No** | Not disclosed |
| Provisional nature of 18/16.5 angles | Partial | "APPROXIMATION_ONLY" label, but no explicit "not officially verified by BIK" statement |

### 3.3 Transparency gaps (audit findings)
1. **GAP-T1:** The engine's 10-minute Imsak interval is never shown; BIK documents 20 minutes. Users cannot see or understand this difference.
2. **GAP-T2:** City-specific offsets (`regionalOffsetMinutes`) and Temkin are displayed as metadata in Settings but **are not applied** to any prayer time. The UI implies they affect results; they do not.
3. **GAP-T3:** No source-provenance statement (BIK official vs Adhan astronomical approximation) is shown. "APPROXIMATION_ONLY" is present but does not name the source or the discrepancy.
4. **GAP-T4:** The provisional nature of the Fajr/Isha angles (not BIK-verified) is not explicitly stated; only the generic approximation label exists.
5. **GAP-T5:** `CalculationMetadata` (angles, Imsak offset, location source, profile) is internal/debug-only; no user-facing "how this time was calculated" detail.

---

## 4. Source & Licensing Status (audit)

### 4.1 Sources
| Source | Role in app | License / rights | Status |
|---|---|---|---|
| BIK annual Takvim (2025/2026 PDF) | Documented methodology reference (Temkin, offsets, Imsak 20 min, reference coord 42.5/21.0) | Official BIK document; **redistribution/integration authorization NOT verified** | **BLOCKED** for bundling; methodology referenced only |
| NamazVakti (`cityID=20888`) | Secondary comparison; undocumented XML endpoint | No verified redistribution rights | **BLOCKED** for bundling; comparison only |
| drilonjaha/kohet-e-namazit-kosove-json | Not bundled (classified `SYNTHETIC_TEST_DATA` / `UNVERIFIED_LEGACY_DATA`, retired) | MIT (third-party derived) | Not used in production |
| Adhan 1.2.1 | Astronomical engine (MWL, angles, Asr, high-lat) | Apache 2.0 — verified | **VERIFIED** |
| timezone-boundary-builder 2026f | Offline coordinate→IANA zone | ODbL 1.0 data + MIT tooling | **VERIFIED** (NOTICE.txt) |
| OpenStreetMap | Mosque POI | ODbL 1.0 | **VERIFIED** |
| Quran (Tanzil, Ahmeti/Mehdiu) | Reader content | Public Domain / permission granted | **VERIFIED** |
| Audio adhan (Rabeh Ibn Darah) | Removed in P3.2; system sound used | UNVERIFIED → quarantined | **VERIFIED** removed |
| Original assets (icons, illustrations, vectors) | Project proprietary | All rights reserved to project | **VERIFIED** |

### 4.2 Licensing gaps
- **GAP-L1:** BIK redistribution/integration authorization unverified (written authorization required before bundling any BIK-derived dataset).
- **GAP-L2:** NamazVakti redistribution/commercial-use rights unverified (endpoint access ≠ rights).
- **GAP-L3:** No official machine-readable BIK dataset exists; extraction from PDF would require separate authorization and verification.

---

## 5. Regional Profile Status (audit)

- `RegionalPrayerConfigurationResolver.classify()` produces only `UNVERIFIED` profiles with **all** parameter fields null (`fajrAngle`, `ishaAngle`, `asrMadhab`, `imsakOffsetMinutes` all null). No verified profile exists anywhere in the codebase.
- `KosovoRegionalPrayerProfile` carries `RegionalProfileStatus.APPROXIMATION_ONLY` and documented city offsets/Temkin as **metadata**, not applied calculation inputs.
- `RegionalProfileProposalCard` correctly labels UNVERIFIED and offers no accept action for unverified profiles (Phase 3.21).
- No profile is labelled official, authoritative, approved, or verified anywhere in the UI or data.

---

## 6. User-Facing Transparency vs. Methodology: Gap Summary

| # | Gap | Severity | Affected surface | Recommendation (documentation only) |
|---|---|---|---|---|
| T1 | Imsak interval (10 min) not shown; BIK documents 20 min | High | HomeSheet, Settings, MoreScreen | Surface the interval; reconcile or document the discrepancy |
| T2 | City offsets & Temkin displayed but **not applied** | High | Settings location card | Either apply them (requires methodology authorization) or relabel as "documented BIK metadata, not applied" |
| T3 | No source provenance (BIK vs Adhan) | Medium | Bottom sheet, settings | Add a "Source: astronomical calculation (Adhan), not official BIK table" statement |
| T4 | Provisional angles not explicitly stated | Medium | Bottom sheet, onboarding | State "Fajr/Isha angles are provisional; BIK does not publish them" |
| T5 | `CalculationMetadata` internal only | Low | Debug/log | Optionally surface as "calculation details" (read-only) |
| L1 | BIK redistribution authorization unverified | Critical (blocks bundling) | — | Obtain written authorization before any BIK dataset integration |
| L2 | NamazVakti rights unverified | High | — | Treat as comparison-only until verified |
| L3 | No machine-readable BIK dataset | High | — | Direct PDF extraction + verification + authorization |

---

## 7. Classification of Audit Items

| Item | Classification |
|---|---|
| Adhan 1.2.1 Apache 2.0 suitability | VERIFIED |
| timezone-boundary-builder ODbL/MIT | VERIFIED |
| OSM ODbL attribution | VERIFIED |
| Quran content licensing | VERIFIED |
| Audio adhan removed (system sound) | VERIFIED |
| Original assets (icons/illustrations) | VERIFIED |
| Third-party library licenses (Apache 2.0 / BSD-2 / Play Terms) | VERIFIED |
| BIK methodology: Temkin 1.5°/6 min, reference coord 42.5/21.0, Imsak 20 min, city offsets, 12-min longer day | VERIFIED (documented in BIK 2025/2026 PDF) |
| BIK Fajr/Isha angles | UNVERIFIED (not documented) |
| BIK Asr convention | UNVERIFIED (not documented) |
| BIK Maghrib/Isha precaution margins | UNVERIFIED (not documented) |
| BIK high-latitude handling | NOT IMPLEMENTED / NOT ADDRESSED |
| BIK redistribution/integration authorization | BLOCKED (AWAITING EVIDENCE) |
| NamazVakti redistribution rights | BLOCKED (AWAITING EVIDENCE) |
| drilonjaha dataset | NOT USED (third-party derived; retired from production) |
| Regional profile verification statuses | VERIFIED (all UNVERIFIED, none activated) |
| Temkin/city offsets applied in calculation | NOT IMPLEMENTED (metadata/display only) |
| Imsak 10 vs 20 minute discrepancy | UNVERIFIED / MISMATCH (not disclosed to user) |
| Source provenance in UI | NOT IMPLEMENTED (gaps T3/T4) |
| Imsak interval shown to user | NOT IMPLEMENTED (gap T1) |
| `CalculationMetadata` user-facing | NOT IMPLEMENTED (gap T5) |

---

## 8. Recommended (documentation-only) next steps

These are recommendations for future authorized phases; no implementation was performed here:

1. Reconcile the Imsak interval (10 vs 20 min) — either change to 20 with documentation or
   explicitly document why 10 is retained. (METH-004)
2. Decide whether to apply BIK Temkin + city offsets, or relabel them as documented-but-not-applied
   metadata. If applied, requires methodology authorization. (METH-005, METH-007, METH-010)
3. Add source-provenance + provisional-angle statements to the calculation-method bottom sheet and
   settings (transparency gaps T3, T4). (PROP-003, PROP-004, PROP-007)
4. Surface the Imsak interval in the UI (gap T1). (PROP-006)
5. Obtain written BIK authorization before any BIK-derived dataset integration (METH-SRC-002/003).
6. Verify NamazVakti rights before any offline bundling (METH-SRC-007/008).
7. Keep all regional profiles `UNVERIFIED` until both methodology and licensing are satisfied; no
   profile may be activated or labelled official.

No changes were made to source, tests, configuration, schemas, or existing reports. No build/test was
run (read-only audit).

---

## 9. Audit completeness

- Methodology audit (Phase 3.5 + methodology-audit/FINAL_REPORT.md) re-inspected and its findings
  (BIK official, NamazVakti secondary, Adhan MWL, 10 vs 20 min Imsak, undocumented angles/Asr,
  Temkin + city offsets metadata-only) confirmed against current code.
- Calculation spec (`docs/PRAYER_CALCULATION_SPEC.md`) re-inspected: confirms 10-min Imsak and 18/16.5
  angles as app conventions, not BIK-verified.
- License review, data/asset provenance, third-party notices re-inspected: Adhan/timezone/OSM/Quran
  verified; BIK/NamazVakti unverified.
- UI transparency surfaces re-inspected: `CalculationMethodBottomSheet`, `SettingsScreen`,
  `RegionalProfileProposalCard`, `CalculationMethodScreen`, `MoreScreen`.
- All regional profiles confirmed UNVERIFIED with null parameters.
- No source-code modification, build, or test performed. No commit/push/deploy/publish.

**Outcome:** The methodology is a documented astronomical approximation (Adhan MWL with a Kosovo
variant) with several explicit mismatches against the official BIK Takvim (Imsak 10 vs 20 min; Temkin
and city offsets not applied; Maghrib without the 12-min longer day). User-facing transparency
correctly labels the regional profile `APPROXIMATION_ONLY`/`UNVERIFIED` but does not yet disclose the
Imsak interval, source provenance, or the provisional nature of the angles. No profile is official.
Methodology and licensing remain open prerequisites for any authorized engine integration.