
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

# PASO 3: Iniciar Tomcat y verificar Flowable
Write-Host "[3/6] Comprobando Tomcat y Flowable OSS..."

$tomcatActivo = Get-NetTCPConnection `
    -LocalPort 8080 `
    -State Listen `
    -ErrorAction SilentlyContinue

if (!$tomcatActivo) {

    Write-Host "Iniciando Apache Tomcat..."

    if (!$env:CATALINA_HOME) {
        $env:CATALINA_HOME = Read-Host "Ingresa la carpeta de Apache Tomcat"
    }

    $inicioTomcat = Join-Path $env:CATALINA_HOME "bin\startup.bat"

    if (!(Test-Path $inicioTomcat)) {
        Write-Host "ERROR: No se encontro Apache Tomcat."
        Read-Host "Presiona Enter para salir"
        exit 1
    }

        Start-Process `
        -FilePath $inicioTomcat `
        -WorkingDirectory (Join-Path $env:CATALINA_HOME "bin")

 

} else {
    Write-Host "El puerto 8080 ya esta activo."
}

$usuario = Read-Host "Usuario de Flowable (Enter para rest-admin)"

if ([string]::IsNullOrWhiteSpace($usuario)) {
    $usuario = "rest-admin"
}

$clave = Read-Host "Ingresa la contrasena de Flowable" -AsSecureString

$credencial = [System.Management.Automation.PSCredential]::new($usuario, $clave)

if ($null -eq $credencial) {
    Write-Host "No se ingresaron credenciales."
    exit 1
}

Write-Host "Esperando que Flowable este disponible..."

$flowableDisponible = $false

for ($i = 0; $i -lt 30; $i++) {

    try {
        $respuesta = Invoke-WebRequest `
            -Uri "http://localhost:8080/flowable-rest/service/management/engine" `
            -Credential $credencial `
            -UseBasicParsing `
            -TimeoutSec 5

        if ($respuesta.StatusCode -eq 200) {
            $flowableDisponible = $true
            break
        }
    }
    catch {
        if ($_.Exception.Response.StatusCode -eq 401) {
            Write-Host "ERROR: Credenciales incorrectas."
            Read-Host "Presiona Enter para salir"
            exit 1
        }
    }

    Start-Sleep -Seconds 2
}

if (!$flowableDisponible) {
    Write-Host "ERROR: Flowable no responde correctamente."
    Write-Host "Comprueba Apache Tomcat y las credenciales."
    Read-Host "Presiona Enter para salir"
    exit 1
}

Write-Host "Flowable disponible. HTTP 200."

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

for ($i = 0; $i -lt 300; $i++) {
    Start-Sleep -Seconds 2

    $codigoHttp = curl.exe --silent --output NUL --write-out "%{http_code}" --max-time 3 "http://localhost:7072/api/seguimiento"

    if ($codigoHttp -eq "200") {
        $disponible = $true
        break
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
