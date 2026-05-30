#Requires -Version 5.1
$Dest = 'c:\bizt_mentes'
$ScriptPath = Join-Path $PSScriptRoot 'copy-with-image-compress.ps1'

$root = Get-ChildItem -Path 'D:\' -Directory -ErrorAction SilentlyContinue |
    Where-Object { $_.Name -like 'Priv*_dolgaim' } |
    Select-Object -First 1

if (-not $root) {
    throw 'Source root not found on D:\'
}

New-Item -ItemType Directory -Path $Dest -Force | Out-Null

$jobs = @()

$rootFiles = Get-ChildItem -LiteralPath $root.FullName -File
if ($rootFiles.Count -gt 0) {
    Write-Host "Starting root-level files job ($($rootFiles.Count) files)"
    $jobs += Start-Process -FilePath 'powershell.exe' -ArgumentList @(
        '-NoProfile',
        '-ExecutionPolicy', 'Bypass',
        '-File', "`"$ScriptPath`"",
        '-Source', "`"$($root.FullName)`"",
        '-Dest', "`"$Dest`"",
        '-NoRecurse'
    ) -PassThru
}

foreach ($subdir in (Get-ChildItem -LiteralPath $root.FullName -Directory)) {
    $src = $subdir.FullName
    $dst = Join-Path $Dest $subdir.Name
    Write-Host "Starting job: $src -> $dst"
    $jobs += Start-Process -FilePath 'powershell.exe' -ArgumentList @(
        '-NoProfile',
        '-ExecutionPolicy', 'Bypass',
        '-File', "`"$ScriptPath`"",
        '-Source', "`"$src`"",
        '-Dest', "`"$dst`""
    ) -PassThru
}

Write-Host "Started $($jobs.Count) parallel jobs. Waiting..."
$jobs | Wait-Process
Write-Host 'All parallel copy jobs finished.'
