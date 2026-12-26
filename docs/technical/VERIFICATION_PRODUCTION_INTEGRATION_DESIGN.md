# Verification Production Integration Design

**Project:** Takvimi për Shqiptarët
**Document ID:** VERIFICATION_PRODUCTION_INTEGRATION_DESIGN_01
**Date:** 2026-12-26
**Status:** DESIGN ONLY — NO IMPLEMENTATION AUTHORIZED
**Prerequisite:** PHASE 2C.1–2C.9-R1 completed and verified

---

## 1. Current Architecture Findings

### 1.1 Verification Infrastructure (Implemented, Not Wired)

| Component | File | Type | Status |
|---|---|---|---|
| `VerificationTransitionService` | `data/verification/VerificationService.kt` | Class | Implemented, not wired |
| `VerificationRepository` interface | `data/repository/VerificationRepository.kt` | Interface | Implemented, not wired |
| `VerificationRepositoryImpl` | `data/repository/VerificationRepository.kt` | Class | Delegates to service, not wired |
| `VerificationHistoryDao` | `data/database/VerificationHistoryDao.kt` | DAO (Room) | Registered in AppDatabase |
| `VerificationStateDao` | `data/database/VerificationStateDao.kt` | DAO (Room) | Registered in AppDatabase |
| `VerificationTransitionEvaluator` | `data/verification/VerificationTransitionEvaluator.kt` | Object | Pure logic, no dependencies |
| `ContentFingerprint` | `data/verification/ContentFingerprint.kt` | Object | Pure utility, no dependencies |
| `VerificationModels` | `data/verification/VerificationModels.kt` | Data classes + enums | No dependencies |

### 1.2 Application Architecture (Existing)

- **ViewModel:** `AppViewModel` extends `AndroidViewModel`, instantiated by Android framework.
- **Repositories:** Created directly in `AppViewModel` constructor (no DI framework). Pattern: `val xRepository = XRepositoryImpl(dao, assetRepository)`.
- **DAOs:** `AppDatabase.getDatabase(context).appDao()` etc.
- **Asset loading:** `AssetRepository` loads from APK assets via `context.assets.open()`.
- **Flows:** `StateFlow`/`Flow` exposed from ViewModel, collected in Compose screens.
- **Threading:** `Dispatchers.IO` for database operations, `viewModelScope` for coroutine lifecycle.
- **DI:** `com.example.di.AppDependencies` exists for process-level singletons (LocationRepository only). Most repositories are created directly in AppViewModel.

### 1.3 Verification Service Architecture (Current)

```
(No production entry point — neither service nor repository is wired into AppViewModel)

VerificationTransitionService (single authoritative service)
  ├── VerificationHistoryDao (insert-only, append-only)
  ├── VerificationStateDao (upsert + query)
  ├── AppDatabase (Room, version 23)
  │   ├── withTransaction { } (atomicity)
  │   ├── verification_history table (append-only)
  │   └── verification_state table (current state)
  └── VerificationTransitionEvaluator (transition logic, 36 transitions)

VerificationRepositoryImpl (delegates to VerificationTransitionService)
  └── VerificationTransitionService (single authoritative path)
```

### 1.4 Key Architectural Constraints

1. **No DI framework:** Repositories are instantiated directly in `AppViewModel`. No Hilt, Koin, or other DI.
2. **Single ViewModel:** `AppViewModel` is the central ViewModel for the entire app.
3. **Offline-first:** All content loaded from APK assets. No network dependency for content.
4. **Room database:** Single `AppDatabase` instance with `@Database` annotation. Version 23.
5. **Protected components:** Prayer, Qibla, Adhan, Quran Reader, WBW, Tafsir, Hifz, Dhikr counters are off-limits.

---

## 2. Proposed Integration Architecture

### 2.1 Design Decision: Repository in AppViewModel

Following the existing pattern, `VerificationRepository` and `VerificationTransitionService` will be instantiated in `AppViewModel`:

```kotlin
// In AppViewModel constructor:
val verificationRepository: VerificationRepository = VerificationRepositoryImpl(
    appDatabase.verificationHistoryDao(),
    appDatabase.verificationStateDao(),
    appDatabase
)
val verificationTransitionService: VerificationTransitionService = VerificationTransitionService(
    appDatabase.verificationHistoryDao(),
    appDatabase.verificationStateDao(),
    appDatabase
)
```

**Rationale:** Matches existing pattern. No new DI framework needed. Consistent with `dhikrRepository`, `duaRepository`, etc.

### 2.2 Dependency Flow

```
AppViewModel
  ├── dao (AppDao from AppDatabase)
  ├── assetRepository (AssetRepository)
  ├── verificationRepository (VerificationRepositoryImpl)
  │     ├── historyDao (VerificationHistoryDao)
  │     ├── stateDao (VerificationStateDao)
  │     └── database (AppDatabase)
  └── verificationTransitionService (VerificationTransitionService) — internal to repository
```

