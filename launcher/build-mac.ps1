param()

$ErrorActionPreference = 'Stop'
Add-Type -AssemblyName System.IO.Compression
Add-Type -AssemblyName System.IO.Compression.FileSystem

$root = Split-Path -Parent $PSScriptRoot
$downloads = Join-Path $root 'dist/mac-downloads'
$stage = Join-Path $root ('dist/mac-standalone/RuinMacLauncher-' + (Get-Date -Format 'yyyyMMddHHmmss'))
$app = Join-Path $stage 'app'
$natives = Join-Path $app 'natives'
$runtimeArchive = Join-Path $downloads 'temurin17-mac-x64.tar.gz'
$runtimeHash = '5b92ba9954ca63470e896cb50acd17c94dc95d03208803617d04dc53ea2c845b'
$nativeArchives = @(
    @('lwjgl-platform-2.9.4-nightly-20150209-natives-osx.jar', 'bcab850f8f487c3f4c4dbabde778bb82bd1a40ed'),
    @('jinput-platform-2.0.5-natives-osx.jar', '53f9c919f34d2ca9de8c51fc4e1e8282029a9232'),
    @('twitch-platform-6.5-natives-osx.jar', '5f9d1ee26257b3a33f0ca06fed335ef462af659f')
)

function Assert-Hash($file, $algorithm, $wanted) {
    if (-not (Test-Path -LiteralPath $file -PathType Leaf)) { throw "Missing file: $file" }
    $actual = (Get-FileHash -LiteralPath $file -Algorithm $algorithm).Hash.ToLowerInvariant()
    if ($actual -ne $wanted) { throw "Checksum mismatch: $file" }
}

Assert-Hash $runtimeArchive 'SHA256' $runtimeHash
foreach ($native in $nativeArchives) {
    Assert-Hash (Join-Path $downloads $native[0]) 'SHA1' $native[1]
}
foreach ($file in @('RuinClient.jar', 'RuinLauncher-Mac.jar', 'update-url.txt')) {
    if (-not (Test-Path -LiteralPath (Join-Path $root "dist/bundle/$file") -PathType Leaf)) {
        throw "Missing build file: $file"
    }
}

New-Item -ItemType Directory -Path $app, $natives, (Join-Path $stage 'runtime'),
    (Join-Path $stage 'Ruin Mac Launcher.app/Contents/MacOS') -Force | Out-Null

& tar -xf $runtimeArchive -C (Join-Path $stage 'runtime')
if ($LASTEXITCODE -ne 0) { throw 'Could not extract the bundled macOS runtime.' }
$java = Join-Path $stage 'runtime/jdk-17.0.21.1+2-jre/Contents/Home/bin/java'
if (-not (Test-Path -LiteralPath $java -PathType Leaf)) { throw 'Java executable is missing from the runtime.' }

Copy-Item -LiteralPath (Join-Path $root 'dist/bundle/RuinClient.jar') -Destination $app
Copy-Item -LiteralPath (Join-Path $root 'dist/bundle/RuinLauncher-Mac.jar') -Destination $app
Copy-Item -LiteralPath (Join-Path $root 'dist/bundle/update-url.txt') -Destination $app
Copy-Item -LiteralPath (Join-Path $root 'dist/app-image/CosmicRuinLauncher/app/assets') -Destination $app -Recurse

$libs = Join-Path $app 'libs'
New-Item -ItemType Directory -Path $libs -Force | Out-Null
Get-ChildItem -LiteralPath (Join-Path $root 'dist/bundle/libs') -File -Filter '*.jar' |
    Where-Object { $_.Name -notmatch 'natives-windows' } |
    Copy-Item -Destination $libs

foreach ($native in $nativeArchives) {
    $archive = [IO.Compression.ZipFile]::OpenRead((Join-Path $downloads $native[0]))
    try {
        foreach ($entry in $archive.Entries) {
            if ($entry.FullName -match '^[^/]+\.(dylib|jnilib)$') {
                $destination = Join-Path $natives $entry.Name
                [IO.Compression.ZipFileExtensions]::ExtractToFile($entry, $destination, $true)
            }
        }
    } finally {
        $archive.Dispose()
    }
}

