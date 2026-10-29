# =============================================================================
# VulnFollowUp - Script de Inyección y Sembrado de Datos en PostgreSQL (Docker)
# =============================================================================
# Uso:
#   .\database\seed.ps1
#
# Comportamiento:
#   1. Lee variables de conexión desde el archivo .env en la raíz del repositorio.
#   2. Comprueba que el contenedor Docker 'vulnfollowup-postgres' esté en ejecución.
#   3. Aplica las migraciones V001 a V004 si las tablas no existen.
#   4. Ejecuta database/seed.sql de forma idempotente.
#   5. Imprime el recuento final de filas de todas las tablas para verificación.
# =============================================================================

$ErrorActionPreference = "Stop"
$ScriptDir = Split-Path -Parent $MyInvocation.MyCommand.Definition
$RootDir = Split-Path -Parent $ScriptDir
$EnvFile = Join-Path $RootDir ".env"

Write-Host "=============================================================" -ForegroundColor Cyan
Write-Host " VulnFollowUp - Sembrado de Datos de Prueba (PostgreSQL)" -ForegroundColor Cyan
Write-Host "=============================================================" -ForegroundColor Cyan

# 1. Cargar variables de entorno desde .env
if (-not (Test-Path $EnvFile)) {
    Write-Error "No se encontró el archivo .env en $RootDir. Copia .env.example como .env y configúralo."
    exit 1
}

$EnvVars = @{}
Get-Content $EnvFile | Where-Object { $_ -match '^\s*([^#=]+)\s*=\s*(.*)$' } | ForEach-Object {
    $key = $matches[1].Trim()
    $val = $matches[2].Trim()
    $EnvVars[$key] = $val
}

$PostgresUser = if ($EnvVars["POSTGRES_USER"]) { $EnvVars["POSTGRES_USER"] } else { "vulnfollowup_local_user" }
$PostgresDb = if ($EnvVars["POSTGRES_DB"]) { $EnvVars["POSTGRES_DB"] } else { "vulnfollowup_dev" }
$ContainerName = "vulnfollowup-postgres"

Write-Host "[+] Base de datos objetivo: $PostgresDb" -ForegroundColor Gray
Write-Host "[+] Usuario: $PostgresUser" -ForegroundColor Gray
Write-Host "[+] Contenedor: $ContainerName" -ForegroundColor Gray

# 2. Verificar que el contenedor esté corriendo
$containerState = docker inspect -f '{{.State.Running}}' $ContainerName 2>$null
if ($containerState -ne "true") {
    Write-Host "[!] El contenedor $ContainerName no está corriendo. Iniciando con docker compose..." -ForegroundColor Yellow
    docker compose -f (Join-Path $RootDir "compose.yaml") up -d
    Start-Sleep -Seconds 3
}

# 3. Aplicar migraciones en orden por si la base de datos está vacía
Write-Host "[+] Verificando y aplicando migraciones V001..V004..." -ForegroundColor Cyan
$migrationFiles = Get-ChildItem (Join-Path $ScriptDir "migrations") -Filter "*.sql" | Sort-Object Name
foreach ($mig in $migrationFiles) {
    Write-Host "    -> Ejecutando $($mig.Name)..." -ForegroundColor Gray
    Get-Content $mig.FullName -Raw | docker exec -i $ContainerName psql -U $PostgresUser -d $PostgresDb -v ON_ERROR_STOP=1 > $null
}

# 4. Inyectar database/seed.sql
$SeedSqlPath = Join-Path $ScriptDir "seed.sql"
Write-Host "[+] Inyectando datos semilla desde $SeedSqlPath..." -ForegroundColor Green
Get-Content $SeedSqlPath -Raw | docker exec -i $ContainerName psql -U $PostgresUser -d $PostgresDb -v ON_ERROR_STOP=1 > $null

Write-Host "[OK] Sembrado ejecutado satisfactoriamente." -ForegroundColor Green
Write-Host ""
Write-Host "----------------- RECUENTO DE REGISTROS -----------------" -ForegroundColor Cyan

# 5. Consulta de conteo sobre todas las tablas del sistema
$CountQuery = @"
SELECT 'roles' AS tabla, COUNT(*) AS total FROM roles
UNION ALL SELECT 'usuarios', COUNT(*) FROM usuarios
UNION ALL SELECT 'usuario_rol', COUNT(*) FROM usuario_rol
UNION ALL SELECT 'proveedores', COUNT(*) FROM proveedores
UNION ALL SELECT 'contratos', COUNT(*) FROM contratos
UNION ALL SELECT 'activos', COUNT(*) FROM activos
UNION ALL SELECT 'vulnerabilidades', COUNT(*) FROM vulnerabilidades
UNION ALL SELECT 'hallazgos', COUNT(*) FROM hallazgos
UNION ALL SELECT 'remediaciones', COUNT(*) FROM remediaciones
UNION ALL SELECT 'comentarios', COUNT(*) FROM comentarios
UNION ALL SELECT 'evidencias', COUNT(*) FROM evidencias
UNION ALL SELECT 'importaciones_lote', COUNT(*) FROM importaciones_lote;
"@

docker exec -i $ContainerName psql -U $PostgresUser -d $PostgresDb -c "$CountQuery"

Write-Host "=============================================================" -ForegroundColor Cyan
