# Proposed Dataset Architecture — Phase 3.6

## Scope
Evaluate the proposed internal data architecture.

## Findings
- One yearly JSON per city is preferable to twelve monthly files.
- Each daily record should preserve original source fields.
- Location metadata, religious calendar, and Ramadan data should be separate.
- Provenance and version metadata must be included.

## Conclusion
The proposed architecture is suitable for future design, but no production files should be generated yet.