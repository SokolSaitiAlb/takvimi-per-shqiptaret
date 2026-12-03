# Takvimi për Shqiptarët — Prayer Times Methodology Audit

## A. Executive Summary

This audit investigated the authoritative prayer-time methodology for Takvimi për shqiptarët. It inspected the current Android implementation, primary BIK publications, NamazVakti's Prishtina profile, a third-party Kosovo JSON dataset, official Albanian and North Macedonian sources, Montenegrin sources, and the Adhan astronomical engine.

Key findings:

1. Kosovo's authoritative source is the annual Takvim published by Kryesia e Bashkësisë Islame e Republikës së Kosovës (BIK). The 2026 Takvim states that it is an official document for Kosovo and Presheva and is prepared and approved by BIK.
2. The BIK 2026 Takvim documents a reference coordinate of 42.5° N, 21.0° E, a Temkin of 1.5° (6 minutes), Imsak 20 minutes before Sabah, a 12-minute longer day (sunrise 6 minutes earlier and sunset 6 minutes later, using the highest mountains of Kosovo as the criterion), and city-specific minute offsets.
3. The BIK 2026 Takvim does not explicitly document Fajr/Isha depression angles, Hanafi/Shafi'i Asr, or Maghrib/Isha precaution margins in the inspected text. Third-party fitted values (18°/17°, 18.5°/16.5°, and various minute margins) are therefore not officially verified by this audit.
4. NamazVakti Prishtina (`cityID=20888`) provides coordinates 42.6631 N, 21.1656 E, timezone `Europe/Belgrade`, Qibla 137.85°, daily/monthly/yearly tables, and yearly XML. Its times differ from the BIK table by several minutes and it is best treated as a secondary comparison source, not the primary source.
5. The third-party repository `drilonjaha/kohet-e-namazit-kosove-json` is MIT-licensed and cites BIK PDFs, but its claim that prayer times are identical every year is not sufficiently proven and conflicts with solar astronomy. It should not be treated as an independently verified dataset.
6. The current app uses Adhan 1.2.1 with MWL (18°/17°) and a fixed 10-minute Imsak offset. This is an astronomical approximation, not the official BIK table.
7. For diaspora and countries without official tables, an astronomical engine is appropriate, provided its method and limitations are transparent.
8. Recommended approach: Kosovo uses verified year-specific official BIK data; other regions use documented astronomical profiles; approximation is clearly labeled when neither official data nor reliable location data is available.

No implementation was performed. No source code, Gradle configuration, dependency, JSON dataset, calculation, notification, or readiness contract was changed.

## B. Existing Implementation Inventory

