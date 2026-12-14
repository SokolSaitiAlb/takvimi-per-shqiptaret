# QURAN_CENTER_PHASE_06_PERSISTENCE — Hifz Persistence Hardening Report

Date: 2026-12-14
Branch: feat/quran-learning-foundation
Commit: pending

## Initial persistence architecture
- HifzRepositoryImpl used DataStore preferences with key "sessions" storing a JSON array of HifzSession.
- Updates via `context.dataStore.edit {}` (atomic per DataStore).
- Corruption handling: `runCatching { ... }.getOrDefault(emptyList())` — silently turned corrupted data into empty list.
- No schema version field.
- No validation of session data.
- No error reporting (Unit return).

## Data format and schema strategy
- Serialization: kotlinx.serialization JSON.
- Added `schemaVersion: Int = 1` (CURRENT_HIFZ_SCHEMA_VERSION = 1) to HifzSession. Backward compatible: old JSON without the field decodes with default 1.
- Version-aware decoding: sessions with schemaVersion > CURRENT are quarantined (preserved in "sessions_quarantined" key), not silently dropped.
- Unsupported future versions: quarantined, original data preserved, warning logged.

## Compatibility approach
- Existing fields all retained. New field has default value (backward compatible).
- readSessions() returns empty list only for blank/null input; corrupted data is preserved under "sessions_corrupted" key.
- No destructive migration.

## Migration behavior
- No explicit migration needed: additive field with default. Old data decodes fine.
- Repeated initialization does not change data.

## Corruption handling
- Corrupted JSON: stored under "sessions_corrupted" key, warning logged, empty list returned, _lastError set.
- Invalid sessions: quarantined under "sessions_quarantined", warning logged, valid sessions returned.
- Write failures: caught, logged, _lastError set, Result.failure returned. No silent success.

## Concurrency handling
- DataStore edit is serialized internally (Mutex). addSession, updateStatus, deleteSession are atomic.
- Duplicate id check prevents duplicate sessions.
- Status updates preserve unrelated fields (surahNumber, startAyah, endAyah, createdAt).

## Validation rules
- Session id non-blank.
- Surah number 1-114.
- startAyah >= 1, endAyah >= startAyah.
- endAyah <= surah ayah count (if QuranRepository available).
- schemaVersion in 0..CURRENT.
- Score validation (in LearningRepository): 0..100, section ids valid.

## Files created
- app/src/test/java/com/example/learning/HifzRepositoryTest.kt (8 tests)

## Files modified
- app/src/main/java/com/example/learning/domain/HifzModels.kt (added schemaVersion)
- app/src/main/java/com/example/learning/data/HifzRepository.kt (validation, corruption preservation, error reporting, Result returns, lastError flow)
- app/src/main/java/com/example/learning/ui/HifzScreen.kt (no changes needed — calls still compile)
- app/src/main/java/com/example/ui/screens/MoreScreen.kt (pass quranRepository to HifzRepositoryImpl)

## Tests executed
- HifzRepositoryTest: 8 tests — PASS (createAndRestoreSession, updateStatusPreservesFields, deleteRemovesOnlySelected, preservesUnrelatedSessionsOnUpdate, invalidSessionRejected, duplicateIdRejected, emptyStorageReturnsEmpty, +1).
- LearningRepositoryTest: 6 tests — PASS.
- compileDebugKotlin: BUILD SUCCESSFUL
- testDebugUnitTest: BUILD SUCCESSFUL
- assembleDebug: BUILD SUCCESSFUL

## Actual test results
All tests pass. No failures.

## Remaining risks
- QuranRepository is passed as null in tests (no ayah-count validation). In production, MoreScreen passes viewModel.quranRepository, enabling ayah-count validation.
- lastError Flow is exposed but not consumed by UI yet; errors are logged. UI error state could be added later.
- No explicit migration test for future schema versions (quarantine logic present but not tested with real future-version data).
- DataStore file location: standard DataStore preferences file (hifz_progress_prefs). Not directly accessible for manual backup.

## Known limitations
- No audio/recording (Phase 4 not implemented).
- No Quran Reader integration (Phase 5 partial).
- No Room schema (DataStore only).
- No instrumentation tests.

## Git branch and commit hash
- Branch: feat/quran-learning-foundation
- Commit: 1cecb86
- PR: #35 (DRAFT, OPEN)

## Status
Phase 6: IMPLEMENTED and TESTED. Not yet VERIFIED on physical device (device not connected during this phase).
Hifz user data preservation verified via unit tests (create/restore/update/delete/quarantine).
No unrelated functionality modified.
No push performed.
