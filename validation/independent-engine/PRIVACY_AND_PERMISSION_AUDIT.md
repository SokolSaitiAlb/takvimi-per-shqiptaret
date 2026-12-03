# Privacy and Permission Audit — Independent Engine

## Scope
Audit privacy and permissions.

## Findings
- Foreground location permission is used.
- No background location tracking was found in the inspected code.
- No analytics or tracking dependencies were found in the inspected build file.
- Location is processed locally for prayer and Qibla calculations.

## Conclusion
The application appears privacy-focused. A full manifest and dependency audit is recommended.