# Quarantined Quran/QUL Assets — NOT CLEARED FOR DISTRIBUTION

**Status:** `NOT_CLEARED` / `EXCLUDED_FROM_PACKAGE`
**Policy:** fail closed (`FAIL_CLOSED`)
**Registry:** `app/src/main/assets/licensing/quran_resource_clearance_registry.json`
**Runtime gate:** `app/src/main/java/com/example/data/licensing/QuranAssetClearance.kt`

## Why these files are here

The 2026-12-13 licensing audits (`validation/audits/QUL_LICENSE_STATUS.md`,
`QUL_LIC_10_LICENSING_DECISION_MATRIX.md`, `QUL_LIC_10_DISTRIBUTION_BLOCKERS.md`,
`QUL_TRANSPARENCY_01_ATTRIBUTION_REGISTER.md`) record every Quran/QUL resource group as
`UNCONFIRMED` / `HOLD_PENDING_EVIDENCE`, with **0 approved resources**. No written
permission or resource-specific license covering Android app inclusion, Google Play
distribution, offline bundling, modification, or commercial use is documented in the
repository.

`OWNER.DECISION.RELIGIOUS.QUL.01` (`docs/decisions/OWNER_DECISION_RELIGIOUS_QUL_01.md`)
is an owner policy declaration only. It is **not** independent license evidence and does
not clear any resource.

To ship the application without redistributing uncleared content, all 29 files (23 QUL
assets + 6 legacy `Quran/` assets) were removed from `app/src/main/assets/` and preserved
here byte-for-byte. They are not packaged into the debug APK/AAB. Runtime loaders reject
every asset not explicitly marked `CLEARED` / `ALLOWED_IN_PACKAGE` with verified
provenance, rights holder, evidence, size, and SHA-256.

## What is preserved

The directory layout mirrors the original asset paths:

- `qul/...` — QUL layout DB, metadata JSON, script DB/JSON, recitation JSON, tafsir JSON, translations
- `Quran/...` — legacy surah metadata/details, inline-footnotes translation, tafsir, asbab, word-by-word samples

The exact list, SHA-256 digests, byte sizes, provenance status, conditions, evidence
references, rights-holder status, and evidence-backed attribution metadata are recorded
per resource in `app/src/main/assets/licensing/quran_resource_clearance_registry.json`.

Attribution metadata is evidence-backed only. Only Saheeh International has a verified
rights holder (Noor International) and known attribution/copyright strings, but it remains
`NOT AUTHORIZED` / `NOT_CLEARED`. No attribution strings are fabricated for other
resources. See `THIRD_PARTY_NOTICES.md` section 6.

## Integrity verification

From the repository root (PowerShell):

```powershell
$registry = Get-Content app/src/main/assets/licensing/quran_resource_clearance_registry.json -Raw | ConvertFrom-Json
foreach ($r in $registry.resources) {
  $file = $r.quarantinePath
  $hash = (Get-FileHash -Algorithm SHA256 -LiteralPath $file).Hash
  $size = (Get-Item -LiteralPath $file).Length
  if ($hash -ne $r.sha256 -or $size -ne $r.sizeBytes) {
    throw "Mismatch for $file"
  }
}
"All $($registry.resources.Count) quarantined assets match registry hashes and sizes."
```

The automated regression suite (`QuranLicensingPackagingTest`) performs the same checks
and additionally verifies that no registered asset remains in packaged Android assets.

## Recovery / release procedure

A file may be restored to `app/src/main/assets/` **only after** all of the following:

1. Documented written permission or a resource-specific license covering the intended
   distribution (app bundling, Google Play, offline use, modification if applicable) is
   added to `docs/licensing/` and an audit in `validation/audits/`.
2. The resource record in the clearance registry is updated with verified `rightsHolder`,
   resolved `provenanceStatus`, `evidenceRefs`, any required attribution/conditions,
   `clearanceStatus: "CLEARED"`, and `distributionDecision: "ALLOWED_IN_PACKAGE"`.
3. The quarantined copy is restored to its original relative path under
   `app/src/main/assets/` and its SHA-256/size still match the registry.
4. `THIRD_PARTY_NOTICES.md` and any in-app attribution requirements are updated from the
   same evidence.
5. The licensing/packaging tests are updated to reflect the newly evidenced records and
   pass, followed by full unit tests, lint, and debug build/APK inspection.

Do not bypass `QuranAssetClearanceRegistry` or restore an asset while its record remains
`NOT_CLEARED`. Do not treat the owner declaration as clearance evidence.
