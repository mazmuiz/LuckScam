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


## Pembaruan stabilitas LUT preview

Pemrosesan LUT pada preview sekarang berjalan asynchronous pada worker `Dispatchers.Default`.
Analyzer tidak lagi menunggu pemrosesan LUT menggunakan `runBlocking`; saat satu frame sedang
diproses, frame analisis berikutnya dilewati (tidak ditumpuk dalam antrean). Sampling tetap
dibatasi sekitar satu dari tiga frame. Perubahan ini ditujukan untuk mengurangi stutter saat LUT
aktif, terutama pada perangkat dengan CPU terbatas. Ini bukan jaminan FPS tertentu dan tetap
perlu diuji pada perangkat fisik.

## Status cakupan fitur lanjutan

Arsip ini mempertahankan implementasi asli yang sudah ada (CameraX/Camera2, LUT, zebra,
focus peaking, horizon, kontrol manual, preset, pemrosesan OpenCV, serta integrasi dependency
TensorFlow Lite). Tidak semua butir dalam spesifikasi MASTER PROMPT dapat diverifikasi atau
dianggap selesai hanya dari keberadaan dependency. Contohnya, AI enhancement memerlukan model
TFLite yang valid; dukungan RAW/DNG, multi-frame night, histogram live, dan variasi lensa harus
diverifikasi/diimplementasikan per kemampuan perangkat. Jangan menganggap fitur tersebut aktif
jika UI atau model/hardware tidak menyediakannya.

Workflow GitHub Actions kini mencoba membangun APK debug dan release (release belum
ditandatangani). Keberhasilan build hanya dapat dipastikan dari hasil workflow aktual.
