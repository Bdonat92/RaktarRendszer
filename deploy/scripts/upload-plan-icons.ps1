# Villamos_icon -> borotakft.hu/raktar-api/plan_icons (POST + X-Raktar-Sync-Key)
$ErrorActionPreference = 'Stop'
$apiBase = 'https://borotakft.hu/raktar-api'
$syncKey = 'borota-raktar-public-api-2026-05-12'
$docFile = Join-Path $env:LOCALAPPDATA 'Vallalat\dokumentumok.vallalat'
if (-not (Test-Path -LiteralPath $docFile)) {
    $docFile = Join-Path $env:USERPROFILE 'Local Settings\Application Data\Vallalat\dokumentumok.vallalat'
}
if (-not (Test-Path -LiteralPath $docFile)) {
    Write-Error "Nincs dokumentumok.vallalat: $docFile"
}
$oneDrive = (Get-Content -LiteralPath $docFile -Encoding UTF8 | Select-Object -First 1).Trim()
$candidates = @(
    (Join-Path $oneDrive 'Kepek\Villamos_icon'),
    (Join-Path $oneDrive '..\Kepek\Villamos_icon'),
    (Join-Path $oneDrive '..\..\RaktarRendszerMaven\src\main\resources\Kepek\Villamos_icon'),
    (Join-Path $oneDrive '..\..\RaktarRendszerMaven\target\classes\Kepek\Villamos_icon')
)
$iconDir = $null
foreach ($c in $candidates) {
    $resolved = [System.IO.Path]::GetFullPath($c)
    if ([System.IO.Directory]::Exists($resolved)) {
        $iconDir = $resolved
        break
    }
}
if (-not $iconDir) {
    $found = [System.IO.Directory]::GetDirectories('G:\', 'Villamos_icon', [System.IO.SearchOption]::AllDirectories) | Select-Object -First 1
    if ($found) { $iconDir = $found }
}
if (-not $iconDir) {
    Write-Error "Nincs Villamos_icon mappa (próbált: $($candidates -join '; '))"
}
$files = Get-ChildItem -LiteralPath $iconDir -Filter '*.png' -File
Write-Host "Feltöltés: $($files.Count) PNG innen: $iconDir"
$ok = 0
foreach ($f in $files) {
    $key = [regex]::Replace($f.BaseName, '[^a-zA-Z0-9_\-]', '')
    if ([string]::IsNullOrWhiteSpace($key)) { continue }
    $url = "$apiBase/api/mobile/icons/$([uri]::EscapeDataString($key + '.png'))"
    try {
        $bytes = [System.IO.File]::ReadAllBytes($f.FullName)
        $resp = Invoke-WebRequest -Uri $url -Method Post -Headers @{
            'X-Raktar-Sync-Key' = $syncKey
            'Content-Type'      = 'image/png'
        } -Body $bytes -UseBasicParsing
        if ($resp.StatusCode -ge 200 -and $resp.StatusCode -lt 300) {
            $ok++
            Write-Host "  OK $key"
        }
    } catch {
        Write-Warning "  HIBA $key : $($_.Exception.Message)"
    }
}
Write-Host "Kész: $ok / $($files.Count)"
