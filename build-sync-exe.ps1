Set-StrictMode -Version Latest
$ErrorActionPreference = "Stop"

$ProjectRoot = Get-Location
$SrcJava = Join-Path $ProjectRoot "src\main\java"
$SrcRes = Join-Path $ProjectRoot "src\main\resources"
$TargetJar = Join-Path $ProjectRoot "target\exe-build\jpackage-in\msms-desktop.jar"
$BuildDir = Join-Path $ProjectRoot "target\sync-build"
$ClassesDir = Join-Path $BuildDir "classes"
$SourceList = Join-Path $BuildDir "sources.txt"

$JdkCandidates = @(
    "C:\Users\sh\AppData\Local\Programs\Eclipse Adoptium\jdk-25.0.2.10-hotspot\bin",
    "C:\Program Files\Eclipse Adoptium\jdk-25.0.2.10-hotspot\bin",
    "C:\Program Files\Java\jdk-25\bin"
)
$JdkBin = $JdkCandidates | Where-Object { Test-Path (Join-Path $_ "javac.exe") } | Select-Object -First 1
if (-not $JdkBin) {
    throw "javac.exe not found."
}

if (Test-Path $BuildDir) { Remove-Item -Recurse -Force $BuildDir }
New-Item -ItemType Directory -Force -Path $ClassesDir | Out-Null

$JavaFiles = Get-ChildItem -Path $SrcJava -Filter "*.java" -Recurse | Select-Object -ExpandProperty FullName
if (-not $JavaFiles) {
    throw "No .java files found in $SrcJava"
}

# ??????? / ??? \ ???? @argfile ??? ?? ???? javac ?????? ??????
$FormattedJavaFiles = $JavaFiles | ForEach-Object { '"' + ($_ -replace '\\', '/') + '"' }
$Utf8NoBom = New-Object System.Text.UTF8Encoding($false)
[System.IO.File]::WriteAllLines($SourceList, [string[]]$FormattedJavaFiles, $Utf8NoBom)

$CpItems = New-Object System.Collections.Generic.List[string]
$M2Repo = Join-Path $env:USERPROFILE ".m2\repository"
if (Test-Path $M2Repo) {
    Get-ChildItem -Path $M2Repo -Filter "*.jar" -Recurse -ErrorAction SilentlyContinue | ForEach-Object {
        $CpItems.Add($_.FullName)
    }
}
$DistAppJars = Join-Path $ProjectRoot "target\dist\MSMS\app"
if (Test-Path $DistAppJars) {
    Get-ChildItem -Path $DistAppJars -Filter "*.jar" -Recurse -ErrorAction SilentlyContinue | ForEach-Object {
        $CpItems.Add($_.FullName)
    }
}
$ClassPath = ($CpItems | Select-Object -Unique) -join ";"

Write-Host "=== 1. Compiling all Java sources ===" -ForegroundColor Cyan
$JavacArgs = @("-encoding", "UTF-8", "-Xmaxerrs", "30", "-d", $ClassesDir)
if ($ClassPath) {
    $JavacArgs += @("-cp", $ClassPath)
}
$JavacArgs += "@$SourceList"

& "$JdkBin\javac.exe" @JavacArgs
if ($LASTEXITCODE -ne 0) {
    throw "javac failed. Check errors above."
}

Write-Host "=== 2. Copying resources ===" -ForegroundColor Cyan
if (Test-Path $SrcRes) {
    Copy-Item -Path (Join-Path $SrcRes "*") -Destination $ClassesDir -Recurse -Force
}

Write-Host "=== 3. Detecting Launcher main class ===" -ForegroundColor Cyan
$LauncherFile = Get-ChildItem -Path $SrcJava -Filter "Launcher.java" -Recurse | Select-Object -First 1
if (-not $LauncherFile) {
    throw "Launcher.java not found."
}
$PkgLine = Get-Content $LauncherFile.FullName | Where-Object { $_ -match '^\s*package\s+([^;]+);' } | Select-Object -First 1
if ($PkgLine -match '^\s*package\s+([^;]+);') {
    $MainClass = "$($Matches[1].Trim()).Launcher"
} else {
    $MainClass = "Launcher"
}
Write-Host "Main-Class: $MainClass" -ForegroundColor Yellow

Write-Host "=== 4. Building msms-desktop.jar ===" -ForegroundColor Cyan
New-Item -ItemType Directory -Force -Path (Split-Path $TargetJar) | Out-Null
$TempJar = Join-Path $BuildDir "msms-desktop.jar"
& "$JdkBin\jar.exe" cfe $TempJar $MainClass -C $ClassesDir .
if ($LASTEXITCODE -ne 0) {
    throw "jar creation failed."
}
Copy-Item -Path $TempJar -Destination $TargetJar -Force

Write-Host "=== 5. Packaging MSMS.exe ===" -ForegroundColor Cyan
& (Join-Path $ProjectRoot "package-exe.ps1")

Write-Host "Done! MSMS.exe is now synced with Launcher.java." -ForegroundColor Green
