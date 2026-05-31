#Requires -Version 5.1
param(
    [string]$Dest = 'c:\bizt_mentes',
    [int]$MaxKb = 800
)

$ScriptPath = Join-Path $PSScriptRoot 'copy-with-image-compress.ps1'

$root = Get-ChildItem -Path 'D:\' -Directory -ErrorAction SilentlyContinue |
    Where-Object { $_.Name -like 'Priv*_dolgaim' } |
    Select-Object -First 1

if (-not $root) { throw 'Source not found' }

$sourceFiles = Get-ChildItem -LiteralPath $root.FullName -Recurse -File
$missing = New-Object System.Collections.Generic.List[string]
$imageExts = @('.jpg', '.jpeg', '.png', '.gif', '.bmp', '.webp', '.tif', '.tiff', '.ico', '.heic', '.raw')

foreach ($file in $sourceFiles) {
    $relative = $file.FullName.Substring($root.FullName.Length).TrimStart('\')
    $ext = $file.Extension.ToLowerInvariant()

    if ($imageExts -contains $ext) {
        $isJpeg = ($ext -eq '.jpg' -or $ext -eq '.jpeg')
        if ($isJpeg -and $file.Length -le ($MaxKb * 1024)) {
            $relativeOut = if ($ext -eq '.jpeg') { [System.IO.Path]::ChangeExtension($relative, '.jpg') } else { $relative }
        }
        elseif ($isJpeg) {
            $relativeOut = if ($ext -eq '.jpeg') { [System.IO.Path]::ChangeExtension($relative, '.jpg') } else { $relative }
        }
        else {
            $dir = Split-Path $relative -Parent
            $name = [System.IO.Path]::GetFileNameWithoutExtension($relative)
            $relativeOut = if ([string]::IsNullOrEmpty($dir)) { "$name.jpg" } else { Join-Path $dir "$name.jpg" }
        }
    }
    else {
        $relativeOut = $relative
    }

    $destPath = Join-Path $Dest $relativeOut
    if (-not (Test-Path -LiteralPath $destPath)) {
        $missing.Add($file.FullName) | Out-Null
    }
}

Write-Host "Missing files: $($missing.Count)"
if ($missing.Count -eq 0) { exit 0 }

$tempList = Join-Path $env:TEMP ('missing-copy-' + [guid]::NewGuid().Guid + '.txt')
$missing | Set-Content -Path $tempList -Encoding UTF8

$jobs = @()
$batchSize = [Math]::Max(1, [int][Math]::Ceiling($missing.Count / 8.0))
for ($i = 0; $i -lt $missing.Count; $i += $batchSize) {
    $batch = $missing.GetRange($i, [Math]::Min($batchSize, $missing.Count - $i))
    $batchFile = Join-Path $env:TEMP ("missing-batch-$i.txt")
    $batch | Set-Content -Path $batchFile -Encoding UTF8

    $scriptBlock = @"
`$root = '$($root.FullName)'
`$dest = '$Dest'
`$maxKb = $MaxKb
`$scriptPath = '$ScriptPath'
`$lines = Get-Content -LiteralPath '$batchFile' -Encoding UTF8
foreach (`$src in `$lines) {
    `$relative = `$src.Substring(`$root.Length).TrimStart('\')
    `$destPath = Join-Path `$dest `$relative
    `$destDir = Split-Path `$destPath -Parent
    if (-not (Test-Path `$destDir)) { New-Item -ItemType Directory -Path `$destDir -Force | Out-Null }
    & `$scriptPath -Source `$src -Dest `$destDir -NoRecurse -MaxKb `$maxKb
}
"@
    $jobs += Start-Job -ScriptBlock ([scriptblock]::Create($scriptBlock))
}

$jobs | Wait-Job | Out-Null
$jobs | Receive-Job
Write-Host 'Missing file pass completed.'
