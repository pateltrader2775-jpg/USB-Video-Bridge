# Windows 11 setup

## What this build currently supports
This package is an early video-only receiver. It includes a receiver executable, Android Platform Tools (ADB), FFmpeg/FFplay, and a launcher script. Game audio, phone microphone, OBS integration, automatic recovery, and 4–5 hour validation are not implemented yet.

## Download the portable package
1. Open the repository Actions tab.
2. Run **Build Windows Receiver** on the main branch.
3. Open the successful run and download the `USB-Video-Bridge-Windows` artifact.
4. Extract the ZIP to a normal folder. Do not separate its contents.

## Connect and run
1. Connect Android to this PC using a data-capable USB cable.
2. Enable USB debugging on Android and approve the PC.
3. Open USB Video Bridge on the phone.
4. Double-click `Start-USB-Video-Bridge.bat`.
5. The script checks ADB, creates port forwarding, and starts the receiver.
6. On Android, tap **Start screen capture** and approve the prompt if you have not already done so.
7. The video should appear in the FFplay window.

If ADB reports `unauthorized`, unlock the phone and accept the USB debugging prompt. If no device appears, try another USB cable/port and select File Transfer in the USB notification.

## OBS
OBS integration is not part of this prototype yet. For a temporary video-only test, add a Window Capture source in OBS and select the **USB Video Bridge** FFplay window. This does not provide the game's audio or microphone.

## Stop
Tap **Stop capture** on Android, then close the receiver window or press Ctrl+C in its console.