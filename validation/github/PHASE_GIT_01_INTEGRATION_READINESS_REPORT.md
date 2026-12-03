# Phase GIT.01 — GitHub Integration Readiness Audit

Date: 2026-12-03
Type: **STRICT READ-ONLY AUDIT**. No source, config, test, rule, or roadmap file modified.
No Git operations (init/add/commit/merge/push/pull/branch) performed. No files overwritten.

---

## 1. Executive Summary

The local Android/Firebase project has **no Git history** and is not currently associated with the
existing GitHub repository `SokolSaitiAlb/takvimi-per-shqiptaret`. The reference clone contains only
the official website (docs/ + README + MIT License + Privacy Policy) with 11 commits on `main`.

Integration is feasible but requires careful handling to preserve the existing website/history and
avoid leaking secrets (notably `debug.keystore` and `.env` files). The recommended approach is a
one-time import of the local project into a fresh working copy of the reference clone using
`git fetch`/`git merge --allow-unrelated-histories` (or a subtree/add), with a strict `.gitignore`
review before any commit. **No Git operations were performed in this audit.**

---

## 2. Current Local and Remote Repository State

### Local project (`/home/alb/Projects/Takvimi-Import-P3`)
- **No `.git` directory** — not a Git repository (VERIFIED).
- `.gitignore` present (see §5).
- Contains Android app, Firebase Functions, validation reports, datasets, scripts, docs, CI workflow.

### Reference clone (`/home/alb/Projects/takvimi-per-shqiptaret-github-reference`)
- Remote: `https://github.com/SokolSaitiAlb/takvimi-per-shqiptaret.git` (VERIFIED).
- Branch: `main` only (VERIFIED).
- 11 commits (VERIFIED, `git log --oneline`).
- Clean working tree (VERIFIED, `git status --short` empty).
- Contents: `README.md`, `MIT License`, `PRIVACY_POLICY.md`, `docs/` (website: index.html, 404.html,
  privacy-policy/, support/, assets/style.css, .nojekyll).

### Existing GitHub website
- GitHub Pages-style static site under `docs/` with `.nojekyll` (Jekyll disabled).
- Pages: landing, 404, privacy policy, support. VERIFIED.

---

## 3. File Inventory and Classifications

### Local project top-level
| Path | Classification | Notes |
|---|---|---|
| `app/` | SHOULD_TRACK (source) | Android source, build.gradle.kts; exclude build/ |
| `assets/` | SHOULD_TRACK | App assets |
| `build/` | MUST_IGNORE | Gradle build output |
| `data/` | SHOULD_TRACK (with review) | Mosque JSON datasets; large; verify size/licensing |
| `docs/` | SHOULD_TRACK | DATA_PROVENANCE, ASSET_PROVENANCE, PRAYER_CALCULATION_SPEC, LICENSE_REVIEW — may collide with website docs/ (different content, same dir name) |
| `functions/` | SHOULD_TRACK (source) | Firebase Functions TS source + package.json; exclude node_modules/, lib/ |
| `gradle/` | SHOULD_TRACK | Wrapper/config (verify wrapper jar) |
| `scripts/` | SHOULD_TRACK | Python dataset builders |
| `tools/` | REVIEW_REQUIRED | Inspect contents |
| `validation/` | SHOULD_TRACK | Phase reports (large but valuable) |
| `__pycache__/` | MUST_IGNORE | Python bytecode |
| `.github/workflows/android.yml` | SHOULD_TRACK | Android CI |
| `.gitignore` | SHOULD_TRACK | Needs review/update (see §5) |
| `debug.keystore` | MUST_IGNORE | Signing credential (MUST not commit) |
| `.env.example` | SHOULD_TRACK (with review) | Placeholders only (see §4) |
| `app/.env.example` | SHOULD_TRACK (with review) | Placeholders resemble real key format (see §4) |
| `firebase.json` | SHOULD_TRACK | Firebase config (no secrets) |
| `firestore.rules`, `storage.rules` | SHOULD_TRACK | Security rules |
| `app/build.gradle.kts` | SHOULD_TRACK | Build config |

### Reference clone
| Path | Classification |
|---|---|
| `docs/` (website) | MUST_PRESERVE (existing website) |
| `README.md`, `MIT License`, `PRIVACY_POLICY.md` | MUST_PRESERVE (existing) |

---

## 4. Secret and Credential Risk Assessment

Findings:

1. `debug.keystore` present at project root (2666 bytes). **MUST_IGNORE** — signing credential.
   Currently listed in `.gitignore` (VERIFIED). Risk: if `.gitignore` is bypassed, credential leaks.
2. `.env.example` (root): placeholder `GEMINI_API_KEY=MY_GEMINI_API_KEY`. VERIFIED placeholders only.
3. `app/.env.example`: `MAPS_API_KEY=AIzaSyDEFAULT_MAPS_KEY_PLACEHOLDER`,
   `PLACES_API_KEY=AIzaSyDEFAULT_PLACES_KEY_PLACEHOLDER`. These **resemble real Google API key
   format** (AIzaSy prefix). Even though placeholder text follows, automated secret scanners may
   flag them. **REVIEW_REQUIRED** — recommend changing placeholders to clearly non-key strings
   (e.g., `YOUR_MAPS_API_KEY_HERE`) before committing. (No modification performed.)
