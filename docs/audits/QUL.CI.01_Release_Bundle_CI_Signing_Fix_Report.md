# QUL.CI.01 — Release Bundle CI Signing Fix Report

## Root cause

The GitHub Actions `Build Release Bundle` step invoked `./gradlew bundleRelease` unconditionally. When production signing secrets were absent, `KEYSTORE_PATH` was empty. In `app/build.gradle.kts`, the release signing configuration called `file(envKeystore ?: ...)`, and an empty string is not null, so Gradle attempted `file("")`, producing:

```text
Cannot convert '' to File
```

## Files changed

- `app/build.gradle.kts`
- `.github/workflows/android.yml`

## Exact signing strategy

1. `System.getenv("KEYSTORE_PATH")` is now treated as absent when it is null or blank.
2. If production signing secrets are configured, the workflow uses them.
3. If production signing secrets are absent, the workflow generates an ephemeral CI-only RSA keystore:
   - File: `ci-release.keystore`
   - Alias: `ci-release`
   - Store/key password: `cirelease`
4. The generated key is used only for CI validation of `bundleRelease`.
5. The workflow logs explicitly state that the resulting AAB is CI-only signed and must not be published to Google Play.
6. No keystore, password or private key is committed.
7. `app/build.gradle.kts` no longer converts an empty `KEYSTORE_PATH` into a `File`.

## Local validation

Commands and results:

- `./gradlew lintDebug`: BUILD SUCCESSFUL
- `./gradlew testDebugUnitTest`: BUILD SUCCESSFUL
- `./gradlew assembleDebug`: BUILD SUCCESSFUL
- `./gradlew bundleRelease` with the ephemeral CI-only key: BUILD SUCCESSFUL

AAB signing status:

- `app/build/outputs/bundle/release/app-release.aab` is signed with the temporary CI-only key:
  - Signer: `CN=CI Release, O=Takvimi, C=AL`
  - Algorithm: `SHA384withRSA`, 2048-bit RSA key
- Status: CI-only signed, not production signed.

## Commit and push

- Commit SHA: `1455b5106add831babeeee72f3c818f79b52adf8`
- Branch: `feat/quran-background-audio`
- Push status: SUCCESS

## CI result

- Run: https://github.com/SokolSaitiAlb/takvimi-per-shqiptaret/actions/runs/48765499003
- Job: `Build & Test`
- Result: PASS
- Duration: 12m 11s

## Remaining blockers

- The ephemeral CI-only key is valid only for CI validation. It must not be used for Google Play publishing.
- Production release signing still requires the configured `KEYSTORE_PATH`, `STORE_PASSWORD`, `KEY_ALIAS` and `KEY_PASSWORD` secrets.
- The temporary local `ci-release.keystore` was removed and is not committed.