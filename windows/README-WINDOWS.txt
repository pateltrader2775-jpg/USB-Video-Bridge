USB VIDEO BRIDGE - WINDOWS RECEIVER (VIDEO + AUDIO PROTOTYPE)

1. Extract the complete ZIP to a normal folder.
2. Install your phone's USB driver if Windows does not detect it.
3. Enable Developer options and USB debugging on Android.
4. Connect the phone with a data-capable cable, unlock it, and approve the USB debugging prompt.
5. Open USB Video Bridge on Android, tap Start screen + audio capture, and approve both permissions.
6. Double-click Start-USB-Video-Bridge.bat on Windows.
7. The receiver checks ADB and forwards TCP 27183 (video), 27184 (game audio), and 27185 (microphone).

OBS:
- Add Window Capture for the "USB Video Bridge" video window.
- Enable Desktop Audio in OBS to capture the PC playback of the game and microphone audio streams.
- Avoid monitoring the same audio twice; this simple prototype does not provide separate OBS audio devices or A/V timestamp synchronization.

LIMITATIONS:
Android playback capture is restricted by Android policy and by each game's audio-capture setting. Some games may provide no game audio.
This is a development prototype, not a production-ready complete streamer. Adaptive quality, thermal management,
robust independent audio routing, A/V synchronization and 4-5 hour soak testing are not implemented/validated.
