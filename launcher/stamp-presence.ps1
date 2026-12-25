param([Parameter(Mandatory = $true)][string]$JarPath)

$ErrorActionPreference = 'Stop'
$jar = (Resolve-Path -LiteralPath $JarPath).Path
$origin = if ($env:RUIN_PRESENCE_API_ORIGIN) {
    $env:RUIN_PRESENCE_API_ORIGIN.TrimEnd('/')
} else {
    'https://ruin-presence-api.cloudyfoal64.chatgpt.site'
}
if ($origin -notmatch '^https://[^/]+$') { throw 'RUIN_PRESENCE_API_ORIGIN must be an HTTPS origin.' }

Add-Type -AssemblyName System.IO.Compression
$archive = [System.IO.Compression.ZipFile]::Open($jar, [System.IO.Compression.ZipArchiveMode]::Update)
try {
    # Older builds have no presence sender, so their packaging remains unchanged.
    if ($null -eq $archive.GetEntry('client/ashido/base/presence/PresenceService.class')) { return }
    $key = $env:RUIN_PRESENCE_ENROLLMENT_KEY
    if ($key -and $key -notmatch '^[A-Za-z0-9_-]{32,128}$') {
        throw 'RUIN_PRESENCE_ENROLLMENT_KEY must be a 32–128 character URL-safe token.'
    }
    $existing = $archive.GetEntry('defaults/presence.properties')
    if ($null -ne $existing) { $existing.Delete() }
    $entry = $archive.CreateEntry('defaults/presence.properties')
    $writer = [System.IO.StreamWriter]::new($entry.Open(), [System.Text.UTF8Encoding]::new($false))
    try {
        $writer.Write("endpoint=$origin`nenrollmentKey=$key`n")
    } finally {
        $writer.Dispose()
    }
} finally {
    $archive.Dispose()
}
