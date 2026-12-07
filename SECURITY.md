# Security Policy

## Reporting a vulnerability

Do not open a public issue for a suspected security vulnerability.

Report security concerns privately to the repository owner through GitHub security advisories or another private channel.

## Secrets

- Never commit API keys, Firebase service account JSON, keystores, or passwords.
- `app/google-services.json` is materialized in CI from `GOOGLE_SERVICES_JSON`.
- Debug keystores are generated ephemerally in CI.
- Production signing credentials must remain in GitHub Secrets.

## Scope

This repository contains Android, Firebase Functions, and Firestore rules. Security-sensitive changes require review by the repository owner.
