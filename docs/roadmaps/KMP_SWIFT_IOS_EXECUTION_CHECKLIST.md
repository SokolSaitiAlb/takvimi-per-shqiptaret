# KMP / Swift / iOS Execution Checklist

**Status:** IN PROGRESS  
**Tracking branch:** `main`  
**Last reviewed:** 2026-12-19  
**Rule:** Check an item (`[x]`) only after its completion is supported by inspectable evidence (commit/PR, build or test result, device report, or source response as applicable). Planning documents alone do not count as implementation or validation.

## Priority gates

- [ ] **PR41.02 — Repository Integrity**
  - [ ] Inspect and classify all 66 local untracked audit files.
  - [ ] Record each file's path, size, SHA-256, provenance, and recommended disposition.
  - [ ] Preserve the working tree: read-only inspection; no staging, edits, deletion, ignore changes, commits, or pushes.
  - [ ] Review the report and close the gate only when all 66 files have evidence-backed classifications.

- [ ] **CD.01.V — OSM / Overpass Validation**
  - [ ] Obtain a real direct Overpass API response (raw JSON).
  - [ ] Preserve endpoint, query, HTTP status, retrieval timestamp, and unmodified response.
  - [ ] Validate OSM type/ID, tags, coordinates or way/relation center, and error/timeout/rate-limit handling.
  - [ ] Deduplicate objects and classify confidence with explicit evidence.
  - [ ] Do not infer business operation, religious authenticity, or halal certification from OSM tags alone.

## KMP specification closure

- [ ] **IOS.02.3 — Compatibility Closure**
  - [ ] Verify Kotlin/KMP, Gradle, AGP, JDK, Xcode and minimum iOS compatibility.
  - [ ] Verify Kotlin/Native compatibility for every proposed shared dependency.
  - [ ] Record supported versions, exclusions, and unresolved risks in a compatibility matrix.

- [ ] **IOS.02.4 — Shared Code Inventory**
  - [ ] Inventory existing source files and dependency edges.
  - [ ] Classify each candidate as `commonMain`, Android-only, iOS-native, excluded, or needs redesign.
  - [ ] Identify parity tests and data/API contracts before moving code.

- [ ] **IOS.02.5 — Platform Boundary Specification**
  - [ ] Define the shared public API and platform interfaces.
  - [ ] Define native adapters and ownership of storage, location, notifications, audio and lifecycle.
  - [ ] Explicitly preserve excluded Android modules and Quran licensing boundaries.
  - [ ] Approve the specification before implementation starts.

## macOS, KMP and framework

- [ ] **MAC.01 — macOS / Xcode CI**
  - [ ] Configure a macOS CI job without exposing signing credentials.
  - [ ] Verify JDK, Xcode, Kotlin/Native and required Apple target toolchains.
  - [ ] Produce and retain a successful framework-build log.

- [ ] **KMP.02 — Shared Module and API**
  - [ ] Add the isolated `shared` module only after both priority gates and specifications are closed.
  - [ ] Implement only approved platform-neutral domain/API code.
  - [ ] Add common tests and preserve Android regression coverage.
  - [ ] Verify Android build/tests remain green.

- [ ] **KMP.03 — Framework Generation and Swift Import**
  - [ ] Generate the actual Kotlin/Native framework for the approved iOS targets.
  - [ ] Import it into a Swift/Xcode target.
  - [ ] Compile and execute a real Swift call through the exported API.
  - [ ] Record framework, toolchain, target and test evidence.

## Native iOS application

- [ ] **IOS.03 — SwiftUI Foundation**
  - [ ] Create native SwiftUI app entry point, navigation and routing.
  - [ ] Implement the approved design tokens, Albanian localization and accessibility.
  - [ ] Validate light/dark appearance, Dynamic Type and native lifecycle.

- [ ] **IOS.04 — Shared Feature Integration**
  - [ ] Integrate approved shared APIs incrementally.
  - [ ] Keep storage and platform capabilities behind explicit native adapters.
  - [ ] Do not migrate Android UI or touch excluded Android modules.

- [ ] **IOS.05 — Device and Regression Validation**
  - [ ] Run iOS Simulator tests and retain results.
  - [ ] Validate on a physical iPhone: permissions, location, notifications, audio, offline behavior and lifecycle as applicable.
  - [ ] Run Android regression checks, including the Pixel 8a baseline where available.
  - [ ] Record known limitations and failed tests; do not report untested behavior as passed.

- [ ] **IOS.06 — CI/CD and Developer Handoff**
  - [ ] Add PR CI for Android, common KMP tests, iOS framework build, Swift compile and Simulator tests.
  - [ ] Add dependency/security checks and artifact/log retention.
  - [ ] Document architecture, tool versions, local build/test steps, API contracts and known limitations.
  - [ ] Keep signing, provisioning, TestFlight and App Store publication behind separate explicit authorization.

## Final governance checks

- [ ] **PR #35 remains DRAFT / OPEN / NOT MERGED** throughout this roadmap unless separately authorized.
- [ ] No automatic merge, release, signing, TestFlight or publication.
- [ ] No excluded Android module is modified without separate explicit scope and approval.
- [ ] Every completed phase has traceable evidence linked from this checklist.

## Completion policy

The roadmap is complete only when every applicable phase item above is checked and its evidence is recorded. The PR #35 governance item is a preservation constraint, not permission to merge it. Do not check a phase based only on a plan, a successful configuration step, or an unexecuted test task.
