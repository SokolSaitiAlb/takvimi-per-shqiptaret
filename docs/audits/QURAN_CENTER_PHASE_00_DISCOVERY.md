# QURAN_CENTER_PHASE_00_DISCOVERY — Repository & Architecture Discovery

Audit date: 2026-12-14
Repository: https://github.com/SokolSaitiAlb/takvimi-per-shqiptaret
Branch: feat/quran-learning-foundation
Commit: 27ee8f7262abed593755ef1cb140355db4204cb0
Specification: Quran Learning Center Master Technical & Educational Specification v1.0

## 1. Executive Summary

The Quran Learning Center (Quran Learning Center) is partially implemented. Phase 1 (foundation), Phase 2 (audio scaffold), Phase 3 (18-lesson Noorani Qaida with original Albanian content), Phase 4 (video learning with external links), Phase 5 (Hifz workflow), Phase 6 (persistence hardening), Phase 7 (UI/UX), Phase 8 (partial validation) are implemented on `feat/quran-learning-foundation`.

The new master spec proposes two additional independent domains: Arabic Reading (AR.01–AR.10) and Tajweed (TJ.01–TJ.10), alongside the existing Hifz domain. These are NOT yet implemented. The existing 18-lesson curriculum (Noorani Qaida) must be audited and mapped against the new Arabic Reading curriculum without duplicating lessons or breaking Hifz.

Hifz is protected: its models, repository, DataStore, keys, schema, tests must not be modified.

## 2. Repository Baseline