4. No service-account JSON, private keys, or real API secrets found in source (grep for common
   patterns returned nothing). VERIFIED.
5. `functions/` uses Application Default Credentials (no key file referenced). VERIFIED.
6. `app/build.gradle.kts` references signing env vars (KEYSTORE_PATH, STORE_PASSWORD, etc.) but
   no hardcoded values. VERIFIED.

Classification: Secret risk is **LOW** for tracked source; **REVIEW_REQUIRED** for `.env.example`
placeholder format and `debug.keystore` hygiene.

---

## 5. .gitignore Recommendations

Current `.gitignore` covers: `*.iml`, `.gradle`, `.kotlin`, `local.properties`, `.idea/*`,
`.DS_Store`, `/build`, `/captures`, `.externalNativeBuild`, `.cxx`, `debug.keystore`, `.env`.

### Candidate classification

| Candidate | Current ignore? | Classification | Recommendation |
|---|---|---|---|
| `debug.keystore` | Yes | MUST_IGNORE | Keep; verify never committed |
| `functions/node_modules/` | No (not listed) | MUST_IGNORE | Add `functions/node_modules/` |
| `functions/lib/` | No | MUST_IGNORE (build output) | Add `functions/lib/` |
| `__pycache__/`, `*.pyc` | No | MUST_IGNORE | Add |
| Gradle `/build`, `.gradle` | Yes (partial) | MUST_IGNORE | Ensure `app/build/`, root `build/` covered (currently `/build` only) |
| `local.properties` | Yes | MUST_IGNORE | Keep |
| `.env` | Yes | MUST_IGNORE | Keep; also add `.env.local`, `.env.*.local` |
| `*.jks`, `*.p12`, `*.keystore` | Partial | MUST_IGNORE | Add broader patterns |
| Temporary files (`*.tmp`, `*.log`) | No | MUST_IGNORE | Add |
| `validation/` reports | No | SHOULD_TRACK | Keep trackable (valuable evidence) |
| `docs/` (local technical docs) | No | SHOULD_TRACK (review collision) | Track; resolve collision with website docs/ |
| `functions/package-lock.json` | No | SHOULD_TRACK | Track (reproducibility) |
| `app/.env.example` | No (example) | SHOULD_TRACK (with review) | Track after placeholder fix |

**No .gitignore changes performed (read-only).**

---

## 6. Website/Documentation Collision Analysis

Collision: both the GitHub repo and the local project use a `docs/` directory, but with different
content:
- GitHub `docs/`: website (index.html, 404.html, privacy-policy/, support/, assets/).
- Local `docs/`: technical docs (DATA_PROVENANCE, ASSET_PROVENANCE, PRAYER_CALCULATION_SPEC,
  LICENSE_REVIEW).

**Proposed structure (no changes made):**
- Keep GitHub website under `docs/` (existing, must preserve).
- Move local technical documentation to `docs/technical/` (or `documentation/`) to avoid collision.
- Alternatively, keep local docs at repo root under `docs/technical/`.
- Preserve README: merge local README content into existing GitHub README (GitHub README is richer
  and references the app). Do not overwrite; append/merge Android-specific sections.
- Preserve privacy policy: GitHub has `PRIVACY_POLICY.md` + `docs/privacy-policy/`. Local app has
  its own privacy policy. Reconcile (ensure consistency) without removing either.
- Preserve validation reports under `validation/` (no collision with website).
- Preserve third-party notices/licensing under `docs/` or `NOTICE`/`LICENSES/` (review).

Classification: Collision is **REVIEW_REQUIRED**; resolution is a documentation decision for the
integration PR, not this audit.

---

## 7. Android Package Identity Analysis

- Local `applicationId` (default): `com.aistudio.takvimi.kwtp` (debug/experimental).
- Build variants: release (signed), beta (`.beta` suffix), internal (`.internal` suffix), debug.
- Production Google Play package: `com.albkestrel.takvimi_per_shqiptaret` (backend allowlist).
- **Finding:** The app is not configured with a product flavor for the production package. The
  backend allowlist is production-only (after 3.32B.1). So the debug app cannot be verified by the
  backend in its current configuration. This is a known blocker (Android integration not implemented).

### Can the two identities coexist safely?
- **Yes, as separate build variants/flavors**, but currently they do NOT coexist — the app only
  ships the debug package. A production flavor with `applicationId = "com.albkestrel.takvimi_per_shqiptaret"`
  would be needed for Play Store release. This is an implementation task (Phase 3.33+), not this audit.
- Risk: If the debug package is accidentally released, backend verification rejects it (fail-closed).
  That's the desired safe behavior.

Classification: **REVIEW_REQUIRED** (implementation needed; not done here).

---

## 8. Recommended Integration Architecture

**Strategy: preserve existing website, add Android project alongside.**

