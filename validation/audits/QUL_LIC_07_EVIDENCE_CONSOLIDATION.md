# QUL.LIC.07 — Licensing Evidence Consolidation

Audit date: 2026-12-13
Repository: https://github.com/SokolSaitiAlb/takvimi-per-shqiptaret
Baseline main SHA: a1d40856219e8c10abf2bb3cefd56f4951b25977

## Purpose
Consolidate all licensing evidence from QUL.LIC.03 through QUL.LIC.06 into one traceable evidence baseline.

## Evidence sources reviewed
- docs/audits/QUL.LIC.01_Resource_Licensing_and_Rights_Clearance_Report.md
- docs/audits/QUL.LIC.02_Rights_Holder_Identification_and_Permission_Request_Plan.md
- docs/audits/QUL.LIC.03_Official_Contact_Verification_and_Permission_Outreach_Report.md
- docs/audits/QUL.03_Local_Resource_Validation_Report.md
- docs/audits/QUL.03.1_Report_Consistency_Verification.md
- docs/audits/QUL.04_Integration_Architecture_and_Implementation_Plan.md
- validation/audits/QUL_RESOURCE_INVENTORY.md
- validation/audits/QUL_LICENSE_STATUS.md
- validation/audits/QUL_PERMISSION_FOLLOWUP.md
- validation/audits/QUL_RESOURCE_REPLACEMENT_PLAN.md
- validation/audits/QUL_LIC_05_INSTITUTIONAL_RESPONSES_ANALYSIS.md
- validation/audits/QUL_LIC_05_RESOURCE_PERMISSION_MATRIX.md
- validation/audits/QUL_LIC_05_NEXT_ACTION_PLAN.md
- validation/audits/QUL_LIC_05_DRAFT_CORRESPONDENCE.md
- validation/audits/QUL_LIC_05_EVIDENCE_REGISTER.md
- validation/audits/QUL_LIC_06_*.md
- Institutional correspondence (Noor International, Quran Foundation/QuranicAudio, KFGQPC, QuranEnc, AIITC, Rowwad Center, Tafsir Center, QuranCentral)
- Owner decisions (2026-12-13 preservation; scope clarification)

## Consolidated findings

### Confirmed rights holder
- Noor International: confirmed as rights holder for the translation formerly known as Saheeh International (per Noor International reply 2026-12-13). Approval channel: Developer Services portal. Conditions: free download, optional IAP acceptable, full-text inclusion, offline access, indexing/caching if unchanged/current, required attribution and copyright strings.

### Confirmed institutional response (not permission)
- Quran Foundation (QuranicAudio): confirmed NOT the rights holder for individual recordings; cannot grant permission; rights vary by recording/publisher.
- KFGQPC: provided procedural guidance only (Arabic letter to Secretary-General); not a license or approval.

### Permission granted
- None. Zero resources have explicit written authorization.

### Permission pending
- All resources awaiting response from rights holders or institutions.
- Noor International: procedural guidance received; portal registration not performed.
- KFGQPC: procedural guidance received; letter not sent.
- QuranicAudio: rights holder unconfirmed per recording.

### Rights holder unknown
- Hasan Efendi Nahi (AIITC may distribute only).
- Sherif Ahmeti.
- Generic Albanian translator.
- Ruwwad Center Albanian (Rowwad Center / Islamic Content Service Association).
- Tafsir As-Saadi Albanian (translator unknown).
- All recitations (As-Sudais, Al-Husary, Al-Afasy) — rights holder per recording unverified.
- Uthmani word-by-word, metadata, morphology/advanced.

### Third-party hosting/distribution
- QUL/Tarteel: hosts resources but does not necessarily own rights; QUL MIT license applies to source code only, not datasets.
- QuranEnc: hosts translations; ownership unconfirmed.
- EveryAyah: separate provider; rights unverified.
- QuranCentral/Muslim Central: platform; ownership unverified.

## Duplicate/conflicting/missing records
- No duplicate contradictions found across reports. QUL.LIC.01-03 and QUL.LIC.05-06 are consistent in marking all resources UNCONFIRMED.
- QUL.04 integration plan lists resources as UNCONFIRMED (consistent).
- No conflicting license claims identified.

## Noor International not applied to existing third-party Saheeh International datasets
- Noor International explicitly states the translation must be obtained directly from Noor International, not third-party datasets (QuranEnc/QUL). The existing Saheeh International asset in the repo (from QUL/QuranEnc) is NOT authorized by the Noor International reply. Current assets remain UNCONFIRMED.

## Quran Foundation not interpreted as ownership/permission
- Quran Foundation explicitly states it does not own copyrights and cannot grant permission. Treated as rights-holder clarification only, not authorization.

## KFGQPC procedural guidance not represented as license
- KFGQPC reply is procedural guidance only (provide name, send Arabic letter). Not a license, permission, ownership confirmation, or approval. Treated accordingly.

## Outstanding responses reconciled
- QuranEnc (Rowwad Center Albanian, Saheeh International): AWAITING_RESPONSE.
- AIITC (Hasan I. Nahi): AWAITING_RESPONSE.
- Rowwad Center / Islamic Content Service Association: AWAITING_RESPONSE.
- Tafsir Center (Tafsir As-Saadi Albanian): AWAITING_RESPONSE.
- QuranCentral / Muslim Central: AWAITING_RESPONSE (request sent).

## Owner authorization register
- All 8 actions (ACT-01..ACT-08) in QUL_LIC_06_OWNER_AUTHORIZATION_REGISTER.md remain NOT AUTHORIZED. No external communication sent.

## Consolidated conclusion
All QUL Quran resources remain UNCONFIRMED — NOT CLEARED FOR REDISTRIBUTION. No resource is APPROVED. Production/Public Release remains blocked. Closed Testing preservation decision (2026-12-13) remains in effect.
