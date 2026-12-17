# Android setup

## What this build currently supports
This repository currently builds an early video-only Android prototype. It does not yet capture game audio or the phone microphone, and it is not yet a complete OBS streaming product.

## Install the Android app
1. Open the repository Actions tab.
2. Run **Build Android APK** on the main branch.
3. Open the successful run and download the `USB-Video-Bridge-debug` artifact.
4. Extract the ZIP and install `app-debug.apk` on Android.
5. In Android Settings, enable Developer options > USB debugging.
6. Connect the phone to the Windows PC and approve the USB debugging prompt.

## Start a video test
1. Start the Windows receiver using the Windows setup instructions.
2. Open USB Video Bridge on Android.
3. Tap **Start screen capture** and approve Android's screen-capture prompt.
4. Keep the app in the foreground initially and keep the phone connected by USB.
5. To stop, tap **Stop capture** in the app.

Android 10+ is required by this project's current minimum SDK. Some apps may block screen capture.