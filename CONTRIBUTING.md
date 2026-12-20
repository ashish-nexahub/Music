# Contributing to Music

Thank you for helping improve **Music**!

## Getting Started

1. Fork this repository (`https://github.com/ashish-nexahub/Music`) and clone your fork.
2. Open the project in Android Studio (JDK 17+ / Android SDK 35 required).
3. Run the unit tests locally before submitting changes:
   ```bash
   gradle testDebugUnitTest assembleDebug
   ```

## Guidelines

- Preserve the **100% offline** design (do not add `INTERNET` permissions, analytics, or remote telemetry).
- Follow existing Kotlin / Jetpack Compose Material 3 style and keep UI consistent across both **Light** and **Dark** themes.
- Ensure all audio playback, crossfade, equalizer, and queue changes pass unit tests and do not break foreground `MediaSessionService` controls.
- Keep pull requests focused on a clear feature or bug fix and describe your testing steps.
