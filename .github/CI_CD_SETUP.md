# RenderStudio CI/CD Setup Guide

This repository uses a single, reusable, production-ready GitHub Actions workflow backed by modular composite actions:

- `.github/workflows/ci-cd.yml` — Main & reusable workflow (`workflow_dispatch`, `workflow_call`, `push`, `pull_request`) that runs essential JVM unit tests, builds `:app:assembleRelease`, and uploads verified signed `.apk` artifacts.
- `.github/actions/setup-android-env/action.yml` — Reusable action for Temurin JDK 17, Gradle caching, `gradlew` permissions, and `debug.keystore` restoration.
- `.github/actions/verify-release-apk/action.yml` — Reusable action for `apksigner` signature verification, versioned APK naming, and `.sha256` checksum generation.

## Signing Behavior (Automatic Preview vs Production)

- **When GitHub Secrets are configured (`KEYSTORE_BASE64`, `STORE_PASSWORD`, `KEY_PASSWORD`)**: Signs with your persistent production upload keystore (`alias = upload`) and outputs `RenderStudio-v<version>-<code >-release.apk`.
- **When Secrets are not yet added (non-tag `push` / `workflow_dispatch`)**: Automatically generates an ephemeral CI preview keystore in `$RUNNER_TEMP` so you immediately get an installable APK (`RenderStudio-v<version>-<code>-ci-preview-release.apk`) without blocking CI. **Official tag releases (`v*.*.*`) and GitHub Release publishing strictly require the 3 production secrets.**

## Adding GitHub Repository Secrets (For Production / Play Store Signing)

Add these 3 secrets in **GitHub Repository -> Settings -> Secrets and variables -> Actions**:

| Secret Name | Value |
| :--- | :--- |
| `KEYSTORE_BASE64` | Base64-encoded contents of your release `.jks` keystore |
| `STORE_PASSWORD` | Keystore store password |
| `KEY_PASSWORD` | Key password for the `upload` key alias |

### Generating an Upload Keystore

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
