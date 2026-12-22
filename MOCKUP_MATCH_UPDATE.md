# Mockup Match UI Update

This update brings the FGCAM camera screen closer to the previously generated neutral Liquid Glass mockup.

## Updated
- Reworked the main mode selector into KAMERA / VIDEO / FOTO / LUT tabs.
- Replaced the previous cyan/blue active mode treatment with neutral translucent white glass styling.
- Added a floating LUT status pill showing the selected LUT and intensity percentage; tapping it opens settings.
- Preserved the existing camera preview, focus, grid, shutter, gallery, camera-switch, zoom and settings interactions.

## Important limitations
- The previous reference was a concept mockup, not a captured running app. This update matches its visible design direction and control grouping, but exact pixel matching depends on device aspect ratio, display density, camera preview and available camera capabilities.
- No Android build could be run in this environment because the Gradle executable/wrapper is unavailable. Build and test on Android Studio before installing.
- This is a UI-focused update, not a claim that all previously listed camera-engine, LUT-export, metadata, HDR or stabilization work is complete.
