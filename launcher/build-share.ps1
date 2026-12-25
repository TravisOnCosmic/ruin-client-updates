param(
    [string]$MinecraftAssets = (Join-Path $env:APPDATA '.minecraft\assets')
)

$ErrorActionPreference = 'Stop'
$root = Split-Path -Parent $PSScriptRoot
$appImage = Join-Path $root 'dist\app-image\CosmicRuinLauncher'
$app = Join-Path $appImage 'app'
$sourceIndex = Join-Path $MinecraftAssets 'indexes\1.8.json'
$destinationAssets = Join-Path $app 'assets'
$destinationIndex = Join-Path $destinationAssets 'indexes\1.8.json'
$clientJar = Join-Path $root 'dist\bundle\RuinClient.jar'
$launcherJar = Join-Path $root 'dist\bundle\RuinLauncher.jar'
$zip = Join-Path $root 'dist\CosmicRuinLauncher-share.zip'
$temporaryZip = Join-Path $root 'dist\app-image\CosmicRuinLauncher-share-new.zip'

if (-not (Test-Path -LiteralPath $sourceIndex -PathType Leaf)) {
    throw "Minecraft 1.8 asset index not found: $sourceIndex"
}
foreach ($file in @($clientJar, $launcherJar)) {
    if (-not (Test-Path -LiteralPath $file -PathType Leaf)) { throw "Missing build file: $file" }
}
& (Join-Path $PSScriptRoot 'stamp-presence.ps1') -JarPath $clientJar

$index = Get-Content -LiteralPath $sourceIndex -Raw | ConvertFrom-Json
$objects = @($index.objects.PSObject.Properties | ForEach-Object { $_.Value.hash } | Sort-Object -Unique)
foreach ($hash in $objects) {
    if ($hash -notmatch '^[0-9a-f]{40}$') { throw "Invalid asset hash: $hash" }
    $relative = Join-Path $hash.Substring(0, 2) $hash
    $source = Join-Path (Join-Path $MinecraftAssets 'objects') $relative
    if (-not (Test-Path -LiteralPath $source -PathType Leaf)) { throw "Missing asset: $source" }
}

Copy-Item -LiteralPath $clientJar -Destination (Join-Path $app 'RuinClient.jar') -Force
Copy-Item -LiteralPath $launcherJar -Destination (Join-Path $app 'RuinLauncher.jar') -Force
$presenceConfig = Join-Path $app 'Ruin\presence.properties'
if ($env:RUIN_PRESENCE_API_ORIGIN -and $env:RUIN_PRESENCE_ENROLLMENT_KEY) {
    $origin = $env:RUIN_PRESENCE_API_ORIGIN.TrimEnd('/')
    if ($origin -notmatch '^https://[^/]+$') { throw 'RUIN_PRESENCE_API_ORIGIN must be an HTTPS origin.' }
    if ($env:RUIN_PRESENCE_ENROLLMENT_KEY -notmatch '^[A-Za-z0-9_-]{32,128}$') {
        throw 'RUIN_PRESENCE_ENROLLMENT_KEY must be a 32–128 character URL-safe token.'
    }
    New-Item -ItemType Directory -Path (Split-Path -Parent $presenceConfig) -Force | Out-Null
    $configText = "endpoint=$origin`nenrollmentKey=$env:RUIN_PRESENCE_ENROLLMENT_KEY`ncredential=`n"
    [System.IO.File]::WriteAllText($presenceConfig, $configText, [System.Text.UTF8Encoding]::new($false))
} elseif (Test-Path -LiteralPath $presenceConfig -PathType Leaf) {
    # Do not accidentally reuse credentials from an earlier share build.
    Remove-Item -LiteralPath $presenceConfig -Force
}
New-Item -ItemType Directory -Path (Split-Path -Parent $destinationIndex) -Force | Out-Null
Copy-Item -LiteralPath $sourceIndex -Destination $destinationIndex -Force
foreach ($hash in $objects) {
    $relative = Join-Path $hash.Substring(0, 2) $hash
    $source = Join-Path (Join-Path $MinecraftAssets 'objects') $relative
    $destination = Join-Path (Join-Path $destinationAssets 'objects') $relative
    New-Item -ItemType Directory -Path (Split-Path -Parent $destination) -Force | Out-Null
    Copy-Item -LiteralPath $source -Destination $destination -Force
}

Push-Location (Join-Path $root 'dist\app-image')
try {
    if (Test-Path -LiteralPath $temporaryZip) { Remove-Item -LiteralPath $temporaryZip -Force }
    & tar -a -cf $temporaryZip 'CosmicRuinLauncher'
    if ($LASTEXITCODE -ne 0) { throw 'Share ZIP creation failed' }
    Move-Item -LiteralPath $temporaryZip -Destination $zip -Force
} finally {
    Pop-Location
}
Write-Output "Bundled $($objects.Count) Minecraft 1.8 asset objects in $zip"
