# BIK Methodology Clarification & Evidence Dossier — Phase 2.2

## A. Executive Summary

This phase investigated unresolved BIK prayer-time methodology questions using official publications and public sources. No production code, JSON dataset, dependency, calculation, or architecture was modified.

Findings:

1. BIK's 2024, 2025, and 2026 Takvims consistently document a Kosovo-wide reference coordinate of 42.5° N / 21.0° E, Temkin 1.5° (6 minutes), Irtifa in Deçan, a 12-minute longer day, and city-specific minute offsets.
2. The 2024 Takvim documents Sabah beginning 18 minutes after Imsak. The 2025 and 2026 Takvims document 20 minutes. This is a documented change between annual publications.
3. The BIK PDFs do not explicitly document Fajr/Isha depression angles, Asr convention, or Maghrib/Isha precaution margins.
4. BIK states that it relies on Turkish official data and on the practical work of Hajrullah ef. Hoxha, but does not state direct adoption of specific Turkish parameters.
5. City offsets are documented with direction and values, but field-level scope remains unresolved.
6. No 2027 official BIK Takvim is available.
7. Official written clarification from BIK is required before implementing any methodology assumption.

Final decision: **PARTIALLY CLARIFIED — OFFICIAL RESPONSE REQUIRED**

## B. Historical Publication Findings

### 2024 Takvim

- Title: `TAKVIM 1445-1446 KALENDAR 2024`
- URL: `https://dituriaislame.com/wp-content/uploads/2023/12/Takvimi2024vaktet.pdf`
- Methodology: 42.5° N / 21° E; Temkin 1.5° (6 min); Irtifa in Deçan; Sabah begins 18 minutes after Imsak; 12-minute longer day; city offsets.
- City offsets: Ferizaj -1; Gjilan -1; Presheva -2; Prishtina -1; Podujeva -1; Sharri +2; Vushtrria -1.
- Basis: Sharia rules and astronomical criteria; also based on the Takvim of the Islamic Community of Turkey and the long practical work of Hajrullah ef. Hoxha.

### 2025 Takvim

- Title: `TAKVIM 1446-1447 KALENDAR 2025`
- URL: `https://dituriaislame.com/wp-content/uploads/2025/01/takvimi2025.pdf`
- Methodology: same reference coordinate, Temkin, irtifa, 12-minute longer day, and city offsets.
- Change: Sabah begins 20 minutes after Imsak.
- Basis: combined Sharia and astronomical approach; supported by official data from the Islamic Community of Turkey and the practical experience of Hajrullah ef. Hoxha.

### 2026 Takvim

- Title: `TAKVIM 1447-1448 KALENDAR 2026`
- URL: `https://dituriaislame.com/wp-content/uploads/2026/01/takvimi2026vaktet.pdf`
- Methodology: same as 2025, including 20-minute Imsak-Sabah interval.
- Basis: same combined approach and Turkish official data reference.

### Historical conclusion

- Core methodology is consistent across 2024, 2025, and 2026.
- The Imsak-Sabah interval changed from 18 minutes in 2024 to 20 minutes in 2025 and 2026.
- City offsets are consistent across all three years.
- No historical publication inspected explicitly documents Fajr/Isha angles, Asr convention, or Maghrib/Isha margins.

## C. City Offset Evidence Matrix

| Field | Offset explicitly confirmed? | Evidence | Confidence |
|---|---|---|---|
| Imsak | No | PDF lists one city difference, not field-specific rules | Low |
| Sabah | No | Same as above | Low |
| Sunrise | No | Same as above | Low |
| Dhuhr | No | Same as above | Low |
| Asr | No | Same as above | Low |
| Maghrib | No | Same as above | Low |
| Isha | No | Same as above | Low |

Supporting excerpt:

> "Takvimi, si i tillë, vlen për mbarë territorin e Kosovës, me disa dallime të vogla në disa vende... Andaj, pas emrit të tyre dhe germës T... po shënojmë diferencën e tyre në krahasim me atë që shënon në Takvim: Sharri: T +2 min.; Ferizaj: T -1 min.; Gjilani: -1; Presheva: -2; Prishtina: -1; Podujeva: -1; Sharri: +2 dhe Vushtrria -1 min."

Interpretation: the PDF publishes one signed minute difference per city. It does not state whether that difference applies to all seven fields or only selected fields. The direction is clear: positive means later, negative means earlier.

## D. Fajr and Isha Findings

- BIK does not explicitly publish Fajr or Isha depression angles in the inspected 2024, 2025, or 2026 Takvims.
- BIK states that it relies on official data from the Islamic Community of Turkey and on the long practical experience of Hajrullah ef. Hoxha.
- This is a reference to Turkish official data, not a documented adoption of specific Fajr/Isha angles.
- Third-party fitted values exist (18°/17°, 18.5°/16.5°, 18°/16.5°), but none are officially verified.
- Conclusion: Fajr/Isha angles are **UNRESOLVED**.

