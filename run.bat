@echo off
echo ============================================
echo   Launching BotaniX AR Desktop Application
echo ============================================
cd /d "%~dp0"
if exist "target\BotaniX-AR-1.0.0-shaded.jar" (
    java -jar "target\BotaniX-AR-1.0.0-shaded.jar"
) else (
    echo Shaded JAR not found. Running via Maven JavaFX plugin...
    call mvn javafx:run
)
if %ERRORLEVEL% NEQ 0 (
    echo.
    echo [ERROR] Application exited with error code %ERRORLEVEL%.
    pause
)
