param()

$ErrorActionPreference = 'Stop'
Add-Type -AssemblyName System.IO.Compression
Add-Type -AssemblyName System.IO.Compression.FileSystem

$root = Split-Path -Parent $PSScriptRoot
$versionId = 'Ruin-1.8.9'
$source = Join-Path $root "dist/version-package/$versionId"
$runtime = Join-Path $root 'dist/mac-downloads/temurin17-mac-x64.tar.gz'
$stage = Join-Path $root ('dist/mac-version-stage/' + (Get-Date -Format 'yyyyMMddHHmmss'))
$folder = Join-Path $stage $versionId
$zipPath = Join-Path $root 'dist/Ruin-1.8.9-mac-versions.zip'
$runtimeHash = '5b92ba9954ca63470e896cb50acd17c94dc95d03208803617d04dc53ea2c845b'

foreach ($file in @((Join-Path $source "$versionId.jar"),
        (Join-Path $source "$versionId.json"), $runtime)) {
    if (-not (Test-Path -LiteralPath $file -PathType Leaf)) { throw "Missing build input: $file" }
}
if ((Get-FileHash -LiteralPath $runtime -Algorithm SHA256).Hash.ToLowerInvariant() -ne $runtimeHash) {
    throw 'Bundled macOS Java runtime failed its SHA-256 check.'
}

New-Item -ItemType Directory -Path $folder, (Join-Path $folder 'runtime') -Force | Out-Null
Copy-Item -LiteralPath (Join-Path $source "$versionId.jar"),
    (Join-Path $source "$versionId.json") -Destination $folder
& tar -xf $runtime -C (Join-Path $folder 'runtime')
if ($LASTEXITCODE -ne 0) { throw 'Could not extract the macOS Java runtime.' }
$java = Join-Path $folder 'runtime/jdk-17.0.21.1+2-jre/Contents/Home/bin/java'
if (-not (Test-Path -LiteralPath $java -PathType Leaf)) { throw 'Bundled Java executable is missing.' }

$readme = @'
MAC INSTALLATION

1. Copy this Ruin-1.8.9 folder into:
   ~/Library/Application Support/minecraft/versions/
   Replace the older Ruin-1.8.9 folder if present.
2. Restart the official Minecraft Launcher and edit your Ruin-1.8.9 Installation.
3. Open More Options. For Java Executable, choose the java file at:
   ~/Library/Application Support/minecraft/versions/Ruin-1.8.9/runtime/jdk-17.0.21.1+2-jre/Contents/Home/bin/java
   In the file picker, press Cmd+Shift+G and paste the path to open its folder.
4. Save, then launch Ruin-1.8.9. This is Intel Java 17 for Minecraft 1.8.9's
   Intel macOS native libraries. On Apple Silicon, Rosetta may be required.

The Minecraft Launcher handles Microsoft sign-in. This ZIP is self-contained
except for game assets and libraries, which the official launcher downloads.
'@
[IO.File]::WriteAllText((Join-Path $folder 'MAC-INSTALL.txt'),
    ($readme -replace "`r`n", "`n") + "`n", [Text.UTF8Encoding]::new($false))

$stream = [IO.File]::Open($zipPath, [IO.FileMode]::Create)
try {
    $zip = [IO.Compression.ZipArchive]::new($stream, [IO.Compression.ZipArchiveMode]::Create, $true)
    try {
        foreach ($file in Get-ChildItem -LiteralPath $stage -Recurse -File) {
            $relative = $file.FullName.Substring($stage.Length + 1).Replace('\', '/')
            $entry = [IO.Compression.ZipFileExtensions]::CreateEntryFromFile(
                $zip, $file.FullName, $relative, [IO.Compression.CompressionLevel]::Optimal)
            $executable = $relative -match '^Ruin-1\.8\.9/runtime/.*/Contents/Home/bin/[^/]+$'
            $mode = if ($executable) { 33261 } else { 33188 }
            $entry.ExternalAttributes = [BitConverter]::ToInt32(
                [BitConverter]::GetBytes([uint32]($mode * 65536)), 0)
        }
    } finally { $zip.Dispose() }
} finally { $stream.Dispose() }

# Mark ZIP central-directory entries as Unix so macOS preserves the executable bit.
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
