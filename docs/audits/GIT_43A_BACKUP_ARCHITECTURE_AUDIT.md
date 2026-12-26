# GIT.43-A — Backup Architecture Refactor Audit

**Status:** IN PROGRESS — DataStore profile/UI/location separation implemented; CI validation pending  
**Base:** `main` at `f84792ab82dca324aa1b4c5a3285b9df7e6151d6`  
**Working branch:** `feat/git-43a-backup-architecture`  
**Release status:** no merge, no release, no production deployment authorized.

## 1. Owner-approved requirements

- Keep Android Auto Backup enabled only for data explicitly approved for backup.
- Cloud backup must fail closed unless the platform reports encryption capability.
- Device-to-device transfer uses its own explicit allowlist; do not claim it has the same encryption guarantees as cloud backup.
- Preserve Room user data, prayer/Qibla settings, and interface/language preferences.
- Exclude private profile fields (name, gender, age range) from cloud backup, device transfer, and JSON export.
- Exclude all location data from JSON export/import: GPS coordinates, city, country, timezone, municipality/locality, and regional/profile identifiers. Legacy JSON location fields are ignored and never applied.
- Exclude precise GPS coordinates, credentials/tokens/secrets, cache/temp/technical data, audio/temp files, and Quran assets.
- Keep Firebase/Cloud Sync disabled.
- JSON export and import must both be functional.
- Preserve all existing Quran assets and religious content unchanged.
- This work remains on a separate branch and its PR remains DRAFT/OPEN.

## 2. Baseline evidence

Audited `main` at the base SHA above.

### Android manifest and XML

- `AndroidManifest.xml` has `android:allowBackup="true"`.
- It references `@xml/backup_rules` and `@xml/data_extraction_rules`.
- Both XML files are currently template/empty rules. They do not provide the required explicit allowlist/exclusions.
- No backup-rule changes have been made in this audit commit.

### Mixed DataStore files

| Existing file | Current contents | Required treatment |
|---|---|---|
| `user_app_preferences` | Theme, font, time format, navigation, wallpaper; name, gender, age range; community leaderboard preferences | Migrate UI settings to a dedicated backup-eligible store; profile fields to a separate permanently excluded store; keep legacy file excluded |
| `onboarding_prefs` | First-launch, language, theme/UI settings; name, gender, age range | Migrate language/UI settings to a dedicated backup-eligible store; profile fields to excluded profile store; keep legacy file excluded |
| `location_settings` | City, country, timezone, location mode, latitude, longitude, municipality/locality and selected profile ID | Split non-coordinate regional preferences from precise coordinates; old mixed file remains excluded |

Migration must be idempotent and crash-safe. New data must be written and read back successfully before legacy keys are removed. Legacy mixed files must remain excluded from both backup channels so historical profile values cannot leak.

### Room database

The exported Room schema is version 20 and contains **37 tables** in the single file `takvimi_app_database`.

User-owned data includes bookmarks, favorites, dhikr sessions/history/statistics, reading sessions/stats, Quran notes/highlights/progress, word-learning progress/favorites/stats, quiz results, Hifz verses, reflections, collections/items, study plans, prayer progress, fasting logs, trivia stats, achievements, and saved-place metadata.

Technical/catalogue data includes Quran analytics logs, app statistics, mosque catalogue/FTS, cached places, recent place searches, and scheduler journal/dedupe/retry state. Some records require a product decision about whether they are durable user state or recomputable technical state; do not silently classify them as exportable.

**Important location exception:** `favorite_places` contains latitude/longitude. It cannot be placed unmodified in the backup-eligible Room file while satisfying the GPS exclusion. Preserve the user's saved-place names/details by separating non-coordinate saved-place metadata from precise coordinates, with the coordinate store excluded. The same rule applies to any other user-owned record containing precise coordinates.

A Room XML rule operates on the database file, not individual tables. The split therefore requires explicit database ownership, DAOs/repositories, migration and verification. Do not copy the old database wholesale into the backup-eligible database.

### Existing JSON backup

`BackupRestoreRepository` currently exports six groups (bookmarks, favorites, Quran notes, dhikr sessions, prayer progress, fasting logs). `restoreFromJson` only parses the envelope and returns success; it does not restore records. The current format is therefore not a functional round-trip backup.

