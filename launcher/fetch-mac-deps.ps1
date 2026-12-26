param()

$ErrorActionPreference = 'Stop'
$ProgressPreference = 'SilentlyContinue'
$root = Split-Path -Parent $PSScriptRoot
$destination = Join-Path $root 'dist/mac-downloads'
New-Item -ItemType Directory -Path $destination -Force | Out-Null

$files = @(
    @('temurin17-mac-x64.tar.gz', 'https://github.com/adoptium/temurin17-binaries/releases/download/jdk-17.0.21.1%2B2/OpenJDK17U-jre_x64_mac_hotspot_17.0.21.1_2.tar.gz', 'SHA256', '5b92ba9954ca63470e896cb50acd17c94dc95d03208803617d04dc53ea2c845b'),
    @('lwjgl-platform-2.9.4-nightly-20150209-natives-osx.jar', 'https://libraries.minecraft.net/org/lwjgl/lwjgl/lwjgl-platform/2.9.4-nightly-20150209/lwjgl-platform-2.9.4-nightly-20150209-natives-osx.jar', 'SHA1', 'bcab850f8f487c3f4c4dbabde778bb82bd1a40ed'),
    @('jinput-platform-2.0.5-natives-osx.jar', 'https://libraries.minecraft.net/net/java/jinput/jinput-platform/2.0.5/jinput-platform-2.0.5-natives-osx.jar', 'SHA1', '53f9c919f34d2ca9de8c51fc4e1e8282029a9232'),
    @('twitch-platform-6.5-natives-osx.jar', 'https://libraries.minecraft.net/tv/twitch/twitch-platform/6.5/twitch-platform-6.5-natives-osx.jar', 'SHA1', '5f9d1ee26257b3a33f0ca06fed335ef462af659f')
)

foreach ($entry in $files) {
    $path = Join-Path $destination $entry[0]
    if (-not (Test-Path -LiteralPath $path -PathType Leaf) -or
            (Get-FileHash -LiteralPath $path -Algorithm $entry[2]).Hash.ToLowerInvariant() -ne $entry[3]) {
        Invoke-WebRequest -Uri $entry[1] -OutFile $path -TimeoutSec 180
    }
    $actual = (Get-FileHash -LiteralPath $path -Algorithm $entry[2]).Hash.ToLowerInvariant()
    if ($actual -ne $entry[3]) { throw "Checksum mismatch: $($entry[0])" }
    Write-Output "Verified $($entry[0])"
}
