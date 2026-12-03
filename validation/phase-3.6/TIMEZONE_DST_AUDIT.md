# Timezone and DST Audit — Phase 3.6

## Scope
Assess timezone and DST behavior.

## Findings
- NamazVakti displays a base offset of UTC+01:00 for all three locations.
- Yearly pages note DST transitions after 29 March and 25 October.
- Local civil times must be preserved exactly as supplied.
- No manual DST adjustment should be added to imported local times.

## Conclusion
Timezone and DST behavior is sufficiently understood for data integrity, but the application should use IANA identifiers and preserve local civil times.