The replacement must use a versioned envelope, explicit supported record groups, strict validation and a single Room transaction for import. Private profile fields and all location data (GPS, city, country, timezone, municipality/locality and regional identifiers) must never be serialized. Legacy JSON location fields must be ignored and never applied. Prayer-calculation preferences may be backed up only when represented independently of location. Unsupported/unknown fields must not be applied. Import must preserve unrelated records and define deterministic conflict behavior.

## 3. Required implementation phases

1. **DataStore separation**
   - Introduce dedicated UI/language preferences and private-profile stores.
   - Split location preferences from precise coordinates.
   - Add idempotent migration with copy/read-back verification and only then remove legacy private keys.
   - Exclude legacy mixed files permanently.
   - Audit every DataStore and SharedPreferences file before allowing any additional file into backup.

2. **Room separation**
   - Classify all 37 tables and all columns by user ownership, technical/cache status, and location sensitivity.
   - Create separate user-data and technical/cache databases with explicit schemas.
   - Extract saved-place coordinates into an excluded store while preserving saved-place metadata.
   - Implement transactional, resumable, idempotent migration from v20; verify per-table row counts and stable primary-key/content checks before marking migration complete.
   - Keep the original v20 database intact until all destination data is verified. Never use destructive migration fallback.

3. **Android backup policy**
   - Use explicit allowlists for cloud and device transfer.
   - Cloud: Android 12+ `disableIfNoEncryptionCapabilities="true"`; legacy rules require client-side encryption where supported.
   - API 26–27: fail closed for cloud backup because encrypted-only capability cannot be established by the approved rule mechanism.
   - Keep profile, coordinate, legacy mixed stores, technical/cache stores, audio/temp data and any unapproved file domains excluded.
   - Device transfer is separately allowlisted; do not state that its encryption properties are equivalent to cloud backup.

4. **JSON export/import**
   - Define a versioned schema covering the approved user-owned records and approved settings.
   - Explicitly omit profile fields, precise coordinates, secrets, Quran assets and technical/cache data.
   - Implement bounded input size, schema/version checks, record validation, transaction rollback and conflict policy.
   - Add round-trip, malformed-input, partial-import, duplicate-ID, privacy-redaction and transaction-failure tests.

5. **Verification**
   - Unit and migration tests for old and new DataStores.
   - Room migration tests from v20 with representative populated rows in every table.
   - Assertions that no private profile key or coordinate value appears in either backup database/store or JSON.
   - XML/manifest policy tests for API 26–27, API 28–30 and API 31+.
   - Android CI and, when available, physical Pixel 8a backup/restore and device-transfer validation.

## 4. Safety gates

- No backup rules may be enabled for the new stores until profile and coordinate separation tests pass.
- No legacy source data may be deleted until destination read-back and integrity checks pass.
- No destructive Room migration or `fallbackToDestructiveMigration` may be introduced.
- Do not change Prayer Engine, Qibla, Adhan, Quran Reader, Quran assets, or religious content as part of this task.
- Keep PR DRAFT/OPEN. No merge, release, deployment, donation/payment activation, or Firebase/cloud sync.

## 5. Current implementation status

- [x] Owner authorization recorded.
- [x] Working branch created from the verified main SHA.
- [x] Baseline manifest, DataStore, Room schema and JSON backup implementation inspected.
- [ ] DataStore and location-store refactor.
- [ ] Room database split and verified migration.
- [ ] Explicit Android backup allowlists/exclusions.
- [ ] Functional JSON import/export.
- [ ] Automated privacy/migration tests and CI.
- [ ] Pixel 8a backup/restore validation.

This report records the verified starting point and implementation gates. It does not claim that backup is safe or that the architecture refactor is complete.


## 6.1 JSON location privacy policy — owner-approved

- JSON export uses an explicit allowlist of user-owned record groups; location settings are not part of the export.
- A recursive privacy filter removes location-bearing keys from legacy JSON payloads before any future restore consumer can inspect them.
- GPS coordinates, city, country, timezone, municipality/locality, region names and selected regional profile identifiers are excluded.
- Legacy JSON files containing these fields are accepted only after those fields are stripped; they are never restored.
- Prayer calculation preferences remain eligible only as independent calculation settings, without city/country/timezone or coordinate values.
- Re-selecting location after restore is an intentional user action.

**Implementation note:** the current `restoreFromJson` implementation still validates/parses the envelope and does not restore database records. The privacy filter does not change that limitation or claim that JSON round-trip restore is complete.
