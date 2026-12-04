# GIT.11 — Functions Dependency Advisory Inventory

**Repository:** `SokolSaitiAlb/takvimi-per-shqiptaret`  
**Branch:** `agent/git-11-dependency-security`  
**CI run:** `47397352290` (push event)  
**Commit audited:** `f27c6173fe341cd11e5490cf2c1bf36f99b40d4b`  
**Status:** INVENTORY CAPTURED — REMEDIATION NOT YET APPLIED  
**Date:** 2026-12-04

## CI evidence

- `npm ci` completed for `functions/`.
- `npm audit --json` completed and produced artifact `functions-npm-audit` (artifact ID `15876251406`, SHA-256 `c305efa6afa31747bfdb7c0bc1c4d88573acdad9d160285c69347b6cbc787d32`).
- Audit summary: **13 vulnerabilities — 12 moderate, 1 high**.
- Functions TypeScript build and tests passed; test output reported **211 passing**.
- The separate Android job was still running at the time of this inventory; it is not part of the Functions dependency result.

## Exact package inventory from npm audit output

| Package | Severity | Direct dependency | Vulnerable range | npm fix suggestion |
|---|---|---:|---|---|
| `@google-cloud/firestore` | Moderate | No | `7.5.0-pre.0 || 7.6.0 - 7.11.6` | `firebase-admin@13.10.0` (major) |
| `@google-cloud/storage` | Moderate | No | `2.2.0 - 2.5.0 || 5.19.0 - 8.0.0` | `firebase-admin@13.10.0` (major) |
| `firebase-admin` | Moderate | Yes | `7.0.0 - 8.2.0 || 10.2.0 - 14.3.0` | `13.10.0` (major) |
| `firebase-functions` | Moderate | Yes | `5.0.0 - 6.1.0` | `7.4.0` (major) |
| `gaxios` | Moderate | No | `6.4.0 - 6.7.1` | Non-major transitive fix available |
| `google-gax` | Moderate | No | `4.0.5-experimental - 4.6.1` | `firebase-admin@13.10.0` (major) |
| `googleapis` | Moderate | Yes | `33.0.0 - 149.0.0` | `178.0.0` (major) |
| `googleapis-common` | Moderate | No | `<=7.2.0` | `googleapis@178.0.0` (major) |
| `mocha` | Moderate | Yes | `8.2.0 - 12.0.0-beta-2` | `12.0.3` (major) |
| `retry-request` | Moderate | No | `7.0.0 - 7.0.2` | `firebase-admin@13.10.0` (major) |
| `serialize-javascript` | **High** | No | `<=7.1.2` | `mocha@12.0.3` (major) |
| `teeny-request` | Moderate | No | `3.9.1 - 9.0.0` | `firebase-admin@13.10.0` (major) |
| `uuid` | Moderate | No | `<11.1.1` | `firebase-admin@13.10.0` (major) |

## High-severity advisory detail

The transitive `serialize-javascript` dependency has three reported advisory titles in the captured audit output:

- Remote code execution via `RegExp.flags` and `Date.prototype.toISOString()`.
- CPU exhaustion denial of service via crafted array-like objects.
- Cross-site scripting via unescaped `</script` at the end of a serialized function body.

The report does not claim these are independently exploitable through Takvimi's runtime paths; reachability must be assessed against the actual dependency graph and use sites.

## Remediation decision

Do **not** run `npm audit fix --force` blindly. The suggested clean fixes require major upgrades of four direct dependencies:

- `firebase-admin` 12.x → 13.10.0
- `firebase-functions` 5.x → 7.4.0
- `googleapis` 140.x → 178.0.0
- `mocha` 10.x → 12.0.3

These changes require a compatibility review of Cloud Functions v1 trigger APIs, callable/RTDN behavior, Google Play API calls, Node 20 runtime support, test runner behavior, and lockfile integrity. Remediation should be isolated, tested, and staged; no dependency versions were changed in GIT.11.

## Governance

- No production deployment.
- No Firebase project configuration or secrets changed.
- No merge to `integrate-android` or `main`.
- PR #4 remains draft and stacked on PR #3.
