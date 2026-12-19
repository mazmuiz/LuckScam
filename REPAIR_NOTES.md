# FGCAM — UI & callback repair notes

## Changes
- Reworked the shared glass surface into a layered liquid-glass treatment: translucent cool-tinted gradients, brighter upper rim, subtle lower shading, rounded clipping, and soft elevation.
- Applied the shared liquid-glass surface to the main Settings panel so it matches the camera controls.
- Removed silent empty default implementations from SettingsPanel callbacks. All feature actions must now be explicitly wired by the caller; the existing CameraScreen call site supplies every required callback.
- Checked that all 33 SettingsPanel callbacks are connected in CameraScreen and that no accidental placeholders remain.

## Important validation note
This source archive does not contain a Gradle Wrapper, and the build environment used for this pass does not have Gradle installed. Therefore an Android compilation/device test could not be run here. Camera features such as EIS/OIS, 10-bit HDR, high frame rates, and some processing modes remain dependent on the phone's Camera2/CameraX hardware capabilities and supported stream combinations. A control being wired does not guarantee that every device supports the requested capability.

## Build
Open the project in Android Studio or add/use a Gradle Wrapper for your chosen Gradle version, then build the `app` module.


## Live Photo repair
- Fixed the capture sequence so the companion video starts first and CameraX's recording-start event is awaited before the still photo is captured.
- The selected 5–10 second duration is applied after the still capture, rather than starting the timer before CameraX has actually begun recording.
- Added a dedicated stop method so the timed workflow stops the clip without accidentally toggling it back on.
- Added a duplicate-shutter guard and cleanup in `finally`, ensuring the shared photo/video filename is cleared and recording is stopped on failure or cancellation.
- Live Photo now reports a clear status if the companion video cannot start.

Device validation is still required. CameraX may reject simultaneous Preview + ImageCapture + VideoCapture on some devices; the app reports a start failure instead of silently saving a still-only photo.

## Mode cleanup (HDR+ / BRACKET / BURST removed, LIVE added)
- `CameraMode` now contains FOTO, VIDEO, PRO, CINEMATIC, PORTRAIT, NIGHT, LIVE. BURST, BRACKET and HDR+ are removed.
- LIVE mode always records the companion clip, the same as FOTO with Live enabled. The shutter path is identical.
- Removed the capture implementations `captureHdrPlus`, `captureBracketHdr`, `captureBurst`, and `HdrPlusMerger.kt`.
- Removed the bracket EV setting (`BracketCount`) from the model, DataStore, ViewModel, and Settings UI.
- Burst shutter behaviour (hold-to-shoot) removed from the shutter button.
- Stored preferences that reference removed modes fall back to the default via the existing `runCatching` guard.

## Not done in this pass
- The full visual redesign (new theme, icons, launcher, splash, gallery and preview screens) was not applied. It touches most UI files and needs device review.
- Not compiled. No Gradle wrapper is included and this environment has no Gradle.

