@echo off
setlocal enabledelayedexpansion
cd /d "%~dp0"
set "JAVA_HOME=C:\Users\acer\AppData\Local\Programs\jdk-17\jdk-17.0.21.1+2"
set "PATH=%JAVA_HOME%\bin;%PATH%"
set "ANDROID_HOME=C:\Users\acer\AppData\Local\Android\Sdk"

echo [1/4] Bumping versionCode in app\build.gradle.kts and apk\version.json...
powershell -NoProfile -Command ^
  "$g = Get-Content 'app\build.gradle.kts' -Raw;" ^
  "if ($g -match 'versionCode\s*=\s*(\d+)') { $cur = [int]$matches[1]; $next = $cur + 1 } else { throw 'versionCode not found' };" ^
  "$ver = '1.0.' + ($next - 1);" ^
  "$g = $g -replace 'versionCode\s*=\s*\d+', ('versionCode = ' + $next);" ^
  "$g = $g -replace 'versionName\s*=\s*\"[^\"]+\"', ('versionName = \"' + $ver + '\"');" ^
  "Set-Content 'app\build.gradle.kts' $g -NoNewline;" ^
  "$json = [ordered]@{ versionCode = $next; versionName = $ver; apkUrl = 'https://raw.githubusercontent.com/NoorMohamedHalith/P360/main/apk/Professor360-v1.0.0.apk'; notes = 'Updated build v' + $ver + ' pushed via GitHub.'; mandatory = $false } | ConvertTo-Json;" ^
  "Set-Content 'apk\version.json' $json;" ^
  "Write-Host ('Prepared v' + $ver + ' (versionCode ' + $next + ')')"

echo [2/4] Building release APK...
call gradlew.bat assembleRelease -x lintVitalAnalyzeRelease -x lintVitalReportRelease -x lintVitalRelease --offline --no-daemon || goto :fail

echo [3/4] Aligning & signing apk\Professor360-v1.0.0.apk...
set "BT=%ANDROID_HOME%\build-tools\35.0.0"
"%BT%\zipalign.exe" -f -p 4 "app\build\outputs\apk\release\app-release-unsigned.apk" "apk\Professor360-aligned.apk" || goto :fail
call "%BT%\apksigner.bat" sign --ks "%USERPROFILE%\.android\debug.keystore" --ks-key-alias androiddebugkey --ks-pass pass:android --key-pass pass:android --out "apk\Professor360-v1.0.0.apk" "apk\Professor360-aligned.apk" || goto :fail
del /f /q "apk\Professor360-aligned.apk"

echo [4/4] Pushing APK + version.json update to GitHub main...
git add app\build.gradle.kts apk\version.json apk\Professor360-v1.0.0.apk
git commit -m "Release APK auto-update build"
git -c http.version=HTTP/1.1 -c http.postBuffer=524288000 -c http.lowSpeedLimit=0 -c http.lowSpeedTime=999999 push origin main || goto :fail
echo Done! Mobile phones will detect the update automatically.
pause
exit /b 0

:fail
echo ERROR: Release build or push failed!
pause
exit /b 1
