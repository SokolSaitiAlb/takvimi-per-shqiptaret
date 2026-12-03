# XML-to-JSON Mapping — Phase 3.8A

## Scope
Map XML fields to the proposed JSON schema.

## Mapping
| XML field | JSON field | Notes |
|---|---|---|
| `cityinfo/@ID` | `sourceCityId` | Preserve original ID |
| `cityinfo/@cityNameEN` | `cityName` | Preserve original name |
| `cityinfo/@arzDer` + `arzDak` | `latitude` | Combine degrees and minutes |
| `cityinfo/@tulDer` + `tulDak` | `longitude` | Combine degrees and minutes |
| `prayertimes/@day` + `@month` | `date` | Construct ISO date |
| `prayertimes` field 1 | `sourceTimes.fajr` | Preserve original value |
| `prayertimes` field 2 | `sourceTimes.morning` | Preserve original value |
| `prayertimes` field 3 | `sourceTimes.tulu` | Preserve original value |
| `prayertimes` field 4 | `sourceTimes.zuhr` | Preserve original value |
| `prayertimes` field 5 | `sourceTimes.asr` | Preserve original value |
| `prayertimes` field 6 | `sourceTimes.maghrib` | Preserve original value |
| `prayertimes` field 7 | `sourceTimes.isha` | Preserve original value |

## Conclusion
The mapping preserves original source values and provenance.