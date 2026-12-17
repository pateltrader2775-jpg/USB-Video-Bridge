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
## Audio prototype status
- Android attempts game/media playback capture through AudioPlaybackCapture (Android 10+); individual games may block capture.
- Android captures microphone PCM separately.
- Windows receiver plays the two PCM streams through the PC default audio output; OBS can capture that through Desktop Audio.
- Audio and video use separate TCP connections and are not timestamp-synchronized. Use OBS Desktop Audio monitoring carefully to avoid echo.
- Adaptive bitrate/resolution, thermal controls and unattended recovery.
- BGMI-specific audio compatibility.
- 4-5 hour soak testing.
This is not yet the complete gaming-streaming product. CI success proves packaging only, not end-to-end operation or long-session reliability.
