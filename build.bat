@echo off
echo ============================================
echo   BotaniX AR - Maven Clean Test & Package
echo ============================================
cd /d "%~dp0"
call mvn clean test package
if %ERRORLEVEL% NEQ 0 (
    echo.
    echo [ERROR] Build failed. Check Java 17 and Maven installation.
    pause
    exit /b %ERRORLEVEL%
)
echo.
echo [SUCCESS] Build and tests completed. Shaded JAR ready in target\
pause
