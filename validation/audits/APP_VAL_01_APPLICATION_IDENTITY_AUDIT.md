# APP.VAL.01-A — Application Identity Audit

Audit date: 2026-12-13
Repository: https://github.com/SokolSaitiAlb/takvimi-per-shqiptaret
Baseline main SHA: 793b1f0e915f3343add12b75a4f75b064a7d95fa (main HEAD at audit)

## Application identity

- applicationId: `com.aistudio.takvimi.kwtp` (app/build.gradle.kts:15)
- namespace: `com.example` (app/build.gradle.kts:11)
- versionCode: 1
- versionName: "1.0"
- minSdk: 26, targetSdk: 36, compileSdk: 36

## Manifest

- Single manifest: app/src/main/AndroidManifest.xml
- No `package` attribute (namespace set in Gradle).
- Launcher activity: `.MainActivity` (com.example.MainActivity), exported=true.
- Entry point: MAIN/LAUNCHER intent filter.

## Identity discrepancy (known, pre-existing)

- Expected package per task spec: `com.albkestrel.takvimi_per_shqiptaret`
- Actual applicationId: `com.aistudio.takvimi.kwtp`
- Namespace: `com.example`
- This is a pre-existing configuration discrepancy. Not changed by this audit. Not modified.

## Experimental/legacy identifiers

- `com.aistudio.takvimi.kwtp` is the actual application ID used for build/install.
- No separate "com.albkestrel.takvimi_per_shqiptaret" identifier found in source.
- The task spec references the expected package name; the actual differs. Flagged as MEDIUM finding.

## Findings

- F-ID-01 (MEDIUM): Application ID mismatch between expected (`com.albkestrel.takvimi_per_shqiptaret`) and actual (`com.aistudio.takvimi.kwtp`). Impact: store listing / deep-link consistency. Status: OPEN (requires owner decision).
- F-ID-02 (INFO): Namespace `com.example` differs from applicationId. Common in Android projects; not a defect by itself. Status: VERIFIED.
- F-ID-03 (INFO): Single launcher activity MainActivity; no deep-link entry points declared beyond MAIN/LAUNCHER. Status: VERIFIED.
- F-ID-04 (LOW): versionCode=1, versionName="1.0" — initial release versioning. Status: VERIFIED.

## Conclusion
Application identity is internally consistent for build/install (com.aistudio.takvimi.kwtp). Discrepancy with expected package name is pre-existing and not modified. No security or crash risk identified.
No code or configuration changed.
