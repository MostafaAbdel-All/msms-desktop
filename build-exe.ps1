$ErrorActionPreference = "Stop"

$jdkBin   = "C:\Users\sh\AppData\Local\Programs\Eclipse Adoptium\jdk-25.0.2.10-hotspot\bin"
$javac    = Join-Path $jdkBin "javac.exe"
$jar      = Join-Path $jdkBin "jar.exe"
$jpackage = Join-Path $jdkBin "jpackage.exe"
$m2       = "$env:USERPROFILE\.m2\repository"

$fxBase     = "$m2\org\openjfx\javafx-base\21.0.2\javafx-base-21.0.2-win.jar"
$fxControls = "$m2\org\openjfx\javafx-controls\21.0.2\javafx-controls-21.0.2-win.jar"
$fxFxml     = "$m2\org\openjfx\javafx-fxml\21.0.2\javafx-fxml-21.0.2-win.jar"
$fxGraphics = "$m2\org\openjfx\javafx-graphics\21.0.2\javafx-graphics-21.0.2-win.jar"
$sqliteJar  = "$m2\org\xerial\sqlite-jdbc\3.45.1.0\sqlite-jdbc-3.45.1.0.jar"
$slf4jJars  = Get-ChildItem -Path $m2 -Recurse -Filter "*slf4j*.jar" -ErrorAction SilentlyContinue | Select-Object -ExpandProperty FullName

$allLibs = @($fxBase, $fxControls, $fxFxml, $fxGraphics, $sqliteJar) + $slf4jJars
$cp      = $allLibs -join ";"

$buildRoot  = "target\exe-build"
$classesDir = "$buildRoot\classes"
$extractDir = "$buildRoot\libs-extracted"
$jpackageIn = "$buildRoot\jpackage-in"
$distDir    = "target\dist"

Stop-Process -Name "MSMS" -Force -ErrorAction SilentlyContinue
Remove-Item -Recurse -Force $buildRoot, $distDir -ErrorAction SilentlyContinue
New-Item -ItemType Directory -Path $classesDir, $extractDir, $jpackageIn, $distDir -Force | Out-Null

$javaFiles = Get-ChildItem -Path "src\main\java" -Recurse -Filter "*.java" |
  ForEach-Object { '"' + ($_.FullName.Replace("\", "/")) + '"' }

$sourcesList = [System.IO.Path]::GetFullPath("$buildRoot\sources.txt")
[System.IO.File]::WriteAllLines($sourcesList, $javaFiles, [System.Text.UTF8Encoding]::new($false))

& $javac --release 25 -encoding UTF-8 -cp $cp -d ($classesDir.Replace("\", "/")) "@$sourcesList"
if ($LASTEXITCODE -ne 0) {
    throw "javac failed with exit code $LASTEXITCODE"
}

if (Test-Path "src\main\resources") {
    Copy-Item -Path "src\main\resources\*" -Destination $classesDir -Recurse -Force
}

foreach ($lib in $allLibs) {
    Push-Location $extractDir
    & $jar xf $lib
    if ($LASTEXITCODE -ne 0) {
        Pop-Location
        throw "jar xf failed for $lib"
    }
    Pop-Location
}

Get-ChildItem -Path "$extractDir\META-INF" -Filter "*.SF" -ErrorAction SilentlyContinue | Remove-Item -Force
Get-ChildItem -Path "$extractDir\META-INF" -Filter "*.DSA" -ErrorAction SilentlyContinue | Remove-Item -Force
Get-ChildItem -Path "$extractDir\META-INF" -Filter "*.RSA" -ErrorAction SilentlyContinue | Remove-Item -Force

Copy-Item -Path "$classesDir\*" -Destination $extractDir -Recurse -Force

$fatJar = "$jpackageIn\msms-desktop.jar"
& $jar cfe $fatJar com.msms.app.Launcher -C $extractDir .
if ($LASTEXITCODE -ne 0 -or !(Test-Path $fatJar)) {
    throw "Failed to build $fatJar"
}

$iconPath = "src\main\resources\images\msms-icon.ico"
$jpackageArgs = @(
    "--type", "app-image",
    "--name", "MSMS",
    "--app-version", "2.4.0",
    "--vendor", "MSMS",
    "--input", $jpackageIn,
    "--main-jar", "msms-desktop.jar",
    "--main-class", "com.msms.app.Launcher",
    "--dest", $distDir
)

if (Test-Path $iconPath) {
    $jpackageArgs += @("--icon", $iconPath)
}

& $jpackage @jpackageArgs
if ($LASTEXITCODE -ne 0 -or !(Test-Path "$distDir\MSMS\MSMS.exe")) {
    throw "jpackage failed to create MSMS.exe"
}

if (Test-Path "database") {
    Copy-Item -Path "database" -Destination "$distDir\MSMS\database" -Recurse -Force
}

Write-Host "DONE: $distDir\MSMS\MSMS.exe"
