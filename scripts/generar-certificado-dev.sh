#!/usr/bin/env bash
# ==============================================================================
# VulnFollowUp - Generador de certificado TLS local (Linux / macOS)
# ==============================================================================
# Uso:      ./scripts/generar-certificado-dev.sh  (desde la raíz del repo)
# Qué hace: Genera keystore/localhost.p12 (PKCS#12, alias 'vulnfollowup')
#           leyendo la contraseña desde secrets/ssl_keystore_password.txt.
# Aviso:    Solo para desarrollo local. En producción se utiliza un certificado
#           oficial emitido por una CA o gestionado por el Ingress/proxy.
# ==============================================================================


set -euo pipefail

SECRET_FILE="secrets/ssl_keystore_password.txt"
KEYSTORE_DIR="keystore"
KEYSTORE_PATH="$KEYSTORE_DIR/localhost.p12"

if [[ ! -f "$SECRET_FILE" ]]; then
  echo "Error: No existe $SECRET_FILE. Crea el archivo primero siguiendo secrets/SECRETS.md." >&2
  exit 1
fi

PASSWORD="$(tr -d '\r\n' < "$SECRET_FILE")"
if [[ ${#PASSWORD} -lt 6 ]]; then
  echo "Error: La contraseña en $SECRET_FILE debe tener al menos 6 caracteres (requisito de keytool)." >&2
  exit 1
fi

mkdir -p "$KEYSTORE_DIR"
rm -f "$KEYSTORE_PATH"

keytool -genkeypair \
  -alias vulnfollowup \
  -keyalg RSA \
  -keysize 2048 \
  -storetype PKCS12 \
  -keystore "$KEYSTORE_PATH" \
  -validity 365 \
  -storepass "$PASSWORD" \
  -dname "CN=localhost, OU=VulnFollowUp, O=DAM2, L=Madrid, ST=Madrid, C=ES" \
  -ext "SAN=dns:localhost,ip:127.0.0.1"

chmod 600 "$KEYSTORE_PATH"
echo "Certificado TLS local generado correctamente en $KEYSTORE_PATH"
