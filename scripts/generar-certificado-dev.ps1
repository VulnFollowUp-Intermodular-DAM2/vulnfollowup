
# ==============================================================================
# VulnFollowUp - Generador de certificado TLS local (Windows / PowerShell)
# ==============================================================================
# Uso:      .\scripts\generar-certificado-dev.ps1  (desde la raíz del repo)
# Qué hace: Genera keystore/localhost.p12 (PKCS#12, alias 'vulnfollowup')
#           leyendo la contraseña desde secrets/ssl_keystore_password.txt.
# Aviso:    Solo para desarrollo local. En producción se utiliza un certificado
#           oficial emitido por una CA o gestionado por el Ingress/proxy.
# ==============================================================================

$ErrorActionPreference = "Stop"

$secretFile = "secrets\ssl_keystore_password.txt"
$keystoreDir = "keystore"
$keystorePath = "$keystoreDir\localhost.p12"

if (-not (Test-Path $secretFile)) {
    Write-Error "No existe $secretFile. Crea el archivo primero siguiendo secrets/SECRETS.md."
    exit 1
}

$password = (Get-Content -Path $secretFile -Raw).Trim()
if ($password.Length -lt 6) {
    Write-Error "La contraseña en $secretFile debe tener al menos 6 caracteres (requisito de keytool)."
    exit 1
}

if (-not (Test-Path $keystoreDir)) {
    New-Item -ItemType Directory -Path $keystoreDir | Out-Null
}

if (Test-Path $keystorePath) {
    Remove-Item $keystorePath -Force
}

& keytool -genkeypair `
    -alias vulnfollowup `
    -keyalg RSA `
    -keysize 2048 `
    -storetype PKCS12 `
    -keystore $keystorePath `
    -validity 365 `
    -storepass $password `
    -dname "CN=localhost, OU=VulnFollowUp, O=DAM2, L=Madrid, ST=Madrid, C=ES" `
    -ext "SAN=dns:localhost,ip:127.0.0.1"

Write-Host "Certificado TLS local generado correctamente en $keystorePath" -ForegroundColor Green
