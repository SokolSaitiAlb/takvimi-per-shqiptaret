# GIT.19B — Firestore Lockfile & Node.js Validation

Date: 2026-12-07 23:02:39
Branch: governance/github-hardening
HEAD before validation: 55d802b18662e916a50d33dffd34082976846148

## Environment

- Node.js: v26.14.0
- npm: 11.21.3
- Java: OpenJDK 25.0.4.1 (Android Studio JBR)
- Firebase CLI: 15.38.1
- Firestore Emulator: cloud-firestore-emulator-v1.22.0

Node.js was installed with:

```powershell
winget install OpenJS.NodeJS.LTS --silent --accept-source-agreements --accept-package-agreements
```

Firebase CLI was installed with:

```powershell
npm install -g firebase-tools
```

## Lockfile generation

Working directory: `firestore-tests`

Commands:

```powershell
npm install --package-lock-only --no-audit --no-fund
npm ci
```

Result:

- `firestore-tests/package-lock.json` generated successfully.
- `npm ci` exit code: 0.

## Firestore Rules Emulator tests

Command:

```powershell
cd firestore-tests
npm ci
firebase emulators:exec --config ../firebase.json --only firestore --project demo-takvimi-firestore-rules "npm test"
```

Result:

- 23 passing
- 0 failing
- Exit code: 0

## Firebase Functions validation

Working directory: `functions`

Commands:

```powershell
npm ci
npm run build
npm test
npm run test:backfill
```

Results:

- `npm ci`: exit code 0
- `npm run build` (`tsc`): exit code 0
- `npm test`: 219 passing, exit code 0
- `npm run test:backfill`: 15 passing, exit code 0

## Git verification

- Branch: `governance/github-hardening`
- `firestore-tests/package-lock.json` is now present and intended to be committed.
- No credentials or secrets were committed.
- No production Firebase reads or writes were performed.

## Final status

PASS — reproducible lockfile generated, `npm ci` succeeded, Firestore Rules tests passed, and Functions build/tests passed.
