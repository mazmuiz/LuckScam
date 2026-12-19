BOKEH AI DEPTH MODEL

Letakkan model depth di folder ini dengan nama depth_model.tflite.
Format yang diharapkan oleh kode: input float32 NHWC RGB ternormalisasi 0..1,
dan output berupa peta kedalaman dengan jumlah elemen membentuk grid persegi.

Tanpa model ini, pemrosesan depth AI pada foto tidak berjalan. Jika perangkat
mendukung CameraX BOKEH extension, aplikasi akan mencoba memakai efek Bokehbawaan perangkat saat Bokeh diaktifkan. Dukungan bergantung pada perangkat/kamera.
