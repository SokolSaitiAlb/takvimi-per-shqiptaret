# QUL.LIC.09.R2.1 — Communication Evidence Precision Correction

Audit date: 2026-12-13
Repository: https://github.com/SokolSaitiAlb/takvimi-per-shqiptaret
Baseline main SHA: a1d40856219e8c10abf2bb3cefd56f4951b25977

## Correction 1: ACT-01 — Noor International
- Inbound response received: YES (reply dated 2026-12-13 from info@noorinternational.net).
- Outbound request evidence: UNVERIFIED (no sent-message record in repository; inbound reply proves communication occurred but exact outbound evidence not preserved).
- Historical communication status: RESPONSE_RECEIVED (rights holder confirmed; procedural guidance — Developer Services portal).
- Authorization for new communication: NOT_AUTHORIZED.
- Rights holder verified: Yes (Noor International / Noor Al-Kitab & Partner).
- Permission status: NO_PERMISSION_EVIDENCE (portal approval not obtained).
- Existing third-party QUL/QuranEnc Saheeh International dataset is NOT authorized by Noor International's reply. A future official Noor-provided dataset must be obtained directly.

## Correction 2: ACT-02 — KFGQPC
- Inbound response received: YES (reply dated 2026-12-13 from info@qurancomplex.gov.sa).
- Outbound request evidence: UNVERIFIED (no sent-message record; inbound reply proves communication occurred).
- Historical communication status: RESPONSE_RECEIVED (procedural guidance only — Arabic letter to Secretary-General).
- Authorization for new communication: NOT_AUTHORIZED.
- KFGQPC reply is procedural guidance, NOT a license, permission, ownership confirmation, or approval.

## Correction 3: Quran Foundation / QuranicAudio
- Inbound response received: YES (reply dated 2026-12-13 from tamer.sarhan@quran.com).
- Outbound request evidence: UNVERIFIED (no sent-message record; inbound reply proves communication occurred).
- Historical communication status: RESPONSE_RECEIVED (rights-holder clarification only).
- Quran Foundation explicitly stated it does NOT own copyrights to individual recordings and cannot grant permission.
- Rights vary by recording and publisher. Permission must be obtained from original rights holders per recording.
- QuranicAudio permission does not cover QUL/Tarteel or other hosting providers.
- Audio rights remain UNVERIFIED per recording.

## Correction 4: ACT-03 through ACT-07
- Inbound response received: NO (no replies from QuranEnc, AIITC, Rowwad Center, Tafsir Center, QuranCentral).
- Outbound request evidence: UNVERIFIED (docs claimed "sent" but no verifiable evidence).
- Historical communication status: PREVIOUS_REQUEST_REPORTED_BUT_UNVERIFIED.
- AWAITING_RESPONSE must NOT be used while sending remains unverified. Corrected to PREVIOUS_REQUEST_REPORTED_BUT_UNVERIFIED.
- Authorization for new communication: NOT_AUTHORIZED.

## Correction 5: ACT-08 (Audio rights holders)
- Inbound response received: NO.
- Outbound request evidence: NO (no prior communication; draft prepared only).
- Historical communication status: DRAFT_PREPARED (NOT_AUTHORIZED).
- No permission request sent. Recording-specific rights holders unidentified.

## Terminology standardization
All QUL.LIC.09 documents must use these separate fields consistently:
- `Inbound response received`: whether a genuine inbound response exists.
- `Outbound request evidence`: whether a sent-message record or equivalent proof exists.
- `Historical communication status`: the reconciled status (RESPONSE_RECEIVED, PREVIOUS_REQUEST_SENT_WITH_EVIDENCE, PREVIOUS_REQUEST_REPORTED_BUT_UNVERIFIED, DRAFT_PREPARED, NOT_AUTHORIZED).
- `Authorization for new communication`: whether owner has authorized new external communication (default NOT_AUTHORIZED).

Never infer outbound evidence from an inbound response.

## Change history precision
- First QUL.LIC.09 pass: created 10 unique physical files.
- Second QUL.LIC.09 pass: created 8 additional unique physical files (some by same name as first pass but distinct files at same path — actually same path, so they updated existing files). Wait: the second pass created files with the same names as some first-pass files (e.g., QUL_LIC_09_COMPLETION_REPORT.md, QUL_LIC_09_AUDIO_PERMISSION_REQUESTS.md). These were updates, not new physical files. Total unique physical files: 16 (not 18).
- R1: created 3 new files; updated 1 existing file (COMPLETION_REPORT appended note).
- R2: created 3 new files; updated 1 existing file (R1_CANONICAL_ACTION_REGISTER).
- R2.1: created 2 new files; updated 2 existing files (R2_STATUS_REGISTER, R1_CANONICAL_ACTION_REGISTER).

Total unique QUL.LIC.09 physical files: 16 (original) + 3 (R1) + 3 (R2) + 2 (R2.1) = 24.

## Files updated in this phase
- validation/audits/QUL_LIC_09_R2_STATUS_REGISTER.md (corrected outbound evidence for ACT-01/ACT-02)
- validation/audits/QUL_LIC_09_R1_CANONICAL_ACTION_REGISTER.md (corrected outbound evidence for ACT-01/ACT-02)

## Git status
Untracked: validation/audits/, validation/git/. No commits, no pushes, no merges, no branch changes, no code modifications, no emails sent, no GitHub Releases.

## Final licensing status
UNCONFIRMED — NOT CLEARED FOR REDISTRIBUTION.
Production/Public Release remains blocked.
No Quran assets modified. Closed Testing preservation decision remains in effect.
No automatic QUL.LIC.10 started. Awaiting owner authorization.
