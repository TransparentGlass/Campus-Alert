# CI/CD Setup — Campus Alert

This document explains the continuous integration and delivery pipelines set up for the Campus Alert Android project. It covers everything from how the pipelines work to how you can configure them for your own fork or production use.

---

## Table of Contents

- [Overview](#overview)
- [Workflows](#workflows)
  - [1. PR Check (`pr-check.yml`)](#1-pr-check-pr-checkyml)
  - [2. CI Main (`ci-main.yml`)](#2-ci-main-ci-mainyml)
  - [3. Release (`release.yml`)](#3-release-releaseyml)
- [Prerequisites](#prerequisites)
- [Setting Up GitHub Secrets](#setting-up-github-secrets)
  - [1. Google Services JSON](#1-google-services-json)
  - [2. Release Signing Keystore](#2-release-signing-keystore)
  - [3. Firebase Test Lab (Optional)](#3-firebase-test-lab-optional)
- [Running the Pipelines](#running-the-pipelines)
- [Making a Release](#making-a-release)
- [Local Build Verification](#local-build-verification)
- [Troubleshooting](#troubleshooting)
- [Workflow Status Badges](#workflow-status-badges)

---

## Overview

Three GitHub Actions workflows automate building, testing, and releasing the Campus Alert Android app:

| Workflow | Trigger | Purpose | Weight |
|----------|---------|---------|--------|
| **PR Check** | Every PR to `main` | Quick validation before merge | 🟢 Light |
| **CI (Main)** | Every push to `main` | Automatic verification on main branch | 🟢 Light |
| **Release** | Tag push (`v*`) | Full release build + signing + uploads | 🔴 Heavy |

All workflows use **JDK 21 (Temurin)** with **Gradle 9.4.1** and the **Android Gradle Plugin 9.2.1**.

---

## Workflows

### 1. PR Check (`pr-check.yml`)

**File:** `.github/workflows/pr-check.yml`

Runs on every pull request targeting the `main` branch. Consecutive pushes to the same PR cancel any in-progress runs to save resources.

| Step | Command | What It Checks |
|------|---------|----------------|
| 🔍 Lint | `./gradlew lint` | Code quality, style issues, and potential bugs |
| 🧪 Unit Tests | `./gradlew test` | All JVM-based unit tests |
| 📦 Build Debug | `./gradlew assembleDebug` | Full debug compilation |
| 📎 Upload APK | GitHub Artifacts | Debug APK saved for 7 days |

If the `GOOGLE_SERVICES_JSON` secret is not set, the workflow warns but continues. Note that **Firebase-dependent builds will fail** without it.

### 2. CI Main (`ci-main.yml`)

**File:** `.github/workflows/ci-main.yml`

Runs on every push to `main` (including merged PRs). This is a **lightweight** pipeline — just verification, no release build. The release build is handled separately by the Release workflow.

#### Job 1 — Build & Test

| Step | Command | What It Does |
|------|---------|--------------|
| 🔍 Lint | `./gradlew lint` | Code quality checks |
| 🧪 Unit Tests | `./gradlew test` | All JVM-based unit tests |
| 📦 Build Debug | `./gradlew assembleDebug` | Debug compilation verification |

#### Job 2 — Instrumented Tests (Firebase Test Lab)

Runs **only** if the `GOOGLE_CLOUD_SERVICE_ACCOUNT` secret is configured.

- Builds the debug APK and the Android test APK
- Authenticates to Google Cloud
- Runs tests on **Pixel 7 (API 33)** and **Pixel 4 (API 30)** via Firebase Test Lab
- 15-minute timeout per test run

This job runs in parallel with the Build & Test job since it rebuilds from scratch in its own workspace.

### 3. Release (`release.yml`)

**File:** `.github/workflows/release.yml`

Runs **only** when a version tag is pushed (e.g., `v1.0`, `v2.3`, `v3.0.1`). This is the heavy pipeline that produces signed release artifacts.

| Step | Command | What It Does |
|------|---------|--------------|
| 🔍 Lint | `./gradlew lint` | Code quality checks |
| 🧪 Unit Tests | `./gradlew test` | All JVM-based unit tests |
| 📦 Build Debug | `./gradlew assembleDebug` | Debug compilation verification |
| 🔐 Build Release | `./gradlew assembleRelease` | Signed or unsigned release APK/AAB |
| 📎 Upload APK | GitHub Artifacts | Debug APK (14d), Release APK/AAB (90d) |
| 📎 Upload Reports | GitHub Artifacts | Lint HTML report (14d), Test reports (14d) |

**Release Signing:** If the `KEYSTORE_FILE` secret is set, the release build is automatically signed. Otherwise it builds unsigned (for compilation verification only).

---

## Prerequisites

Before the workflows can run successfully, you need:

1. **A GitHub repository** — Your code hosted on GitHub
2. **A Firebase project** — With `google-services.json` downloaded
3. **GitHub Secrets configured** — See [below](#setting-up-github-secrets)
4. **(Optional) Google Cloud project** — With Firebase Test Lab enabled for instrumented tests
5. **(Optional) Keystore** — For signing release builds

---

## Setting Up GitHub Secrets

Navigate to **GitHub → Your Repository → Settings → Secrets and variables → Actions** and add the following secrets.

### 1. Google Services JSON

This file connects your app to Firebase services (Messaging, Analytics, Auth).

**Step 1:** Download `google-services.json` from Firebase Console.

**Step 2:** Encode it as base64:

```bash
# On Linux / Git Bash (Windows)
base64 -w 0 google-services.json

# On macOS (BSD base64 — no -w flag)
base64 -i google-services.json | tr -d '\n'
```

**Step 3:** Copy the long base64 string output.

**Step 4:** Create a new repository secret called `GOOGLE_SERVICES_JSON` and paste the string.

### 2. Release Signing Keystore

Required if you want the CI to produce **signed** release APKs/AABs ready for distribution.

**Step 1:** If you don't have a keystore, generate one:

```bash
keytool -genkey -v -keystore campus-alert-keystore.jks \
  -alias campus-alert \
  -keyalg RSA \
  -keysize 2048 \
  -validity 10000
```

**Step 2:** Encode the keystore file as base64:

```bash
base64 -w 0 campus-alert-keystore.jks
```

**Step 3:** Create these repository secrets:

| Secret Name | Value |
|-------------|-------|
| `KEYSTORE_FILE` | Base64-encoded `.jks` file contents |
| `KEYSTORE_PASSWORD` | Keystore password |
| `KEY_ALIAS` | Key alias (e.g., `campus-alert`) |
| `KEY_PASSWORD` | Key password |

### 3. Firebase Test Lab (Optional)

To run instrumented (emulator) tests in CI, set up Firebase Test Lab:

**Step 1:** Create a Google Cloud service account with the **Firebase Test Lab Admin** role.

**Step 2:** Generate a JSON key for the service account.

**Step 3:** Create the repository secret:

| Secret Name | Value |
|-------------|-------|
| `GOOGLE_CLOUD_SERVICE_ACCOUNT` | Full JSON content of the service account key |
| `GOOGLE_SERVICES_JSON` | (Already required — but also needed here) |

---

## Running the Pipelines

Once secrets are configured, the workflows run automatically:

```
Create PR  ──►  PR Check runs  ──►  Green checkmark ✅  ──►  Merge to main
                                                               │
                                                               ▼  (on merge)
                                                        CI Main runs (lightweight)
                                                               │
                                                               ▼  (push tag)
                                                        Release runs (heavy)
```

### Viewing Results

1. Go to your repository on GitHub
2. Click the **Actions** tab
3. Select a workflow run (PR Check, CI Main, or Release)
4. Click on a job to see the step-by-step logs

### Downloading Artifacts

1. Open a completed workflow run
2. Scroll to the **Artifacts** section
3. Click any artifact (e.g., `app-debug`, `app-release`) to download

---

## Making a Release

To trigger the Release workflow and produce signed release artifacts:

```bash
# Tag the current commit with a version
git tag v1.0

# Push the tag to GitHub
git push origin v1.0
```

The `release.yml` workflow will:
1. Run lint, unit tests, and debug build (full verification)
2. Build the release APK and AAB
3. Sign them if `KEYSTORE_FILE` secret is configured
4. Upload all artifacts (retained for 90 days)

Artifact names include the tag name (e.g., `app-release-v1.0`), so you can identify which release they belong to.

---

## Local Build Verification

Before pushing, verify the build locally to catch issues early:

```bash
# Grant execute permission (first time only)
chmod +x gradlew

# Run lint
./gradlew lint

# Run unit tests
./gradlew test

# Build debug APK
./gradlew assembleDebug

# Build release APK
./gradlew assembleRelease
```

You can also run the same Gradle tasks the CI uses:

```bash
# PR Check / CI Main equivalent
./gradlew lint test assembleDebug

# Release workflow equivalent
./gradlew lint test assembleDebug assembleRelease
```

---

## Troubleshooting

### `google-services.json` is missing

```
::warning::GOOGLE_SERVICES_JSON secret not set — Firebase features will be unavailable.
```

**Cause:** The `GOOGLE_SERVICES_JSON` secret hasn't been configured in the repository.

**Fix:** Set the secret following the [instructions above](#1-google-services-json). If you're running from a fork, secrets aren't passed to fork PRs — that's expected behavior.

### Release build fails

```
Execution failed for task ':app:validateSigningRelease'.
```

**Cause:** The release build is trying to sign but the keystore secrets are missing or incorrect.

**Fix:** Either set the signing secrets (see [Release Signing Keystore](#2-release-signing-keystore)), or if you're only verifying compilation you can build unsigned — the workflow already handles this gracefully with a warning.

### Instrumented tests don't run

The `instrumented-tests` job won't appear in the workflow run at all.

**Cause:** The `if:` condition on the job checks for the `GOOGLE_CLOUD_SERVICE_ACCOUNT` secret, which is not set or is empty.

**Fix:** Configure Firebase Test Lab as described [above](#3-firebase-test-lab-optional). You can ignore this if you don't need instrumented tests in CI.

### Build is slow

The first run will be slow (~10–15 min) because Gradle caches are cold. Subsequent runs are faster because `gradle/actions/setup-gradle@v4` caches:

- `~/.gradle/caches/` (compiled dependencies)
- `~/.gradle/wrapper/` (Gradle distribution)

If builds are still slow, check the **Setup Gradle** step logs for cache hit/miss status.

### JDK compatibility

```
Unsupported class file major version XX
```

**Cause:** The workflow uses JDK 21, but your project might require a different version.

**Fix:** Update the `java-version` in all three workflow files and ensure your AGP version is compatible.

---

## Workflow Status Badges

Add these badges to your `README.md` to show the current status of your CI pipelines:

```markdown
![PR Check](https://github.com/TransparentGlass/Campus-Alert/actions/workflows/pr-check.yml/badge.svg)
![CI Main](https://github.com/TransparentGlass/Campus-Alert/actions/workflows/ci-main.yml/badge.svg)
![Release](https://github.com/TransparentGlass/Campus-Alert/actions/workflows/release.yml/badge.svg)
```

Which renders as:

![PR Check](https://github.com/TransparentGlass/Campus-Alert/actions/workflows/pr-check.yml/badge.svg)
![CI Main](https://github.com/TransparentGlass/Campus-Alert/actions/workflows/ci-main.yml/badge.svg)
![Release](https://github.com/TransparentGlass/Campus-Alert/actions/workflows/release.yml/badge.svg)
