# FGCAM UI Polish Update

## Changes in this revision
- Save progress now appears as a centered glass overlay with a dimmed camera background, progress percentage when determinate, and a short keep-open hint. The overlay is placed above camera controls while saving.
- Camera permission request action is anchored at the bottom safe area for easier one-handed reach; the permission explanation stays centered.
- Replaced close/close-text controls in the gallery and settings panel with a back-navigation arrow. The media preview uses a navigation-labelled action.
- Added system Back handling for the gallery and media preview so Android navigation works consistently.
- Feature tiles and gallery thumbnails now use the shared glass press animation for touch feedback; existing glass controls and sliders retain their feedback.

## Validation
- Source-level edits were inspected.
- A Gradle build was not run because this archive does not include `gradlew` and the environment does not expose a `gradle` executable. Device behavior and compilation still need verification in Android Studio or CI.

## Bento Grid tools panel
- Reorganized the Camera tools tab into a two-column Bento-style layout: compact feature tiles, full-width FPS selector and stabilization section, and a wide HDR tile for visual hierarchy.
- Kept existing controls and callbacks; this is a layout-only change and does not change camera processing behavior.
