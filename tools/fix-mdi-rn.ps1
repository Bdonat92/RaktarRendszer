$root = Join-Path $PSScriptRoot "..\src\main\java"
# corrupted: );`r`nif( as literal backticks in source files
$old = ');' + [char]96 + 'r' + [char]96 + 'n' + 'if('
$new = ");$([Environment]::NewLine)        if("
Get-ChildItem -Path $root -Filter "*.java" -Recurse -File | ForEach-Object {
    $t = [System.IO.File]::ReadAllText($_.FullName)
    if ($t.Contains($old)) {
        [System.IO.File]::WriteAllText($_.FullName, $t.Replace($old, $new), [System.Text.UTF8Encoding]::new($false))
        Write-Host "Fixed: $($_.FullName)"
    }
}
Write-Host "done."
