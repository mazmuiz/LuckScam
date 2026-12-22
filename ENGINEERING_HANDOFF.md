# FGCAM UI / Camera Refactor — Engineering Handoff

## Applied in this revision
- Neutralized the global accent token (`FgCamAccent`) from cyan to neutral white.
- Reduced persisted default sharpening to 25%, camera sharpness to 35%, and LUT intensity to 55%.
- Expanded the reusable zoom selector to support a caller-provided list of 0.5x–5x presets, with neutral active styling and a small scale transition.
- Removed the `LIVE_PHOTO` camera mode and the CameraController's companion-video binding path / live-settings accessor.

## Important scope note
This ZIP is a **partial source refactor**, not a verified finished camera application. The source project contains remaining Live Photo preference plumbing in `CameraSettings`, `CameraSettingsDataStore`, `SettingsViewModel`, `SettingsPanel`, `GlassTopBar`, and `CameraXSetup`. Those need a coordinated schema migration and UI removal before the feature can truthfully be considered deleted from all layers. No database migration was performed here.

## Required device-specific work still outstanding
1. **Lens-aware zoom:** provide `supportedZooms` to `ZoomControl` only after enumerating physical camera IDs / Camera2 `LENS_INFO_AVAILABLE_FOCAL_LENGTHS` and mapping them to the active logical camera. CameraX `CameraInfo.zoomState` alone exposes a ratio range, not a guaranteed discrete ultra-wide lens. Hide 0.5x unless an ultra-wide physical camera is actually selectable. Clamp each requested ratio to `ZoomState.minZoomRatio..maxZoomRatio`.
2. **GPU LUT pipeline:** `LutPreviewAnalyzer` currently uses ImageAnalysis/Bitmap processing. This is not a zero-copy, one-pass GPU pipeline and can cause latency. Move preview LUT rendering to a GPU-backed `SurfaceProcessor` / OpenGL ES or AGSL render surface; pass LUT intensity as a shader uniform. Keep ImageAnalysis off the critical preview path.
3. **EIS/OIS:** enable only when supported by the active camera and capture use case. EIS/OIS availability differs by camera, resolution, FPS and device. Do not claim automatic stabilization merely because LUT is enabled. Validate `CameraCharacteristics` and use Camera2Interop options only when supported.
4. **JPEG/MP4 LUT bake-in + XMP:** ensure the same LUT transform is applied to the final image/video encoding path; preview-only LUT is insufficient. Add XMP metadata after export and verify with metadata inspection.
5. **White balance:** add a typed WB mode model and map Auto/Daylight/Cloudy/Tungsten/Kelvin to Camera2 capture request values, with support checks and persisted settings.
6. **HDR/sharpening:** apply HDR-dependent reduction once in the effective processing parameters (avoid repeatedly mutating persisted values). Inspect HDR merge alignment and sharpening halos to resolve dark leaf-edge artifacts.
7. **Settings tabs:** complete the tab ownership cleanup in `SettingsPanel` and move stabilization controls exclusively to KAMERA; VIDEO/FOTO/LUT controls should be grouped as specified. Add Reset Settings with a DataStore reset operation.
8. **Liquid Glass:** current Compose `liquidGlass` modifier is a translucent surface treatment, not guaranteed true backdrop refraction. True backdrop blur requires a supported render path and Android-version fallbacks. Add a shutter ripple overlay tied to capture completion and haptics/audio, not a blocking animation.
9. **4K:** retain 4K only if the active camera's `QualitySelector` reports UHD support; otherwise hide it or use an explicit fallback label.

## Validation
This revision has not been built or run on a physical device. Run `./gradlew :app:assembleDebug` first, then test each camera/lens and video mode on hardware. Do not infer 0.5x, 4K, EIS, OIS, 10-bit HDR, or 60 FPS support from a different device.
