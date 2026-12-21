# FGCAM PRO — Revision C (uji perangkat)

## Fokus revisi
- Permintaan EIS (Electronic Video Stabilization) dan OIS (Optical Image Stabilization) sekarang diterapkan ke builder `VideoCapture`, bukan hanya `Preview`. Ini menutup kekurangan sebelumnya ketika preview bisa terlihat stabil tetapi file MP4 belum tentu menerima request stabilisasi.
- Pengaturan OIS dan Walking Stabilization ikut menjadi bagian dari bind key. Mengubah pengaturan tersebut akan meminta kamera melakukan bind ulang sehingga konfigurasi baru diterapkan.
- Fallback kualitas video diarahkan ke kualitas lebih rendah bila pilihan tidak tersedia, untuk menghindari pemaksaan kualitas lebih tinggi pada perangkat yang terbatas.

## Batasan yang harus diketahui
- EIS/OIS hanya bekerja jika perangkat, lensa aktif, Android Camera HAL, dan kombinasi resolusi/FPS mendukungnya. Camera2 dapat mengabaikan request yang tidak didukung.
- Walking Stabilization pada proyek ini masih berupa crop/zoom tambahan; bukan gyro-based electronic stabilization.
- Full Smooth masih memproses foto yang disimpan. Revisi C ini BELUM menerapkan skin smoothing pada preview langsung atau pada frame MP4. Tidak ada klaim bahwa video sudah memiliki filter Full Smooth.
- Hasil tidak dapat dijamin sama di semua ponsel. Uji kamera belakang/depan, 720p/1080p, dan 24/30/60 FPS yang tersedia.

## Cara uji
1. Build APK melalui workflow GitHub Actions atau Android Studio.
2. Pasang APK dan beri izin kamera serta mikrofon bila ingin merekam audio.
3. Di kamera belakang, rekam klip 10–15 detik sambil berdiri diam, lalu klip sambil berjalan normal dengan ponsel dipegang dua tangan. Jangan melakukan gerakan berisiko.
4. Ulangi pada 1080p 30 FPS dan 720p 30 FPS. Bandingkan hasil MP4, bukan hanya preview.
5. Ulangi dengan EIS aktif/nonaktif dan OIS aktif/nonaktif jika toggle tersedia. Sebagian perangkat tidak mengizinkan kombinasi tertentu.
6. Periksa apakah rekaman tersimpan, audio normal, frame tidak macet, dan kamera tidak menutup sendiri. Jika gagal bind atau muncul error, simpan logcat dan catat model perangkat serta pilihan resolusi/FPS.

## Status validasi
Sumber sudah diperbarui, tetapi APK belum dikompilasi atau diuji pada perangkat dalam lingkungan ini. ZIP ini adalah build kandidat untuk uji perangkat, bukan build yang sudah lulus pengujian.