$utf8 = [Text.UTF8Encoding]::new($false)
$launch = @'
#!/bin/sh
set -eu
HERE="$(CDPATH= cd -- "$(dirname -- "$0")" && pwd)"
ROOT="$(CDPATH= cd -- "$HERE/../../.." && pwd)"
exec "$ROOT/runtime/jdk-17.0.21.1+2-jre/Contents/Home/bin/java" -jar "$ROOT/app/RuinLauncher-Mac.jar"
'@
$launchPath = Join-Path $stage 'Ruin Mac Launcher.app/Contents/MacOS/launch'
[IO.File]::WriteAllText($launchPath, ($launch -replace "`r`n", "`n") + "`n", $utf8)
$plist = @'
<?xml version="1.0" encoding="UTF-8"?>
<!DOCTYPE plist PUBLIC "-//Apple//DTD PLIST 1.0//EN" "http://www.apple.com/DTDs/PropertyList-1.0.dtd">
<plist version="1.0"><dict>
<key>CFBundleName</key><string>Ruin Mac Launcher</string>
<key>CFBundleDisplayName</key><string>Ruin Mac Launcher</string>
<key>CFBundleIdentifier</key><string>com.ruin.client.macoslauncher</string>
<key>CFBundleExecutable</key><string>launch</string>
<key>CFBundlePackageType</key><string>APPL</string>
<key>CFBundleVersion</key><string>1</string>
<key>LSMinimumSystemVersion</key><string>10.13</string>
</dict></plist>
'@
[IO.File]::WriteAllText((Join-Path $stage 'Ruin Mac Launcher.app/Contents/Info.plist'),
    ($plist -replace "`r`n", "`n") + "`n", $utf8)
$readme = @'
Open Ruin Mac Launcher.app from this folder. Keep the app, runtime and app files together.
Java, Minecraft 1.8 assets, libraries and native files are included.
For online servers, use Accounts > Microsoft Login on the game's main menu.
The launcher checks for verified client updates on each launch.
On Apple Silicon, macOS may require Rosetta to run this Intel Java 17 package.
If macOS blocks this unsigned app, use Finder > Open from its context menu.
Game logs are in ~/Library/Application Support/minecraft/Ruin/launcher.log.
'@
[IO.File]::WriteAllText((Join-Path $stage 'README.txt'), ($readme -replace "`r`n", "`n") + "`n", $utf8)

$zipPath = Join-Path $root 'dist/RuinMacLauncher-standalone.zip'
$stream = [IO.File]::Open($zipPath, [IO.FileMode]::Create)
try {
    $zip = [IO.Compression.ZipArchive]::new($stream, [IO.Compression.ZipArchiveMode]::Create, $true)
    try {
        foreach ($file in Get-ChildItem -LiteralPath $stage -Recurse -File) {
            $relative = $file.FullName.Substring($stage.Length + 1).Replace('\', '/')
            $entry = [IO.Compression.ZipFileExtensions]::CreateEntryFromFile(
                $zip, $file.FullName, "RuinMacLauncher/$relative", [IO.Compression.CompressionLevel]::Optimal)
            $executable = $relative -eq 'Ruin Mac Launcher.app/Contents/MacOS/launch' -or
                $relative -match '^runtime/.*/Contents/Home/bin/[^/]+$'
            $mode = if ($executable) { 33261 } else { 33188 }
            $entry.ExternalAttributes = [BitConverter]::ToInt32(
                [BitConverter]::GetBytes([uint32]($mode * 65536)), 0)
        }
    } finally {
        $zip.Dispose()
    }
} finally {
    $stream.Dispose()
}

# ZipArchive on Windows writes Unix permission bits but marks its central directory as
# Windows. Mark each entry as Unix so macOS unpackers honor the executable bit.
$bytes = [IO.File]::ReadAllBytes($zipPath)
$end = $bytes.Length - 22
while ($end -ge 0 -and -not ($bytes[$end] -eq 0x50 -and $bytes[$end+1] -eq 0x4b -and
        $bytes[$end+2] -eq 0x05 -and $bytes[$end+3] -eq 0x06)) { $end-- }
if ($end -lt 0) { throw 'ZIP end-of-central-directory not found.' }
$count = [BitConverter]::ToUInt16($bytes, $end + 10)
$offset = [int][BitConverter]::ToUInt32($bytes, $end + 16)
for ($i = 0; $i -lt $count; $i++) {
    if (-not ($bytes[$offset] -eq 0x50 -and $bytes[$offset+1] -eq 0x4b -and
            $bytes[$offset+2] -eq 0x01 -and $bytes[$offset+3] -eq 0x02)) {
        throw "Invalid ZIP central-directory entry $i"
    }
    $bytes[$offset + 5] = 3
    $offset += 46 + [BitConverter]::ToUInt16($bytes, $offset + 28) +
        [BitConverter]::ToUInt16($bytes, $offset + 30) +
        [BitConverter]::ToUInt16($bytes, $offset + 32)
}
[IO.File]::WriteAllBytes($zipPath, $bytes)
Write-Output "Built $zipPath with $count files."
