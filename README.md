# Fox Apk — Multi-Profile Android Browser

A clean Kotlin + Jetpack Compose multi-profile Android browser featuring per-profile cookie isolation and a User-Agent manager with preset, custom, and auto-rotate support.

## Features
- **Multi-Profile Browser Slots**: Create and switch between isolated browser profiles (`Profile 1`, `Profile 2`, etc.) with per-profile cookie storage and quick cache/cookie clearing.
- **User-Agent Manager**:
  - Built-in presets (Android Chrome, Windows Chrome, macOS Safari, Linux Firefox, iPhone Safari).
  - Add & delete custom User-Agent strings.
  - One-tap User-Agent rotation and optional **Auto-Rotate on Page Load**.
  - Automatic Desktop viewport adjustment (`useWideViewPort` / `loadWithOverviewMode`) for desktop User-Agents.
- **Modern UI**: Built with Jetpack Compose and Material 3.

## Project Structure
- `app/src/main/java/com/foxapk/browser/MainActivity.kt` — App entry point
- `app/src/main/java/com/foxapk/browser/model/BrowserProfile.kt` — Profile & UA preset models
- `app/src/main/java/com/foxapk/browser/ua/UserAgentManager.kt` — UA presets, rotation, and desktop detection
- `app/src/main/java/com/foxapk/browser/storage/ProfileStore.kt` — Profile, UA, and cookie persistence
- `app/src/main/java/com/foxapk/browser/ui/BrowserScreen.kt` — Main browser UI & WebView host
- `app/src/main/java/com/foxapk/browser/ui/UserAgentSheet.kt` — User-Agent management bottom sheet

## Building
Open the project in Android Studio (AGP 8.7.3, Kotlin 2.0.21, compileSdk 35) and run the `:app` configuration.
