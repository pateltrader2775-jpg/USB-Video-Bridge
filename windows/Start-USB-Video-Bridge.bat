@echo off
setlocal
cd /d "%~dp0"
title USB Video Bridge

echo ==========================================
echo        USB VIDEO BRIDGE - WINDOWS
echo ==========================================
echo.
echo 1. Unlock your phone and connect it by USB.
echo 2. Open USB Video Bridge on your phone.
echo 3. Tap START SCREEN CAPTURE and approve the prompt.
echo 4. Then return here and press any key.
echo.
pause

if not exist "platform-tools\adb.exe" (
  echo ERROR: ADB files are missing. Re-download the complete package.
  pause
  exit /b 1
)

set "PATH=%~dp0ffmpeg\bin;%~dp0platform-tools;%PATH%"

echo.
echo Checking Android USB connection...
adb devices
echo.
echo If your phone says unauthorized, unlock it and approve USB debugging.
echo.
adb forward tcp:27183 tcp:27183
if errorlevel 1 (
  echo ERROR: Could not create USB port forwarding.
  pause
  exit /b 1
)

echo.
echo Starting video receiver...
echo Close the video window or press Ctrl+C here to stop.
USBVideoBridgeReceiver.exe

adb forward --remove tcp:27183 >nul 2>nul
echo.
echo Receiver closed.
pause
