# Suite de Pruebas en Postman (`docs/testing/postman/`)

Este directorio integra la colección oficial de **Postman (Collection v2.1)** y la plantilla de entorno local para validar de extremo a extremo la **API REST v1** de **VulnFollowUp** sobre **HTTPS (`8443`)** y autenticación **HTTP Basic stateless**.

---

## 1. Archivos Incluidos

| Archivo | Propósito | Versionado |
| :--- | :--- | :---: |
| [`VulnFollowUp.postman_collection.json`](./VulnFollowUp.postman_collection.json) | Colección completa (7 carpetas, 52 peticiones) con scripts de validación (`Tests`) e IDs encadenados dinámicamente. | Sí |
| [`VulnFollowUp-Local.postman_environment.example.json`](./VulnFollowUp-Local.postman_environment.example.json) | Plantilla de entorno local (`baseUrl = https://127.0.0.1:8443/api/v1`, emails y variables dinámicas; sin contraseñas guardadas). | Sí |
| [`sample-evidence.txt`](./sample-evidence.txt) | Archivo sintético utilizado por la petición `POST /api/v1/evidencias/upload` (`multipart/form-data`). | Sí |
| `VulnFollowUp-Local.local.postman_environment.json` | Copia local opcional con tus contraseñas de prueba rellenadas para CLI/Newman. | **No** (excluida en `.gitignore`) |

---

## 2. Cobertura de la Colección

1. **`01 - Health y Autenticación`**: `GET /health` (`200 UP`), login correcto (`ADMIN`, `ANALYST`), verificación de ausencia de `passwordHash`, contraseña errónea (`401`), usuario inexistente (`401`) y validación `@Valid` (`400`).
2. **`02 - Seguridad RBAC (restricciones por rol)`**: bloqueo `401` sin credenciales, `403` a `VIEWER` en escrituras, `403` a `ANALYST` en rutas exclusivas de `ADMIN` (`/proveedores`, `/activos` POST, `/vulnerabilidades` POST, `/importaciones` POST) y `403` por `anyRequest().denyAll()`.
3. **`03 - SGE: Proveedores TIC y Contratos DORA`**: alta de proveedor y contrato SLA, validación de CIF duplicado (`409`), fechas invertidas (`400`) y consulta de `/contratos/alertas-dora?dias=30`.
4. **`04 - Activos Tecnológicos y Vulnerabilidades`**: filtrado por criticidad, alta de activo (`ADMIN`), actualización (`ANALYST`), validación de IP (`400`), consulta/alta CVSS y rechazo fuera de rango (`400`).
5. **`05 - Importación Masiva JSON y Rollback JDBC`**: pruebas `multipart/form-data` con `data/invalid/vulnerabilities_malformed_syntax.json` (`400` inmediato), `data/invalid/vulnerabilities_invalid_rollback.json` (`202` -> `FALLIDO`, `0` éxitos) y `data/valid/vulnerabilities_valid.json` (`202` -> `COMPLETADO`, `24` éxitos).
6. **`06 - Hallazgos, Remediación, Evidencias SHA-256 y Doble Verificación`**: creación de hallazgo (`ABIERTO`), transición válida (`EN_REVISION`), transición ilegal (`409`), plan de remediación (`EN_REMEDIACION`), comentarios, evidencias JSON + multipart (`/evidencias/upload`) con validación SHA-256 (64 hex), bloqueo de autoverificación (`409`) y verificación cruzada por `ADMIN` (`RESUELTO`).
7. **`07 - Informes Concurrentes (PDF/CSV), Métricas y Limpieza`**: encolado `202` de informes PDF y CSV, consulta de estado, descarga binaria verificando `Content-Type`, métricas concurrentes (`/informes/metricas`) y baja lógica (`204`) de los registros creados en la ejecución.

> La colección genera un sufijo único (`runTag`) al inicio de la carpeta `03` para que puedas ejecutar **Collection Runner** o **Newman** varias veces seguidas sin colisiones de códigos únicos (`409`).

---

## 3. Cómo Usarla en Postman Desktop

### Requisitos previos
1. PostgreSQL 16 levantado y sembrado (`docker compose up -d` y `.\database\seed.ps1`).
2. Backend Java arrancado en `https://127.0.0.1:8443` (`cd backend; mvn spring-boot:run`).

### Pasos de importación y configuración
1. Abre **Postman** y pulsa **Import**.
2. Importa [`VulnFollowUp.postman_collection.json`](./VulnFollowUp.postman_collection.json) y [`VulnFollowUp-Local.postman_environment.example.json`](./VulnFollowUp-Local.postman_environment.example.json).
3. Selecciona el entorno **VulnFollowUp Local** en la esquina superior derecha y rellena en la columna **Value** (o **Current Value**) las contraseñas sintéticas de `adminPassword`, `analystPassword` y `viewerPassword` consultando [`database/seeds/README.md`](../../../database/seeds/README.md). *(De este modo las contraseñas nunca quedan exportadas en el archivo rastreado por Git).*
4. Ve a **Settings → General**:
   - **SSL certificate verification**: **OFF** *(necesario por el certificado autofirmado local `keystore/localhost.p12`)*.
   - **Working directory**: selecciona la **raíz del repositorio** (`proyectoIntermodular`) para que Postman encuentre automáticamente `data/valid/`, `data/invalid/` y `docs/testing/postman/sample-evidence.txt` en las subidas de archivos.
5. Pulsa **Run** sobre la colección **VulnFollowUp API REST** (puedes usar **Run order** por defecto de carpeta `01` a `07`).

---

## 4. Ejecución Automática desde PowerShell (Newman CLI)

Si tienes **Node.js** instalado (ya requerido por `desktop-client/`), puedes ejecutar toda la colección desde la raíz del repositorio con:

```powershell
.\scripts\run-postman-tests.ps1
```

Opcionalmente, si creas una copia local ignorada por Git (`docs/testing/postman/VulnFollowUp-Local.local.postman_environment.json`) con tus valores locales rellenados, el script la detectará automáticamente sin volver a pedir contraseñas.

También puedes lanzar Newman manualmente:

```powershell
npx --yes newman run docs/testing/postman/VulnFollowUp.postman_collection.json `
  -e docs/testing/postman/VulnFollowUp-Local.local.postman_environment.json `
  --insecure
```

---

## 5. Prueba Manual del Stream SSE (`/api/v1/informes/{id}/eventos`)

Los flujos **Server-Sent Events (`text/event-stream`)** permanecen abiertos hasta emitir el evento `informe-listo`, por lo que no se incluyen dentro del Runner automático. Para probarlo manualmente tras solicitar un informe (`POST /api/v1/informes`):

```powershell
curl.exe -k -N -u "analyst@vulnfollowup.local:Analyst#Vuln2026!" `
  "https://127.0.0.1:8443/api/v1/informes/<UUID_DEL_INFORME>/eventos"
```
