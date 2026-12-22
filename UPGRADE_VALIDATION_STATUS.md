# FGCAM — Catatan Upgrade dan Validasi

## Perubahan pada revisi ini
- LUT preview tidak lagi memakai `runBlocking` di jalur ImageAnalysis.
- Pemrosesan LUT dipindah ke coroutine worker; hanya satu frame diproses pada satu waktu.
- Frame analisis baru dilewati saat pemrosesan sebelumnya masih berjalan agar antrean tidak menumpuk.
- Frekuensi sampling tetap dibatasi kira-kira satu dari tiga frame.
- GitHub Actions ditambah langkah `assembleRelease` dan unggah APK debug + release (release unsigned).

## Hal yang belum dapat diklaim
- Build Gradle belum dijalankan di lingkungan ini: Gradle CLI dan Android SDK tidak tersedia.
- Belum ada hasil uji pada perangkat Android fisik.
- Release APK yang dihasilkan workflow belum ditandatangani untuk distribusi.
- Spesifikasi lengkap RAW/DNG, multi-frame night, histogram live, AI enhancement berbasis model,
  serta pemetaan lensa/resolusi/FPS menyeluruh belum dapat dinyatakan selesai berdasarkan
  source yang ada. TensorFlow Lite dependency saja bukan bukti bahwa model AI tersedia/aktif.
- Perubahan LUT bertujuan mengurangi stutter, tetapi performa aktual bergantung pada perangkat,
  ukuran LUT, dan beban pemrosesan lainnya.

## Cara verifikasi
1. Buka proyek ini dari folder yang berisi `settings.gradle.kts`.
2. Jalankan `gradle --no-daemon :app:assembleDebug`.
3. Jalankan `gradle --no-daemon :app:assembleRelease`.
4. Di GitHub Actions, jalankan workflow dan periksa kedua artifact APK.
5. Pada perangkat, bandingkan preview dengan LUT OFF/ON, ganti LUT beberapa kali, lalu uji
   mode foto/video, rotasi layar/perangkat, dan pergantian kamera.
