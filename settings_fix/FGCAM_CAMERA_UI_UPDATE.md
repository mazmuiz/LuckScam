# FGCAM UI and Camera Controls Update

Perubahan pada paket ini:
- Pemilih mode disederhanakan menjadi PHOTO / NIGHT / PRO / VIDEO dengan kapsul gelap dan indikator aktif biru seperti gambar referensi.
- Panel PRO dapat dilipat melalui tombol PRO CONTROLS; pengaturan ISO, shutter, WB, fokus, zebra, dan EV tetap tersimpan saat panel ditutup.
- Pengaturan umum tetap dapat disembunyikan/dibuka melalui tombol Settings di layar kamera.
- Kontrol exposure EV tersedia langsung di panel PRO. EV negatif membantu menahan highlight/area terlalu terang; ini bukan filter anti-refleksi optik.
- Batas zoom saat diterapkan ke CameraX kini mengikuti maxZoomRatio yang dilaporkan perangkat agar tidak meminta zoom di luar dukungan kamera.
- Nilai awal sharpening/detail dinaikkan secara moderat. Hasil objek jauh tetap dibatasi sensor, lensa, cahaya, dan kemampuan zoom perangkat.

Catatan pengujian:
- Source telah diperiksa untuk konsistensi struktur kurung dan pemanggilan ProModeOverlay.
- Build Gradle belum dijalankan di lingkungan ini karena executable Gradle/Gradle Wrapper tidak tersedia.
- Uji build dan kamera tetap perlu dilakukan di Termux pada OPPO A7 Android 8.1.0.
