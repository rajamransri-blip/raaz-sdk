# RAAZ IDE

**Build Your App Your Way.**

RAAZ IDE is a native Android Studio project for a mobile-first app-building environment. The application uses Kotlin, Jetpack Compose, Material 3, a dark purple/electric-blue theme, and local project storage. Its core IDE flows do not require sign-in, a cloud database, or an online account.

## Current implementation

| Area | Available now |
|---|---|
| App shell | Native Compose app with Home, Projects, Library, Tools, and Settings navigation |
| Projects | Bundled project templates, local project workspace, search, recent/name sort, delete confirmation |
| Visual canvas | Six palette types; add, drag, select, edit preview labels, delete, and persist component records per project in `.raaz/design.json` |
| Toolchain | Device-aware status and explicit setup flow; the project uses the repository's `:raaz-sdk` source module |
| Design system | Material 3 dark theme and Lucide icon vectors |

## Deliberate limitations

This is an incremental implementation, not the complete IDE described in the supplied project brief. The visual canvas is not yet synchronized to generated app code. Block-to-code generation, robust SDK package management, ZIP import/export, Room-backed project metadata, signing-key management, and broad widget support remain future work. The Library screen identifies canvas-only widgets and experimental block features accordingly; the current canvas is not a production layout/code generator.

The app uses `com.raaz.ide` as its application ID while retaining `com.raaz.app` as its Kotlin namespace. This is a new install identity compared with earlier builds using `com.raaz.app`; app-private data from that old package will not migrate automatically.

## Build

The reproducible debug build requires JDK 17 or newer, Android SDK Platform 34, Build Tools 34.0.0, and network access for first-time Gradle dependency resolution. Run:

```bash
export ANDROID_HOME="$HOME/Android/Sdk"
export ANDROID_SDK_ROOT="$ANDROID_HOME"
./gradlew :app:testDebugUnitTest :app:assembleDebug
```

The debug APK is written to `app/build/outputs/apk/debug/app-debug.apk`. See [BUILD_GUIDE.md](BUILD_GUIDE.md) and [OFFLINE_SETUP.md](OFFLINE_SETUP.md) for details.

## Repository modules and notices

`:app` is the native IDE, and `:raaz-sdk` provides local compiler/storage integration. Bundled project template archives are under `app/src/main/assets/templates`. Third-party and pre-existing asset notices are summarized in [ASSET_LICENSES.md](ASSET_LICENSES.md); incremental changes are recorded in [CHANGELOG.md](CHANGELOG.md).
