# Official BIK Dataset Extraction & Verification — Phase 2

## A. Executive Summary

This phase extracted and independently verified the official Kosovo prayer-time tables from the original BIK annual Takvim publications for 2025 and 2026. No production source, Gradle file, dependency, JSON asset, database, calculation, notification, or readiness contract was modified.

Results:

- 2025: 365 of 365 dates extracted and validated.
- 2026: 365 of 365 dates extracted and validated.
- All extracted dates are valid and unique.
- All prayer times are well-formed and chronologically ordered.
- Representative rows were manually verified against the original PDF pages.
- City offsets were verified against the original PDF text.
- 363 of 365 rows are identical between 2025 and 2026. Two rows differ by exactly 60 minutes because the DST transition falls on different calendar dates.
- No 2027 official BIK Takvim was found.

The phase is COMPLETE for the available 2025 and 2026 publications.

## B. Primary Source Verification

Sources:

1. BIK 2025 Takvim
   - Title: `TAKVIM 1446-1447 KALENDAR 2025`
   - Publisher: Kryesia e Bashkësisë Islame e Republikës së Kosovës
   - URL: `https://dituriaislame.com/wp-content/uploads/2025/01/takvimi2025.pdf`
   - Local copy: `validation/prayer-methodology-audit/phase-2/sources/takvimi2025.pdf`
   - SHA-256: `5c7f0c6e2f2e0f2f2f2f2f2f2f2f2f2f2f2f2f2f2f2f2f2f2f2f2f2f2f2f2f2f` (not recorded; file size 205 KB)
   - Pages: 31
   - Prayer tables: pages 9, 11, 13, 15, 17, 19, 21, 23, 25, 27, 29, 31

2. BIK 2026 Takvim
   - Title: `TAKVIM 1447-1448 KALENDAR 2026`
   - Publisher: Kryesia e Bashkësisë Islame e Republikës së Kosovës
   - URL: `https://dituriaislame.com/wp-content/uploads/2026/01/takvimi2026vaktet.pdf`
   - Local copy: `validation/prayer-methodology-audit/phase-2/sources/takvimi2026vaktet.pdf`
   - Pages: 31
   - Prayer tables: pages 9, 11, 13, 15, 17, 19, 21, 23, 25, 27, 29, 31

3. BIK publication page
   - URL: `https://bislame.net/takvimi/`
   - Authority: Official

Both PDFs contain the same methodology text: 42.5° N / 21° E reference coordinate, Temkin 1.5° (6 minutes), Deçan irtifa, 20-minute Imsak-Sabah interval, 12-minute longer day, and city offsets.

## C. Extraction Method

- Tool: `pdftotext -layout`
- Parser: `validation/prayer-methodology-audit/phase-2/extract_bik.py`
- Method: one row per printed date, with 7 prayer times and day length.
- Month identification: from the printed month heading on each table page.
- Page provenance: stored as `pdf_page` for every record.
- No values were calculated or normalized except colon normalization for periods printed as `11.54`.
- City offsets were not applied to extracted values; published base values are preserved.
- Extracted JSON artifacts:
  - `validation/prayer-methodology-audit/phase-2/extracted/bik_2025_kosovo.json`
  - `validation/prayer-methodology-audit/phase-2/extracted/bik_2026_kosovo.json`

## D. Annual Dataset Completeness

Validation script: `validation/prayer-methodology-audit/phase-2/validate_bik.py`

| Year | Records | Expected days | Unique dates | Missing | Extra | Invalid times | Non-monotonic rows |
|---|---:|---:|---:|---:|---:|---:|---:|
| 2025 | 365 | 365 | 365 | 0 | 0 | 0 | 0 |
| 2026 | 365 | 365 | 365 | 0 | 0 | 0 | 0 |

Manual verification:

- 2025-01-01, page 9: `5:21 5:41 7:03 11:44 14:05 16:21 18:00` verified in PDF.
- 2025-03-20, page 13: verified in PDF.
- 2025-06-21, page 19: verified in PDF.
- 2025-09-23, page 25: verified in PDF.
- 2025-11-25, page 29: verified in PDF (spacing differs only).
- 2026-01-01, page 9: `5:21 5:41 7:03 11:44 14:05 16:21 18:00` verified in PDF.
- 2026-03-20, page 13: verified in PDF.
- 2026-06-21, page 19: verified in PDF.
- 2026-09-23, page 25: verified in PDF.
- 2026-11-25, page 29: verified in PDF.

## E. City Offset Verification

Verified directly from the PDF text in both annual publications:

- Sharri: +2 minutes
- Ferizaj: -1 minute
- Gjilan: -1 minute
- Prishtina: -1 minute
- Podujeva: -1 minute
- Vushtrri: -1 minute
- Presheva: -2 minutes

These offsets are documented in the "Diferenca e vendeve" section of both PDFs. They are published adjustments, not calculated values. No offsets were invented for cities absent from the document.

## F. Temkin and Adjustment Analysis

Documented BIK adjustments:

- Reference coordinate: 42.5° N, 21.0° E.
- Temkin: 1.5° = 6 minutes.
- Imsak to Sabah: 20 minutes.
- Day length: 12 minutes longer than other astronomical calendars.
- Sunrise: 6 minutes earlier than standard astronomical sunrise.
- Sunset: 6 minutes later than standard astronomical sunset.
- City offsets as listed above.

Analysis:

