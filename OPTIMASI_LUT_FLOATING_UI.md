# FGCAM - Optimasi LUT dan Floating UI

Perubahan pada paket ini:
- LUT preview dikonversi langsung dari YUV ke RGB; jalur kompresi JPEG per frame dihapus.
- Preview LUT tetap dibatasi sekitar 10 pembaruan/detik untuk mengurangi beban CPU.
- LUT CPU tidak lagi membuat banyak FloatArray untuk setiap piksel; ini mengurangi alokasi dan garbage collection.
- Worker LUT dibatasi maksimal 4 thread agar tidak menghabiskan seluruh CPU perangkat.
- Elevasi/shadow komponen glass ditingkatkan agar kontrol lebih terasa floating/3D.
- Tombol shutter diberi elevasi tambahan.

Catatan:
- Preview LUT adalah lapisan pratinjau resolusi analisis (640x480, lalu setengah ukuran), bukan filter yang mengubah file foto/video hasil rekaman.
- Kejernihan foto/video hasil simpan tetap menggunakan pipeline ImageProcessor dan kontrol sharpening/clarity yang sudah ada di proyek. Nilai terlalu tinggi dapat menimbulkan halo/noise.
- Perubahan belum dapat dianggap berhasil diuji di perangkat fisik sampai proyek berhasil dibangun dan dicoba di OPPO A7.

- Default awal pemrosesan foto dinaikkan secara moderat: sharpening 52%, camera sharpness 62%, clarity 12%. Preferensi yang sudah tersimpan di perangkat tidak ditimpa.
