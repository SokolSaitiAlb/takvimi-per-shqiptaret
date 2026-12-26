# OWNER DECISION — RELIGIOUS REVIEW & QUL ATTRIBUTION POLICY

**Decision ID:** OWNER.DECISION.RELIGIOUS.QUL.01
**Date:** 2026-12-26
**Authority:** Project Owner
**Scope:** Documentation and release policy only
**Status:** OWNER_APPROVED — DOCUMENTATION_UPDATE_PENDING

---

## 1. Religious Review Policy

**Decision:** `WAIVED_BY_OWNER_AS_RELEASE_BLOCKER`

The completion of an external religious review is no longer a mandatory technical release gate.

The following restrictions remain mandatory:

- Content without completed qualified review must retain `NOT_VERIFIED`.
- The application must not claim scholarly certification or religious approval for unreviewed content.
- Source references and available provenance must remain transparent.
- This decision does not constitute religious verification or endorsement.

## 2. QUL Licensing and Attribution

**Decision:** `OWNER_CONFIRMED_ATTRIBUTION_REQUIRED`

The project owner confirms that the applicable QUL license permits the project's intended use and redistribution, subject to attribution.

Required implementation policy:

- Attribute QUL at the relevant content locations in the application.
- Include the applicable source and license information in the attribution register and third-party notices.
- Preserve resource provenance and identify the relevant QUL resources.
- Do not claim that every QUL resource has been independently verified unless supporting license evidence is recorded.

The owner's license declaration is recorded as an owner-provided confirmation, not as an independent legal audit.

## 3. Release Policy

Religious review completion and QUL attribution are governed separately:

| Requirement | Policy |
|---|---|
| Religious review completion | Not a mandatory release blocker |
| Unreviewed religious content | Must remain `NOT_VERIFIED` |
| QUL intended use | Owner-confirmed as permitted |
| QUL attribution | Mandatory |
| Attribution visibility | At point of use and in legal notices |
| Unsupported certification claims | Prohibited |

## 4. Scope Exclusions

This decision does not authorize:

- Changes to protected prayer, Quran, Qibla, Adhan or Dhikr logic.
- Changes to religious source text, Arabic, transliteration or translations.
- Changes to QUL resource contents.
- Automatic publication, release signing or store submission.
- PR #35 merge or status changes.

## 5. Relationship to Historical Audit Findings

This decision is dated 2026-12-26 and is an owner-provided confirmation.

Historical audits (QUL.LIC.01, QUL.04, etc.) recorded QUL licensing as `UNCONFIRMED — NOT CLEARED FOR REDISTRIBUTION` based on evidence available at the time of those audits. Those historical findings are preserved as evidence of the state at the time of audit.

This owner decision supersedes the historical `UNCONFIRMED` status **for release-gating purposes only**. The historical audit findings remain accurate as records of what was known at the time of audit.

Attribution remains mandatory. The owner's confirmation does not eliminate the need for attribution or for recording which specific QUL resources are covered.

## 6. Distinction: Owner Confirmation vs Independent Verification

| Category | Status |
|---|---|
| Owner confirmation of QUL use permission | RECORDED (this document) |
| Independent legal audit of QUL license | NOT PERFORMED |
| Resource-specific license verification | NOT PERFORMED (must be established from actual inventory) |
| Attribution implementation | PENDING (Phase 3) |
| NOT_VERIFIED status application | PENDING (Phase 2) |

## 7. Final Owner Decision

The owner approves removal of religious review as a mandatory technical release gate and confirms QUL use under the attribution requirement described above.

All technical, privacy, security, signing and platform release requirements remain independently applicable.

**Status:** `OWNER_APPROVED — DOCUMENTATION_UPDATE_PENDING`