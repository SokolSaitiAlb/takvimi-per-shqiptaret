# Contributing

## Branching

- `main` is stable production.
- Create feature branches from the current integration branch or the branch specified by maintainers.
- Use prefixes: `feature/`, `fix/`, `security/`, `release/`, `docs/`.

## Commits

Use clear, scoped commit messages:

```text
type(scope): short summary
```

Examples:

```text
fix(ci): stabilize debug signing and P36E cancellation test
docs(governance): add contribution guidelines
```

## Pull requests

- Keep changes focused.
- Include tests for behavior changes.
- Do not commit secrets, keystores, or generated local configuration.
- Ensure CI passes before requesting review.

## Local validation

Android:

```powershell
.\gradlew.bat testDebugUnitTest
.\gradlew.bat lintDebug
.\gradlew.bat assembleDebug
```

Functions:

```powershell
cd functions
npm ci
npm run build
npm test
```

Firestore rules:

```powershell
cd firestore-tests
npm install --no-audit --no-fund
npx firebase emulators:exec --config ../firebase.json --only firestore --project demo-takvimi-firestore-rules "npm test"
```