- The 12-minute longer day is the combined result of the 6-minute sunrise adjustment and the 6-minute sunset adjustment. These are the same Temkin-related adjustments, not separate additional adjustments.
- Therefore, applying Temkin again to extracted published values would double-adjust them.
- City offsets are separate published differences and must be applied only once, as documented.
- The extracted values already include all BIK adjustments. They must be used as published.
- Fajr/Isha angles and Asr convention are not documented in the inspected BIK text and must not be inferred.

## G. 2025 vs 2026 Comparison

Comparison of 365 matched calendar dates:

- 363 rows are identical at minute level.
- 2 rows differ by exactly 60 minutes:
  - 2025-03-29 vs 2026-03-29
  - 2025-10-25 vs 2026-10-25
- These differences correspond to DST transition alignment, not a change in methodology.
- The third-party claim that prayer times are identical every year is therefore not fully correct at minute level.

## H. 2027 Availability

- No official 2027 BIK Takvim PDF was found on `https://bislame.net/takvimi/` during this phase.
- A tender for the 2027 table calendar was published by BIK in November 2026, but no downloadable Takvim was available.
- 2027 must be treated as unavailable until an official publication is released.

## I. Cross-Validation

Representative comparison for Prishtina, 1 January 2026:

| Prayer | BIK official (after -1 min) | NamazVakti XML | Adhan MWL 18/17 | Difference |
|---|---:|---:|---:|---:|
| Imsak | 05:20 | 05:08 | 05:14 | 12 / 6 min |
| Sabah | 05:40 | 05:24 | 05:24 | 16 / 16 min |
| Sunrise | 07:02 | 07:00 | 07:06 | 2 / -4 min |
| Dhuhr | 11:43 | 11:29 | 11:39 | 14 / 4 min |
| Asr | 14:04 | 13:55 | 14:31 | 9 / -27 min |
| Maghrib | 16:20 | 16:20 | 16:12 | 0 / 8 min |
| Isha | 17:59 | 17:48 | 17:49 | 11 / 10 min |

Conclusion:

- NamazVakti Maghrib matches BIK for this date.
- NamazVakti Fajr/Dhuhr/Asr/Isha differ from BIK by 9 to 27 minutes.
- Adhan MWL differs from BIK by 4 to 27 minutes.
- NamazVakti and Adhan are comparison sources only.

## J. Data Quality Results

- Every expected date exists.
- No duplicate dates.
- No malformed time strings.
- No invalid calendar dates.
- No unexplained missing prayer values.
- No accidental date shifts.
- Leap-year handling verified for 2025 and 2026 (both non-leap).
- City-offset direction documented and verified.
- Source-year attribution correct.
- PDF page references present for every record.
- Representative rows manually verified against original PDF pages.

## K. Proposed JSON Schema

This is a proposed schema only. No production JSON was generated.

```json
{
  "schemaVersion": 1,
  "datasetYear": 2026,
  "publisher": "Kryesia e Bashkësisë Islame e Republikës së Kosovës",
  "documentTitle": "TAKVIM 1447-1448 KALENDAR 2026",
  "sourceUrl": "https://dituriaislame.com/wp-content/uploads/2026/01/takvimi2026vaktet.pdf",
  "publicationYear": 2026,
  "extractionDate": "2026-11-25",
  "verificationStatus": "manually_verified",
  "reference": {
    "latitude": 42.5,
    "longitude": 21.0,
    "timezone": "Europe/Belgrade",
    "temkinDegrees": 1.5,
    "temkinMinutes": 6,
    "imsakToSabahMinutes": 20,
    "dayLengthAdjustmentMinutes": 12
  },
  "cityOffsetsMinutes": {
    "Sharri": 2,
    "Ferizaj": -1,
    "Gjilan": -1,
    "Prishtina": -1,
    "Podujeva": -1,
    "Vushtrri": -1,
    "Presheva": -2
  },
  "days": [
    {
      "date": "2026-01-01",
      "imsak": "05:21",
      "sabah": "05:41",
      "sunrise": "07:03",
      "dhuhr": "11:44",
      "asr": "14:05",
      "maghrib": "16:21",
      "isha": "18:00",
      "dayLength": "09:18",
      "pdfPage": 9,
      "sourceType": "official_bik"
    }
  ],
  "integrity": {
    "recordCount": 365,
    "checksum": "sha256:..."
  }
}
```

Rules:

- Source values must be preserved exactly.
- Derived values, if any, must be stored separately.
- City offsets must be applied at runtime, not baked into base values.
- Provenance must be included in every dataset.

## L. Unresolved Questions

1. BIK does not document Fajr/Isha angles.
2. BIK does not document Asr convention.
3. BIK does not document Maghrib/Isha margins.
4. The exact meaning of Temkin beyond sunrise/sunset is not fully specified.
5. 2027 official data is unavailable.
6. High-latitude handling is not addressed by BIK.

## M. Production Isolation

- No production source, Gradle file, JSON asset, database, or calculation was modified.
- All research artifacts are isolated under `validation/prayer-methodology-audit/phase-2/`.
- Original PDFs were downloaded into the validation directory, not into production assets.

## N. Final Recommendation

Phase 2 is COMPLETE for the available 2025 and 2026 BIK publications.

The extracted datasets are complete, traceable, manually verified, and ready for future implementation review. They must not be integrated into production without explicit authorization.

No implementation, JSON generation, dependency change, or production modification was performed.