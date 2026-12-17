# USB Video Bridge

Android source project with a GitHub Actions debug-APK build.

## Build without Android Studio
1. Open the **Actions** tab.
2. Select **Build Android APK**.
3. Choose **Run workflow** on the `main` branch.
4. When the run succeeds, open it and download the `USB-Video-Bridge-debug` artifact.

## Prototype scope
- Android 10+ screen capture using MediaProjection.
- H.264/AVC encoding using Android MediaCodec.
- TCP listener on port `27183`; connect through USB with ADB port forwarding.
- Packet format: 4-byte big-endian payload length followed by one H.264 access unit.

## Not implemented or validated yet
This is an early **video-only prototype**, not a finished streaming product. Game-audio capture, phone-microphone capture, the Windows receiver/OBS integration, reconnect handling, adaptive bitrate, thermal management, and 4–5 hour soak testing remain to be implemented and tested.

The app requires screen-capture consent each time. A compatible Windows receiver and ADB port forwarding are required to view the stream.
