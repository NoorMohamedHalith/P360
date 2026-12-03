@echo off
setlocal enabledelayedexpansion
cd /d "%~dp0"
set "JAVA_HOME=C:\Users\acer\AppData\Local\Programs\jdk-17\jdk-17.0.21.1+2"
set "PATH=%JAVA_HOME%\bin;%PATH%"
set "ANDROID_HOME=C:\Users\acer\AppData\Local\Android\Sdk"

echo [1/4] Bumping version.properties (versionCode + patch versionName)...
powershell -NoProfile -Command ^
  "$raw = Get-Content 'version.properties' -Raw;" ^
  "if ($raw -match 'VERSION_CODE=(\d+)') { $next = [int]$matches[1] + 1 } else { throw 'VERSION_CODE missing' };" ^
  "if ($raw -match 'VERSION_NAME=(\d+)\.(\d+)\.(\d+)') { $ver = $matches[1] + '.' + $matches[2] + '.' + ([int]$matches[3] + 1) } else { $ver = '1.0.' + ($next - 1) };" ^
  "Set-Content 'version.properties' (\"VERSION_CODE=$next`nVERSION_NAME=$ver\");" ^
  "Write-Host ('Prepared v' + $ver + ' (versionCode ' + $next + ')')"

echo [2/4] Building release APK...
call gradlew.bat testDebugUnitTest assembleRelease -x lintVitalAnalyzeRelease -x lintVitalReportRelease -x lintVitalRelease --offline --no-daemon || goto :fail

echo [3/4] Aligning, signing, and generating SHA-256 latest-version.json...
set "BT=%ANDROID_HOME%\build-tools\35.0.0"
"%BT%\zipalign.exe" -f -p 4 "app\build\outputs\apk\release\app-release-unsigned.apk" "apk\Professor360-aligned.apk" || goto :fail
call "%BT%\apksigner.bat" sign --ks "%USERPROFILE%\.android\debug.keystore" --ks-key-alias androiddebugkey --ks-pass pass:android --key-pass pass:android --out "apk\Professor360-v1.0.0.apk" "apk\Professor360-aligned.apk" || goto :fail
del /f /q "apk\Professor360-aligned.apk"
powershell -NoProfile -Command ^
  "$raw = Get-Content 'version.properties' -Raw;" ^
  "$code = [int]([regex]::Match($raw, 'VERSION_CODE=(\d+)').Groups[1].Value);" ^
  "$ver = [regex]::Match($raw, 'VERSION_NAME=([^\r\n]+)').Groups[1].Value.Trim();" ^
  "$hash = (Get-FileHash 'apk\Professor360-v1.0.0.apk' -Algorithm SHA256).Hash.ToLower();" ^
  "$size = (Get-Item 'apk\Professor360-v1.0.0.apk').Length;" ^
  "$dt = (Get-Date).ToUniversalTime().ToString('yyyy-MM-ddTHH:mm:ssZ');" ^
  "$json = [ordered]@{ versionCode = $code; versionName = $ver; packageName = 'com.professor360.app'; apkUrl = ('https://raw.githubusercontent.com/NoorMohamedHalith/P360/main/apk/Professor360-v1.0.0.apk'); sha256 = $hash; fileSize = $size; releaseDate = $dt; releaseNotes = ('Update v' + $ver + ' published.'); mandatory = $false } | ConvertTo-Json;" ^
  "Set-Content 'latest-version.json' $json;" ^
  "Copy-Item 'latest-version.json' 'apk\version.json' -Force;"

echo [4/4] Pushing updated APK + manifests to GitHub main...
git add version.properties latest-version.json apk\version.json apk\Professor360-v1.0.0.apk
git commit -m "chore: release APK update [skip ci]"
git -c pack.compression=1 -c http.lowSpeedLimit=0 -c http.lowSpeedTime=999999 push origin main || goto :fail
echo Done! Existing phones will automatically see Update Available.
pause
exit /b 0

:fail
echo ERROR: Release build or push failed!
pause
exit /b 1
