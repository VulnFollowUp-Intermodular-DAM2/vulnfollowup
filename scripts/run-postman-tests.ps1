
# ==============================================================================
# VulnFollowUp - Ejecución automatizada de pruebas Postman con Newman (Windows)
# ==============================================================================
# Uso:      .\scripts\run-postman-tests.ps1  (desde la raíz del repositorio)
# Qué hace: Comprueba que la API esté activa en https://127.0.0.1:8443/api/v1/health
#           y ejecuta la colección completa de docs/testing/postman/ con Newman.
# ==============================================================================

[CmdletBinding()]
param(
    [string]$AdminPassword,
    [string]$AnalystPassword,
    [string]$ViewerPassword,
    [string]$BaseUrl = "https://127.0.0.1:8443/api/v1"
)

$ErrorActionPreference = "Stop"

$collectionPath = "docs\testing\postman\VulnFollowUp.postman_collection.json"
$localEnvPath = "docs\testing\postman\VulnFollowUp-Local.local.postman_environment.json"
$templateEnvPath = "docs\testing\postman\VulnFollowUp-Local.postman_environment.example.json"

if (-not (Test-Path $collectionPath)) {
    Write-Error "No se encuentra $collectionPath. Ejecuta este script desde la raíz del repositorio."
    exit 1
}

if (-not (Get-Command npx -ErrorAction SilentlyContinue)) {
    Write-Error "No se encontró 'npx' (Node.js). Instala Node.js para ejecutar Newman desde CLI o usa Postman Desktop."
    exit 1
}

# 1. Verificar que el backend responde antes de lanzar las 52 pruebas
Write-Host "Comprobando disponibilidad de $BaseUrl/health..." -ForegroundColor Cyan
$healthCode = & curl.exe -k -s -o NUL -w "%{http_code}" "$BaseUrl/health"
if ($healthCode -ne "200") {
    Write-Error "El backend no devolvió HTTP 200 en $BaseUrl/health (código recibido: $healthCode). Arranca PostgreSQL y 'mvn spring-boot:run' primero."
    exit 1
}

# 2. Seleccionar entorno (copia local gitignored si existe, o plantilla + variables)
$envPath = if (Test-Path $localEnvPath) { $localEnvPath } else { $templateEnvPath }
$extraArgs = @()

if ($envPath -eq $templateEnvPath) {
    if (-not $AdminPassword) {
        $sec = Read-Host "Contraseña sintética de ADMIN (ver database/seeds/README.md)" -AsSecureString
        $AdminPassword = [Runtime.InteropServices.Marshal]::PtrToStringAuto([Runtime.InteropServices.Marshal]::SecureStringToBSTR($sec))
    }
    if (-not $AnalystPassword) {
        $sec = Read-Host "Contraseña sintética de ANALYST (ver database/seeds/README.md)" -AsSecureString
        $AnalystPassword = [Runtime.InteropServices.Marshal]::PtrToStringAuto([Runtime.InteropServices.Marshal]::SecureStringToBSTR($sec))
    }
    if (-not $ViewerPassword) {
        $sec = Read-Host "Contraseña sintética de VIEWER (ver database/seeds/README.md)" -AsSecureString
        $ViewerPassword = [Runtime.InteropServices.Marshal]::PtrToStringAuto([Runtime.InteropServices.Marshal]::SecureStringToBSTR($sec))
    }

    $extraArgs += @("--env-var", "adminPassword=$AdminPassword")
    $extraArgs += @("--env-var", "analystPassword=$AnalystPassword")
    $extraArgs += @("--env-var", "viewerPassword=$ViewerPassword")
}

Write-Host "Ejecutando colección Postman con Newman sobre $BaseUrl..." -ForegroundColor Yellow
& npx --yes newman run $collectionPath `
    -e $envPath `
    --env-var "baseUrl=$BaseUrl" `
    @extraArgs `
    --insecure

if ($LASTEXITCODE -ne 0) {
    Write-Error "La ejecución de Postman/Newman finalizó con errores (código $LASTEXITCODE)."
    exit $LASTEXITCODE
}

Write-Host "Todas las pruebas de Postman finalizaron correctamente." -ForegroundColor Green
