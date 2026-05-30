$root = Join-Path $PSScriptRoot "..\src\main\java"
$rx = [regex]::new('(?m)^\s*EredetiUI\s*=\s*\(BasicInternalFrameUI\)\s*this\.getUI\(\)\s*;\s*\r?\n')
Get-ChildItem -Path $root -Filter "*.java" -Recurse -File | ForEach-Object {
    $t = [System.IO.File]::ReadAllText($_.FullName)
    $n = $rx.Replace($t, '')
    if ($n -ne $t) {
        [System.IO.File]::WriteAllText($_.FullName, $n, [System.Text.UTF8Encoding]::new($false))
        Write-Host "Removed EredetiUI line: $($_.FullName)"
    }
}
Write-Host "done."
