param([string]$ShieldIp = $env:SHIELD_IP)
# Re-starts Shizuku on the Shield Pro after a reboot (non-root Shizuku doesn't survive
# reboot — this is normal per Shizuku's own docs, has to be re-run via adb every time).
# Resolves the versioned libshizuku.so path fresh each run via `pm path`, so it keeps
# working even after a Shizuku app update changes the install hash.

# Usage: .\start_shizuku.ps1 -ShieldIp <your-shield-address>:5555   (or set SHIELD_IP)
$adb = (Get-Command adb -ErrorAction SilentlyContinue).Source
if (-not $adb) { $adb = "$env:LOCALAPPDATA\Android\Sdk\platform-tools\adb.exe" }
if (-not $ShieldIp) { Write-Host "ERROR: give -ShieldIp or set SHIELD_IP."; exit 1 }

Write-Host "Connecting to Shield ($shieldIp)..."
& $adb connect $shieldIp
if ((& $adb -s $shieldIp get-state) -ne 'device') {
    Write-Host "ERROR: the Shield is not connected (or this PC is not authorized on it). Nothing was started."
    exit 1
}

$pathLine = & $adb -s $shieldIp shell pm path moe.shizuku.privileged.api
if (-not $pathLine -or $pathLine -notmatch "^package:(.+)/base\.apk$") {
    Write-Host "ERROR: could not resolve Shizuku's installed apk path. Is it still installed?"
    exit 1
}
$appDir = $Matches[1]
$starterPath = "$appDir/lib/arm64/libshizuku.so"

Write-Host "Starting Shizuku via $starterPath ..."
& $adb -s $shieldIp shell $starterPath

Write-Host ""
Write-Host "Verifying shizuku_server is running under shell uid..."
$psOutput = & $adb -s $shieldIp shell ps -A
$psOutput | Out-String | Select-String "shizuku_server"
