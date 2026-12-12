# KidsPlay — Java/API 13 foundation

This branch starts a separate Java implementation based on `agent.md`. The original `kidsplay.apk` in the repository root is not modified.

## Current state

- Android application module with `minSdk 13`, `targetSdk 35`, and `compileSdk 35`.
- Java-only entry activity and a simple three-tile home screen.
- Holo theme and resources compatible with the Android 3.2-era UI toolkit.
- No INTERNET permission and no third-party media player dependencies.
- This is only the project foundation: the tiles are not wired to media screens yet.

## Build

Requires JDK 17, Android SDK Platform 35, and Gradle 8.9:

```sh
gradle :app:assembleDebug
```

The build has not yet been executed in this change. API 13 device compatibility must be verified on an emulator/device; a successful modern-SDK compile alone is not sufficient.
