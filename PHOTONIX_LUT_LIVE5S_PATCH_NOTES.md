# PHOTONIX — LUT & Live Photo 5s patch

## Included changes
- Live Photo duration defaults to 5 seconds; selectable 3/5/7 seconds.
- Still capture is scheduled at the 2-second presentation point of the companion clip.
- Added Room `live_photos` entity and DAO (database version 2; existing module uses destructive migration).
- Added `LutEffectProcessor` facade using the existing trilinear LUT processor.
- Added `JpegLutXmp` to write LUT name/intensity into JPEG XMP APP1 metadata.
- LUT processing of saved still photos remains in `ImageProcessor` and is already applied to pixel data before JPEG save.
- LUT grid labels now use `Grid N`.

## Important engineering limitations
This patch does NOT implement the requested full iPhone-style Motion Photo container or GPU LUT pipeline:
1. Current Live Photo fallback records a full companion MP4 after shutter and captures the still at 2 seconds. It does not retain 2 seconds of pre-shutter frames, does not mux pre/post buffers, and does not embed MP4 bytes into the JPEG.
2. `live_photos` table is added, but the current gallery and recorder do not yet write/query this table.
3. `JpegLutXmp` is a metadata utility; it must be wired into the final JPEG byte stream to appear in saved files. The current capture path still uses `Bitmap.compress` and has not been switched to this helper.
4. `LutEffectProcessor` shares the existing CPU/trilinear still-image implementation. CameraX viewfinder and encoded MP4 are not yet rendered through a common OpenGL 3D-LUT effect. Existing analysis preview is a low-resolution analysis feed, not a full-quality viewfinder effect.
5. No GIF exporter is included. A GIF exporter should be a separate post-processing module after the Motion Photo container is implemented.
6. Camera2 manual controls, 10-bit/HEVC/RAW combinations and OIS availability remain hardware-dependent and need device-specific validation.

Do not describe this patch as a complete GPU-real-time LUT or pre-buffered Motion Photo implementation.
