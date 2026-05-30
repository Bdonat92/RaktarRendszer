# Kivalas: TartalomTerulet + try + setBorder + setUI -> mdIFrameLebegore
$root = Join-Path $PSScriptRoot "..\src\main\java"
$files = Get-ChildItem -Path $root -Filter "*.java" -Recurse -File

# catch törzs: egy sor logger (többféle előfordulás)
$rx2 = [regex]::new(
    '(?ms)^(\s*)FoAblak\.TartalomTerulet\.add\(this, javax\.swing\.JLayeredPane\.DEFAULT_LAYER\);\s*' +
    'try \{\s*setSelected\(true\);\s*\} catch \(PropertyVetoException ex\) \{\s*.*?\s*\}\s*' +
    'this\.setBorder\(EredetiBorder\);\s*this\.setUI\(EredetiUI\);\s*'
)
$rp2 = '${1}FoAblak.mdIFrameLebegore(this, EredetiBorder);' + [Environment]::NewLine

$rx3 = [regex]::new(
    '(?ms)^(\s*)FoAblak\.TartalomTerulet\.add\(this, javax\.swing\.JLayeredPane\.DEFAULT_LAYER, 0\);\s*' +
    'try \{\s*setSelected\(true\);\s*\} catch \(PropertyVetoException ex\) \{\s*.*?\s*\}\s*' +
    'this\.setBorder\(EredetiBorder\);\s*this\.setUI\(EredetiUI\);\s*'
)
$rp3 = '${1}FoAblak.mdIFrameLebegore(this, EredetiBorder, Integer.valueOf(0));' + [Environment]::NewLine

foreach ($f in $files) {
    $t = [System.IO.File]::ReadAllText($f.FullName)
    $orig = $t
    $t = $rx3.Replace($t, $rp3)
    $t = $rx2.Replace($t, $rp2)
    if ($t -ne $orig) {
        [System.IO.File]::WriteAllText($f.FullName, $t, [System.Text.UTF8Encoding]::new($false))
        Write-Host "Updated: $($f.FullName)"
    }
}
Write-Host "refactor-mdi2 done."