## E. Asr Findings

- BIK does not explicitly state Hanafi or Shafi'i Asr in the inspected publications.
- The 2026-01-01 comparison shows BIK Asr 27 minutes earlier than Adhan MWL Hanafi, but this single comparison does not establish the convention.
- Conclusion: Asr convention is **UNRESOLVED**.

## F. Maghrib, Isha and Precaution Margins

- BIK documents Temkin 1.5° (6 minutes) and a 12-minute longer day (sunrise 6 minutes earlier, sunset 6 minutes later).
- BIK does not explicitly document additional Maghrib or Isha precaution margins.
- Third-party comparisons suggest margins of +7 to +17 minutes, but these are fitted approximations.
- Conclusion: Maghrib/Isha precaution margins are **UNRESOLVED**.

## G. Evidence Classification

| Claim | Classification | Source | Limitations |
|---|---|---|---|
| Reference coordinate 42.5° N / 21.0° E | OFFICIALLY_DOCUMENTED | BIK 2024/2025/2026 PDFs, methodology section | None |
| Temkin 1.5° = 6 minutes | OFFICIALLY_DOCUMENTED | BIK 2024/2025/2026 PDFs | Scope beyond sunrise/sunset not specified |
| 12-minute longer day | OFFICIALLY_DOCUMENTED | BIK 2024/2025/2026 PDFs | None |
| Imsak 20 minutes before Sabah (2025/2026) | OFFICIALLY_DOCUMENTED | BIK 2025/2026 PDFs | Changed from 18 minutes in 2024 |
| Imsak 18 minutes before Sabah (2024) | OFFICIALLY_DOCUMENTED | BIK 2024 PDF | Superseded by 2025/2026 |
| City offsets and direction | OFFICIALLY_DOCUMENTED | BIK 2024/2025/2026 PDFs | Field-level scope unresolved |
| Fajr/Isha depression angles | UNRESOLVED | No explicit statement found | Third-party values are fitted |
| Asr convention | UNRESOLVED | No explicit statement found | Single-date comparison insufficient |
| Maghrib/Isha precaution margins | UNRESOLVED | No explicit statement found | Third-party values are fitted |
| Turkey official data reference | SUPPORTED_INTERPRETATION | BIK 2024/2025/2026 PDFs | Direct adoption not stated |
| Hajrullah ef. Hoxha practical contribution | OFFICIALLY_DOCUMENTED | BIK 2024/2025/2026 PDFs | None |
| NamazVakti times | THIRD_PARTY_INFORMATION | NamazVakti website | Not official BIK |
| drilonjaha JSON | THIRD_PARTY_INFORMATION | GitHub repository | Derived, not verified |

## H. Remaining Unresolved Questions

1. Do city offsets apply to all seven prayer-time fields?
2. Do city offsets apply to Imsak, Sabah, Sunrise, Dhuhr, Asr, Maghrib, and Isha uniformly?
3. What Fajr depression angle, if any, does BIK use?
4. What Isha depression angle or fixed-minute rule, if any, does BIK use?
5. Which Asr convention does BIK use?
6. Does BIK apply additional Maghrib or Isha precaution margins?
7. Which BIK adjustments are already included in the published daily table?
8. Will the 2027 Takvim use the same methodology?

## I. Final Recommendation

1. Treat BIK annual Takvims as the authoritative Kosovo source.
2. Preserve all published values exactly, including Temkin and city offsets.
3. Do not apply city offsets or Temkin again to published values.
4. Do not implement Fajr/Isha angles, Asr convention, or Maghrib/Isha margins until BIK confirms them.
5. Use NamazVakti and astronomical engines only as comparison or fallback sources.
6. Submit the clarification request in `BIK_CLARIFICATION_REQUEST_SQ.md` to BIK.
7. Wait for official clarification before any dataset integration or calculation-profile change.

## J. Sources and Evidence

Primary sources:

- BIK 2024 Takvim: `https://dituriaislame.com/wp-content/uploads/2023/12/Takvimi2024vaktet.pdf`
- BIK 2025 Takvim: `https://dituriaislame.com/wp-content/uploads/2025/01/takvimi2025.pdf`
- BIK 2026 Takvim: `https://dituriaislame.com/wp-content/uploads/2026/01/takvimi2026vaktet.pdf`
- BIK Takvim page: `https://bislame.net/takvimi/`

Secondary/comparison sources:

- NamazVakti Prishtina: `https://www.namazvakti.com/Main.php?cityID=20888`
- drilonjaha/kohet-e-namazit-kosove-json: `https://github.com/drilonjaha/kohet-e-namazit-kosove-json`
- Waqtazan methodology: `https://waqtazan.com/en/methodology`
- Ezanım Kosovo: `https://ezanim.app/prayer-times/kosovo`
- SalaahDaily methods: `https://salaahdaily.com/methods/`

No production file was modified during this phase.