# Prayer Field Semantics — Phase 3.8A

## Scope
Determine the meaning of NamazVakti fields.

## Findings
- NamazVakti provides Fajr, Morning, Tulu, Zuhr, Asr, Maghrib, Isha, and additional fields.
- "Fajr" should not be automatically equated with the application's previous Imsak field.
- "Morning" is not documented as Fajr in the inspected pages.
- Original field names must be preserved in the source mapping.

## Conclusion
Field semantics are partially understood. A proposed mapping should preserve original names and mark unresolved semantic questions. UNKNOWN items must not be guessed.