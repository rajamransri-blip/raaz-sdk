# Build Guide

## Requirements

- JDK 17+ (JDK 21 is also supported by this project setup).
- Android SDK Platform 34.
- Android Build Tools 34.0.0.
- Gradle wrapper 8.7 (included).
- Network access on the first build for Gradle plugins and Maven dependencies.

Set SDK variables before running Gradle:

```bash
export ANDROID_HOME="$HOME/Android/Sdk"
export ANDROID_SDK_ROOT="$ANDROID_HOME"
```

Install the required SDK packages with `sdkmanager` if missing:

```bash
sdkmanager --licenses
sdkmanager "platforms;android-34" "build-tools;34.0.0" "platform-tools"
```

## Build and test

```bash
./gradlew :app:testDebugUnitTest :app:assembleDebug
```

Install on a connected device with `adb install -r app/build/outputs/apk/debug/app-debug.apk`.

The app module consumes the repository's `:raaz-sdk` source module, so the packaged compiler/storage SDK is built from the same checkout. The app's Android application ID is `com.raaz.ide`; its source namespace remains `com.raaz.app`.

## Release signing

No keystore or password is embedded in Gradle. The release build currently has no signing key configured by default. Configure a private signing setup outside source control before distributing a signed release. Never put keystore passwords or signing keys in tracked files, CI logs, or a public repository. The in-app signing manager is not implemented yet.

## Verification

A successful Gradle task is necessary but not sufficient to call an APK installable on every device. Confirm the APK exists, check its package and signing state, and install/test on a supported Android device or emulator. The on-device compiler has separate runtime capability requirements; consult `OFFLINE_SETUP.md`.
