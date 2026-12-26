@echo off
setlocal
title Wahacraft - Launcher
powershell.exe -NoLogo -NoProfile -ExecutionPolicy Bypass -File "%~dp0tools\windows\Launch.ps1" %*
set "result=%ERRORLEVEL%"
if not "%result%"=="0" (
    echo.
    echo The game or launcher reported an error. See the output above.
    pause
)
exit /b %result%
