Set-StrictMode -Version Latest
$ErrorActionPreference = "Stop"

$ProjectDir = $PSScriptRoot
if ([string]::IsNullOrWhiteSpace($ProjectDir)) {
    $ProjectDir = Get-Location
}
Set-Location $ProjectDir

$BackupDir = Join-Path $ProjectDir "db_backup"
$DbFiles = Get-ChildItem -Path $ProjectDir -Include "*.db", "*.sqlite", "*.sqlite3" -Recurse -ErrorAction SilentlyContinue |
    Where-Object { $_.FullName -notlike "$BackupDir*" }

if ($DbFiles) {
    New-Item -ItemType Directory -Force -Path $BackupDir | Out-Null
    foreach ($db in $DbFiles) {
        Copy-Item -Path $db.FullName -Destination (Join-Path $BackupDir $db.Name) -Force
    }
    Write-Host "Backed up SQLite database files to: $BackupDir" -ForegroundColor Yellow
}

$MvnCmd = $null
if (Test-Path (Join-Path $ProjectDir "mvnw.cmd")) {
    $MvnCmd = (Join-Path $ProjectDir "mvnw.cmd")
} elseif (Get-Command "mvn" -ErrorAction SilentlyContinue) {
    $MvnCmd = "mvn"
} else {
    $SearchRoots = @("C:\", "D:\")
    foreach ($root in $SearchRoots) {
        if (Test-Path $root) {
            $found = Get-ChildItem -Path $root -Filter "mvn.cmd" -Recurse -ErrorAction SilentlyContinue | Select-Object -First 1
            if ($found) {
                $MvnCmd = $found.FullName
                break
            }
        }
    }
}

if ($MvnCmd) {
    Write-Host "Using Maven: $MvnCmd" -ForegroundColor Green
    & $MvnCmd clean package
    if ($LASTEXITCODE -ne 0) {
        throw "فشل بناء المشروع عبر Maven."
    }
} else {
    Write-Warning "لم يتم العثور على mvn.cmd تلقائياً؛ سيتم استخدام ملفات target الحالية إن وُجدت."
}

$TargetDir = Join-Path $ProjectDir "target"
$FatJar = Get-ChildItem -Path $TargetDir -Filter "*.jar" -ErrorAction SilentlyContinue |
    Where-Object { $_.Name -notlike "original-*" } |
    Sort-Object LastWriteTime -Descending |
    Select-Object -First 1

if (-not $FatJar) {
    throw "لم يتم العثور على ملف JAR في مجلد target. شغّل Build/Package من VS Code أولاً."
}

Write-Host "Found JAR: $($FatJar.FullName)" -ForegroundColor Green

$JPackageCmd = Get-Command "jpackage" -ErrorAction SilentlyContinue
if ($JPackageCmd) {
    $WorkDir = Join-Path $ProjectDir "jpackage-work"
    $InputDir = Join-Path $WorkDir "input"
    $OutDir = Join-Path $ProjectDir "dist\msms-exe"

    if (Test-Path $WorkDir) { Remove-Item -Recurse -Force $WorkDir }
    if (Test-Path $OutDir) { Remove-Item -Recurse -Force $OutDir }

    New-Item -ItemType Directory -Force -Path $InputDir | Out-Null
    New-Item -ItemType Directory -Force -Path $OutDir | Out-Null

    Copy-Item -Path $FatJar.FullName -Destination $InputDir -Force

    Add-Type -AssemblyName System.IO.Compression.FileSystem
    $Zip = [System.IO.Compression.ZipFile]::OpenRead($FatJar.FullName)
    $MainClass = "com.msms.app.MainApp"
    try {
        $ManifestEntry = $Zip.GetEntry("META-INF/MANIFEST.MF")
        if ($ManifestEntry) {
            $Reader = New-Object System.IO.StreamReader($ManifestEntry.Open())
            $ManifestText = $Reader.ReadToEnd()
            $Reader.Close()
            if ($ManifestText -match "Main-Class:\s*([^\r\n]+)") {
                $MainClass = $matches[1].Trim()
            }
        }
    } finally {
        $Zip.Dispose()
    }

    & jpackage --type app-image --input $InputDir --dest $OutDir --name "MSMS" --main-jar $FatJar.Name --main-class $MainClass --win-console
    if ($LASTEXITCODE -eq 0) {
        Write-Host "EXE ready at: $OutDir\MSMS" -ForegroundColor Green
    }
} else {
    Write-Warning "أداة jpackage غير موجودة في PATH."
}
