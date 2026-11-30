
# Iniciar Jakarta REST - Peluditos Pet Chile

$ErrorActionPreference = "Stop"

$proyecto = Split-Path -Parent $PSScriptRoot
$servicio = Join-Path $proyecto "servicio-peluditos"

Set-Location $servicio

Write-Host "Iniciando Jakarta REST..."

& mvn.cmd compile exec:java '-Dexec.mainClass=cl.iplacex.peluditos.ServidorJakarta'

if ($LASTEXITCODE -ne 0) {
    Write-Host "ERROR: Jakarta REST no pudo iniciarse."
    Read-Host "Presiona Enter para cerrar"
}