| Area | Current implementation | Source file | Known limitations |
|---|---|---|---|
| Calculation engine | Adhan 1.2.1 (`com.batoulapps.adhan`) | `app/src/main/java/com/example/engine/AstronomicalPrayerProvider.kt` | Astronomical approximation; no official BIK table integration |
| Calculation profiles | MWL 18°/17°, regional Kosovo 18°/16.5°, Egyptian, ISNA, Karachi, Umm Al-Qura | `app/src/main/java/com/example/engine/PrayerCalculationProfile.kt` | Provisional angles are not officially verified |
| Asr | Hanafi or Standard (Shafi'i) via Adhan `Madhab` | `AstronomicalPrayerProvider.kt` | BIK does not explicitly document Asr convention in inspected text |
| Imsak | Fixed interval before Fajr, default 10 minutes | `AstronomicalPrayerProvider.kt`, `AdhanExtensions.kt` | BIK documents 20 minutes between Imsak and Sabah |
| Sunrise/sunset | Adhan solar calculation | `AstronomicalPrayerProvider.kt` | BIK applies Temkin and mountain-horizon adjustments |
| Timezone | `ZoneId` passed to provider; city metadata uses `Europe/Belgrade`, `Europe/Tirane`, `Europe/Skopje` | `CanonicalDayPrayerTimes.kt`, city metadata | Must be verified for DST transitions |
| DST | Delegated to `ZoneId`/`TimeZone` | `AstronomicalPrayerProvider.kt` | Not independently tested in this audit |
| Coordinates | City-level coordinates from canonical city metadata | `data/cities.json`, dataset metadata | City-level, not user-specific |
| Offline datasets | 2026-only JSON for six cities, classified `ASTRONOMICAL_MWL` | `app/src/main/assets/datasets/*/` | No official BIK dataset; only 2026 |
| Regional Kosovo profile | Metadata-only profile, status `APPROXIMATION_ONLY`, city offsets, Temkin 1.5° | `app/src/main/java/com/example/engine/profiles/KosovoRegionalPrayerProfile.kt` | Not an official BIK table |
| Kosovo city offsets | Sharri +2, Ferizaj -1, Gjilan -1, Prishtina -1, Podujeva -1, Vushtrri -1, Presheva -2, base 0 | `KosovoRegionalPrayerProfile.kt` | Documented in BIK PDF |
| Settings | Calculation method persisted as string, default MWL | `PrayerPreferencesManager.kt` | No provenance metadata |

## C. Official BIK Source Investigation

Primary source:

- Title: `TAKVIM 1447-1448 KALENDAR 2026`
- Publisher: Kryesia e Bashkësisë Islame e Republikës së Kosovës (BIK)
- URL: `https://dituriaislame.com/wp-content/uploads/2026/01/takvimi2026vaktet.pdf`
- Page/reference: "SHËNIME HYRËSE RRETH PJESËS KALENDARIKE"
- Authority: Official
- Also available through: `https://bislame.net/takvimi/`

Documented methodology from the 2026 Takvim:

- Imsak and prayer times are calculated based on 42.5° latitude and 21° longitude.
- Temkin is 1.5°, corresponding to 6 minutes.
- Irtifa was determined in the westernmost part of Kosovo (Deçan).
- Imsak marks the end of suhoor and the beginning of fasting.
- Sabah begins 20 minutes after Imsak and continues until sunrise.
- It is preferable to pray Sabah 30 minutes after Imsak.
- Sunrise ends Sabah time.
- Dhuhr begins at midday and continues until Asr.
- Asr begins in the afternoon and continues until Maghrib.
- Maghrib begins at sunset and continues until Isha.
- Isha begins in the evening and continues until Imsak.
- Eid prayer is set 45 minutes after sunrise.
- The day is 12 minutes longer than other astronomical calendars because sunrise is calculated 6 minutes earlier and sunset 6 minutes later, using the highest mountains of Kosovo as the criterion for both sunrise and sunset.
- City differences: Sharri +2 min; Ferizaj -1 min; Gjilan -1 min; Prishtina -1 min; Podujeva -1 min; Vushtrria -1 min; Presheva -2 min.
- The Takvim is prepared and approved by BIK and is considered an official document for Kosovo and Presheva.
- The 2026 Takvim states that its preparation followed a combined approach between Islamic Sharia principles and scientific astronomical criteria, and that it relied not only on official data from the Islamic Community of Turkey but also on the long practical experience of Hajrullah ef. Hoxha.

2025 Takvim:

- URL: `https://dituriaislame.com/wp-content/uploads/2025/01/takvimi2025.pdf`
- The 2025 document contains the same methodology text: 42.5°/21°, Temkin 1.5° (6 min), Deçan irtifa, 20-minute Imsak-Sabah interval, 12-minute longer day, and the same city offsets.
- Authority: Official

Unresolved official parameters:

- The inspected BIK PDFs do not explicitly state Fajr or Isha depression angles.
- They do not explicitly state Hanafi or Shafi'i Asr.
- They do not explicitly state Maghrib or Isha precaution margins.
- They do not provide a machine-readable dataset or API.

BIK also publishes daily prayer times on `https://bislame.net/namazet/` and has launched mobile applications. The daily page is a presentation layer, not a documented API.

## D. NamazVakti Investigation

Investigated URL:

`https://www.namazvakti.com/Main.php?cityID=20888`

Identified location:

- Prishtine (Prishtina), Kosovo
- Coordinates: 42.6631 N, 21.1656 E
- Timezone: `Europe/Belgrade`
- Qibla angle: 137.85°
- Magnetic declination: 5.22°

Available interfaces:

- Daily prayer times
- Monthly times: `https://www.namazvakti.com/Monthly.php?cityID=20888`
- Yearly times: `https://www.namazvakti.com/Yearly.php?cityID=20888`
- Yearly XML: `https://www.namazvakti.com/XML.php?cityID=20888`
- Daily RSS: `https://www.namazvakti.com/DailyRSS.php?cityID=20888`
- Explanation PDFs linked from the page, including `documents/VakitlerinAciklamalariEN.pdf`, `documents/MuhimAciklama.NVENG.pdf`, and `documents/Son_Teknoloji.ENYAY.pdf`

Yearly XML:

- The XML contains 365 `prayertimes` rows for day-of-year 0 through 364.
- Attributes include latitude, longitude, timezone offset, DST start/end, Qibla angle, and magnetic declination.
- It is an undocumented interface and should not be assumed to be a stable public API.

Methodology assessment:

- NamazVakti provides far more granular times than BIK's published table, including Imsak, Fajr, sunrise/Tulu, Ishraq, Dhuhr, Asr, Asr Thani, Maghrib, Isha, and Isha Thani.
- The XML's second column for 1 January 2026 is 05:24, which matches an Adhan MWL calculation (18° Fajr) for Prishtina coordinates. The first column is 05:08, 16 minutes earlier.
- NamazVakti's Maghrib for 1 January 2026 is 16:20, matching the BIK published Maghrib after the Prishtina -1 minute offset. Its Isha is 17:48/17:59, close to the Adhan MWL value rather than the BIK published Isha.
- NamazVakti is therefore an astronomical calculation service, not the official BIK table. It is useful for comparison and for locations or dates where official data is unavailable, but it should not be labeled as an official BIK source.

Important distinction:

- `cityID=32` is Tirana, Albania.
- `cityID=20888` is Prishtina, Kosovo.
- The two profiles must not be confused.

## E. Methodology Comparison

Representative comparison for Prishtina, 1 January 2026 (all times Europe/Belgrade):

| Prayer | BIK official (Prishtina, -1 min) | NamazVakti XML | Adhan MWL 18°/17°, Hanafi | Difference BIK vs NamazVakti | Difference BIK vs Adhan |
|---|---:|---:|---:|---:|---:|
| Imsak | 05:20 | 05:08 | 05:14 (app convention, -10 min) | 12 min | 6 min |
| Fajr/Sabah | 05:40 | 05:24 | 05:24 | 16 min | 16 min |
| Sunrise | 07:02 | 07:00 | 07:06 | 2 min | -4 min |
| Dhuhr | 11:43 | 11:29 | 11:39 | 14 min | 4 min |
| Asr | 14:04 | 13:55 | 14:31 | 9 min | -27 min |
| Maghrib | 16:20 | 16:20 | 16:12 | 0 min | 8 min |
| Isha | 17:59 | 17:48/17:59 | 17:49 | 11/0 min | 10 min |

Interpretation:

- BIK and NamazVakti agree on Maghrib for this date.
- Fajr, Dhuhr, Asr, and Isha differ by 9 to 27 minutes.
- The BIK Asr is earlier than the Adhan Hanafi Asr by 27 minutes, suggesting that BIK does not use Hanafi Asr or applies a different solar model.
- The BIK Maghrib is 8 minutes later than Adhan MWL, consistent with the documented Temkin/height adjustment.
- The BIK Isha is 10 minutes later than Adhan MWL, consistent with a precaution margin, but the exact margin is not documented in the inspected PDF.

Officially documented BIK parameters:

- Reference coordinate: 42.5° N, 21.0° E
- Temkin: 1.5° = 6 minutes
- Imsak to Sabah: 20 minutes
- Day length: 12 minutes longer than standard astronomical day
- City offsets as listed above

Parameters not officially documented in the inspected BIK text:

- Fajr depression angle
- Isha depression angle
- Asr juristic convention
- Maghrib/Isha precaution margins
- High-latitude rule

Third-party fitted values found during research:

- Ezanım: MWL with maghrib +7 and isha +9 minutes, fitted to the Kosovo calendar.
- Waqtazan: Fajr -2, Sunrise -6, Dhuhr +4, Asr +6, Maghrib +8, Isha +17 minutes.
- SalaahDaily: Kosovo fitted method uses Fajr 18.5°, Isha 16.5°, with maghrib +7 and isha +9 minutes.
- drilonjaha repository: Fajr 18°, Isha 17°, Temkin 1.5°.

These fitted values are useful approximations but are not authoritative BIK parameters.

## F. Third-Party Dataset Verification

Repository: `https://github.com/drilonjaha/kohet-e-namazit-kosove-json`

License: MIT, with data attribution to BIK.

Contents:

- `kosovo-prayer-times.json` (114 KB)
- `kosovo-prayer-times.min.json` (69 KB)
- `kosovo-prayer-times.csv` (24 KB)
- `README.md`
- `LICENSE`

Claimed methodology:

- Fajr 18°
- Isha 17°
- Temkin 1.5° (6 minutes)
- Fajr offset from Imsak: 20 minutes
- Reference city: Deçan
- City offsets: Sharri +2, Ferizaj -1, Gjilan -1, Prishtina -1, Podujeva -1, Vushtrri -1, Presheva -2

Claimed verification:

- The repository compares 2025 and 2026 BIK PDFs and asserts that prayer times are identical every year.
- It documents extraction using `pdfplumber`.

Assessment:

- The repository correctly cites BIK PDFs and city offsets.
- Its claim that prayer times are identical every year is not independently verified. Solar position depends on the day of the year, but calendar dates shift relative to the solar year in leap years and the equation of time varies; minute-level identity across years cannot be assumed without independent verification.
- The repository does not document Fajr/Isha angle provenance from BIK; the 18°/17° values are inferred.
- The repository does not include official BIK provenance metadata, schema versioning, or licensing clarification beyond MIT plus attribution.
- Recommendation: treat as third-party derived, not authoritative. If used, it must be re-verified against BIK PDFs and clearly labeled as derived.

## G. Astronomical Engine Evaluation

Engine: Adhan 1.2.1 (`com.batoulapps.adhan`), Apache 2.0.

Capabilities:

- Calculation methods: MWL, Egyptian, Karachi, Umm Al-Qura, ISNA, and custom `OTHER` with configurable angles.
- Asr: Shafi'i/Standard or Hanafi.
- High-latitude rules: middle of the night, seventh of the night, twilight angle.
- Coordinates and timezone support.
- Offline operation.
- Maintained open-source library.

Limitations for this project:

- It cannot reproduce BIK's Temkin, city offsets, or mountain-horizon adjustments without custom post-processing.
- It does not know BIK's unpublished Fajr/Isha angles or Asr convention.
- It calculates user coordinates, not official city tables.
- It provides Imsak only if derived by offset; BIK documents a 20-minute Imsak-Sabah interval, while the app currently uses 10 minutes.
- It cannot represent official Hijri calendar announcements.

Suitability:

- Kosovo: appropriate as fallback or comparison, not as the authoritative source.
- Albania and North Macedonia: appropriate where no official city table is available, but should be tuned to official sources if possible.
- Montenegro, Presheva, and diaspora: appropriate, with clear approximation labeling.
- High latitudes: Adhan's high-latitude rules must be explicitly configured and tested.

## H. Comparative Validation Matrix

Representative comparison for Prishtina, 1 January 2026:

| City | Date | Prayer | Official BIK | NamazVakti | Adhan MWL 18/17 | Difference |
|---|---|---|---:|---:|---:|---:|
| Prishtina | 2026-01-01 | Imsak | 05:20 | 05:08 | 05:14 | 12 / 6 min |
| Prishtina | 2026-01-01 | Fajr/Sabah | 05:40 | 05:24 | 05:24 | 16 / 16 min |
| Prishtina | 2026-01-01 | Sunrise | 07:02 | 07:00 | 07:06 | 2 / -4 min |
| Prishtina | 2026-01-01 | Dhuhr | 11:43 | 11:29 | 11:39 | 14 / 4 min |
| Prishtina | 2026-01-01 | Asr | 14:04 | 13:55 | 14:31 | 9 / -27 min |
| Prishtina | 2026-01-01 | Maghrib | 16:20 | 16:20 | 16:12 | 0 / 8 min |
| Prishtina | 2026-01-01 | Isha | 17:59 | 17:48 | 17:49 | 11 / 10 min |

For other dates, BIK official values are available in the 2026 Takvim PDF but were not transcribed into this audit. No values were invented. A production implementation must extract and verify them directly from the official PDF.

## I. Proposed Offline Data Architecture

Recommended, but not implemented, architecture:

### Kosovo
- Use year-specific official BIK datasets after direct verification against BIK PDFs.
- Store each year as a separate, versioned JSON file.
- Include source metadata: document title, publisher, URL, publication date, extraction method, schema version, and verification date.
- Include city offsets and Temkin as documented BIK values.
- Label the dataset as official and year-specific.

### Albania and North Macedonia
- Prefer official annual calendars from KMSH and BFI where available.
- KMSH provides a 2026 calendar with Tirana reference coordinates and city offsets.
- BFI provides daily prayer times on its website but no documented machine-readable annual dataset was found in this audit.
- Where official tables are unavailable, use astronomical calculation with documented profiles.

### Montenegro, Presheva, and diaspora
- Use astronomical calculation with location, coordinates, timezone, and documented calculation profile.
- Label results as calculated/approximate.
- Allow manual adjustment where appropriate.

### Fallback
- If official data is missing, use astronomical calculation.
- If location is unreliable, use a clearly labeled default profile and allow manual selection.
- Never present an approximation as an official BIK value.

### Architecture constraints
- The dataset must not become a competing source of truth. It should be an input to the existing prayer-time engine, with explicit source metadata.
- Frozen contracts must remain unchanged.
- Yearly datasets, leap years, DST, missing dates, and schema versioning must be handled explicitly.
- Dataset integrity should be verified with checksums and source citations.

## J. Decision Matrix

| Strategy | Accuracy | Offline | Maintenance | Authority | Recommendation |
|---|---|---|---|---|---|
| NamazVakti yearly XML | High for its own calculation | Yes | Medium | Secondary/commercial | Comparison and fallback only |
| BIK annual JSON | Highest for Kosovo | Yes | High | Official | Primary source for Kosovo |
| Astronomical engine | Medium | Yes | Low | Calculated | Diaspora and fallback |
| Hybrid model | Highest where official data exists | Yes | Medium | Mixed, labeled | Recommended |

## K. Unresolved Questions

1. BIK does not explicitly document Fajr/Isha angles or Asr convention in the inspected PDFs.
2. BIK does not explicitly document Maghrib/Isha precaution margins.
3. The exact BIK calculation method for Temkin beyond sunrise/sunset is not fully specified.
4. The claim that BIK times are identical every year is not independently verified.
5. North Macedonia's BFI does not appear to publish a documented machine-readable annual dataset.
6. Albania's KMSH calendar uses city offsets but does not explicitly document Fajr/Isha angles in the inspected text.
7. Montenegro's official Islamic community provides prayer times, but a documented annual methodology was not found in this audit.
8. The appropriate handling of high latitudes and polar regions is not addressed by BIK.

## L. Final Recommendation

1. What should be the authoritative prayer-time source for Kosovo?
   - The annual BIK Takvim, verified directly against official BIK PDFs.

2. Should Kosovo use a year-specific BIK JSON dataset?
   - Yes, after direct extraction and verification. It must be labeled as official and year-specific.

3. Is NamazVakti suitable as a primary source, secondary source or comparison source?
   - Secondary/comparison source only. It is useful for validation and fallback, but it is not the official BIK table.

4. Should the application use an astronomical engine for diaspora?
   - Yes, with transparent method labeling and manual adjustment support.

5. Which Fajr and Isha parameters are officially verified?
   - None beyond the BIK reference coordinate and Temkin. Fajr/Isha angles remain unresolved.

6. Which Asr convention should be used?
   - BIK does not document this in the inspected text. The provisional Hanafi setting should remain provisional until verified.

7. How should Imsak be represented?
   - As a distinct time, with the BIK-documented 20-minute interval between Imsak and Sabah. The current 10-minute app convention should be revisited.

8. Should city-specific adjustments be stored or calculated?
   - Stored as documented BIK offsets. They should not be recalculated.

9. How should the application behave when official data is missing?
   - Fall back to astronomical calculation with clear approximation labeling.

10. What is the safest implementation sequence after methodology approval?
    - First verify and extract official BIK data.
    - Then define schema and provenance metadata.
    - Then integrate Kosovo official data.
    - Then tune astronomical profiles for other regions.
    - Finally add fallback and approximation labeling.

## M. Sources and Evidence

Primary sources:

- BIK 2026 Takvim PDF: `https://dituriaislame.com/wp-content/uploads/2026/01/takvimi2026vaktet.pdf`
- BIK 2025 Takvim PDF: `https://dituriaislame.com/wp-content/uploads/2025/01/takvimi2025.pdf`
- BIK Takvim page: `https://bislame.net/takvimi/`
- BIK daily prayer times: `https://bislame.net/namazet/`
- NamazVakti Prishtina: `https://www.namazvakti.com/Main.php?cityID=20888`
- NamazVakti yearly XML: `https://www.namazvakti.com/XML.php?cityID=20888`
- KMSH 2026 calendar: `https://www.kmsh.al/wp-content/uploads/2026/01/Kalendari-KMSH-2026.pdf`
- BFI (North Macedonia): `https://bfi.mk/`
- Montenegro prayer times portal: `https://www.monteislam.com/vaktija`
- drilonjaha/kohet-e-namazit-kosove-json: `https://github.com/drilonjaha/kohet-e-namazit-kosove-json`

Supporting comparisons:

- Ezanım Kosovo methodology: `https://ezanim.app/prayer-times/kosovo`
- Waqtazan methodology: `https://waqtazan.com/en/methodology`
- SalaahDaily methods: `https://salaahdaily.com/methods/`
- Adhan library 1.2.1: `com.batoulapps.adhan:adhan:1.2.1`

Computational evidence:

- Adhan 1.2.1 calculations were run locally for Prishtina coordinates (42.6629 N, 21.1655 E) and reference coordinates (42.5 N, 21.0 E) for 1 January 2026.
- NamazVakti XML was inspected directly for 365 days.
- BIK PDF tables were inspected directly for methodology and representative values.

No production code, JSON file, dependency, or calculation was modified during this audit.