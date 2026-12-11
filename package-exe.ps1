param(
    [switch]$RefreshExplorer
)

Set-StrictMode -Version Latest
$ErrorActionPreference = "Stop"

$ProjectDir = Get-Location
$BackupDir = Join-Path $ProjectDir "db_backup"
$OutExe = Join-Path $ProjectDir "target\dist"
$AppDir = Join-Path $OutExe "MSMS"

Write-Host "=== 1. Stopping running MSMS instances ===" -ForegroundColor Cyan
Get-Process -Name "MSMS" -ErrorAction SilentlyContinue | Stop-Process -Force -ErrorAction SilentlyContinue
Start-Sleep -Milliseconds 500

Write-Host "=== 2. Backing up SQLite database files ===" -ForegroundColor Cyan
$DbFiles = Get-ChildItem -Path $ProjectDir -Include "*.db", "*.sqlite", "*.sqlite3", "*.db-wal", "*.db-shm", "*.sqlite-wal", "*.sqlite-shm" -Recurse -ErrorAction SilentlyContinue |
    Where-Object { $_.FullName -notlike "$BackupDir*" }

if ($DbFiles) {
    New-Item -ItemType Directory -Force -Path $BackupDir | Out-Null
    foreach ($db in $DbFiles) {
        Copy-Item -Path $db.FullName -Destination (Join-Path $BackupDir $db.Name) -Force
    }
    Write-Host "Backed up SQLite database files to: $BackupDir" -ForegroundColor Yellow
} else {
    Write-Host "No SQLite database files found to back up." -ForegroundColor DarkYellow
}

Write-Host "=== 3. Locating msms-desktop.jar ===" -ForegroundColor Cyan
$JarCandidates = @(
    (Join-Path $ProjectDir "target\exe-build\jpackage-in\msms-desktop.jar"),
    (Join-Path $ProjectDir "target\dist\MSMS\app\msms-desktop.jar")
)

$JarPath = $null
foreach ($cand in $JarCandidates) {
    if (Test-Path $cand) {
        $JarPath = $cand
        break
    }
}

if (-not $JarPath) {
    $FoundJar = Get-ChildItem -Path (Join-Path $ProjectDir "target") -Filter "msms-desktop.jar" -Recurse -ErrorAction SilentlyContinue |
        Sort-Object LastWriteTime -Descending |
        Select-Object -First 1
    if ($FoundJar) {
        $JarPath = $FoundJar.FullName
    }
}

if (-not $JarPath) {
    throw "لم يتم العثور على msms-desktop.jar. قم ببنائه أولاً."
}
Write-Host "Using JAR: $JarPath" -ForegroundColor Green

Write-Host "=== 4. Locating JDK 25 jpackage ===" -ForegroundColor Cyan
$JPackageCandidates = @(
    "C:\Users\sh\AppData\Local\Programs\Eclipse Adoptium\jdk-25.0.2.10-hotspot\bin\jpackage.exe",
    "C:\Program Files\Eclipse Adoptium\jdk-25.0.2.10-hotspot\bin\jpackage.exe"
)

$JPackage = $JPackageCandidates | Where-Object { Test-Path $_ } | Select-Object -First 1
if (-not $JPackage) {
    $AnyJ25 = Get-ChildItem "C:\Users\sh\AppData\Local\Programs\Eclipse Adoptium", "C:\Program Files\Eclipse Adoptium" -Filter "jpackage.exe" -Recurse -ErrorAction SilentlyContinue |
        Where-Object { $_.FullName -match "25" } |
        Select-Object -First 1
    if ($AnyJ25) {
        $JPackage = $AnyJ25.FullName
    }
}

if (-not $JPackage) {
    throw "لم يتم العثور على jpackage الخاص بـ JDK 25."
}
Write-Host "Using jpackage: $JPackage" -ForegroundColor Green

