# Development, build and release

## Toolchain

The repository is a native Android Gradle project.

- Android Gradle Plugin: 8.9.2
- Kotlin: 2.2.0
- KSP: 2.2.0-2.0.2
- Compile SDK: 36
- Minimum SDK: 23
- Target SDK: 35
- Java: 17
- CI Gradle: 8.11.1

## Build

From the repository root, with Android SDK 36 installed:

~~~bash
gradle --no-daemon :app:assembleDebug
~~~

Output:

~~~text
app/build/outputs/apk/debug/app-debug.apk
~~~

The APK is a debug build distributed through GitHub pre-releases; it is not a Play Store production-signed release.

## GitHub Actions

### Android APK pre-release

Workflow: [android-prerelease.yml](../.github/workflows/android-prerelease.yml)

- Runs on pushes to main and manual dispatch.
- Uses JDK 17 and Gradle 8.11.1.
- Builds :app:assembleDebug.
- Publishes the APK as a GitHub pre-release.

### Emulator smoke workflow

The emulator workflow was removed at the user's request. Do not reintroduce an emulator job or emulator runner unless explicitly requested. Build/release CI remains active.

## Verification expectations

A successful Gradle build verifies compilation and packaging only. It does not verify live station availability, device audio routing, FM tuner support, OnlineRadioFM page playback or lock-screen behavior on physical hardware.

For physical-device checks, verify:
1. App cold start and navigation.
2. Native stream playback, background playback, notification controls and reconnect.
3. OnlineRadioFM station opens inside the app and its own player can be operated.
4. Stop action stops the relevant player path.
5. FM capability status is consistent with the actual handset and firmware.

## Repository documentation

- [Architecture](ARCHITECTURE.md)
- [Known limitations and roadmap](KNOWN_LIMITATIONS.md)
