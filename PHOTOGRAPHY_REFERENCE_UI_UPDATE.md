# Photography reference UI update

Updated the camera screen to bring the live viewfinder closer to the supplied Liquid Glass reference:
- Added a floating stabilization control on the left side.
- Added a compact Pro / LUT / Reset quick-action rail on the right.
- Styled the zoom selector as a glass pill.
- Added a settings gear shortcut to the top status glass bar.
- Kept existing camera preview, focus, shutter, gallery, mode selector, and settings actions.

Compatibility notes:
- The app currently clamps camera zoom to 1x or higher in CameraController, so the UI does not advertise 0.5x until ultra-wide lens switching and minimum zoom capability are implemented.
- The reference is landscape; the existing app is responsive Compose UI and may arrange controls differently on portrait phones.
- This source update has not been compiled or tested on a physical device in this environment.