- Branch: feat/quran-learning-foundation
- HEAD: 27ee8f7262abed593755ef1cb140355db4204cb0
- Main: 793b1f0e915f3343add12b75a4f75b064a7d95fa (merge commit for PR #39, which merged QUL.TRANSPARENCY.01; PR #35 remains DRAFT/OPEN and was not merged)
- PR #35: DRAFT/OPEN, ready for review, CI passed.
- Working tree: many untracked validation/audit files (from prior phases). No tracked modifications.
- Single module `:app`, Gradle 9.3.1, JDK 21, minSdk 26, targetSdk 36.
- Application ID: com.aistudio.takvimi.kwtp, namespace: com.example.

## 3. Existing Learning Center Inventory

Files under `com.example.learning`:
- domain/LearningModels.kt — LearningLesson, LessonSection, LearningExercise, LearningProgress, LessonStatus, ExerciseType
- domain/HifzModels.kt — HifzSession, HifzStatus (PROTECTED)
- data/LearningRepository.kt — interface + impl, DataStore "learning_progress_prefs"
- data/HifzRepository.kt — interface + impl, DataStore "hifz_progress_prefs" (PROTECTED)
- ui/LearningHomeScreen.kt — catalogue + Hifz/Video buttons
- ui/LessonScreen.kt — sections, exercises, completion
- ui/HifzScreen.kt — Hifz workflow
- ui/VideoLearningScreen.kt — video catalogue (external links only)
- ui/AudioPlayerControls.kt — audio scaffold (unavailable source state)
- ui/RecordingScreen.kt — Phase 4 skeleton

Navigation: MoreScreen → MoreSubPage.QURAN_LEARNING → LearningHomeScreen (repository created via remember(LocalContext)).

Content: 18 lessons, all contentStatus = "DRAFT". Lessons 1 and 18 have exercises. Others have empty exercises.

Tests:
- LearningRepositoryTest (6 tests): 18 lessons, progress persistence, validation (invalid id, score range, section id, reset).
- HifzRepositoryTest (8 tests): create/restore, update status, delete, preserve unrelated, invalid rejected, duplicate rejected, empty storage.

## 4. Arabic Reading AR.01–AR.10 Mapping

| AR | Topic | Existing implementation | Evidence | Coverage |
|---|---|---|---|---|
| AR.01 | Arabic alphabet | Lesson 1 "Shkronjat arabe" with 28 letters + exercise | LearningRepository.kt lesson(1) | PARTIAL (single lesson, basic) |
| AR.02 | Letter forms | Lesson 3 "Shkronjat e lidhura" with isolated/medial/final forms | lesson(3) | PARTIAL |
| AR.03 | Harakat | Lesson 4 "Harakat: Fetha, Kesra, Damma" | lesson(4) | PARTIAL |
| AR.04 | Tanwin | Lesson 6 "Tanwin" | lesson(6) | PARTIAL |
| AR.05 | Sukoon | Lesson 8 "Sukoon / Jazm" | lesson(8) | PARTIAL |
| AR.06 | Shaddah | Lesson 10 "Tashdeed / Shaddah" | lesson(10) | PARTIAL |
| AR.07 | Basic Madd | Lesson 12 "Madd bazë" | lesson(12) | PARTIAL |
| AR.08 | Letter combinations | Lesson 2, 5, 7, 9, 11, 13, 15 | various | PARTIAL |
| AR.09 | Word reading | Lesson 16 "Fjalë/fragmente kuranore" | lesson(16) | PARTIAL |
| AR.10 | Quran reading preparation | Lesson 17 "Përsëritje", Lesson 18 "Vlerësim final" | lesson(17-18) | PARTIAL |

Overall: The existing 18-lesson Noorani Qaida curriculum PARTIALLY covers AR.01–AR.10. No duplicate domain model exists. The spec proposes a separate ArabicReading domain (ArabicLetter, ArabicLesson, etc.) with independent persistence (arabic_reading_progress_prefs). This would be a NEW domain, not a duplicate of the existing Noorani Qaida lessons.

## 5. Tajweed TJ.01–TJ.10 Mapping

| TJ | Topic | Existing implementation | Coverage |
|---|---|---|---|
| TJ.01 | Introduction to Tajweed | None | MISSING |
| TJ.02 | Makhārij al-Hurūf | None | MISSING |
| TJ.03 | Sifāt al-Hurūf | None | MISSING |
| TJ.04 | Noon Sakinah and Tanween | Lesson 18 mentions "Rregulla të Noon Sakin/Tanween" in description | PARTIAL (mention only) |
| TJ.05 | Meem Sakinah | None | MISSING |
| TJ.06 | Madd rules | Lesson 12-13 (basic Madd) | PARTIAL (basic only) |
| TJ.07 | Qalqalah | None | MISSING |
| TJ.08 | Waqf and Ibtida | None | MISSING |
| TJ.09 | Quranic application | Lesson 16 (fragments) | PARTIAL |
| TJ.10 | Assessment | Lesson 18 (final quiz) | PARTIAL |

Overall: Tajweed is essentially MISSING. No Tajweed domain, models, repository, or UI exists. The spec proposes a new Tajweed domain with independent persistence (tajweed_progress_prefs).

## 6. Hifz Protection Audit

Protected files (must not be modified):
- app/src/main/java/com/example/learning/domain/HifzModels.kt
- app/src/main/java/com/example/learning/data/HifzRepository.kt
- app/src/main/java/com/example/learning/ui/HifzScreen.kt
- app/src/test/java/com/example/learning/HifzRepositoryTest.kt
- DataStore: "hifz_progress_prefs"
- Keys: "sessions", "sessions_corrupted", "sessions_quarantined"

Current Hifz implementation:
- HifzSession: id, surahNumber, startAyah, endAyah, status, selfAssessment, nextReviewEpochMillis, createdAtEpochMillis, schemaVersion (1).
- HifzRepository: addSession, updateStatus, deleteSession, sessions Flow, lastError Flow.
- HifzScreen: surah selection, ayah range, session creation, status buttons, delete, back.
- Tests: 8 tests, all PASS.

No modifications to Hifz in any prior phase. Hifz is protected.

## 7. Persistence and Architecture Assessment

Current persistence:
- LearningRepository: DataStore "learning_progress_prefs", key "progress_{lessonId}" storing JSON LearningProgress.
- HifzRepository: DataStore "hifz_progress_prefs", key "sessions" storing JSON array of HifzSession.

Proposed new stores:
- "arabic_reading_progress_prefs" — compatible (separate DataStore file).
- "tajweed_progress_prefs" — compatible (separate DataStore file).

No duplicate DataStore instances would be created (each domain has its own file). Good.

Repository pattern: existing LearningRepository interface + impl. New domains should follow same pattern.

DI: No DI framework (manual construction via remember in composables). New repositories should follow same pattern.

Navigation: MoreScreen uses MoreSubPage enum + AnimatedContent. New domains need new subpages or routes. Could add MoreSubPage.ARABIC_READING and MoreSubPage.TAJWEED.

Audio: AudioPlayerControls scaffold exists (unavailable source state). No licensed audio. Provider-independent interface needed.

RTL: Arabic text uses TextDirection.Rtl. Good.

Localization: Albanian strings hardcoded (consistent with existing pattern). New content should follow same.

Tests: Robolectric-based unit tests. Instrumentation tests available but OOM on device.

## 8. Navigation and UI Assessment

Current navigation:
- Bottom nav: Kreu, Takvimi, Kurani, Kibla, Të Tjera.
- MoreScreen: categories Adhurimi, Dituria, Koha & Historiku, Komuniteti, Aplikacioni.
- Learning entry: "Mëso Kuranin" under Dituria → LearningHomeScreen.
- LearningHomeScreen has internal navigation: lesson list → LessonScreen; Hifz button → HifzScreen; Video button → VideoLearningScreen.

New domains would need:
- Arabic Reading entry in MoreScreen or LearningHomeScreen.
- Tajweed entry in MoreScreen or LearningHomeScreen.
- Separate screens for each domain.

Recommendation: Add Arabic Reading and Tajweed as sections within LearningHomeScreen (tabs or cards), reusing the existing lesson/exercise UI patterns. Or add as separate MoreSubPage entries. Given the spec's 3-domain architecture, a tabbed LearningHomeScreen (Arabic Reading | Tajweed | Hifz) would be clean. But this changes existing UI. Alternative: add menu items under Dituria.

## 9. Testing and Quality Assessment

Existing tests:
- LearningRepositoryTest: 6 tests (18 lessons, progress persistence, validation).
- HifzRepositoryTest: 8 tests (create/restore, update status, delete, preserve unrelated, invalid, duplicate, empty, schema version).
- CommunityHomeScreenTest: 2 tests (Robolectric).
- CommunityHubTest: 4 tests.
- AboutUsScreenTest: 1 test.

Total learning-related: 14+ tests. All PASS.

Missing tests:
- Arabic Reading repository tests (no domain yet).
- Tajweed repository tests (no domain yet).
- LessonScreen UI tests.
- HifzScreen UI tests.
- Arabic RTL rendering tests.
- Font scaling tests.
- Instrumentation tests (blocked by OOM).

## 10. Licensing and Scholarly Review Risks

- All QUL resources: UNCONFIRMED — NOT CLEARED FOR REDISTRIBUTION.
- Noorani Qaida content: DRAFT, requires qualified religious review.
- Arabic Reading and Tajweed content: NOT YET CREATED. Must be original, reviewed, and not copied from QuranCentral.
- QuranCentral: reference-only (no download/scrape/reproduce). Licensing registry with statuses (UNKNOWN, LINK_ONLY, etc.).
- Dr. Musli Vërbani's works and MesoArabisht: reference materials only, not content licenses.
- No audio/video unauthorized. Audio scaffold shows "unavailable" state.

## 11. Technical Gaps and Dependencies

1. No Arabic Reading domain, models, repository, or UI exists.
2. No Tajweed domain, models, repository, or UI exists.
3. No audio provider interface (AudioPlayerControls is scaffold only).
4. No video embedding (external links only).
5. No Quran Reader integration for lesson examples.
6. No content review process documented beyond DRAFT status.
7. No instrumentation tests (OOM blocker).
8. No physical device validation for Arabic RTL or font scaling.

Dependencies:
- Arabic Reading and Tajweed require original Albanian content (qualified review).
- Audio requires verified/licensed audio sources.
- Video requires authorized embed URLs or external links.

## 12. Recommended Implementation Sequence

Per the spec's roadmap:
- Phase 0 (this discovery): COMPLETE (this report).
- Phase 1 (Content Validation): Map existing 18 lessons against Arabic Reading curriculum; validate; establish review records. Requires content decisions.
- Phase 2 (Arabic Reading Foundation): Domain models, repository, persistence, tests. Can proceed after Phase 1.
- Phase 3 (Arabic Reading Experience): Lessons, exercises, audio, UI.
- Phase 4 (Tajweed Foundation): Domain models, repository, persistence, tests.
- Phase 5 (Tajweed Experience): Makhārij, Sifāt, rules, examples, audio, exercises.
- Phase 6 (Integration and QA): Navigation, shared UI, regression tests, RTL/accessibility validation, Hifz protection verification.

Each phase requires separate owner authorization.

## 13. Explicitly Protected Files and Components

Must NOT be modified during Arabic Reading/Tajweed implementation:
- app/src/main/java/com/example/learning/domain/HifzModels.kt
- app/src/main/java/com/example/learning/data/HifzRepository.kt
- app/src/main/java/com/example/learning/ui/HifzScreen.kt
- app/src/test/java/com/example/learning/HifzRepositoryTest.kt
- DataStore: "hifz_progress_prefs"
- Keys: "sessions", "sessions_corrupted", "sessions_quarantined"

Also protected (existing functionality):
- Prayer Engine, Qibla, Adhan, notification scheduling.
- Existing Quran Reader functionality.
- Existing navigation destinations unrelated to learning.

## 14. Final Discovery Verdict

The existing Quran Learning Center provides a solid foundation (18-lesson Noorani Qaida with original Albanian content, Hifz with DataStore persistence, video catalogue with external links, audio scaffold). The master spec proposes two substantial new domains (Arabic Reading and Tajweed) that do not yet exist.

Key risks:
1. Content accuracy: all content is DRAFT; requires qualified religious review.
2. Licensing: all QUL resources unconfirmed; audio/video restricted.
3. Hifz protection: must be strictly enforced during new domain implementation.
4. Architecture: new domains must use separate persistence stores and not duplicate existing lessons.
5. Testing: no instrumentation tests (OOM blocker); physical device validation partial.

Recommended next phase: Phase 1 (Content Validation) — map existing 18 lessons against Arabic Reading curriculum, validate Arabic examples, establish content review records. This is a content/audit phase before implementation.

No source code modified. No commits, pushes, or GitHub operations performed. PR #35 remains DRAFT/OPEN. Awaiting explicit owner authorization for Phase 1.
