# FGCAM Camera UI Layout Fix

## Changes
- The ALAT panel now opens as a full-screen modal layer above the camera controls, with a dimmed scrim that closes the panel when tapped outside.
- The panel uses a dark, nearly opaque surface (`0xF2` alpha) and a subtle cyan border so camera controls do not show through its content.
- The panel height is increased to 88% of the available screen and its `LazyVerticalGrid` remains independently scrollable with safe bottom content padding.
- Navigation tabs remain in a horizontal `LazyRow`, so PRESET is scrollable rather than clipped.
- FPS choices now sit inside a solid pill container and share equal width with consistent spacing.
- Existing two-column cards for video/photo resolution and Timer/Foto Live retain equal grid sizing and consistent 12 dp spacing.

## Validation
- ZIP archive structure and integrity checked after packaging.
- Android compilation and runtime layout validation were not performed in this environment because a Gradle executable / Gradle Wrapper is not available here. Build and inspect on an Android device before release.
