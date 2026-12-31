# Run from the agent checkout. Never replace credentials for an initialized volume.
$ErrorActionPreference = 'Stop'
$repo = Split-Path -Parent $PSScriptRoot
$dir = Join-Path $repo '.secrets'
$names = @('root_password', 'app_password')
$paths = @($names | ForEach-Object { Join-Path $dir $_ })
$present = @($paths | Where-Object { Test-Path -LiteralPath $_ })
if ($present.Count -eq 2) {
    foreach ($file in $paths) {
        if ([IO.File]::ReadAllText($file) -cnotmatch '^[A-Fa-f0-9]{64}\z') {
            throw "Invalid credential file. Restore the original file for this volume: $file"
        }
    }
    Write-Host 'Existing Lesson 19 credentials preserved.'
    return
}
if ($present.Count -ne 0) {
    throw 'One credential file is missing. Restore the original pair before starting MySQL.'
}

New-Item -ItemType Directory -Path $dir -Force | Out-Null
if ($env:OS -ne 'Windows_NT') {
    & chmod 700 $dir
    if ($LASTEXITCODE -ne 0) { throw 'Cannot restrict the local secret directory.' }
}
$generator = [Security.Cryptography.RandomNumberGenerator]::Create()
try {
    foreach ($file in $paths) {
        $bytes = New-Object byte[] 32
        $generator.GetBytes($bytes)
        $value = [BitConverter]::ToString($bytes).Replace('-', '')
        $stream = [IO.File]::Open($file, [IO.FileMode]::CreateNew, [IO.FileAccess]::Write)
        try {
            $encoded = [Text.Encoding]::ASCII.GetBytes($value)
            $stream.Write($encoded, 0, $encoded.Length)
        } finally {
            $stream.Dispose()
        }
        if ($env:OS -ne 'Windows_NT') {
            # Compose mounts file-backed secrets by reference. The parent stays private.
            & chmod 444 $file
            if ($LASTEXITCODE -ne 0) { throw 'Cannot prepare the container secret mount.' }
        }
    }
} finally {
    $generator.Dispose()
}
Write-Host 'Created two local credentials. Keep them with this development volume.'
