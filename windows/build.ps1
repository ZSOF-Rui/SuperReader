param([switch]$Dev)
$ErrorActionPreference = 'Stop'

$WindowsDir = $PSScriptRoot
$Root = Split-Path -Parent $WindowsDir
$Jdk = if ($env:JAVA_HOME) { $env:JAVA_HOME } else { Join-Path $Root '.tools\jdk17' }
$Javac = Join-Path $Jdk 'bin\javac.exe'
$Jar = Join-Path $Jdk 'bin\jar.exe'
$Java = Join-Path $Jdk 'bin\java.exe'
$Jpackage = Join-Path $Jdk 'bin\jpackage.exe'
$BuildDir = Join-Path $WindowsDir 'build'
$Classes = Join-Path $BuildDir 'classes'
$Stage = Join-Path $BuildDir 'stage'
$AppImageRoot = Join-Path $BuildDir 'app-image'
$Dist = Join-Path $Root 'dist\windows'
$Version = if ($Dev) { '1.1.0-dev1' } else { '1.1.0-preview2' }
$BuildVersion = '1.1.0'
$JarName = if ($Dev) { 'SuperReaderWindowsDev.jar' } else { 'SuperReaderWindows.jar' }
$AppName = if ($Dev) { 'SuperReaderWindowsDev' } else { 'SuperReaderWindows' }

if (!(Test-Path $Javac)) { throw "JDK 17 not found: $Javac. Set JAVA_HOME or keep .tools\jdk17." }
if (!(Test-Path $Jpackage)) { throw "jpackage not found: $Jpackage" }

Write-Host "== Clean =="
if (Test-Path $BuildDir) { Remove-Item -Recurse -Force $BuildDir }
New-Item -ItemType Directory -Force -Path $Classes, $Stage, $AppImageRoot, $Dist | Out-Null

Write-Host "== Compile =="
$sources = Get-ChildItem -Path (Join-Path $WindowsDir 'src\main\java') -Recurse -Filter '*.java' | ForEach-Object { $_.FullName }
$sourceList = Join-Path $BuildDir 'sources.txt'
Set-Content -Path $sourceList -Value $sources -Encoding ASCII
& $Javac -encoding UTF-8 -d $Classes "@$sourceList"
if ($LASTEXITCODE -ne 0) { throw "javac failed" }

$manifest = Join-Path $BuildDir 'MANIFEST.MF'
@(
  'Manifest-Version: 1.0',
  'Main-Class: com.superreader.windows.SuperReaderWindows',
  'Implementation-Title: SuperReader Windows',
  "Implementation-Version: $Version"
) | Set-Content -Path $manifest -Encoding ASCII
$jarPath = Join-Path $Stage $JarName
& $Jar cfm $jarPath $manifest -C $Classes .
if ($LASTEXITCODE -ne 0) { throw "jar failed" }

Write-Host "== Self test =="
& $Java '-Dfile.encoding=UTF-8' -cp $Classes com.superreader.windows.SuperReaderWindows --selftest
if ($LASTEXITCODE -ne 0) { throw "selftest failed" }

Write-Host "== Package app image =="
$appOutput = Join-Path $AppImageRoot $AppName
if (Test-Path $appOutput) { Remove-Item -Recurse -Force $appOutput }
$cliLauncher = Join-Path $BuildDir 'cli-launcher.properties'
$launcherOptions = 'java-options=-Dfile.encoding=UTF-8'
if ($Dev) { $launcherOptions += ' -Dsuperreader.dev=true' }
@(
  'main-class=com.superreader.windows.SuperReaderWindows',
  'win-console=true',
  $launcherOptions
) | Set-Content -Path $cliLauncher -Encoding ASCII
$jpackageArgs = @(
  '--type', 'app-image',
  '--name', $AppName,
  '--app-version', $BuildVersion,
  '--vendor', 'SuperReader',
  '--description', 'Read-only card reader',
  '--input', $Stage,
  '--main-jar', $JarName,
  '--main-class', 'com.superreader.windows.SuperReaderWindows',
  '--dest', $AppImageRoot,
  '--icon', (Join-Path $WindowsDir 'assets\SuperReader.ico'),
  '--add-modules', 'java.base,java.desktop,java.smartcardio',
  '--java-options', '-Dfile.encoding=UTF-8',
  '--add-launcher', "SuperReaderWindowsCLI=$cliLauncher"
)
if ($Dev) { $jpackageArgs += @('--java-options', '-Dsuperreader.dev=true') }
& $Jpackage @jpackageArgs
if ($LASTEXITCODE -ne 0) { throw "jpackage failed" }

$console = @'
@echo off
"%~dp0SuperReaderWindowsCLI.exe" %*
'@
Set-Content -Path (Join-Path $appOutput 'SuperReaderWindows-console.bat') -Value $console -Encoding ASCII
Copy-Item (Join-Path $WindowsDir 'README.md') (Join-Path $appOutput 'README.md') -Force

Write-Host "== Archive =="
$zipPath = Join-Path $Dist "SuperReader-Windows-$Version.zip"
if (Test-Path $zipPath) { Remove-Item -Force $zipPath }
Compress-Archive -Path (Join-Path $appOutput '*') -DestinationPath $zipPath -CompressionLevel Optimal
Copy-Item $jarPath (Join-Path $Dist "SuperReader-Windows-$Version.jar") -Force

$zipHash = (Get-FileHash $zipPath -Algorithm SHA256).Hash.ToLowerInvariant()
$jarHash = (Get-FileHash (Join-Path $Dist "SuperReader-Windows-$Version.jar") -Algorithm SHA256).Hash.ToLowerInvariant()
$size = (Get-Item $zipPath).Length
Write-Host ""
Write-Host ("Build OK - " + $(if ($Dev) { "dev" } else { "preview" }))
Write-Host "  app-image: $appOutput"
Write-Host "  zip      : $zipPath"
Write-Host "  zip size : $size bytes"
Write-Host "  zip sha  : $zipHash"
Write-Host "  jar sha  : $jarHash"
