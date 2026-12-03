# Timezone and DST Semantic Analysis — Phase 3.8B

## Scope
Verify timezone and DST semantics.

## Findings
- NamazVakti displays a base offset of UTC+01:00 for all three locations.
- Yearly pages note DST transitions after 29 March and 25 October.
- The XML does not specify IANA timezone identifiers.
- Local civil times must be preserved exactly as supplied.

## Conclusion
Timezone and DST semantics are PARTIAL. The application should use IANA identifiers and preserve local civil times. Do not add manual DST adjustments.