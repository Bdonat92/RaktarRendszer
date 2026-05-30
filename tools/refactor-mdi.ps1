# Egységes MDI kiválás/beillesztés – KezeloFelulet.mdIFrame* segédmetódusok
$root = Join-Path $PSScriptRoot "..\src\main\java"
$files = Get-ChildItem -Path $root -Filter "*.java" -Recurse -File

$replacements = @(
    @{
        Name = "Kivalas 2-arg + setUI"
        Old  = @"
        FoAblak.TartalomTerulet.add(this, javax.swing.JLayeredPane.DEFAULT_LAYER);
        try {
            setSelected(true);
        } catch (PropertyVetoException ex) {
            logger.log(Level.SEVERE, "Hiba történt", ex);
        }
        this.setBorder(EredetiBorder);
        this.setUI(EredetiUI);
"@
        New  = @"
        FoAblak.mdIFrameLebegore(this, EredetiBorder);
"@
    }
    @{
        Name = "Kivalas 3-arg + setUI"
        Old  = @"
        FoAblak.TartalomTerulet.add(this, javax.swing.JLayeredPane.DEFAULT_LAYER, 0);
        try {
            setSelected(true);
        } catch (PropertyVetoException ex) {
            logger.log(Level.SEVERE, "Hiba történt", ex);
        }
        this.setBorder(EredetiBorder);
        this.setUI(EredetiUI);
"@
        New  = @"
        FoAblak.mdIFrameLebegore(this, EredetiBorder, Integer.valueOf(0));
"@
    }
    @{
        Name = "Beill KivalasBtn then strip"
        Old  = @"
        EredetiUI =  (BasicInternalFrameUI) this.getUI(); 
        KivalasBtn.setIcon(new javax.swing.ImageIcon(getClass().getResource("/Kepek/kival.png")));
        ((BasicInternalFrameUI) this.getUI()).setNorthPane(null);
        //((BasicInternalFrameUI) Termekek.getUI()).setNorthPane(null);  
        EredetiBorder = this.getBorder();
        
        //Termekek.remove(titlePane); 
        this.setBorder(null);
"@
        New  = @"
        KivalasBtn.setIcon(new javax.swing.ImageIcon(getClass().getResource("/Kepek/kival.png")));
        EredetiBorder = KezeloFelulet.mdIFrameKeretEltuntetTabhoz(this);
"@
    }
    @{
        Name = "Beill strip only"
        Old  = @"
        EredetiUI =  (BasicInternalFrameUI) this.getUI(); 
        ((BasicInternalFrameUI) this.getUI()).setNorthPane(null);
        //((BasicInternalFrameUI) Termekek.getUI()).setNorthPane(null);  
        EredetiBorder = this.getBorder();
        
        //Termekek.remove(titlePane); 
        this.setBorder(null);
"@
        New  = @"
        EredetiBorder = KezeloFelulet.mdIFrameKeretEltuntetTabhoz(this);
"@
    }
)

$fieldLine = "    BasicInternalFrameUI EredetiUI = null;`r`n"
$fieldLineLf = "    BasicInternalFrameUI EredetiUI = null;`n"

foreach ($f in $files) {
    $t = [System.IO.File]::ReadAllText($f.FullName)
    $orig = $t
    foreach ($r in $replacements) {
        if ($t.Contains($r.Old)) {
            $t = $t.Replace($r.Old, $r.New)
            Write-Host ("OK {0}: {1}" -f $r.Name, $f.FullName)
        }
    }
    if ($t.Contains($fieldLine)) { $t = $t.Replace($fieldLine, "") }
    elseif ($t.Contains($fieldLineLf)) { $t = $t.Replace($fieldLineLf, "") }
    if ($t -ne $orig) {
        [System.IO.File]::WriteAllText($f.FullName, $t, [System.Text.UTF8Encoding]::new($false))
    }
}

Write-Host "Done."
