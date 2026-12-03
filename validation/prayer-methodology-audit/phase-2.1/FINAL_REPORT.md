# BIK Data Integrity & Semantic Verification — Phase 2.1

## 1. Executive Summary

This read-only pass verified the integrity and semantics of the extracted BIK 2025 and 2026 datasets. No production file, extracted JSON, script, PDF, or configuration was modified.

Results:

- Source PDF checksums were calculated and recorded.
- 730 records and 5,840 field comparisons were cross-checked by an independent parsing method with zero mismatches.
- City offsets are documented in the original PDF, but the PDF does not explicitly state whether each offset applies to every prayer-time field.
- The two 60-minute year-to-year differences are consistent with DST transition alignment.
- The Phase 2 schema is usable but needs clearer source/derived separation and checksum binding.

Final decision: **VERIFIED WITH LIMITATIONS**.

## 2. Actual PDF Checksums

| File | Size | Pages | SHA-256 |
|---|---:|---:|---|
| `takvimi2025.pdf` | 209,459 bytes | 31 | `4df4cd43304a8454710377d088cdec5cd070e3e5fd7697c701b7f347b358591c` |
| `takvimi2026vaktet.pdf` | 247,164 bytes | 31 | `a8685896f65dfbff0a462a16fbdbc58624f22627563ed9c279cbe8228499b6e4` |

The earlier Phase 2 report contained an invalid placeholder hash for the 2025 PDF. That report was not modified; this report supersedes the checksum claim.

## 3. Independent Extraction Methodology

Original method:

- `pdftotext -layout`, month heading regex, row regex with colon times.

Independent method:

- `pdftotext -layout`, page-number-to-month mapping (`9 -> January`, `11 -> February`, etc.), and a separate row regex allowing periods or colons and an optional asterisk after the weekday.
- The independent script did not use the original script's month-heading regex.
- It parsed 365 rows for 2025 and 365 rows for 2026.

Comparison result:

- Records compared: 730
- Field comparisons: 5,840 (8 fields per record)
- Mismatches: 0

The independent method still relies on the same `pdftotext` rendering. It is a separate normalization and comparison, not a fully independent digitization or OCR.

## 4. Full-Record Comparison Results

| Year | Records | Unique dates | Missing | Extra | Invalid times | Non-monotonic rows | Mismatches vs independent parser |
|---|---:|---:|---:|---:|---:|---:|---:|
| 2025 | 365 | 365 | 0 | 0 | 0 | 0 | 0 |
| 2026 | 365 | 365 | 0 | 0 | 0 | 0 | 0 |

Manual verification:

- 10 representative rows were manually checked against the original PDF text.
- 9 matched exactly including day length.
- 1 matched except spacing around the day-length field (`2025-11-25` and `2026-11-25`).
- No prayer-time value mismatch was found.

## 5. City Offset Semantic Findings

Original PDF evidence:

- The daily prayer table is calculated at reference coordinates 42.5° N, 21.0° E.
- Irtifa was determined in the westernmost part of Kosovo (Deçan).
- The PDF states: "Takvimi, si i tillë, vlen për mbarë territorin e Kosovës, me disa dallime të vogla në disa vende..."
- The PDF lists city differences as: Sharri +2 min; Ferizaj -1 min; Gjilan -1 min; Prishtina -1 min; Podujeva -1 min; Vushtrria -1 min; Presheva -2 min.

Findings:

1. The printed daily table represents a Kosovo-wide reference, not Prishtina specifically.
2. The printed values are not already adjusted for Prishtina; the -1 minute offset is intended to be applied to the printed values.
3. The offset direction is explicit: positive means later, negative means earlier.
4. The PDF does not explicitly state whether the offset applies to all seven prayer-time fields or only selected fields. The wording implies a single city difference, but field-level scope is not specified.
5. The PDF does not explicitly state whether the offset applies to Imsak, Sabah, Sunrise, Dhuhr, Asr, Maghrib, and Isha uniformly.
6. There is a real risk of double application: the published values already include Temkin and city-independent adjustments. Applying Temkin, city offsets, or Imsak-Sabah intervals again would double-adjust them.

Conclusion: city offsets are documented and their direction is clear, but their exact field-level scope is **UNRESOLVED**.

## 6. DST Findings

Affected records:

- 2025-03-29: `03:41 04:01 05:16 11:44 15:16 18:06 19:38 12:50`
- 2026-03-29: `04:41 05:01 06:16 12:44 16:16 19:06 20:38 12:50`
- 2025-10-25: `05:20 05:40 06:55 12:24 15:21 17:46 19:17 10:51`
- 2026-10-25: `04:20 04:40 05:55 11:24 14:21 16:46 18:17 10:51`

Independent calendar verification:

- Europe/Belgrade UTC offset on 2025-03-29: +01:00; on 2025-03-30: +02:00.
- Europe/Belgrade UTC offset on 2026-03-28: +01:00; on 2026-03-29: +02:00.
- Europe/Belgrade UTC offset on 2025-10-25: +02:00; on 2025-10-26: +01:00.
- Europe/Belgrade UTC offset on 2026-10-24: +02:00; on 2026-10-25: +01:00.

Conclusion: all 60-minute differences are consistent with DST transition alignment. The source-published values are in local civil time and must not be converted again at runtime.

## 7. Schema Recommendations

The Phase 2 schema is usable but should be revised as follows:

1. `datasetYear` and `publicationYear` should be distinct and both retained. `datasetYear` identifies the calendar year of the data; `publicationYear` identifies the printed Takvim year.
2. `reference` must be labeled as the source's reference location (42.5° N, 21.0° E), not as a universal city coordinate.
3. `cityOffsetsMinutes` must include an explicit application rule. Recommended rule: apply the signed offset to all seven published prayer-time fields unless a future official source specifies otherwise.
4. Source values and derived city values must be stored separately. The base table should contain only published values.
5. `pdfPage` is sufficient for table-level provenance, but row-level provenance should also include the printed day number and month.
6. `verificationStatus` should distinguish `automated_validation` from `manual_source_verification`.
7. Checksum metadata must identify the exact source PDF by filename and SHA-256.

Recommended checksum binding:

```json
"sourceFile": {
  "fileName": "takvimi2026vaktet.pdf",
  "sha256": "a8685896f65dfbff0a462a16fbdbc58624f22627563ed9c279cbe8228499b6e4",
  "pages": 31
}
```

## 8. Remaining Unresolved Questions

1. Whether city offsets apply to all seven prayer-time fields or only selected fields.
2. Whether the offset applies to Imsak, Sabah, Sunrise, Dhuhr, Asr, Maghrib, and Isha uniformly.
3. Whether BIK's Asr convention is Hanafi, Shafi'i, or another method.
4. Whether BIK applies additional precaution margins to Maghrib or Isha.
5. Which Fajr/Isha depression angles BIK uses.
6. Whether 2027 official data will follow the same table structure.

## 9. Production Isolation

- No production source, Gradle file, JSON asset, database, calculation, or configuration was modified.
- No existing extracted JSON or script was modified.
- All Phase 2.1 artifacts are isolated under `validation/prayer-methodology-audit/phase-2.1/`.
- Only read-only inspection, checksum calculation, PDF text extraction, and report generation were performed.

## 10. Final Decision

**VERIFIED WITH LIMITATIONS**

Data integrity is established for all 730 records. City offsets are documented and their direction is clear, but their exact field-level scope remains unresolved. DST differences are explained. Schema improvements are recommended before any production use. No implementation is authorized.