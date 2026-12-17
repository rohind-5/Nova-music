@echo off
setlocal
where java >nul 2>nul || (echo Java is not installed. Install JDK 17 first.& pause & exit /b 1)
where gradle >nul 2>nul || (echo Gradle is not installed or not on PATH.& echo This project needs Gradle 8.9 and Android SDK platform 35.& pause & exit /b 1)
echo Building NOVA Music APK...
gradle --no-daemon assembleDebug
if errorlevel 1 (echo Build failed. See the error above.& pause & exit /b 1)
echo.
echo SUCCESS: app\build\outputs\apk\debug\app-debug.apk
pause
