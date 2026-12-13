# Changelog

## Unreleased — IDE foundation

- Registered the Android application module in Gradle and pinned app/Kotlin Compose plugin versions for reproducible builds.
- Switched the app to the requested `com.raaz.ide` application ID while retaining the source namespace.
- Changed the app to consume the repository's `:raaz-sdk` source module.
- Added Lucide Compose icons and Material 3 five-destination navigation: Home, Projects, Library, Tools, Settings.
- Added project search and recent/name sorting, a starter widgets/templates library, device-aware toolchain status, and an Android app-settings shortcut.
- Persisted designer canvas widgets, positions, identifiers, and labels in `.raaz/design.json`; added selection, drag, label edit, and deletion.
- Added a project-deletion confirmation dialog and removed the hard-coded “Build Successful” panel.
- Removed the hard-coded release keystore password from the app Gradle file; release signing is not configured by default.
- Prevented the optional background SDK service and notification permission prompt from starting implicitly.
- Added build/offline/license documentation and corrected onboarding copy to identify unfinished code-generation work.
