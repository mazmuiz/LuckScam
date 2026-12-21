# FGCAM PRO

Android camera application built with Kotlin, Jetpack Compose, CameraX and Camera2 interop.

## Project

- Application ID / namespace: `com.fgcam.app`
- Minimum Android: API 26 (Android 8.0)
- Compile / target SDK: 34
- Java / Kotlin target: 17
- Camera stack: CameraX 1.3.4 with Camera2 interop
- Settings: Preferences DataStore
- UI: Jetpack Compose with dark Liquid Glass components

## Build

Open the project root (the directory containing `settings.gradle.kts`) in Android Studio with JDK 17 and Android SDK 34 installed. The repository includes a GitHub Actions workflow at `.github/workflows/android-build.yml` that builds the debug APK on pushes, pull requests and manual workflow dispatches.

To build locally where Gradle 8.2 and Android SDK 34 are installed:

```bash
gradle --no-daemon :app:assembleDebug
```

The APK is generated at `app/build/outputs/apk/debug/app-debug.apk`.

## Live Photo timing repair

Live Photo durations are selectable as 3, 6 or 10 seconds. The duration deadline is based on CameraX's actual `VideoRecordEvent.Start` timestamp. Still-photo capture time is included in that duration, and the companion recording is stopped as soon as the deadline is reached. The recorder handle remains held until CameraX sends `Finalize`, preventing a second recording from racing the previous output's finalization.

## Hardware-dependent features

Camera capabilities vary by device, lens and supported CameraX stream combinations. Resolution, frame rate, stabilization, manual controls, HDR and analysis features may be unavailable on some hardware. The source contains capability checks and fallbacks, but real behavior must be verified on the target phone.

## Validation status

The source archive did not include a Gradle Wrapper. This editing environment does not have Gradle or an Android SDK installed, so an Android compile, APK build and physical-device camera test could not be performed here. Use the GitHub Actions workflow or Android Studio to obtain the first authoritative build result. Do not treat this source update as a device-tested release.

## Revision C — uji stabilisasi video
Lihat [`REVISION_C_TEST_GUIDE.md`](REVISION_C_TEST_GUIDE.md) untuk perubahan, batasan, dan langkah pengujian perangkat. EIS/OIS kini diminta pada use case VideoCapture juga. Dukungan aktual bergantung pada perangkat dan Camera HAL. Full Smooth masih berlaku untuk foto tersimpan saja; pemrosesan smoothing video belum tersedia. APK belum diuji/kompilasi di lingkungan pembuat ZIP ini.
\n\n## PHOTONIX LUT & Live Photo 5s patch\nSee `PHOTONIX_LUT_LIVE5S_PATCH_NOTES.md` for implemented changes and known limitations.\n