### 2.3 Application Integration Points

The verification service can be invoked from:

1. **HadithDetailScreen** — when a reviewer verifies a hadith (future, requires reviewer UI)
2. **AqidahArticleScreen** — when a reviewer verifies an Aqidah article (future)
3. **TawhidArticleScreen** — when a reviewer verifies a Tawhid article (future)
4. **DhikrScreen** — when a reviewer verifies a Dhikr (future)
5. **Admin/Settings screen** — for bulk verification operations (future)

**Note:** In the current app, there is NO reviewer UI. Verification is a technical workflow that would be triggered by an admin/reviewer action. The integration points are defined but not yet implemented.

### 2.4 Error Handling Strategy

- `VerificationTransitionService.submitDecision()` returns `TransitionOutcome` (Success/Rejected/Error).
- `VerificationRepository.submitVerificationDecision()` wraps in `Result<VerificationEvent>`.
- UI layer receives `Result` and displays appropriate message.
- No exceptions thrown to UI layer (all caught and wrapped).
- Persistence failures return `TransitionOutcome.Error(exception)`.

### 2.5 Idempotency Strategy

- Caller provides `idempotencyKey: String?`.
- If key is provided and matches an existing event, the original result is returned (no duplicate).
- If key is provided but payload differs, a conflict is returned.
- If no key is provided, no idempotency check is performed (backward compatible).
- Unique index on `idempotencyKey` prevents database-level duplicates.

### 2.6 Testing Strategy

- **Unit tests:** `VerificationTransitionEvaluatorTest` (pure logic, no DB)
- **Model tests:** `VerificationModelCompatibilityTest` (serialization, defaults)
- **Service tests:** `VerificationServiceTest` (real Room DB, basic submission)
- **Migration tests:** `RoomMigration20To21Test` (real Room DB, table creation)
- **Trigger tests:** `VerificationHistoryTriggerTest` (real Room DB, direct SQL)
- **Repository tests:** `VerificationRepositoryTest` (real Room DB, delegation)
- **Integration tests:** Future (requires production wiring)

### 2.7 Protected Boundaries

The following components must NOT be integrated with verification:

- Prayer Engine / calculations
- Qibla
- Adhan
- Quran Reader
- Word-by-Word Quran
- Hifz
- Existing Dhikr counters / sequences
- Tafsir (models, repository, UI, assets, content)

Verification integration is ONLY for religious content review workflow. It does NOT affect:
- Prayer times
- Qibla direction
- Quran reading
- Dhikr counting
- Any protected functionality

### 2.8 Implementation Sequence (PHASE 2E.2–2E.4)

**PHASE 2E.2 — Production Wiring:**
1. Add `verificationRepository` property to `AppViewModel`
2. Add `verificationTransitionService` property to `AppViewModel`
3. Ensure `AppDatabase` is accessible
4. Add verification state Flow to `AppViewModel`
5. Verify compilation

**PHASE 2E.3 — Application Integration Tests:**
1. Create integration tests for dependency resolution
2. Create integration tests for request submission
3. Create integration tests for idempotency
4. Create integration tests for failure handling
5. Create integration tests for persistence and lifecycle

**PHASE 2E.4 — Verification Status Presentation:**
1. Design status display component
2. Implement status badge/label in relevant screens
3. Add ViewModel state exposure
4. Add UI tests
5. Verify accessibility

### 2.9 Known Risks and Unresolved Decisions

1. **No reviewer UI exists.** Verification is a technical workflow with no UI trigger. An admin/reviewer screen would be needed.
2. **No reviewer authorization mechanism.** The app has no user management. Reviewer roles ("owner", "qualified_reviewer") are conceptual.
3. **Tafsir exclusion.** Any verification of Tafsir content requires separate authorization.
4. **Production wiring not yet done.** The infrastructure exists but is not integrated.
5. **Compose UI tests not yet created.** Verification status display cannot be tested without androidTest infrastructure.

---

## 3. Prerequisite Verification

### PHASE 2D Completion Status

| Phase | Status | Evidence |
|---|---|---|
| PHASE 2D.1 | ✅ Completed | Verification models, evaluator, entity, DAO, migration, fingerprint implemented |
| PHASE 2D.2 | ✅ Completed | Transaction reliability tests, repository tests, trigger tests |
| PHASE 2D.3 | ✅ Completed | Idempotency, concurrency, migration validation |
| PHASE 2D.4 | ✅ Completed | Serialization compatibility, documentation |

### Actual Code Verification

- `VerificationTransitionService` exists in `data/verification/VerificationService.kt` ✅
- `VerificationRepository` interface exists in `data/repository/VerificationRepository.kt` ✅
- `VerificationRepositoryImpl` exists and delegates to service ✅
- `VerificationHistoryDao` exists in `data/database/VerificationHistoryDao.kt` (insert-only) ✅
- `VerificationStateDao` exists in `data/database/VerificationStateDao.kt` (upsert + query) ✅
- `VerificationTransitionEvaluator` exists with 36 transitions ✅
- `ContentFingerprint` exists with SHA-256 ✅
- Room migration 20→21→22→23 exists in `AppDatabase.kt` ✅
- SQLite triggers exist in migration + onCreate ✅
- 530 tests pass, 0 failures ✅

