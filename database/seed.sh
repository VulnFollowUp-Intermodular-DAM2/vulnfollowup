#!/usr/bin/env bash
# =============================================================================
# VulnFollowUp - Script de Inyección y Sembrado de Datos en PostgreSQL (Docker)
# =============================================================================
set -e

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
ROOT_DIR="$(cd "${SCRIPT_DIR}/.." && pwd)"
XML_FILE="${ROOT_DIR}/infra-config/infraestructura.xml"

echo "============================================================="
echo " VulnFollowUp - Sembrado de Datos de Prueba (PostgreSQL)"
echo "============================================================="

if [ -f "$XML_FILE" ]; then
    XML_USER=$(sed -n 's/.*<usuario>\(.*\)<\/usuario>.*/\1/p' "$XML_FILE" | head -n 1 | xargs)
    XML_DB=$(sed -n 's/.*<nombre>\(.*\)<\/nombre>.*/\1/p' "$XML_FILE" | tail -n 1 | xargs)
    [ -n "$XML_USER" ] && POSTGRES_USER="$XML_USER"
    [ -n "$XML_DB" ] && POSTGRES_DB="$XML_DB"
fi

POSTGRES_USER="${POSTGRES_USER:-vulnfollowup_local_user}"
POSTGRES_DB="${POSTGRES_DB:-vulnfollowup_dev}"
CONTAINER_NAME="vulnfollowup-postgres"

echo "[+] Base de datos objetivo: ${POSTGRES_DB}"
echo "[+] Usuario: ${POSTGRES_USER}"
echo "[+] Contenedor: ${CONTAINER_NAME}"

# Comprobar que el contenedor está activo
if [ "$(docker inspect -f '{{.State.Running}}' ${CONTAINER_NAME} 2>/dev/null)" != "true" ]; then
    echo "[!] Contenedor no iniciado. Ejecutando docker compose up -d..."
    docker compose -f "${ROOT_DIR}/compose.yaml" up -d
    sleep 3
fi

# Aplicar migraciones
echo "[+] Aplicando migraciones V001..V004..."
for f in "${SCRIPT_DIR}/migrations/"*.sql; do
    echo "    -> $(basename "$f")"
    cat "$f" | docker exec -i "${CONTAINER_NAME}" psql -U "${POSTGRES_USER}" -d "${POSTGRES_DB}" -v ON_ERROR_STOP=1 > /dev/null
done

# Ejecutar seed.sql
echo "[+] Inyectando seed.sql..."
cat "${SCRIPT_DIR}/seed.sql" | docker exec -i "${CONTAINER_NAME}" psql -U "${POSTGRES_USER}" -d "${POSTGRES_DB}" -v ON_ERROR_STOP=1 > /dev/null

echo "[OK] Sembrado completado."
echo ""
echo "----------------- RECUENTO DE REGISTROS -----------------"
COUNT_QUERY="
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
"
docker exec -i "${CONTAINER_NAME}" psql -U "${POSTGRES_USER}" -d "${POSTGRES_DB}" -c "${COUNT_QUERY}"