Write-Host "=== 5. Preparing input directory, dependencies & icon ===" -ForegroundColor Cyan
$WorkIn = Join-Path $ProjectDir "target\exe-build\jpackage-in"
if (Test-Path $WorkIn) {
    Remove-Item -Recurse -Force $WorkIn
}
New-Item -ItemType Directory -Force -Path $WorkIn, $OutExe | Out-Null

$TargetJarInWork = Join-Path $WorkIn "msms-desktop.jar"
Copy-Item -Path $JarPath -Destination $TargetJarInWork -Force

# نسخ مكتبات المشروع من .m2 (مثل JavaFX و SQLite) إلى مجلد الإدخال ليضمّنها jpackage في app
$M2Repo = Join-Path $env:USERPROFILE ".m2\repository"
if (Test-Path $M2Repo) {
    Get-ChildItem -Path $M2Repo -Filter "*.jar" -Recurse -ErrorAction SilentlyContinue |
        Where-Object { $_.Name -notmatch "-sources\.jar$|-javadoc\.jar$" } |
        ForEach-Object {
            $DestLib = Join-Path $WorkIn $_.Name
            if (-not (Test-Path $DestLib)) {
                Copy-Item -Path $_.FullName -Destination $DestLib -Force
            }
        }
}

$IconPath = Join-Path $ProjectDir "src\main\resources\images\msms-icon.ico"
if (-not (Test-Path $IconPath)) {
    throw "لم يتم العثور على ملف الأيقونة: $IconPath"
}

if (Test-Path $AppDir) {
    Remove-Item -Recurse -Force $AppDir
}

# اكتشاف حزمة Launcher تلقائياً
$LauncherFile = Get-ChildItem -Path (Join-Path $ProjectDir "src\main\java") -Filter "Launcher.java" -Recurse | Select-Object -First 1
$MainClass = "Launcher"
if ($LauncherFile) {
    $PkgMatch = Get-Content $LauncherFile.FullName | Where-Object { $_ -match '^\s*package\s+([^;]+);' } | Select-Object -First 1
    if ($PkgMatch -match '^\s*package\s+([^;]+);') {
        $MainClass = "$($Matches[1].Trim()).Launcher"
    }
}
Write-Host "Main-Class: $MainClass" -ForegroundColor Yellow

Write-Host "=== 6. Packaging MSMS.exe with jpackage (GUI only, no console) ===" -ForegroundColor Cyan
$JPackageArgs = @(
    "--type", "app-image",
    "--input", $WorkIn,
    "--dest", $OutExe,
    "--name", "MSMS",
    "--main-jar", "msms-desktop.jar",
    "--main-class", $MainClass,
    "--icon", $IconPath,
    "--win-console"
)

# ملاحظة: احذف --win-console بعد التأكد من عدم ظهور Failed to launch JVM، أو أبقِه عند تشخيص أخطاء بدء التشغيل
$JPackageArgs = $JPackageArgs[0..($JPackageArgs.Length - 2)]

& $JPackage @JPackageArgs
if ($LASTEXITCODE -ne 0) {
    throw "فشل إنشاء حزمة MSMS عبر jpackage."
}

if ($RefreshExplorer) {
    Write-Host "=== 7. Refreshing Windows icon cache ===" -ForegroundColor Cyan
    $ExplorerCacheDir = Join-Path $env:LOCALAPPDATA "Microsoft\Windows\Explorer"
    if (Test-Path $ExplorerCacheDir) {
        Get-Process -Name "explorer" -ErrorAction SilentlyContinue | Stop-Process -Force -ErrorAction SilentlyContinue
        Start-Sleep -Seconds 1
        Get-ChildItem -Path $ExplorerCacheDir -Filter "iconcache*" -ErrorAction SilentlyContinue |
            Remove-Item -Force -ErrorAction SilentlyContinue
        Start-Process "explorer.exe"
    }
}

Write-Host "Done! Updated MSMS ready at: $AppDir\MSMS.exe" -ForegroundColor Green