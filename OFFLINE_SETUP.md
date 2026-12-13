# Offline Setup

## What works offline

The IDE does not require sign-in, an account, a cloud database, or an API to open. Project files and visual-canvas state are stored in app-private local storage. The canvas document is saved in each project as `.raaz/design.json`.

The optional Always-On SDK service is not started automatically. Opening the IDE initializes local SDK storage only; this avoids an implicit foreground service, notification prompt, or network-dependent behavior.

## First installation and first development build

A clean Android Studio/Gradle build needs a JDK, Android SDK platform/build tools, and Gradle plugin/library artifacts. The first build normally needs internet access to download those dependencies. Once cached, Gradle may build offline using `./gradlew --offline ...` if every requested artifact is present.

The IDE can be opened and used for local editing independently of whether its on-device APK toolchain is ready. Visit **Tools → Manage / inspect toolchain** to view the actual bundled-toolchain status or explicitly start setup. Setup may need device storage and CPU time.

## Device feasibility

Android does not provide a normal app with unrestricted desktop Linux build capabilities. Availability of native executables depends on CPU ABI, Android execution policy, memory, free storage, bundled binaries, and SDK/compiler compatibility. A successful setup result must be verified on the device before relying on APK builds. Do not interpret a visual preview or an installed toolchain as proof that an APK compiled successfully.

The app currently reports results from its compiler integration. A full SDK manager, compatibility matrix, build adapter, signing-key manager, and broad device-compatibility test suite are future work. The core project editor does not silently fall back to a cloud builder.
