# Imsak, Fajr and Sunrise Audit — Phase 3.10

## Scope
Detailed semantic and implementation analysis.

## Findings
- Imsak is calculated as Fajr - 10 minutes.
- Fajr represents the beginning of the Fajr prayer period.
- Sunrise is represented separately as "Lindja e Diellit".
- The application distinguishes Imsak from Fajr but uses a 10-minute offset.
- BIK documents 20 minutes (2025/2026) or 18 minutes (2024).

## Conclusion
Imsak is semantically separated from Fajr. The 10-minute offset is a product convention and should be disclosed.