# RenderStudio CI/CD Setup Guide

This repository uses a single, reusable, production-ready GitHub Actions workflow backed by modular composite actions:

- `.github/workflows/ci-cd.yml` — Main & reusable workflow (`workflow_dispatch`, `workflow_call`, `push`, `pull_request`) that runs essential JVM unit tests, builds `:app:assembleRelease`, uploads APK artifacts, and publishes directly to **GitHub Releases**.
- `.github/actions/setup-android-env/action.yml` — Reusable action for Temurin JDK 17, Gradle caching, `gradlew` permissions, and `debug.keystore` restoration.
- `.github/actions/verify-release-apk/action.yml` — Reusable action for `apksigner` signature verification, versioned APK naming, and `.sha256` checksum generation.

## Automatic GitHub Release Behavior

- **Pushes to `main` & Manual `Run workflow` (`workflow_dispatch`)**: Automatically runs essential unit tests, builds & verifies the signed Release APK, and publishes it directly to **GitHub Releases** under the rolling `latest` tag (as a `Pre-release` when using the temporary CI key, or full `Release` once production secrets are configured).
- **Version Tags (`v*.*.*`)**: Strictly requires production signing secrets and publishes a permanent release under the pushed tag.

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
