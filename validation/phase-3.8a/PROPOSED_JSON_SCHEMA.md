# Proposed JSON Schema — Phase 3.8A

## Scope
Design a normalized JSON schema for future integration.

## Proposed Schema
```json
{
  "schemaVersion": 1,
  "source": "NamazVakti.com",
  "sourceCityId": 20888,
  "cityName": "Prishtine (Prishtina)",
  "country": "Kosovo",
  "latitude": 42.6631,
  "longitude": 21.1656,
  "timezone": "Europe/Belgrade",
  "datasetYear": 2026,
  "retrievalTimestamp": "2026-11-25T00:00:00Z",
  "provenance": {
    "sourceUrl": "https://www.namazvakti.com/XML.php?cityID=20888",
    "xmlSha256": "..."
  },
  "days": [
    {
      "date": "YYYY-MM-DD",
      "sourceTimes": {
        "fajr": null,
        "morning": null,
        "tulu": null,
        "zuhr": null,
        "asr": null,
        "maghrib": null,
        "isha": null
      }
    }
  ]
}
```

## XML-to-JSON Field Mapping
- Preserve original source field names in `sourceTimes`.
- Do not rename or reinterpret fields.

## Validation Rules
- Every date must be valid.
- No duplicate dates.
- All times must be `HH:MM`.
- Source values must be preserved exactly.

## Missing-Field Handling
- Use `null` for missing values.
- Do not calculate replacement values.

## Versioning Strategy
- Increment `schemaVersion` for structural changes.
- Include dataset year and retrieval timestamp.

## Note
This is a proposed schema only. No production JSON file was generated.