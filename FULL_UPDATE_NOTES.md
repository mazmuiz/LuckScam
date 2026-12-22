# FGCAM — Full UI and Launcher Icon Update

## Included
- Existing FGCAM Android project and camera/LUT functionality retained from the supplied project archive.
- Glassmorphism tools-panel revision retained from `FGCAM_GLASSMORPHISM_TOOLS_PANEL`: dark translucent glass styling, soft blue edge accents, and glass-style sub-panels.
- New black/silver camera launcher artwork installed as the app icon.
- Android legacy launcher icon assets generated for mdpi, hdpi, xhdpi, xxhdpi, and xxxhdpi.
- Android 8.0+ adaptive icon resources for standard and round launcher icons.
- `AndroidManifest.xml` already references `@mipmap/ic_launcher` and `@mipmap/ic_launcher_round`; those resources are now supplied.

## Install
Open the extracted `fgcam_glass_work` folder as an Android Studio project. The launcher icon assets are already placed under `app/src/main/res/`. Build and install the app to verify launcher masking on the target device.

## Validation
Archive/resource consistency was checked. A full Android Gradle build and on-device visual test have not been run in this environment.
