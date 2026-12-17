@echo off
setlocal
cd /d "%~dp0"
title USB Video Bridge
if not exist "USBVideoBridgeReceiver.exe" (
  echo Receiver executable missing. Extract the complete ZIP first.
  pause
  exit /b 1
)
USBVideoBridgeReceiver.exe
echo.
pause
