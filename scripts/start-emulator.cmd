@echo off
setlocal
for %%I in ("%~dp0..") do set "ROOT=%%~fI"
set "ANDROID_SDK_ROOT=%ROOT%\.tools\android-sdk"
set "ANDROID_HOME=%ANDROID_SDK_ROOT%"
set "ANDROID_AVD_HOME=%ROOT%\.tools\avd"

if not exist "%ANDROID_SDK_ROOT%\emulator\emulator.exe" goto missing_sdk
if not exist "%ANDROID_AVD_HOME%\superreader.ini" goto missing_avd

start "SuperReader Emulator" "%ANDROID_SDK_ROOT%\emulator\emulator.exe" -avd superreader %*
exit /b 0

:missing_sdk
echo [ERROR] Emulator not found: "%ANDROID_SDK_ROOT%\emulator\emulator.exe"
pause
exit /b 1

:missing_avd
echo [ERROR] AVD not found: "%ANDROID_AVD_HOME%\superreader.ini"
pause
exit /b 1
