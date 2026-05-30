# Feltölti a deploy/raktar-api/index.php fájlt a tárhelyre (public_html/raktar-api/).
# Használat (WinSCP .NET assembly vagy OpenSSH scp – állítsd be a változókat):
#   $env:RAKTAR_FTP_HOST = "borotakft.hu"
#   $env:RAKTAR_FTP_USER = "..."
#   $env:RAKTAR_FTP_PASS = "..."
#   .\deploy\scripts\upload-raktar-api-index.ps1

$ErrorActionPreference = "Stop"
$root = Split-Path (Split-Path $PSScriptRoot -Parent) -Parent
$local = Join-Path $root "deploy\raktar-api\index.php"
if (-not (Test-Path $local)) {
    Write-Error "Nincs: $local"
}
$host = $env:RAKTAR_FTP_HOST
$user = $env:RAKTAR_FTP_USER
$pass = $env:RAKTAR_FTP_PASS
if (-not $host -or -not $user -or -not $pass) {
    Write-Host "Állítsd be: RAKTAR_FTP_HOST, RAKTAR_FTP_USER, RAKTAR_FTP_PASS"
    Write-Host "Majd töltsd fel kézzel is: $local -> public_html/raktar-api/index.php"
    exit 1
}
$remote = "ftp://${user}:${pass}@${host}/public_html/raktar-api/index.php"
Write-Host "Feltöltés: $local -> $remote"
curl.exe -T $local $remote --ftp-create-dirs
if ($LASTEXITCODE -ne 0) { exit $LASTEXITCODE }
Write-Host "Kész."
