@echo off
title Professor360 — Mobile View Preview
setlocal

set "HTML_PATH=%~dp0Mobile Preview\mobile_preview.html"
set "URL_PATH=file:///%HTML_PATH:\=/%"

if exist "%ProgramFiles(x86)%\Microsoft\Edge\Application\msedge.exe" (
    start "" "%ProgramFiles(x86)%\Microsoft\Edge\Application\msedge.exe" --app="%URL_PATH%" --window-size=920,860
    exit /b 0
)
if exist "%ProgramFiles%\Microsoft\Edge\Application\msedge.exe" (
    start "" "%ProgramFiles%\Microsoft\Edge\Application\msedge.exe" --app="%URL_PATH%" --window-size=920,860
    exit /b 0
)
if exist "%ProgramFiles%\Google\Chrome\Application\chrome.exe" (
    start "" "%ProgramFiles%\Google\Chrome\Application\chrome.exe" --app="%URL_PATH%" --window-size=920,860
    exit /b 0
)
if exist "%ProgramFiles(x86)%\Google\Chrome\Application\chrome.exe" (
    start "" "%ProgramFiles(x86)%\Google\Chrome\Application\chrome.exe" --app="%URL_PATH%" --window-size=920,860
    exit /b 0
)

start "" "%HTML_PATH%"
exit /b 0