## Visual redesign pass 1 (design system)
- Palette: matte near-black background (#0A0B0D), charcoal surfaces, single muted blue accent (#7AB8F5). The yellow accent and mint/teal glow were removed and mapped to the blue family across all UI components.
- Glass surfaces keep the liquid-glass treatment with blue-tinted active glow.
- Launcher icon redrawn as a matte lens with a thin blue ring on a charcoal background.
- Splash screen now uses `ic_splash_lens`, which matches the launcher icon. The old `ic_shutter` is recoloured but no longer used by the theme.

## Still to do
- Rearranging the camera toolbar and tool panel layout, the gallery and preview screens, and the Settings page structure. These are layout changes that need device review.
- Not compiled. Gradle is not available in this environment.

## Visual redesign pass 2 (complete)
- Gallery rewritten: matching background, clearer header with media count, rounded thumbnails, and a LIVE badge on photos that have a paired clip (detected from the `FGCAM_LIVE_` file name).
- Top bar shows `LIVE <seconds>s` when Live Photo is active (LIVE mode or Live enabled).
- Settings panel keeps its existing tabs and section headers, now using the blue accent.
- Not compiled in this environment; device testing still required.

## Live Photo mode binding fix (2026-12-18)
- Root cause found in `CameraController.bindCamera`: the video use case was added only when `settings.liveEnabled` was true. Selecting the dedicated `LIVE_PHOTO` mode did not guarantee that preference was true, so `videoCapture` remained null and the shutter waited for a recording Start event that could never occur.
- The bind key now treats `LIVE_PHOTO` mode as Live Photo enabled, forcing a correct camera rebind when entering/leaving that mode.
- `bindCamera` now attaches both `ImageCapture` and `VideoCapture` for `LIVE_PHOTO` mode, independent of the separate preference toggle.
- Preview frame-rate setup also recognizes `LIVE_PHOTO` mode.
- The controller now reports when `VideoCapture` is not bound instead of silently returning.
- Increased the Start-event wait window to 8 seconds and added an explicit not-ready message.
- Build/device verification is still required. This environment has no Gradle executable or Gradle Wrapper in the supplied archive, so compilation and physical-camera testing could not be performed here.

## Mode cleanup (HDR+ / BRACKET / BURST removed, LIVE added)
- `CameraMode` now contains FOTO, VIDEO, PRO, CINEMATIC, PORTRAIT, NIGHT, LIVE. BURST, BRACKET and HDR+ are removed.
- LIVE mode always records the companion clip, the same as FOTO with Live enabled. The shutter path is identical.
- Removed the capture implementations `captureHdrPlus`, `captureBracketHdr`, `captureBurst`, and `HdrPlusMerger.kt`.
- Removed the bracket EV setting (`BracketCount`) from the model, DataStore, ViewModel, and Settings UI.
- Burst shutter behaviour (hold-to-shoot) removed from the shutter button.
- Stored preferences that reference removed modes fall back to the default via the existing `runCatching` guard.

## Not done in this pass
- The full visual redesign (new theme, icons, launcher, splash, gallery and preview screens) was not applied. It touches most UI files and needs device review.
- Not compiled. No Gradle wrapper is included and this environment has no Gradle.

## Visual redesign pass 1 (design system)
- Palette: matte near-black background (#0A0B0D), charcoal surfaces, single muted blue accent (#7AB8F5). The yellow accent and mint/teal glow were removed and mapped to the blue family across all UI components.
- Glass surfaces keep the liquid-glass treatment with blue-tinted active glow.
- Launcher icon redrawn as a matte lens with a thin blue ring on a charcoal background.
- Splash screen now uses `ic_splash_lens`, which matches the launcher icon. The old `ic_shutter` is recoloured but no longer used by the theme.

## Still to do
- Rearranging the camera toolbar and tool panel layout, the gallery and preview screens, and the Settings page structure. These are layout changes that need device review.
- Not compiled. Gradle is not available in this environment.

## Visual redesign pass 2 (complete)
- Gallery rewritten: matching background, clearer header with media count, rounded thumbnails, and a LIVE badge on photos that have a paired clip (detected from the `FGCAM_LIVE_` file name).
- Top bar shows `LIVE <seconds>s` when Live Photo is active (LIVE mode or Live enabled).
- Settings panel keeps its existing tabs and section headers, now using the blue accent.
- Not compiled in this environment; device testing still required.

## Timer
- Added a 5-second timer option (3s, 5s, 10s, off) to the cycle.

## Gallery and preview (step 2)
- Gallery now lists photos and videos with filters: Semua, Foto, Video, Live. Live companion clips are hidden from the video list and shown through the photo's LIVE badge.
- Live photos play only while the preview is pressed and return to the still when released. The previous LIVE toggle is removed.
- Video items play directly in the preview.
- Share sends only the main photo or video, never the Live companion clip.
- Delete asks for confirmation and removes the companion clip with its photo. On Android 11 and later, deleting media owned by another app may need a system permission request. This path has not been tested.
- Video thumbnails show a label rather than a decoded frame.

## Not done
- Settings categories (step 1) are not rebuilt in this pass.
- Media metadata (resolution, size, duration) is not shown.

## Haptic feedback
- New setting `hapticEnabled` (default on), saved in DataStore and toggled from the Tools panel.
- Shutter press plays a LongPress haptic when enabled.
- Not tested on a device.

## Still not done
- Settings categories (Camera, Manual Control, Video, Interface, Storage).
- RAW/DNG capture and the JPEG / RAW / RAW+JPEG choice.
- Grid 4x4 option.
- Audio meter and audio recording setting.
- Hardware capability checks that hide unsupported resolutions and FPS.
- Gallery metadata (resolution, size, date, duration).

## Grid styles (4x4)
- Grid is now a choice: OFF, 3x3, 4x4, or center cross (`GridStyle`), set from the Tools panel. Previously the 3x3 grid had no UI control.
- Grid draws in its own `GridOverlay`, so it appears even when no horizon sensor is available. The horizon level is shown only when its setting is on.

## Gallery metadata
- Preview shows resolution, file size, date added, and video duration.
- Not tested on a device.

## Still not done
- Settings categories (Camera, Manual Control, Video, Interface, Storage).
- RAW/DNG capture and the JPEG / RAW / RAW+JPEG choice.
- Audio meter and audio recording setting.
- Hardware capability checks that hide unsupported resolutions and FPS.

## Audio meter and audio recording setting
- New `util/AudioLevelMeter.kt`: reads microphone level (0..1, from -60 dBFS to 0 dBFS). It stops and releases the mic when cancelled.
- New `ui/components/AudioLevelBar.kt`: shows the level in the top bar in video mode while not recording. It shows a message if permission is missing or the mic is unavailable.
- The meter is off while recording because the microphone cannot be shared with the recorder.
- New setting "Rekam audio" (on by default). When off, VideoRecorder does not enable audio.
- Not tested on a device. Also check that the meter does not conflict with the recorder on devices that restrict concurrent mic use.

## Still not done
- Settings categories (Camera, Manual Control, Video, Interface, Storage).
- RAW/DNG capture and the JPEG / RAW / RAW+JPEG choice.
- Hardware capability checks that hide unsupported resolutions and FPS.

## Settings: Camera category
- The first tab now starts with a "Kamera" section: Resolusi video (720p, 1080p, 4K), Timer, Foto Live, and Grid. Grid and Live moved here from their old places.
- Video resolution is wired into the CameraX recorder. Unsupported choices fall back to the nearest quality CameraX supports.
- Not in this section: default photo resolution and RAW. There is no supported photo size list or RAW capture yet.
- FPS stays in the Video tab.
- Not tested on a device.

## Camera category: photo size and FPS
- "Resolusi foto": cycles OTOMATIS and the JPEG sizes the back camera reports (from its stream configuration), filtered to the active aspect ratio. Up to 5 choices. A chosen size is applied as the ImageCapture target resolution. The aspect-ratio target is not set in that case, because CameraX rejects both together.
- FPS chips (24, 30, 60) moved from the Video tab into the Kamera section.

## RAW: not implemented
- CameraX ImageCapture does not output RAW. RAW needs a separate Camera2 RAW_SENSOR session with DngCreator, which would replace the capture pipeline. Not added, so there is no fake toggle.
- Not tested on a device.

## Repair update — 2026-12-19
- Fixed `AudioLevelMeter.kt` import from `kotlinx.coroutines.flowOn` to `kotlinx.coroutines.flow.flowOn`.
- Added explicit `kotlinx-coroutines-core:1.7.3` dependency alongside coroutines-android.
- Added persistent Full Smooth toggle and 0–100 intensity setting.
- Added OpenCV bilateral smoothing to the still-photo processing pipeline.
- The current Full Smooth implementation is applied to saved photos. It is NOT yet applied to the live camera preview or encoded video recording; doing that correctly requires a GPU/encoder video-processing path and device testing.
- Build could not be run in this environment because the archive does not include Gradle Wrapper and Gradle is not installed. Please run the GitHub Actions build to confirm compilation.

## Live Photo duration correction (2026-12-19)
- Live Photo duration choices are now 3, 6 and 10 seconds, with invalid stored values normalized to 6 seconds.
- The stop deadline is calculated from CameraX's actual recording-start timestamp. Still capture and image processing no longer add extra time on top of the selected clip duration.
- Recorder state is left under CameraX control until the `Finalize` event, preventing a new recording from racing an output that is still closing.
- Added `.github/workflows/android-build.yml` to build and upload a debug APK using JDK 17, Android SDK and Gradle 8.2.
- Changed the launcher label to `FGCAM PRO`.
- Build and hardware validation remain outstanding because this environment has no Gradle installation or Android SDK.

## Revision C — video stabilization request routing (2026-12-19)
- Applied Camera2 EIS/OIS capture-request options to the `VideoCapture.Builder` as well as the existing Preview builder. Previously only Preview had those options, so the encoded video was not guaranteed to receive them.
- Added OIS and walking/anti-shake flags to the camera bind key so changing those options triggers a rebind.
- Changed the quality fallback to prefer a lower supported quality rather than selecting a higher quality when the requested one is unavailable.
- Full Smooth remains photo-only; this revision does not add a GPU processing pipeline to preview or encoded video. Device/HAL support and build compilation remain unverified here.

## Enhancement update — 2026-12-19
- Fresh-install defaults now enable gentle Full Smooth (28%), moderate adaptive sharpening (42%) and camera sharpness (55%), with AI Bokeh enabled at a moderate 45% strength. Existing user preferences are preserved by DataStore.
- Enabling Bokeh now requests the CameraX BOKEH extension even outside the dedicated Portrait mode, when the active camera advertises support. If the packaged TFLite depth model exists, the saved-photo depth pipeline remains available as an additional path.
- The archive still does not contain `assets/depth/depth_model.tflite`. Therefore this is not a complete on-device AI depth implementation: on supported devices the toggle uses the vendor/CameraX Bokeh extension; otherwise it cannot produce blur until a compatible depth model is supplied. The settings UI now states this fallback honestly.
- Full Smooth and adaptive sharpening continue to process saved still photos only, not live preview or encoded video. Stabilization continues to depend on EIS/OIS support in the phone's camera HAL.
- Build and device testing were not performed in this environment; verify with Android Studio/GitHub Actions and test the Bokeh extension on the target phone.

## Camera refinement pass — 2026-12-19
- Fixed a camera-pipeline invalidation bug: `aiBokehEnabled` was missing from `CameraController.bindKey`. Toggling Bokeh could update the stored setting without rebinding the CameraX selector, leaving the previous non-Bokeh session active. The setting is now part of the bind key, so enabling/disabling Bokeh requests the correct CameraX extension selector when supported.
- No unsupported software effect is presented as real-time AI depth blur. The TFLite depth model is still absent from the archive; device-vendor CameraX Bokeh remains the only available Bokeh path until a compatible model is supplied.
- Compilation and physical-device validation remain outstanding; the archive has no Gradle Wrapper and this environment has no installed Gradle/Android SDK.

## LUT preview smoothness + FGCAM launcher refresh (2026-12-19)
- Moved LUT preview grading off the CameraX ImageAnalysis executor into a dedicated coroutine worker. Only one preview frame is graded at a time; incoming frames are skipped while processing is busy, avoiding `runBlocking` stalls in the camera analyzer.
- Kept the LUT preview at half width/height (one quarter of the pixels), sampling at most every third analysis frame, and reduced JPEG conversion quality slightly to lower CPU cost.
- Optimized trilinear LUT lookup to calculate eight table offsets once per pixel instead of allocating eight temporary `FloatArray` objects per pixel. CPU grading uses at most two worker chunks to leave resources for camera preview and UI.
- Changed FOTO and VIDEO mode choices to elevated green floating-style pills; other camera modes retain their existing selector styling.
- Replaced the adaptive launcher foreground artwork with the user-provided FGCAM camera image.
- Build and device performance still need verification. Gradle is not installed in this environment and the archive has no Gradle Wrapper. Actual smoothness depends on the target phone; this is a workload reduction, not a guarantee of full frame-rate LUT video recording.
## Crash logger
- Added `CrashLogger`, installed first in `FgCamApplication.onCreate`. Uncaught exceptions are saved to Download/fgcam_crash.txt (MediaStore on Android 10+, no storage permission). The default handler still runs afterward.

## Process exit logging
- `CrashLogger` now also reads the reason the previous process died (Android 11+, `ApplicationExitInfo`) on app start, and writes it to Download/fgcam_exit.txt. This covers native crashes, low-memory kills, and ANRs, which the Java handler cannot see. Written once per exit.

## Crash logging, revised
- `CrashLogger.install` now runs from `attachBaseContext`, before ContentProviders and Hilt. Previously it ran after `super.onCreate()`, so early crashes were not covered.
- On every app start, fgcam_exit.txt is overwritten with the last 10 process exit reasons. This works even when no new crash happened.
- Old files with the same name are deleted before the new one is written, so there are no duplicates.

## Crash log destinations
- Crash and exit logs are written to three places: Download, Android/data/com.fgcam.app/files, and internal storage. Each write is independent, so one failure does not block the others.
- The same text is also written to Logcat with tag FGCAM_CRASH.

## App icon
- New launcher icon from fgcam_icon_foreground.png (camera on a black rounded square). The PNG is scaled to 432 px and centred so the icon sits inside the adaptive-icon safe zone.
- Adaptive background set to solid black #000000 to match the image edges.
- Splash screen icon now uses the same image.

## In-app crash report
- A crash or abnormal exit (native crash, low memory, ANR) is saved to pending_report.txt in internal storage.
- On the next app start, the report is shown in a dialog with a "Salin" (copy) button, then deleted so it shows once.
- No PC, Termux, ADB, or file access is needed to read it.

## CI workflow
- Removed `android-actions/setup-android@v3`. Its interactive license prompt failed on the runner. The workflow now uses the SDK preinstalled on ubuntu-latest and accepts licenses explicitly.

## Error screen
- `SafeHost` wraps the main UI. If a composable throws, `ErrorScreen` shows the exception and stack trace with a copy button, instead of the app closing. The error is also written to fgcam_crash.txt and the pending report.
- `CrashLogger.recordError` writes caught errors without closing the app.
- Not tested on a device.

## Error screen removed
- `SafeHost` and `ErrorScreen` were removed. Compose does not allow try/catch around composable calls (CI error: "Try catch is not supported around composable function invocations").
- Crash reporting stays as before: uncaught exceptions are saved and shown in the dialog on the next app start.

## Downgrade for Android 8.1 test (OPPO A7)
- OpenCV 4.9.0 -> 4.5.5
- TensorFlow Lite 2.14.0 -> 2.10.0
- NDK 25.1.8937393 -> 21.4.7075529 (set `ndkVersion` in app/build.gradle.kts and in the workflow)
- CMake 3.22.1 unchanged.
- Not built or tested.
- OpenCV 4.5.5 is not published on Maven. Use 4.5.3.56 instead.
- OpenCV 4.5.3.56 is not on Maven either (build error "Could not find"). Reverted to 4.9.0, which is known to resolve. OpenCV stays at 4.9.0; TFLite 2.10.0 and NDK 21 remain downgraded.

## TEST A (diagnostic build, not for release)
- DepthBokeh.init and OpenCvEnhancer.init are skipped in FgCamApplication.onCreate.
- If this build opens, the crash comes from loading native libraries at startup. If it still closes, the cause is elsewhere.

## TEST B (diagnostic build, not for release)
- Test A is still active. In addition, MainActivity.setContent shows only a plain text "FGCAM TEST B". No ViewModel, Hilt, or camera UI.
- If this opens: the crash is in the UI, ViewModels, or camera setup. If it still closes: the crash is in Application or Hilt startup.
