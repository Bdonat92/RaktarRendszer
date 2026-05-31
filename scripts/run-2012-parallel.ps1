#Requires -Version 5.1
$ScriptPath = Join-Path $PSScriptRoot 'copy-with-image-compress.ps1'

$root = Get-ChildItem -Path 'D:\' -Directory -ErrorAction SilentlyContinue |
    Where-Object { $_.Name -like 'Priv*_dolgaim' } |
    Select-Object -First 1

$kep = Get-ChildItem -LiteralPath $root.FullName -Directory |
    Where-Object { $_.Name -like 'K*pek' } |
    Select-Object -First 1

$folder2012 = Get-ChildItem -LiteralPath $kep.FullName -Directory |
    Where-Object { $_.Name -eq '2012' } |
    Select-Object -First 1

if (-not $folder2012) { throw '2012 folder not found' }

$DestRoot = Join-Path (Join-Path 'c:\bizt_mentes' $kep.Name) $folder2012.Name
New-Item -ItemType Directory -Path $DestRoot -Force | Out-Null

$jobs = @()

$rootFiles = Get-ChildItem -LiteralPath $folder2012.FullName -File
if ($rootFiles.Count -gt 0) {
    $jobs += Start-Process -FilePath 'powershell.exe' -ArgumentList @(
        '-NoProfile', '-ExecutionPolicy', 'Bypass',
        '-File', "`"$ScriptPath`"",
        '-Source', "`"$($folder2012.FullName)`"",
        '-Dest', "`"$DestRoot`"",
        '-NoRecurse'
    ) -PassThru
}

foreach ($subdir in (Get-ChildItem -LiteralPath $folder2012.FullName -Directory)) {
    $dst = Join-Path $DestRoot $subdir.Name
    Write-Host "2012 subjob: $($subdir.Name)"
    $jobs += Start-Process -FilePath 'powershell.exe' -ArgumentList @(
        '-NoProfile', '-ExecutionPolicy', 'Bypass',
        '-File', "`"$ScriptPath`"",
        '-Source', "`"$($subdir.FullName)`"",
        '-Dest', "`"$dst`""
    ) -PassThru
}

Write-Host "Started $($jobs.Count) parallel 2012 jobs. Waiting..."
$jobs | Wait-Process
Write-Host '2012 parallel jobs finished.'
