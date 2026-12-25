param([switch]$LocalOnly)

$ErrorActionPreference = 'Stop'
$project = Split-Path -Parent $PSScriptRoot
$repo = Join-Path $project 'dist/release-repo'
$client = Join-Path $project 'dist/bundle/RuinClient.jar'
$git = 'C:\Program Files\Git\cmd\git.exe'

if (-not (Test-Path -LiteralPath (Join-Path $repo '.git'))) {
    throw "Release repository is missing: $repo"
}
if (-not (Test-Path -LiteralPath $client)) {
    throw "Build the client JAR first: $client"
}
if (-not (Test-Path -LiteralPath $git)) { $git = 'git.exe' }

& (Join-Path $PSScriptRoot 'stamp-presence.ps1') -JarPath $client

$hash = (Get-FileHash -LiteralPath $client -Algorithm SHA256).Hash.ToLowerInvariant()
$manifest = Join-Path $repo 'release.properties'
if (Test-Path -LiteralPath $manifest) {
    $trackedManifest = & $git -C $repo ls-files -- release.properties
    $oldHash = Get-Content -LiteralPath $manifest |
        Where-Object { $_ -like 'sha256=*' } |
        Select-Object -First 1
    $pending = & $git -C $repo status --porcelain
    if ($oldHash -eq "sha256=$hash" -and $trackedManifest -and -not $pending) {
        if (-not $LocalOnly) {
            $remote = & $git -C $repo remote get-url origin 2>$null
            if ($LASTEXITCODE -eq 0 -and $remote) {
                & $git -C $repo push origin main
                if ($LASTEXITCODE -ne 0) { throw 'git push failed; local release commit was kept' }
            }
        }
        Write-Host "Client JAR is unchanged ($hash)."
        exit 0
    }
}

$version = (Get-Date).ToUniversalTime().ToString('yyyyMMddHHmmss')
Copy-Item -LiteralPath $client -Destination (Join-Path $repo 'RuinClient.jar') -Force
$properties = "version=$version`nsha256=$hash`njar=RuinClient.jar`n"
[IO.File]::WriteAllText($manifest, $properties, [Text.Encoding]::ASCII)

& $git -C $repo add -- RuinClient.jar release.properties README.md
if ($LASTEXITCODE -ne 0) { throw 'git add failed' }
& $git -C $repo commit -m "Release $version"
if ($LASTEXITCODE -ne 0) { throw 'git commit failed' }

if (-not $LocalOnly) {
    $remote = & $git -C $repo remote get-url origin 2>$null
    if ($LASTEXITCODE -eq 0 -and $remote) {
        & $git -C $repo push origin main
        if ($LASTEXITCODE -ne 0) { throw 'git push failed; local release commit was kept' }
    } else {
        Write-Host 'No GitHub remote is configured yet; release committed locally.'
    }
}
Write-Host "Published client version $version ($hash)."
