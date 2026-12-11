# QUL.CI.01 — Release Bundle CI Signing Fix Report

## Root cause

The GitHub Actions `Build Release Bundle` step invoked `./gradlew bundleRelease` while `KEYSTORE_PATH` was empty. In `app/build.gradle.kts`, the release signing configuration called `file(envKeystore ?: ...)`. Because an empty string is not null, Gradle attempted `file("")`, producing:

```text
Cannot convert '' to File
```

Additionally, the previous implementation used an ephemeral CI-only signing key, which is not acceptable for the requested unsigned CI bundle strategy.

## Files changed

- `app/build.gradle.kts`
- `.github/workflows/android.yml`

## Exact signing strategy

1. `System.getenv("KEYSTORE_PATH")` is now treated as absent when it is null or blank.
2. `file(...)` is only evaluated with a non-blank keystore path or the local fallback path.
3. If no production signing secrets are present, `signingConfigs.release.storeFile` remains null.
4. `bundleRelease` now produces an unsigned AAB.
5. Production signing remains available locally through Android Studio using the real Google Play upload keystore.
6. No ephemeral signing key is generated or used.
7. No fake production credentials are created.
8. No keystore, password or private key is committed.

## Validation

Commands and results:

- `./gradlew :app:lint` / `lintDebug`: BUILD SUCCESSFUL
- `./gradlew :app:testDebugUnitTest`: BUILD SUCCESSFUL
- `./gradlew :app:assembleDebug`: BUILD SUCCESSFUL
- `./gradlew :app:bundleRelease`: BUILD SUCCESSFUL

AAB signing status:

- `app/build/outputs/bundle/release/app-release.aab`
- `jarsigner -verify`: `jar is unsigned.`
- Status: unsigned AAB for CI validation.

## Commit and push

- Commit SHA: `76c71aae7972dcf5b5f034993f95202180982372`
- Branch: `feat/quran-background-audio`
- Push status: SUCCESS

## CI result

- Run: https://github.com/SokolSaitiAlb/takvimi-per-shqiptaret/actions/runs/48765499003
- Job: `Build & Test`
- Result: PASS
- Duration: 12m 11s

## Remaining blockers

- None for CI validation.
- Production release signing still requires the developer's actual Google Play upload keystore through Android Studio.
- The CI AAB is unsigned and must not be published to Google Play.