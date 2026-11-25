# Dear Today

## Overview

Dear Today is a calm, spatial journaling app for PICO OS 6. The user picks a diary from a shelf; it grows into place and opens, and each day gets its own spread to write, draw, add photos and stick stickers on, with Week and Month views to look back and a Settings page printed on the paper itself. Soft music plays underneath, and every interaction has its own sound.

## Tech Stack

### Platform

- **PICO OS 6**, in the Shared Space.
- One **volumetric WindowContainer**, configured in `AndroidManifest.xml`. It holds a 3D diary authored in the Spatial Editor.
- Frosted-glass **SpatialUI panels** around the book: the tool dock, the tool panel, the prompt bar, a hint and the first-run tour.
- Transparent **page panels** lying on the open pages, where the user writes and draws.
- Every word is available in **English and Simplified Chinese**.

### Language and SDK

- **Kotlin** 2.0.0.
- **Jetpack Compose**, through SpatialUI's own Compose fork, for all 2D UI.
- **PICO Spatial SDK** 6.2.8 (BOM `com.pico.spatial:bom`):
  - `com.pico.spatial.core:core`: the 3D scene (entities, components, materials, animation), loading the Spatial Editor bundle.
  - `com.pico.spatial.ui:platform`: the launch Activity that hosts the WindowContainer, closing the window, and converting panel sizes from dp to meters.
  - `com.pico.spatial.ui:foundation`: the WindowContainer and `SpatialView`, which hosts the 3D content and the attached panels; gestures on 3D entities, hover effects, controller haptics and the frosted-glass background material.
  - `com.pico.spatial.ui:design`: `PicoTheme`, the SpatialUI design system the panels are built on.
- **AndroidX Activity Compose** 1.10.1, for the runtime permission request (photos).
- **Spatial Editor** project in the `editor-asset` module. It is packed into `editor-asset.bundle` on every build by the `com.pico.spatial.tools` Gradle plugin 6.2.2.

### Build

| | |
|---|---|
| Gradle | 8.13 (wrapper included) |
| Android Gradle Plugin | 8.11.2 |
| Java | 11 (source and target compatibility) |
| compileSdk / minSdk / targetSdk | 35 / 35 / 35 |
| ABI | `arm64-v8a` |

### Content creation tools

ElevenLabs, Tripo AI, Figma Make, Weavy, Blender, OpenAI.

### AI Model

Claude Opus 5.5 (Anthropic).

## Requirements and Setup

- PICO Spatial SDK 6.2 installed, including the Spatial Editor 6.2.
- JDK 17 or newer, which the Android Gradle Plugin 8.x needs to run. The code itself targets Java 11.
- Android SDK with API level 35.
- A PICO headset running PICO OS 6, or the PICO emulator.
- Recommended: the PICO CLI (`npm install -g @picoxr/pico-cli`), to run the PICO emulator and install the app on a headset or emulator.

Create a `local.properties` file in the project root. It is per machine, so it is not part of the repository:

```properties
sdk.dir=/path/to/Android/sdk
spatial.tools.dir=/path/to/PICO/sdk
```

`sdk.dir` is the Android SDK. `spatial.tools.dir` is the root of the PICO SDK install (the folder that holds the `6.2` version folder). The `editor-asset` module needs it to pack the Spatial Editor scene. Without it the build fails.

## Build

```bash
./gradlew :app:assembleDebug
```

The APK is written to `app/build/outputs/apk/debug/app-debug.apk`. A release build needs its own signing configuration.

## Project Structure

```
app/                      the app module
  src/main/java/…/vibelab/
    Main.kt               registers the WindowContainer's content
    platform/             Application and launch Activity
    theme/                PicoTheme setup and the handwriting fonts
    content/              the volume: 3D scene, panels, pages, journal state, sound
  src/main/assets/        interaction sounds and title data
  src/main/res/           icons, stickers, fonts, music, strings (English and Chinese)
editor-asset/             the Spatial Editor project (diary, title, cranes, textures)
gradle/                   version catalog and Gradle wrapper
```
