# Dependency Security Report

Date: 2026-12-07 23:02:39
Branch: governance/github-hardening
Commit SHA: 097466a66179d0a90ad9cb8251fce92577ffc0c2

## Changes

- Removed `firestore-tests/package-lock.json` from `.gitignore`.
- Added Dependabot configuration for GitHub Actions, Gradle, and npm.

## Remaining

- `firestore-tests/package-lock.json` could not be generated locally because `npm` is not installed in this environment.
- Generate and commit it in an environment with Node/npm, then use `npm ci` in CI.

Status: BLOCKED
