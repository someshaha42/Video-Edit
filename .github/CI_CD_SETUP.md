# RenderStudio CI/CD Setup Guide

This repository uses a single, reusable, production-ready GitHub Actions workflow backed by modular composite actions:

- `.github/workflows/ci-cd.yml` — Main & reusable workflow (`workflow_dispatch`, `workflow_call`, `push`, `pull_request`) that runs essential JVM unit tests, builds `:app:assembleRelease`, and uploads verified signed `.apk` artifacts.
- `.github/actions/setup-android-env/action.yml` — Reusable action for Temurin JDK 17, Gradle caching, `gradlew` permissions, and `debug.keystore` restoration.
- `.github/actions/verify-release-apk/action.yml` — Reusable action for `apksigner` signature verification, versioned APK naming, and `.sha256` checksum generation.

## How to Trigger Build & Release

1. Push this repository (including `.github/workflows/ci-cd.yml` and `.github/actions/`) to your GitHub **`main`** branch.
2. In GitHub, open **Actions -> Build & Release Signed APK**, click **Run workflow** (or push to `main` / tag `v1.0.0`).

## Required GitHub Repository Secrets (Signed Release APK)

`app/build.gradle.kts` reads signing credentials from environment variables (`KEYSTORE_PATH`, `STORE_PASSWORD`, `KEY_PASSWORD`) with `keyAlias = "upload"`.

Add these 3 secrets in **GitHub Repository -> Settings -> Secrets and variables -> Actions**:

| Secret Name | Value |
| :--- | :--- |
| `KEYSTORE_BASE64` | Base64-encoded contents of your release `.jks` keystore |
| `STORE_PASSWORD` | Keystore store password |
| `KEY_PASSWORD` | Key password for the `upload` key alias |

### Generating an Upload Keystore (if needed)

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

- **Zero redundant builds**: PRs run only essential JVM engine unit tests (`StudioEngineUnitTest`, `ExampleUnitTest`). Release runs combine essential unit tests and `:app:assembleRelease` in a single Gradle invocation (`--no-daemon`) with Gradle build & configuration caching.
- **No unnecessary heavy suites by default**: Instrumented emulator tests, `assembleDebug`, heavy `lintDebug`/`lintRelease`, and Robolectric SDK downloads are skipped in `essential` mode (available on demand via `workflow_dispatch`).
- **Pre-flight & post-build verification**: Validates keystore secrets and the `upload` alias before Gradle runs, verifies the built APK with `apksigner verify`, and outputs `.sha256` checksums.
