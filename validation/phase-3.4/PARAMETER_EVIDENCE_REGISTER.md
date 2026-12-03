# Parameter Evidence Register — Phase 3.4

## Scope
Audit of every proposed Kosovo independent profile parameter.

## Sources
- Phase 3.1 architecture audit.
- Phase 3.2 mathematical specification.
- Phase 3.3 validation results.
- BIK 2024/2025/2026 Takvims.
- Adhan 1.2.1 behavior.

## Register

| Parameter | Proposed value | Meaning | Evidence | Source type | Independence from BIK data | Conflicting evidence | Confidence | Final status |
|---|---|---|---|---|---|---|---|---|
| Fajr angle | 18.0° | Sun depression for Fajr | Common MWL value; not BIK-verified | Secondary | Yes | BIK does not document angle | Medium | Provisional |
| Isha angle | 16.5° | Sun depression for Isha | Used by regional profile and fitted methods | Secondary | Yes | BIK does not document angle | Medium | Provisional |
| Asr | Hanafi | Shadow factor 2 | Existing app convention | Secondary | Yes | BIK does not document convention | Medium | Provisional |
| Imsak offset | 10 minutes | Fasting precaution before Fajr | Product convention | Product decision | Yes | BIK documents 20 minutes | Medium | Provisional |
| High-latitude policy | Middle of the Night | Fallback when twilight is unavailable | Adhan capability | Technical | Yes | Only one high-latitude location tested | Low | Provisional |
| Rounding | HH:mm | Display rounding | Existing app convention | Product decision | Yes | None | High | Provisional default |
| Timezone | Europe/Belgrade | Kosovo civil time | Existing app convention | Product decision | Yes | None | High | Provisional default |

## Limitations
- No parameter is officially verified by BIK.
- No BIK timetable data was used to select or tune parameters.