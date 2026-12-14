param([string]$Adb = "adb", [string]$Scrcpy = "")
$ErrorActionPreference = 'Stop'
Set-Location $PSScriptRoot
if ($Adb -eq 'adb' -and !(Get-Command adb -ErrorAction SilentlyContinue)) {
    foreach ($sdk in @($env:ANDROID_HOME, $env:ANDROID_SDK_ROOT, "$env:LOCALAPPDATA\Android\Sdk")) {
        if ($sdk -and (Test-Path "$sdk\platform-tools\adb.exe")) {
            $Adb = "$sdk\platform-tools\adb.exe"
            break
        }
    }
}
function Invoke-HotelAdb {
    & $Adb -d @args
    if ($LASTEXITCODE) { throw 'Check USB debugging and accept the connection on your phone.' }
}
docker info --format '{{.ServerVersion}}'
if ($LASTEXITCODE) {
    docker desktop start
    if ($LASTEXITCODE) { throw 'Start Docker Desktop first.' }
}
docker compose --env-file .env -p hotel-kr4 -f backend/docker-compose.yml start
if ($LASTEXITCODE) { throw 'Run the first-time setup in KR4.md.' }
$ready = $false
foreach ($attempt in 1..45) {
    try {
        $health = Invoke-RestMethod http://127.0.0.1:8080/actuator/health -TimeoutSec 3
        if ($health.status -eq 'UP') { $ready = $true; break }
    } catch {}
    Start-Sleep -Seconds 2
}
if (!$ready) { throw 'Hotel backend is not ready.' }
Invoke-HotelAdb reverse tcp:8080 tcp:8080
Invoke-HotelAdb shell am start -W -a android.intent.action.MAIN -c android.intent.category.LAUNCHER -f 0x10200000 -n ru.mirea.hotel.android.debug/ru.mirea.hotel.android.ui.LoginActivity
Write-Host 'Hotel server is UP. USB port 8080 is connected.'

if ($Scrcpy) {
    $env:ADB = (Get-Command $Adb -CommandType Application).Source
    & $Scrcpy --select-usb --no-control --no-audio --window-title=Hotel-KR4
    if ($LASTEXITCODE) { throw 'Unable to mirror the screen. Check USB and scrcpy.' }
}
