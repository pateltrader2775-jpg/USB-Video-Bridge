# USB Video Bridge
Android-to-Windows USB screen-video bridge prototype.
## Android APK
Open GitHub Actions, run Build Android APK on main, then download the USB-Video-Bridge-debug artifact from the successful run and extract the APK.
## Portable Windows receiver
Open GitHub Actions, run Build Windows Receiver on main, then download USB-Video-Bridge-Windows. Extract the ZIP and follow README.txt.
## Implemented
- Android MediaProjection screen capture.
- H.264/AVC encoding with MediaCodec.
- Length-prefixed H.264 access units over TCP port 27183.
- Windows portable receiver build workflow.
- Bundled ADB and FFmpeg/FFplay in the Windows artifact.
- Receiver checks ADB authorization and configures USB port forwarding.
## Not yet implemented or validated
- Android playback/game-audio capture and phone microphone capture.
- Audio/video multiplexing and synchronization.
- OBS integration and audio routing.
- Adaptive bitrate/resolution, thermal controls and unattended recovery.
- BGMI-specific audio compatibility.
- 4-5 hour soak testing.
This is not yet the complete gaming-streaming product. CI success proves packaging only, not end-to-end operation or long-session reliability.
