
# Iniciar External Workers - Peluditos Pet Chile

$ErrorActionPreference = "Stop"

$proyecto = Split-Path -Parent $PSScriptRoot
$worker = Join-Path $proyecto "external-worker-peluditos"

Set-Location $worker

Write-Host "====================================="
Write-Host "  EXTERNAL WORKERS - PELUDITOS PET"
Write-Host "====================================="

Write-Host "Iniciando External Workers..."

& mvn.cmd compile exec:java `
    '-Dexec.mainClass=cl.iplacex.peluditos.App' `
    '-Dexec.args=--loop'

if ($LASTEXITCODE -ne 0) {
    Write-Host "ERROR: Los External Workers no pudieron iniciarse."
    Read-Host "Presiona Enter para cerrar"
}
