# Contributing to Cadence

Thank you for your interest in contributing to Cadence. Whether you are reporting a bug, proposing an improvement, translating strings, or submitting code, your help is welcome.

Please read and follow our [Code of Conduct](CODE_OF_CONDUCT.md) in all interactions within this project.

## Reporting Bugs and Requesting Features

Before opening a new issue, please search existing issues to avoid duplicates.

- **Bug reports:** Use the bug report form under `.github/ISSUE_TEMPLATE/bug_report.yml` when opening a new issue on GitHub. Include your Android version, device model, app version, clear reproduction steps, and a relevant `logcat` excerpt if available.
- **Feature requests:** Use the feature request form under `.github/ISSUE_TEMPLATE/feature_request.yml`. Describe the problem you are trying to solve, your proposed solution, and any alternatives you considered.

## Development Setup

### Requirements

- **JDK:** 17 or newer (Temurin 17 recommended)
- **Android SDK:** Platform 36 (`compileSdk = 36`, `targetSdk = 36`, `minSdk = 26`)
- **IDE:** Android Studio (or Android SDK command-line tools)

### Local Configuration

Create a `local.properties` file in the repository root (this file is gitignored) pointing to your local Android SDK:

```properties
sdk.dir=/path/to/Android/Sdk
```

### Gradle Wrapper Commands

Always use the project Gradle wrapper (`./gradlew`) rather than a globally installed Gradle binary:

```bash
# Build debug APK
./gradlew assembleDebug

# Run JVM unit tests
./gradlew testDebugUnitTest

# Build release APK (R8 + resource shrinking enabled)
./gradlew assembleRelease

# Build release Android App Bundle
./gradlew bundleRelease
```

## Coding Conventions

- **Kotlin style:** Follow the official Kotlin coding conventions (`kotlin.code.style=official` is set in `gradle.properties`).
- **UI & Architecture:** Build UI screens and components with **Jetpack Compose** and **Material 3**, keeping state management in ViewModels and repositories cleanly separated from composables.
- **Localization (Required):** Never hardcode user-facing UI text in Kotlin or layout files. Every new or modified string resource must be added to **all** supported locales:
  - `app/src/main/res/values/strings.xml` (Dutch — default)
  - `app/src/main/res/values-en/strings.xml` (English)
  - `app/src/main/res/values-es/strings.xml` (Spanish)
- **Privacy & Permissions:** Cadence does not include ads, analytics, or tracking SDKs. Do not introduce telemetry dependencies or unnecessary permissions.

## Pull Request Process

1. **Branch naming:** Create a focused branch from `main` using a descriptive prefix:
   - `feat/<short-topic>` for new features
   - `fix/<short-topic>` for bug fixes
   - `docs/<short-topic>` for documentation updates
   - `refactor/<short-topic>` for internal cleanups
2. **Keep PRs focused:** One topic per pull request. Smaller, self-contained PRs are much easier to review and merge.
3. **Run unit tests:** Run `./gradlew testDebugUnitTest` locally and add or update unit tests for logic changes.
4. **Be honest about verification:** GitHub Actions CI (`Build` workflow) runs `./gradlew assembleDebug` and `./gradlew testDebugUnitTest` on `ubuntu-latest` without an Android emulator. Clearly state in the PR description what you tested on a physical device or emulator versus what was only verified by unit tests or compilation.
5. **Use the PR template:** Fill out `.github/PULL_REQUEST_TEMPLATE.md` accurately when opening your pull request.

## Commit Style

Write concise, clear commit messages:

- Use a **short imperative subject line** (around 50–72 characters, no trailing period), for example:
  - `Add wishlist metadata filter for live radio`
  - `Fix M3U8 export encoding on Android 14`
  - `Update Spanish translations for podcast settings`
- Mention what changed and why in the commit body when the rationale is not obvious from the diff.