### Unresolved Blockers

1. **No production wiring:** Neither service nor repository is instantiated in `AppViewModel`.
2. **No reviewer UI:** No screen triggers verification submission.
3. **No reviewer authorization:** No user management system.
4. **Tafsir exclusion:** Tafsir verification requires separate authorization.

---

## 4. Files Inspected

| File | Inspected | Key Findings |
|---|---|---|
| `AppViewModel.kt` | ✅ | Repositories created directly in constructor; no DI framework; no Verification references |
| `VerificationService.kt` | ✅ | `VerificationTransitionService` class; uses `withTransaction`; single authoritative path |
| `VerificationRepository.kt` | ✅ | Interface + `VerificationRepositoryImpl`; delegates to service |
| `VerificationTransitionEvaluator.kt` | ✅ | 36 transitions; single `evaluate()` method |
| `ContentFingerprint.kt` | ✅ | SHA-256 with canonical representation |
| `AppDatabase.kt` | ✅ | Version 23; 4 migrations; triggers in migration + onCreate |
| `VerificationHistoryDao.kt` | ✅ | Insert-only (no UPDATE/DELETE) |
| `VerificationStateDao.kt` | ✅ | Upsert + query (no delete) |
| `DhikrScreen.kt` | ✅ | No verification references |
| `AqidahArticleScreen.kt` | ✅ | No verification references |
| `TawhidArticleScreen.kt` | ✅ | No verification references |

---

## 5. Protected Boundaries

The following components must NOT be integrated with verification:

- Prayer Engine / calculations
- Qibla
- Adhan
- Quran Reader
- Word-by-Word Quran
- Hifz
- Existing Dhikr counters / sequences
- Tafsir (models, repository, UI, assets, content)

Verification integration is ONLY for religious content review workflow. It does NOT affect any protected functionality.

---

## 6. Known Risks and Unresolved Decisions

1. **No reviewer UI exists.** Verification is a technical workflow with no UI trigger. An admin/reviewer screen would be needed.
2. **No reviewer authorization mechanism.** The app has no user management. Reviewer roles ("owner", "qualified_reviewer") are conceptual.
3. **Tafsir exclusion.** Any verification of Tafsir content requires separate authorization.
4. **Production wiring not yet done.** The infrastructure exists but is not integrated.
5. **Compose UI tests not yet created.** Verification status display cannot be tested without androidTest infrastructure.

---

## 7. Recommended Implementation Sequence (PHASE 2E.2–2E.4)

### PHASE 2E.2 — Production Wiring

1. Add `verificationRepository` property to `AppViewModel`
2. Add `verificationTransitionService` property to `AppViewModel`
3. Ensure `AppDatabase` is accessible
4. Add verification state Flow to `AppViewModel`
5. Verify compilation

### PHASE 2E.3 — Application Integration Tests

1. Create integration tests for dependency resolution
2. Create integration tests for request submission
3. Create integration tests for idempotency
4. Create integration tests for failure handling
5. Create integration tests for persistence and lifecycle

### PHASE 2E.4 — Verification Status Presentation

1. Design status display component
2. Implement status badge/label in relevant screens
3. Add ViewModel state exposure
4. Add UI tests
5. Verify accessibility

---

## 8. Files Created or Modified

| Action | File | Purpose |
|---|---|---|
| Created | `docs/technical/VERIFICATION_PRODUCTION_INTEGRATION_DESIGN.md` | Production integration design |

**No other files modified.** No source code changes. No Git mutations.

---

## 9. Git Preservation Report

| Check | Value | Unchanged |
|---|---|---|
| Branch | `test/quran-ayah-serializer` | ✅ |
| HEAD | `44056d6224d1c0037f7c684bcb0df97eaa08d51d` | ✅ |
| Staged changes | 0 | ✅ |
| Tracked modifications | 23 | ✅ |
| Untracked files | 101 | ✅ |
| Files modified by this phase | 1 (documentation only) | ✅ |
| Git state changed | No | ✅ |
| PR #35 | OPEN / DRAFT / NOT MERGED | ✅ |

---

## 10. Final Status

**PHASE 2E.1 COMPLETE — DESIGN ONLY**

The production integration design document has been created at `docs/technical/VERIFICATION_PRODUCTION_INTEGRATION_DESIGN.md`. The design follows the existing application architecture (no DI framework, direct repository instantiation in AppViewModel). All protected boundaries are respected.

**No implementation was performed.** No source code changes. No Git mutations. No PR modifications.

**STOP. No implementation. No production wiring. No UI changes. Awaiting owner authorization for PHASE 2E.2.**

**Saktësia fetare para sasisë së përmbajtjes.**