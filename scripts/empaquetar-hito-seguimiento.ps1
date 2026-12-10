param(
    [string]$NombreArchivoZip = "DAM2_vulnfollowup_vdic_sergiobarahona1_mateogarcia_ivannasimosa.zip",
    [string]$CarpetaSalida = ""
)

$ErrorActionPreference = "Stop"
$ProgressPreference = "SilentlyContinue"

# Raíz del repositorio (el script vive en scripts/)
$RepoRoot = (Resolve-Path (Join-Path $PSScriptRoot "..")).Path
if ([string]::IsNullOrWhiteSpace($CarpetaSalida)) {
    $CarpetaSalida = Split-Path $RepoRoot -Parent
}
if (-not (Test-Path $CarpetaSalida)) {
    New-Item -ItemType Directory -Force -Path $CarpetaSalida | Out-Null
}

$DestinoZip = Join-Path $CarpetaSalida $NombreArchivoZip
$StagingDir = Join-Path ([System.IO.Path]::GetTempPath()) ("vulnfollowup-staging-" + [guid]::NewGuid().ToString("N"))

Write-Host "==> Empaquetando VulnFollowUp de forma segura..." -ForegroundColor Cyan
Write-Host "    Origen : $RepoRoot"
Write-Host "    Destino: $DestinoZip"

$DirectoriosExcluidos = @(
    ".git",
    "target",
    "node_modules",
    "dist",
    ".angular",
    "www",
    ".vscode",
    ".idea"
)

$PatronesFicherosExcluidos = @(
    "*.p12",
    "*.pfx",
    "*.jks",
    "*.keystore",
    "*.pem",
    "*.key",
    "*.dump",
    "*.log",
    ".env",
    "db_password.txt",
    "ssl_keystore_password.txt",
    "application-local.*",
    "Guia_Actualizacion_PR_Frontend_Equipo.pdf",
    "auditoria-y-plan-hito-seguimiento-60-70.pdf"
)

try {
    New-Item -ItemType Directory -Force -Path $StagingDir | Out-Null

    # Robocopy copia con exclusiones limpias de directorios y archivos sensibles
    $rcArgs = @(
        $RepoRoot,
        $StagingDir,
        "/E",
        "/NFL", "/NDL", "/NJH", "/NJS", "/NC", "/NS", "/NP",
        "/XD"
    ) + $DirectoriosExcluidos + @("/XF") + $PatronesFicherosExcluidos

    & robocopy @rcArgs | Out-Null
    $rcExit = $LASTEXITCODE
    if ($rcExit -ge 8) {
        throw "Error en robocopy durante la preparación de staging (código $rcExit)."
    }

    # Limpieza adicional explícita por si hubiera cualquier .env.* distinto de .env.example o secrets/*.txt
    Get-ChildItem -Path $StagingDir -Recurse -Force -File | Where-Object {
        ($_.Name -match '^\.env(\.|$)' -and $_.Name -ne '.env.example') -or
        ($_.FullName -match '[\\/]secrets[\\/].*\.txt$') -or
        ($_.FullName -match '[\\/]keystore[\\/].*\.p12$')
    } | Remove-Item -Force

    if (Test-Path $DestinoZip) {
        Remove-Item -Force $DestinoZip
    }

    Add-Type -AssemblyName System.IO.Compression.FileSystem
    [System.IO.Compression.ZipFile]::CreateFromDirectory(
        $StagingDir,
        $DestinoZip,
        [System.IO.Compression.CompressionLevel]::Optimal,
        $false
    )

    $zipInfo = Get-Item $DestinoZip
    Write-Host ""
    Write-Host "OK: Paquete generado correctamente ($($zipInfo.Length) bytes)." -ForegroundColor Green
    Write-Host "NOTA: Confirma con tu tutor el nombre final exigido para tu entrega individual" -ForegroundColor Yellow
    Write-Host "      (por ejemplo, ajustando apellidos si aplica a entrega personal)." -ForegroundColor Yellow
}
finally {
    if (Test-Path $StagingDir) {
        Remove-Item -Recurse -Force -Path $StagingDir -ErrorAction SilentlyContinue
    }
}
