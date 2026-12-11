param(
    [Parameter(Mandatory = $true)]
    [string]$ClientDir
)

Set-StrictMode -Version Latest
$ErrorActionPreference = "Stop"

$ProjectDir = Get-Location
$SourceAppDir = Join-Path $ProjectDir "target\dist\MSMS"
$TargetAppDir = Join-Path $ClientDir "MSMS"
$UpdateBackupRoot = Join-Path $ClientDir "update_backups"

if (-not (Test-Path (Join-Path $SourceAppDir "MSMS.exe"))) {
    throw "لم يتم العثور على النسخة المحدثة في: $SourceAppDir. شغّل .\package-exe.ps1 أولاً."
}

if (-not (Test-Path $ClientDir)) {
    throw "مجلد العميل غير موجود: $ClientDir"
}

Write-Host "=== 1. Stopping running MSMS instances ===" -ForegroundColor Cyan
Get-Process -Name "MSMS" -ErrorAction SilentlyContinue | Stop-Process -Force -ErrorAction SilentlyContinue
Start-Sleep -Milliseconds 500

$Timestamp = Get-Date -Format "yyyyMMdd_HHmmss"
$BackupFolder = Join-Path $UpdateBackupRoot "backup_$Timestamp"
New-Item -ItemType Directory -Force -Path $BackupFolder | Out-Null

Write-Host "=== 2. Backing up client database & existing app ===" -ForegroundColor Cyan
$ClientDbFiles = Get-ChildItem -Path $ClientDir -Include "*.db", "*.sqlite", "*.sqlite3", "*.db-wal", "*.db-shm", "*.sqlite-wal", "*.sqlite-shm" -Recurse -ErrorAction SilentlyContinue |
    Where-Object { $_.FullName -notlike "$UpdateBackupRoot*" }

if ($ClientDbFiles) {
    $DbBackupSub = Join-Path $BackupFolder "database"
    New-Item -ItemType Directory -Force -Path $DbBackupSub | Out-Null
    foreach ($db in $ClientDbFiles) {
        Copy-Item -Path $db.FullName -Destination (Join-Path $DbBackupSub $db.Name) -Force
    }
    Write-Host "Backed up client DB files to: $DbBackupSub" -ForegroundColor Yellow
}

if (Test-Path $TargetAppDir) {
    Copy-Item -Path $TargetAppDir -Destination (Join-Path $BackupFolder "MSMS_old") -Recurse -Force
    Write-Host "Backed up previous MSMS binaries to: $BackupFolder\MSMS_old" -ForegroundColor Yellow
}

Write-Host "=== 3. Updating MSMS binaries (keeping client database intact) ===" -ForegroundColor Cyan
if (Test-Path $TargetAppDir) {
    Remove-Item -Recurse -Force $TargetAppDir
}
Copy-Item -Path $SourceAppDir -Destination $TargetAppDir -Recurse -Force

Write-Host "=== 4. Refreshing Windows icon cache ===" -ForegroundColor Cyan
$ExplorerCacheDir = Join-Path $env:LOCALAPPDATA "Microsoft\Windows\Explorer"
if (Test-Path $ExplorerCacheDir) {
    Get-Process -Name "explorer" -ErrorAction SilentlyContinue | Stop-Process -Force -ErrorAction SilentlyContinue
    Start-Sleep -Seconds 1
    Get-ChildItem -Path $ExplorerCacheDir -Filter "iconcache*" -ErrorAction SilentlyContinue |
        Remove-Item -Force -ErrorAction SilentlyContinue
    Start-Process "explorer.exe"
}

Write-Host "Update completed successfully! Updated app at: $TargetAppDir\MSMS.exe" -ForegroundColor Green
Write-Host "Backup saved at: $BackupFolder" -ForegroundColor Green
