# RAAZ IDE

**Design Android apps visually, then inspect or edit the generated source.**

RAAZ IDE is a native Android app-building workspace built with Kotlin, Jetpack Compose, Material 3, a dark theme, and Lucide icons. Projects are stored locally on the device.

## Current implementation

| Area | Available now |
|---|---|
| Workspace | The Design tab opens first. Files and the manual code editor remain available as secondary tools. |
| Visual designer | An icon-backed palette offers TextView, Button, ImageView, EditText, LinearLayout, ScrollView, CheckBox, RadioButton, Switch, ProgressBar, SeekBar, and Spinner. Users can add, drag, select, label, resize, and delete widgets. |
| Widget properties | The canvas stores dp positions, width and height, text size, text and fill colors, accessibility description, padding, and visibility in each project's `.raaz/design.json`. Older saved positions are migrated from pixels to dp when loaded. |
| Java generation | Generate Java writes an Activity using Android native Views for all 12 palette types. It carries saved position and supported widget properties into the source. Buttons get a Java lambda click listener with a Toast action. |
| Manual source editing | Users can inspect and edit project source files separately from the visual workflow. Replacing an existing `MainActivity.java` uses the app's confirmation and backup flow. |
| Project workspace | Local templates, file browsing, project search and sorting, toolchain status, and an on-device build flow are present. |

The canvas uses Compose previews to represent the native widgets. Java generation writes native Android `View` code positioned in a root `FrameLayout`; the generated source is real editable Java, not XML or a mock source listing.

## Deliberate limitations

This is an incremental IDE implementation. The designer does not yet represent parent-child layout relationships, so generated layout containers are currently empty and widgets are positioned as flat children of the root frame. It does not generate XML layouts. The canvas preview is an approximation and does not execute the target Android app inside the designer.

The Events, Logic, and Drawables designer panels display an unavailable status instead of pretending to generate behavior. Block-to-Java generation, ZIP project import/export, nested layout editing, and broader build/project management workflows are not implemented yet. The ImageView generator uses the Android gallery placeholder resource until a project image-binding workflow exists.

The app uses `com.raaz.ide` as its application ID while retaining `com.raaz.app` as its Kotlin namespace. App-private data from older builds using `com.raaz.app` does not migrate automatically.

## Build and tests

The debug build requires JDK 17 or newer, Android SDK Platform 34, Build Tools 34.0.0, and network access for first-time Gradle dependency resolution. Run:

```bash
export ANDROID_HOME="$HOME/Android/Sdk"
export ANDROID_SDK_ROOT="$ANDROID_HOME"
./gradlew :app:testDebugUnitTest :app:assembleDebug
```

The debug APK is written to `app/build/outputs/apk/debug/app-debug.apk`. See [BUILD_GUIDE.md](BUILD_GUIDE.md) and [OFFLINE_SETUP.md](OFFLINE_SETUP.md) for setup details.

## Repository modules and notices

`:app` is the native IDE, and `:raaz-sdk` provides local compiler and storage integration. Bundled project template archives are under `app/src/main/assets/templates`. Third-party and pre-existing asset notices are summarized in [ASSET_LICENSES.md](ASSET_LICENSES.md). Project changes are recorded in [CHANGELOG.md](CHANGELOG.md).
