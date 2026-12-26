@echo off
setlocal
title Wahacraft - Setup
powershell.exe -NoLogo -NoProfile -ExecutionPolicy Bypass -File "%~dp0tools\windows\Install.ps1" %*
set "result=%ERRORLEVEL%"
echo.
if not "%result%"=="0" echo Setup did not complete. See the message above.
pause
exit /b %result%
