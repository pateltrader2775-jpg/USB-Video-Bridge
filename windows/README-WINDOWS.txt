USB VIDEO BRIDGE - WINDOWS VIDEO PROTOTYPE
1. Extract the complete ZIP to a normal folder.
2. Install your phone's USB driver if Windows does not detect it.
3. Enable Developer options and USB debugging on Android.
4. Connect the phone with a data-capable cable, unlock it, and approve the USB debugging prompt.
5. Open USB Video Bridge on Android and tap Start Screen Capture. Approve Android's capture prompt.
6. Double-click Start-USB-Video-Bridge.bat on Windows.
7. The receiver checks ADB, creates tcp:27183 forwarding, and waits for H.264 video.
Troubleshooting:
- If no device appears, try another data cable/USB port and install the OEM USB driver.
- If unauthorized, revoke USB debugging authorizations in Developer options, reconnect, and approve again.
LIMITATIONS:
This package currently receives video only. Game audio, phone microphone, synchronized audio,
OBS integration, adaptive quality, thermal management and 4-5 hour testing are not implemented
or validated. A successful build is not proof of end-to-end or long-session operation.