1. Clone the GitHub repo fresh into a new working directory (do not modify the reference clone).
2. Copy the local project contents into the clone, EXCLUDING:
   - `.git/` (none locally anyway)
   - `debug.keystore`
   - `build/`, `app/build/`, `functions/node_modules/`, `functions/lib/`, `__pycache__/`, `*.pyc`
   - `local.properties`, `.env`, `.env.local`
   - Any secret files.
3. Resolve the `docs/` collision by moving local technical docs to `docs/technical/` (or similar).
4. Merge README: keep GitHub README, append Android build/run sections.
5. Reconcile privacy policy (ensure consistency between GitHub `PRIVACY_POLICY.md` and app).
6. Add a root-level `.gitignore` update (in the integration PR) covering all MUST_IGNORE items.
7. Keep validation reports under `validation/` (no collision).
8. Run full build + tests on the integrated tree before pushing.
9. Create a single integration commit (or a small series) with a clear message.
10. Push to a feature branch first, open PR, review, then merge to `main`.

### Unrelated-history handling
- The local project has no Git history, so there is no "unrelated histories" merge conflict from
  local side. The integration is essentially adding files to the existing GitHub history.
- Use a fresh clone of GitHub, copy files, commit. This preserves GitHub history entirely.
- Avoid `git merge --allow-unrelated-histories` unless combining two repos with history; here
  local has none, so a normal commit suffices.

### Validation before push
- `./gradlew testDebugUnitTest assembleDebug` (Android)
- `cd functions && npm run build && npm test`
- Verify no secrets in staged files (grep for key patterns, keystore, .env).
- Verify website still builds/serves (static, no build step).

---

## 9. Exact Proposed Git Operation Sequence (commands only, NOT executed)

```bash
# 1. Fresh clone (do not touch reference clone)
git clone https://github.com/SokolSaitiAlb/takvimi-per-shqiptaret.git /home/alb/Projects/takvimi-integration-work
cd /home/alb/Projects/takvimi-integration-work

# 2. Create integration branch
git checkout -b integrate-android

# 3. Copy local project (excluding ignored artifacts) using rsync with excludes
rsync -av --exclude='.git' --exclude='debug.keystore' --exclude='build/' \
  --exclude='app/build/' --exclude='functions/node_modules/' --exclude='functions/lib/' \
  --exclude='__pycache__/' --exclude='*.pyc' --exclude='local.properties' \
  --exclude='.env' --exclude='.env.local' \
  /home/alb/Projects/Takvimi-Import-P3/ ./

# 4. Resolve docs/ collision (move local technical docs)
mkdir -p docs/technical
# (move local docs/* into docs/technical/ manually, preserving website docs/)

# 5. Review staged changes
git status
git diff --stat

# 6. Secret scan (manual)
grep -rEn "AIza[0-9A-Za-z_-]{20,}|-----BEGIN.*PRIVATE KEY-----" . --exclude-dir=node_modules --exclude-dir=.git || echo "no obvious secrets"

# 7. Commit
git add -A
git commit -m "Integrate Android/Firebase project and validation reports"

# 8. Push branch
git push -u origin integrate-android

# 9. Open PR, review, merge to main
```

**These commands are proposed only. None were executed.**

---

## 10. Risks, Blockers, and Acceptance Criteria

### Risks
- `debug.keystore` could leak if `.gitignore` is incomplete or bypassed. (MUST_IGNORE)
- `app/.env.example` placeholders resemble real Google API keys (secret-scanner false positives).
- `docs/` collision between website and technical docs.
- Large `validation/` and `data/` directories increase repo size.
- `functions/node_modules/` and `functions/lib/` must never be committed.
- Python `__pycache__` must be ignored.
- Android CI workflow (JDK 17) vs project (compileSdk 36, minSdk 26) — verify compatibility.
- No production package flavor exists yet (backend production package not used by app).

### Blockers
- Secret hygiene review (debug.keystore, .env.example placeholders).
- docs/ collision resolution decision.
- Confirmation that no real secrets are present (verified by grep, but manual review recommended).

### Acceptance criteria
- Existing GitHub website and history fully preserved.
- All Android source, Firebase Functions, docs, and validation reports present.
- No secrets committed.
- Build + tests pass on integrated tree.
- Single integration commit/PR with review.

---

## Classifications

- Existing GitHub website structure: **VERIFIED**.
- Local project has no Git history: **VERIFIED**.
- Secret-like files (debug.keystore): **VERIFIED** (present, must ignore).
- `.env.example` placeholders: **VERIFIED** (placeholders, but REVIEW_REQUIRED for format).
- No real secrets in source: **VERIFIED** (grep returned nothing).
- Android package identity mismatch: **VERIFIED**.
- Proposed integration strategy: **LIKELY** (recommended, not executed).
- Git commands: **NOT EXECUTED** (proposed only).
- CI compatibility: **NOT VERIFIED** (not run).

---

## Final Restriction

Audit complete. No integration, branch, commit, push, or source modification performed.

Report path: `validation/github/PHASE_GIT_01_INTEGRATION_READINESS_REPORT.md`
