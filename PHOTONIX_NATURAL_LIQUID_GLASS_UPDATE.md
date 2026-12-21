# PHOTONIX Natural Liquid Glass UI Update

This update starts the visual redesign using the supplied monochrome reference.

## Applied
- Replaced the app's shared accent/success/warning/danger palette with natural monochrome silver/gray/white values.
- Neutralized the shared liquid-glass surface and active rim treatment (no blue/purple neon tint).
- Reworked the camera mode selector into one continuous rounded Liquid Glass capsule; each mode remains an interactive tab inside the capsule.
- Replaced several remaining blue accent colors in UI components with neutral white/silver tones.

## Important
- Existing camera and settings logic was retained; this is a UI styling pass, not a claim that every screen has been fully rearranged to match the reference pixel-for-pixel.
- The project does not include `gradlew` in this ZIP and a local Gradle executable was not available in the build environment, so APK compilation has not been verified here.
- Some modes shown in the reference (such as SLO-MO and PANO) are not represented as `CameraMode` values in the supplied source. They were not added as fake controls; the selector uses modes supported by the current project.
