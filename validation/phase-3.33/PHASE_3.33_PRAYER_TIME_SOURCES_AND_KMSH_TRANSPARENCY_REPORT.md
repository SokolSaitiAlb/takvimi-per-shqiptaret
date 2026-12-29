# Phase 3.33 — Prayer Time Sources and Methodology Transparency

Date: 2026-12-29  
Type: Controlled UI and documentation implementation. The existing prayer calculation engine and all calculation parameters remain unchanged.

## Objective

Organize the existing Settings transparency content under **Prayer time sources and methodology**, with two clearly distinguished subsections:
1. Astronomical calculation (existing Adhan-based calculation and its actual runtime parameters).
2. Official KMSH timetable (approved source, with implementation and synchronization state disclosed honestly).

## Repository findings

- Phase 3.25 already implemented the read-only astronomical methodology section.
- Phase 3.26 recorded physical-device validation of the existing section.
- Phase 3.27 documented regional methodology decisions and unresolved source/licensing constraints.
- The current main branch contains no KMSH prayer-time API client, server sync job, KMSH prayer-time storage model, or app-side repository for synchronized KMSH prayer times.
- KMSH API use was approved for the project for supported cities in Albania, Kosovo, and North Macedonia. The technical API contract is not present in the repository.

## Changes in this phase

- Added a parent heading and explicit **Astronomical calculation** subsection to the existing Settings transparency component.
- Added a separate **Official KMSH timetable** subsection.
- Added a clear pending-integration status. The UI does not claim a live API connection or invent a last-sync timestamp.
- Added the selected app city as context only, with a note that actual availability depends on the API's supported-city list.
- Documented the intended server-to-server flow: scheduled server retrieval, response validation, persistence, app retrieval, and local offline cache. API credentials must remain server-side.
- Added Albanian and English resource strings and UI regression assertions.
- Kept the component read-only. No calculation, prayer preference, location preference, database schema, migration, notification, or existing prayer-engine behavior was changed.

## Synchronization architecture and activation gate

The intended production flow is:

1. A server-side scheduled job requests the KMSH API using server-held credentials/configuration.
2. The backend validates response shape, supported city identity, local date, timezone, prayer-time fields, and freshness before accepting a payload.
3. Valid records are persisted with source identifier, city identifier, local date, timezone, retrieval timestamp, and payload/version metadata.
4. The Android client fetches only the backend's normalized data and caches the last known-good records for offline use.
5. Failed requests do not overwrite last-known-good data. The UI must expose stale/cache status and the actual successful synchronization timestamp.
6. The astronomical Adhan calculation remains separately identified; no silent substitution or mixing of source values is allowed.

**Not activated in this phase:** live API calls, scheduled jobs, backend persistence, Android network integration, or a displayed successful synchronization timestamp.

## Blocking technical contract

Before implementing the live connector, the repository needs the KMSH-provided technical documentation and confirmed values for:
- Base URL and endpoint paths.
- Authentication method and credential rotation requirements.
- Request parameters and supported-city identifiers/mapping.
- Response schema, date semantics, timezone semantics, and daylight-saving handling.
- Rate limits, refresh expectations, error codes, and service availability expectations.
- Attribution wording and any caching/retention conditions.

No endpoint, API key, response field, refresh interval, or city mapping was guessed or added.

## Verification

- Added Compose assertions for the KMSH subsection and its pending state in English.
- Extended Albanian localization assertions for both subsection headings and the pending synchronization status.
- Static source review confirms no prayer calculation or preference mutation was introduced.
- Build and automated test execution were not available through the GitHub repository connector in this session; CI must provide executable verification after push.

## Safety and non-regression

- No change to Adhan parameters, Fajr/Isha angles, Asr madhab, Imsak offset, high-latitude rule, Temkin, city offsets, prayer schedule selection, or religious content.
- No claim that KMSH data is currently being fetched.
- No API credentials or secrets added.
- No deployment, release, merge, or production activation.

## Status

**UI/DOCUMENTATION: IMPLEMENTED — PENDING CI AND DEVICE VALIDATION.**  
**LIVE KMSH API SYNCHRONIZATION: BLOCKED ON TECHNICAL API CONTRACT.**