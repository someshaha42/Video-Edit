# RenderStudio CI/CD Setup Guide

This repository uses an optimized, reusable GitHub Actions pipeline located in:

- `.github/workflows/ci-cd.yml` — Main trigger workflow (PR checks, `main` pushes, `v*.*.*` tag releases, and manual dispatch).
- `.github/workflows/reusable-android-ci.yml` — Reusable `workflow_call` pipeline for unit testing, signed APK builds, `apksigner` verification, and GitHub Release publishing.
- `.github/actions/setup-android-env/action.yml` — Composite action for Temurin JDK 17, Gradle caching, `gradlew` permissions, and `debug.keystore` restoration.

## Required GitHub Repository Secrets (Signed Release APK)

`app/build.gradle.kts` reads signing credentials from environment variables (`KEYSTORE_PATH`, `STORE_PASSWORD`, `KEY_PASSWORD`) with `keyAlias = "upload"`.

Add these 3 secrets in **GitHub Repository -> Settings -> Secrets and variables -> Actions**:

| Secret Name | Value |
| :--- | :--- |
| `KEYSTORE_BASE64` | Base64-encoded contents of your release `.jks` keystore |
| `STORE_PASSWORD` | Keystore store password |
| `KEY_PASSWORD` | Key password for the `upload` key alias |

### Generating a Upload Keystore (if you don't have one)

```bash
keytool -genkeypair -v \
  -keystore my-upload-key.jks \
  -keyalg RSA -keysize 2048 -validity 10000 \
  -alias upload
```

Encode it to Base64 without line breaks:

```bash
# Linux
base64 -w 0 my-upload-key.jks

# macOS
base64 -i my-upload-key.jks | tr -d '\n'
```

## Optimization Highlights

- **Zero redundant variant builds**: PRs run only fast JVM engine unit tests (`StudioEngineUnitTest`, `ExampleUnitTest`) without packaging an APK. Release runs combine essential tests and `:app:assembleRelease` in a single Gradle invocation (`--no-daemon`) with Gradle build & configuration caching.
- **No unnecessary heavy suites by default**: Instrumented emulator tests, `assembleDebug`, heavy `lintDebug`/`lintRelease`, and Robolectric SDK downloads are skipped in `essential` mode (available on demand via `workflow_dispatch`).
- **Pre-flight & post-build safety**: Validates keystore secrets and `upload` alias before Gradle runs, verifies the final APK using `apksigner verify`, and produces `.sha256` checksums.
