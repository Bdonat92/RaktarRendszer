#Requires -Version 5.1
$DestRoot = Join-Path 'c:\bizt_mentes' $kepek.Name
$ScriptPath = Join-Path $PSScriptRoot 'copy-with-image-compress.ps1'

$kepek = Get-ChildItem -Path 'D:\' -Directory -ErrorAction SilentlyContinue |
    Where-Object { $_.Name -like 'Priv*_dolgaim' } |
    ForEach-Object { Get-ChildItem -LiteralPath $_.FullName -Directory -ErrorAction SilentlyContinue | Where-Object { $_.Name -like 'K*pek' } } |
    Select-Object -First 1

if (-not $kepek) {
    throw 'Képek folder not found'
}

New-Item -ItemType Directory -Path $DestRoot -Force | Out-Null

$jobs = @()

$rootFiles = Get-ChildItem -LiteralPath $kepek.FullName -File
if ($rootFiles.Count -gt 0) {
    Write-Host "Képek root files: $($rootFiles.Count)"
    $jobs += Start-Process -FilePath 'powershell.exe' -ArgumentList @(
        '-NoProfile', '-ExecutionPolicy', 'Bypass',
        '-File', "`"$ScriptPath`"",
        '-Source', "`"$($kepek.FullName)`"",
        '-Dest', "`"$DestRoot`"",
        '-NoRecurse'
    ) -PassThru
}

foreach ($subdir in (Get-ChildItem -LiteralPath $kepek.FullName -Directory)) {
    $dst = Join-Path $DestRoot $subdir.Name
    Write-Host "Képek subjob: $($subdir.Name)"
    $jobs += Start-Process -FilePath 'powershell.exe' -ArgumentList @(
        '-NoProfile', '-ExecutionPolicy', 'Bypass',
        '-File', "`"$ScriptPath`"",
        '-Source', "`"$($subdir.FullName)`"",
        '-Dest', "`"$dst`""
    ) -PassThru
}

Write-Host "Started $($jobs.Count) Képek parallel jobs. Waiting..."
$jobs | Wait-Process
Write-Host 'Képek parallel jobs finished.'
