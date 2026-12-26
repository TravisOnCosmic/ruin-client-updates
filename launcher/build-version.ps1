param(
    [string]$VersionId = 'Ruin-1.8.9'
)

$ErrorActionPreference = 'Stop'
if ($VersionId -notmatch '^[A-Za-z0-9._-]+$') { throw 'Invalid version ID.' }
$project = Split-Path -Parent $PSScriptRoot
$workspace = Split-Path (Split-Path $project -Parent) -Parent
$vanillaJson = Join-Path $workspace 'jars/versions/1.8.9/1.8.9.json'
$clientJar = Join-Path $project 'dist/bundle/RuinClient.jar'
$buildRoot = Join-Path $project 'dist/version-package'
$folder = Join-Path $buildRoot $VersionId
$zip = Join-Path $project "dist/$VersionId-versions.zip"

foreach ($file in @($vanillaJson, $clientJar)) {
    if (-not (Test-Path -LiteralPath $file -PathType Leaf)) { throw "Missing build input: $file" }
}

$version = Get-Content -LiteralPath $vanillaJson -Raw | ConvertFrom-Json
$version.id = $VersionId
$version.mainClass = 'Start'
$version.type = 'release'
$version.javaVersion.component = 'java-runtime-gamma'
$version.javaVersion.majorVersion = 17
$version.PSObject.Properties.Remove('downloads')

New-Item -ItemType Directory -Path $folder -Force | Out-Null
Copy-Item -LiteralPath $clientJar -Destination (Join-Path $folder "$VersionId.jar") -Force
$json = $version | ConvertTo-Json -Depth 100
[IO.File]::WriteAllText((Join-Path $folder "$VersionId.json"), $json + "`n", [Text.UTF8Encoding]::new($false))

$readme = @'
Copy the Ruin-1.8.9 folder into the Minecraft Launcher's versions folder.
On macOS: ~/Library/Application Support/minecraft/versions/
On Windows: %APPDATA%\.minecraft\versions\
Restart the official Minecraft Launcher, then create an Installation using
the Ruin-1.8.9 version. Sign in through the official launcher.
The launcher downloads Minecraft assets, libraries and native files for the OS.
This build needs Java 17. If the launcher uses Java 8, choose Java 17 under
Installation > More Options > Java Executable.
Apple Silicon may need an Intel Java 17 runtime and Rosetta for Minecraft 1.8.9.
This version-folder build does not automatically update its JAR. Replace the
folder with a newer version ZIP when one is released.
'@
[IO.File]::WriteAllText((Join-Path $folder 'INSTALL.txt'), ($readme -replace "`r`n", "`n") + "`n", [Text.UTF8Encoding]::new($false))

if (Test-Path -LiteralPath $zip -PathType Leaf) { Remove-Item -LiteralPath $zip -Force }
Compress-Archive -LiteralPath $folder -DestinationPath $zip -CompressionLevel Optimal
Write-Output "Built $zip"
