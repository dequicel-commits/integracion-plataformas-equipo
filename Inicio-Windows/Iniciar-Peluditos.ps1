
# ============================================
# PELUDITOS PET CHILE
# Inicio automatico para Windows
# ============================================

$ErrorActionPreference = "Stop"

# Rutas del proyecto
$proyecto = Split-Path -Parent $PSScriptRoot
$servicio = Join-Path $proyecto "servicio-peluditos"
$worker = Join-Path $proyecto "external-worker-peluditos"
$interfaz = Join-Path $proyecto "interfaz-peluditos"
$baseDatos = Join-Path $servicio "peluditos.db"

# Archivos auxiliares
$scriptJakarta = Join-Path $PSScriptRoot "Iniciar-Jakarta.ps1"
$scriptWorker = Join-Path $PSScriptRoot "Iniciar-Workers.ps1"

# Ejecutable de Windows PowerShell
$rutaPowerShell = "C:\Windows\System32\WindowsPowerShell\v1.0\powershell.exe"

Write-Host ""
Write-Host "========================================"
Write-Host "       PELUDITOS PET CHILE"
Write-Host "========================================"
Write-Host ""

# PASO 1: Comprobar archivos
Write-Host "[1/6] Comprobando archivos..."

$rutasNecesarias = @(
    $servicio,
    $worker,
    $interfaz,
    $scriptJakarta,
    $scriptWorker,
    $rutaPowerShell
)

foreach ($ruta in $rutasNecesarias) {
    if (!(Test-Path $ruta)) {
        Write-Host "ERROR: No se encontro el archivo o carpeta:"
        Write-Host $ruta
        Read-Host "Presiona Enter para salir"
        exit 1
    }
}

if (!(Get-Command mvn.cmd -ErrorAction SilentlyContinue)) {
    Write-Host "ERROR: Maven no esta disponible."
    Read-Host "Presiona Enter para salir"
    exit 1
}

Write-Host "Archivos encontrados correctamente."

# PASO 2: Comprobar puerto
Write-Host "[2/6] Comprobando puerto 7072..."

$puerto = Get-NetTCPConnection `
    -LocalPort 7072 `
    -State Listen `
    -ErrorAction SilentlyContinue

if ($puerto) {
    Write-Host "ERROR: Puerto 7072 ocupado."
    Write-Host "Deten Jakarta REST antes de continuar."
    Read-Host "Presiona Enter para salir"
    exit 1
}

Write-Host "Puerto 7072 disponible."

# PASO 3: Verificar Flowable
Write-Host "[3/6] Verificando Flowable OSS..."

$credencial = Get-Credential `
    -UserName "rest-admin" `
    -Message "Credenciales de Flowable OSS"

if ($null -eq $credencial) {
    Write-Host "No se ingresaron credenciales."
    exit 1
}

try {
    $respuesta = Invoke-WebRequest `
        -Uri "http://localhost:8080/flowable-rest/service/management/engine" `
        -Credential $credencial `
        -UseBasicParsing `
        -TimeoutSec 10

    Write-Host "Flowable disponible. HTTP:" $respuesta.StatusCode
}
catch {
    Write-Host "ERROR: Flowable no responde correctamente."
    Write-Host "Comprueba Apache Tomcat y las credenciales."
    Read-Host "Presiona Enter para salir"
    exit 1
}

# PASO 4: Configurar variables de entorno
Write-Host "[4/6] Configurando servicios..."

$env:PELU_HOST = "localhost"
$env:PELU_PORT = "7072"
$env:PELU_DB_PATH = $baseDatos
$env:PELU_INTERFAZ_PATH = $interfaz
$env:PELU_CAMPANAS_HABILITADAS = "true"

$env:FLOWABLE_REST_URL = "http://localhost:8080/flowable-rest/service"
$env:FLOWABLE_API_URL = "http://localhost:8080/flowable-rest/external-job-api"
$env:FLOWABLE_USER = $credencial.UserName
$env:FLOWABLE_PASSWORD = $credencial.GetNetworkCredential().Password
$env:SERVICIO_PELUDITOS_URL = "http://localhost:7072"

Write-Host "Variables de entorno configuradas."

# PASO 5: Iniciar Jakarta REST
Write-Host "[5/6] Iniciando Jakarta REST..."

$argumentosJakarta = '-NoProfile -ExecutionPolicy Bypass -NoExit -File "{0}"' -f $scriptJakarta

Start-Process `
    -FilePath $rutaPowerShell `
    -WorkingDirectory $servicio `
    -ArgumentList $argumentosJakarta

Write-Host "Esperando respuesta del servidor..."
Write-Host "DIAGNOSTICO: Version actualizada del inicio automatico."

$disponible = $false

for ($i = 0; $i -lt 60; $i++) {
    Start-Sleep -Seconds 2

    try {
        $resultado = Invoke-WebRequest `
            -Uri "http://localhost:7072/api/seguimiento" `
            -UseBasicParsing `
            -TimeoutSec 2

        if ($resultado.StatusCode -eq 200) {
            $disponible = $true
            break
        }
    }
    catch {
        # El servidor puede estar iniciando
    }
}

if (!$disponible) {
    Write-Host "ERROR: Jakarta REST no respondio."
    Write-Host "Revisa la ventana que se abrio."
    Read-Host "Presiona Enter para salir"
    exit 1
}

Write-Host "Jakarta REST funcionando. HTTP 200."

# PASO 6: Iniciar External Workers
Write-Host "[6/6] Iniciando External Workers..."

$argumentosWorker = '-NoProfile -ExecutionPolicy Bypass -NoExit -File "{0}"' -f $scriptWorker

Start-Process `
    -FilePath $rutaPowerShell `
    -WorkingDirectory $worker `
    -ArgumentList $argumentosWorker

Write-Host "Ventana de External Workers abierta."
Write-Host "Comprueba que los Workers no muestren errores."

# Abrir la pagina de la emprendedora
Write-Host "Abriendo Peluditos Pet Chile..."

Start-Process "http://localhost:7072/interfaz/emprendedora.html"

Write-Host ""
Write-Host "========================================"
Write-Host "     PELUDITOS PET CHILE INICIADO"
Write-Host "========================================"
Write-Host ""
Write-Host "Mantener abiertas las ventanas de servicios."
Write-Host "Mantener Apache Tomcat funcionando."
Write-Host ""
