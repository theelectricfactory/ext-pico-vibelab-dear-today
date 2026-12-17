# Dear Today

## Overview

Dear Today is a calm, spatial journaling app for PICO OS 6. The user picks a diary from a shelf; it grows into place and opens, and each day gets its own spread to write, draw, add photos and stick stickers on, with Week and Month views to look back and a Settings page printed on the paper itself. Soft music plays underneath, and every interaction has its own sound.

Dear Today is made to be published on **PICO VibeLab**.

### Features

- **Eight diaries** on the shelf, each with its own cover. The open book can be made larger or smaller by pinching with both hands.
- **Write** in several handwriting styles, sizes and inks, and **draw** with five brushes (pen, pencil, calligraphy pen, watercolour, marker), with an eraser and Undo.
- **Stickers**: fourteen sheets of twelve, in three sizes, dragged onto the page.
- **Photos** from the device, with a choice of frames and sizes.
- **Daily prompts** for ideas, which can be changed, hidden or replaced with the user's own.
- A day can run over **more than one spread**. **Week** and **Month** views look back over the diary and open any day.
- **Settings** for the paper, ink and ribbon colours, music, sound effects, gaze drawing sensitivity and language.
- **Save as PDF**: one day, several days or the whole diary, saved to `Downloads/Dear Today`.
- A short **first-run tour**, which can be replayed from Settings.
- The diary is saved on the device, and the app does not use the internet.

## Tech Stack

### Platform

- **PICO OS 6**, in the Shared Space.
- One **volumetric WindowContainer**, configured in `AndroidManifest.xml`. It holds a 3D diary authored in the Spatial Editor.
- **Permissions**: access to the device's photos (`READ_MEDIA_IMAGES`, `READ_MEDIA_VISUAL_USER_SELECTED`), requested the first time the Photos panel is shown. The user can allow all photos or only some.
- Frosted-glass **SpatialUI panels** around the book: the tool dock, the tool panel, the prompt bar, a hint and the first-run tour.
- Transparent **page panels** lying on the open pages, where the user writes and draws.
- The interface is available in **English and Simplified Chinese**. Only the 3D title and the labels on the book's tabs are always in English.

### Language and SDK

- **Kotlin** 2.0.0.
- **Jetpack Compose**, through SpatialUI's own Compose fork, for all 2D UI.
- **PICO Spatial SDK** 6.2.8 (BOM `com.pico.spatial:bom`):
  - `com.pico.spatial.core:core`: the 3D scene (entities, components, materials, animation), loading the Spatial Editor bundle.
  - `com.pico.spatial.ui:platform`: the launch Activity that hosts the WindowContainer, closing the window, and converting panel sizes from dp to meters.
  - `com.pico.spatial.ui:foundation`: the WindowContainer and `SpatialView`, which hosts the 3D content and the attached panels; gestures on 3D entities, hover effects, controller haptics and the frosted-glass background material.
  - `com.pico.spatial.ui:design`: `PicoTheme`, the SpatialUI design system the panels are built on.
- **AndroidX Activity Compose** 1.10.1, for the runtime permission request (photos).
- **Spatial Editor** scene, already packed in `app/src/main/assets/editor-asset.bundle`. The build uses that file as it is and does not need the Spatial Editor.

### Build

| | |
|---|---|
| Gradle | 8.13 (wrapper included) |
| Android Gradle Plugin | 8.13.2 |
| Java | 11 (source and target compatibility) |
| compileSdk / minSdk / targetSdk | 35 / 35 / 35 |
| ABI | `arm64-v8a` |
| Application ID | `com.theelectricfactory.vibelab.deartoday` |
| Version | 1.0 (version code 1) |

### Content creation tools

ElevenLabs, Tripo AI, Figma Make, Weavy, Blender, OpenAI.

### AI Model

Claude Opus 5.5 (Anthropic).

## Requirements and Setup

- JDK 17 to 23, which Gradle 8.13 and the Android Gradle Plugin need to run. The code itself targets Java 11.
- Android SDK with API level 35.
- An internet connection for the first build. Gradle downloads the PICO Spatial SDK and the other dependencies from the repositories set in `settings.gradle.kts`.
- To run the app: a PICO headset with PICO OS 6, or the PICO emulator.
- Recommended: the PICO CLI (`npm install -g @picoxr/pico-cli`), to run the PICO emulator and install the app on a headset or emulator.

Create a `local.properties` file in the project root. It is per machine, so it is not part of the repository:

```properties
sdk.dir=/path/to/Android/sdk
```

`sdk.dir` is the Android SDK. Nothing else is needed.

## Build

For testing:

```bash
./gradlew :app:assembleDebug
```

The APK is written to `app/build/outputs/apk/debug/app-debug.apk`. It is signed with the debug key, so it can be installed on a headset or emulator straight away.

For release:

```bash
./gradlew assembleRelease
```

The APK is written to `app/build/outputs/apk/release/app-release-unsigned.apk`. It is unsigned: the project has no release signing configuration, and PICO signs the APK. It cannot be installed until it is signed.

### The 3D scene

The scene is already included as `app/src/main/assets/editor-asset.bundle`, with a description of its contents in `editor-asset.scenes.json`. Its Spatial Editor project is in the `editor-asset` folder, which is not part of the Gradle build. Keep the folder: the build copies the diary covers' textures and the title's texture from it.

Only after editing the scene in the Spatial Editor does it need packing again, with the PICO CLI and the Spatial Editor installed:

```bash
pico-cli editor pack --project editor-asset/src/main/res3d/SpatialPackContent --target-app-root .
```

## Project Structure

```
app/                      the app module
  src/main/java/…/vibelab/
    Main.kt               registers the WindowContainer's content
    platform/             Application and launch Activity
    theme/                PicoTheme setup and the handwriting fonts
    content/              the volume: 3D scene, panels, pages, journal state, sound
  src/main/assets/        packed 3D scene, interaction sounds, title data and font licenses
  src/main/res/           icons, stickers, fonts, music, strings (English and Chinese)
editor-asset/             the Spatial Editor project (diary, title, cranes, textures), not part of the build
gradle/                   version catalog and Gradle wrapper
```
