## 1. Entorno y Precondiciones

1. **Base de Datos**: PostgreSQL 16.8 en contenedor Docker (`vulnfollowup-postgres`) en estado *healthy* (`127.0.0.1:5433`), poblado con las migraciones `V001`–`V004` y `.\database\seed.ps1`:
   ```powershell
   docker compose up -d
   .\database\seed.ps1
   ```
2. **Configuración XML/XSD, Secretos y Certificado TLS Local (PR #12)**:
  - Validación automática de `infra-config/infraestructura.xml` contra su esquema XSD en el arranque.
  - Ficheros locales creados sin BOM (`UTF-8 without BOM`) desde sus plantillas: `secrets/db_password.txt` y `secrets/ssl_keystore_password.txt`.
  - Certificado PKCS#12 (`keystore/localhost.p12`) generado desde la raíz del repo con `.\scripts\generar-certificado-dev.ps1`.
3. **Usuarios y Credenciales Sintéticas del Sistema (`database/seed.sql` / `S001`)**:
  - Administrador: `admin@vulnfollowup.local` · Clave: `Admin#Vuln2026!` (Rol `ADMIN`)
  - Analista: `analyst@vulnfollowup.local` · Clave: `Analyst#Vuln2026!` (Rol `ANALYST`)
  - Auditor/Observador DORA: `viewer@vulnfollowup.local` · Clave: `Viewer#Vuln2026!` (Rol `VIEWER`)
   > *Nota*: `CustomUserDetailsService` autentica HTTP Basic mediante el **correo electrónico**, no el `nombre_usuario`.
4. **Backend en Ejecución**: API REST segura activa en **`https://localhost:8443`** (en pruebas con `curl.exe` usar `-k` por el certificado local autofirmado).

---

## 2. Matriz de Casos de Prueba

---
### CP-AUTH-01: Autenticación Exitosa y Salud del Servicio (`S001`)
- **Objetivo**: Verificar que el endpoint `/health` está operativo y que un usuario válido inicia sesión recibiendo `UsuarioResponseDto` sin `passwordHash`.
- **Método y URL**:
  - `GET https://localhost:8443/api/v1/health`
  - `POST https://localhost:8443/api/v1/auth/login`
- **Headers**: `Content-Type: application/json`
- **Cuerpo de Petición**:
  ```json
  {
    "email": "analyst@vulnfollowup.local",
    "password": "Analyst#Vuln2026!"
  }
  ```
- **Resultado Esperado**:
  - `/health`: **`200 OK`** (`"status": "UP"`).
  - `/auth/login`: **`200 OK`** con `"rol": "ANALYST"` y ausencia total de `passwordHash`.
---

### CP-AUTH-02: Autenticación Fallida por Contraseña Errónea o Usuario Inexistente
- **Objetivo**: Comprobar el rechazo con `401 Unauthorized` sin revelar si el email existe en PostgreSQL.
- **Método y URL**: `POST https://localhost:8443/api/v1/auth/login`
- **Resultado Esperado**: **`401 Unauthorized`** con mensaje genérico y registro `LOGIN_FALLIDO` en el log de auditoría del servidor.
---

### CP-AUTH-03: Validación de Formato (`@Valid` / Bean Validation)
- **Objetivo**: Verificar que campos vacíos o formato de email inválido son rechazados antes de consultar la base de datos.
- **Método y URL**: `POST https://localhost:8443/api/v1/auth/login` con `{"email": "", "password": ""}`
- **Resultado Esperado**: **`400 Bad Request`** con detalle de campos inválidos.
---

### CP-ACT-01: Consulta, Filtrado por Criticidad y RBAC de Activos
- **Objetivo**: Comprobar lectura de inventario, filtro por `criticidad=CRITICA` y diferencia real de permisos entre `ADMIN` y `ANALYST`.
- **Método y URL**:
  - `GET https://localhost:8443/api/v1/activos` (`ADMIN`, `ANALYST`, `VIEWER`) ➔ **`200 OK`**
  - `GET https://localhost:8443/api/v1/activos?criticidad=CRITICA` ➔ **`200 OK`** (solo criticidad `CRITICA`)
  - `PUT https://localhost:8443/api/v1/activos/1` como `ANALYST` ➔ **`200 OK`**
  - `POST https://localhost:8443/api/v1/activos` como `ANALYST` ➔ **`403 Forbidden`** (alta y baja lógica son exclusivas de `ADMIN`).
---

### CP-CON-01: Alta de Proveedor y Contrato DORA (`ADMIN`)
- **Objetivo**: Verificar que solo `ADMIN` puede dar de alta proveedores TIC y contratos, validando integridad temporal de fechas.
- **Método y URL**:
  - `POST https://localhost:8443/api/v1/proveedores` (como `ADMIN`) ➔ **`201 Created`** (si CIF duplicado ➔ **`409 Conflict`**).
  - `POST https://localhost:8443/api/v1/contratos` (como `ADMIN`): si `fechaFin < fechaInicio` ➔ **`400 Bad Request`**.
  - Misma petición como `ANALYST` o `VIEWER` ➔ **`403 Forbidden`**.
---

### CP-CON-02: Detección de Alertas de Cumplimiento DORA
- **Objetivo**: Comprobar la detección proactiva de contratos vencidos o próximos a vencer dentro de una ventana de días.
- **Método y URL**: `GET https://localhost:8443/api/v1/contratos/alertas-dora?dias=30`
- **Headers**: Autenticado (`ADMIN`, `ANALYST` o `VIEWER`)
- **Resultado Esperado**: **`200 OK`** devolviendo los contratos con estado `VENCIDO` (ej. `CTR-2024-CSEC-002`) o `PROXIMO_A_VENCER`.
---

### CP-VULN-01 / CP-HAL-01: Catálogo CVSS y Ciclo de Vida de Hallazgos (`V003`)
- **Objetivo**: Verificar consulta del catálogo CVSS y creación/transición de hallazgos entre los 6 estados reales de `V003` (`ABIERTO`, `EN_REVISION`, `EN_REMEDIACION`, `RESUELTO`, `FALSO_POSITIVO`, `RIESGO_ACEPTADO`).
- **Método y URL**:
  - `GET https://localhost:8443/api/v1/vulnerabilidades` ➔ **`200 OK`**
  - `POST https://localhost:8443/api/v1/vulnerabilidades` como `ANALYST` ➔ **`403 Forbidden`** (solo `ADMIN`)
  - `POST https://localhost:8443/api/v1/hallazgos` (`ADMIN` o `ANALYST`, admite `asignadoA`) ➔ **`201 Created`** (par duplicado activo-vuln ➔ **`409 Conflict`**)
  - `PATCH https://localhost:8443/api/v1/hallazgos/{id}/estado` ➔ **`200 OK`** en transición válida o **`409 Conflict`** en transición ilegal.
---

### CP-REM-01: Creación de Plan de Remediación (`EN_REMEDIACION`) y Autoverificación Bloqueada (`409`)
- **Objetivo**: Verificar que crear una remediación cambia el hallazgo a `EN_REMEDIACION` usando el usuario autenticado real (`SecurityContextHelper`), y que intentar verificar su propio plan queda bloqueado por segregación de funciones.
- **Pasos**:
  1. Como `ANALYST` (`analyst@vulnfollowup.local`), enviar `POST https://localhost:8443/api/v1/remediaciones` con `hallazgoId`, `planAccion` y `fechaLimite` ➔ **`201 Created`** (el hallazgo pasa a `EN_REMEDIACION`).
  2. Con el **mismo usuario `ANALYST`**, enviar `PATCH https://localhost:8443/api/v1/remediaciones/{id}/verificar`.
- **Resultado Esperado**: **`409 Conflict`** impidiendo la autoverificación.
---

### CP-REM-02: Doble Verificación Cruzada Exitosa (`RESUELTO`)
- **Objetivo**: Comprobar que un **segundo usuario autorizado diferente** puede verificar el plan de remediación.
- **Método y URL**: `PATCH https://localhost:8443/api/v1/remediaciones/{id}/verificar` autenticado como `ADMIN` (`admin@vulnfollowup.local`, distinto al `ANALYST` creador).
- **Resultado Esperado**: **`200 OK`**, `verificado = true` y el hallazgo asociado transiciona automáticamente al estado **`RESUELTO`**.
---

### CP-EVI-01: Subida Multipart Real de Evidencia y Hash `SHA-256`
- **Objetivo**: Verificar la carga de ficheros reales en `POST /api/v1/evidencias/upload`, la protección anti-*Path Traversal* y el cálculo automático del hash criptográfico `SHA-256`.
- **Método y URL**: `POST https://localhost:8443/api/v1/evidencias/upload`
- **Headers y Envío (`multipart/form-data`)**: Autenticado como `ADMIN` o `ANALYST`, parámetros `archivo=@evidencia.png`, `hallazgoId=1` (y opcional `remediacionId=1`).
- **Resultado Esperado**:
  - Código HTTP: **`201 Created`**
  - Cuerpo JSON con `hashSha256` de **64 caracteres hexadecimales** validados por el `CHECK` de PostgreSQL (`^[a-fA-F0-9]{64}$`).
  - Si un `VIEWER` lo intenta ➔ **`403 Forbidden`**.
---

### CP-INF-01: Solicitud Concurrente de Informe, Canal SSE y Descarga PDF/CSV
- **Objetivo**: Validar el patrón Productor-Consumidor (`ArrayBlockingQueue(5)` + `ThreadPoolExecutor`), el evento push SSE `informe-listo` y la descarga del fichero generado.
- **Pasos**:
  1. Como `ADMIN` o `ANALYST`, enviar `POST https://localhost:8443/api/v1/informes` con `{"formato":"PDF","titulo":"Informe Ejecutivo"}` ➔ **`202 Accepted`** (devuelve `id` UUID en estado `EN_COLA`).
  2. Suscribirse al canal SSE `GET https://localhost:8443/api/v1/informes/{id}/eventos` hasta recibir el evento **`informe-listo`** (o consultar `GET /api/v1/informes/{id}` y `/metricas`).
  3. Descargar el archivo en `GET https://localhost:8443/api/v1/informes/{id}/descargar`.
- **Resultado Esperado**:
  - Descarga correcta (`200 OK`) con cabecera PDF/CSV tras finalizar la generación.
  - Si se intenta descargar antes de terminar ➔ **`409 Conflict`**.
---

### CP-INF-02: Control de Saturación de Cola en Informes (`429 Too Many Requests`)
- **Objetivo**: Comprobar que si llegan peticiones simultáneas que llenan `ArrayBlockingQueue(5)` y el pool de workers, el servidor protege sus recursos rechazando el exceso.
- **Método y URL**: Lanzamiento concurrente de `> 10` peticiones simultáneas a `POST https://localhost:8443/api/v1/informes` (la `11.ª` petición satura los `2` *workers*, las `2` plazas internas del pool, el `Hilo-Despachador` por `CallerRunsPolicy` y las `5` plazas de `ArrayBlockingQueue(5)`).
- **Resultado Esperado**: Las peticiones excedentes reciben **`429 Too Many Requests`** sin bloquear ni tumbar el servidor.
---

### CP-RBAC-01: Bloqueo de Escrituras para `VIEWER` (`403`) y Anónimos (`401`)
- **Objetivo**: Verificar la regla `anyRequest().denyAll()` y la restricción de solo lectura del auditor `VIEWER`.
- **Casos**:
  - Sin cabecera `Authorization` sobre cualquier `/api/v1/**` protegido ➔ **`401 Unauthorized`**.
  - Como `VIEWER` sobre cualquier `POST`/`PUT`/`PATCH`/`DELETE` (ej. `POST /proveedores`, `POST /informes`, `POST /comentarios`) ➔ **`403 Forbidden`**.
  - Cualquier ruta inexistente (ej. `GET /api/v1/usuarios`) ➔ **`403 Forbidden`**.
---

### CP-IMP-01: Rechazo Inmediato de Sintaxis JSON Malformada (`400 Bad Request`)
- **Objetivo**: Comprobar que `ImportacionLoteService.iniciarImportacionVulnerabilidades()` valida y parsea el JSON con Jackson **antes** de crear registro en `importaciones_lote`, lanzando `400 Bad Request` al instante.
- **Fichero de Prueba**: `data/invalid/vulnerabilities_malformed_syntax.json`
- **Método y URL**: `POST https://localhost:8443/api/v1/importaciones/vulnerabilidades` (`multipart/form-data`, campo `file` con `curl.exe -k -F`)
- **Credenciales**: Exclusivamente **`ADMIN`** (`admin@vulnfollowup.local`).
  - *Caso negativo*: Si lo ejecuta `ANALYST`, debe responder **`403 Forbidden`**.
- **Resultado Esperado**: **`400 Bad Request`** inmediato. **0 registros insertados** en `vulnerabilidades` ni en `importaciones_lote`.
---

### CP-IMP-02: Flujo Asíncrono y Rollback Transaccional por Error Semántico (`VFU-ERR-0001`)
- **Objetivo**: Verificar la ejecución asíncrona (`ExecutorService`) y el rollback manual JDBC (`conn.setAutoCommit(false)`, `conn.rollback()`). El lote contiene 4 registros válidos (`VFU-TX-0001`..`0004`) y falla en el registro **#5 (`VFU-ERR-0001`)**.
- **Fichero de Prueba**: `data/invalid/vulnerabilities_invalid_rollback.json` (10 registros: 4 válidos + 6 corruptos)
- **Método y URL**: `POST https://localhost:8443/api/v1/importaciones/vulnerabilidades` (`multipart/form-data`, campo `file`)
- **Credenciales**: Exclusivamente **`ADMIN`** (`admin@vulnfollowup.local`). (`ANALYST` ➔ **`403 Forbidden`**).
- **Resultado Esperado**:
  1. `POST` inicial ➔ **`202 Accepted`** con `id` del lote y `"estado": "EN_PROCESO"`.
  2. Consulta en `GET https://localhost:8443/api/v1/importaciones/{id}` ➔ **`200 OK`** con `"estado": "FALLIDO"`, `"registrosExito": 0` y detalle del fallo **#5 (`VFU-ERR-0001`: versión `4.0` declarada con vector `CVSS:3.1/...`)**.
  3. **0 vulnerabilidades corruptas insertadas** en PostgreSQL.
---

### CP-IMP-03 / CP-IMP-04: `[ALCANCE FUTURO]` Importación de Activos y Proveedores
- **Estado**: **`[ALCANCE FUTURO]`** — Endpoints `/api/v1/importaciones/activos` (`data/invalid/assets_invalid.json`) y `/api/v1/importaciones/proveedores` (`data/invalid/providers_invalid.json`) diferidos a la fase final (`70–100 %`). Los datasets ya están validados en el repositorio.
---

## 3. Guía Rápida de Ejecución (`curl.exe` HTTPS 8443 / PowerShell)
```powershell
# 1. Healthcheck HTTPS y Login (CP-AUTH-01 / 02 / 03)
curl.exe -k "https://localhost:8443/api/v1/health"
curl.exe -k -X POST "https://localhost:8443/api/v1/auth/login" -H "Content-Type: application/json" -d '{\"email\":\"analyst@vulnfollowup.local\",\"password\":\"Analyst#Vuln2026!\"}'
curl.exe -k -i -X POST "https://localhost:8443/api/v1/auth/login" -H "Content-Type: application/json" -d '{\"email\":\"\",\"password\":\"\"}'

# 2. Pruebas RBAC: Anónimo (401), VIEWER escritura (403), ANALYST alta activo (403), Alertas DORA (200)
curl.exe -k -i "https://localhost:8443/api/v1/activos"
curl.exe -k -i -u "viewer@vulnfollowup.local:Viewer#Vuln2026!" -X POST "https://localhost:8443/api/v1/informes"
curl.exe -k -i -u "analyst@vulnfollowup.local:Analyst#Vuln2026!" -X POST "https://localhost:8443/api/v1/activos"
curl.exe -k -u "viewer@vulnfollowup.local:Viewer#Vuln2026!" "https://localhost:8443/api/v1/contratos/alertas-dora?dias=30"

# 3. Remediación y Segregación de Funciones (CP-REM-01 / 02)

# Paso A: ANALYST crea remediación -> hallazgo pasa a EN_REMEDIACION
$rem = curl.exe -k -s -u "analyst@vulnfollowup.local:Analyst#Vuln2026!" -H "Content-Type: application/json" `
  -X POST "https://localhost:8443/api/v1/remediaciones" `
  -d '{\"hallazgoId\":1,\"planAccion\":\"Aplicar parche critico\",\"fechaLimite\":\"2026-12-20\"}' | ConvertFrom-Json

# Paso B: Mismo ANALYST intenta verificar -> debe devolver 409 Conflict
curl.exe -k -i -u "analyst@vulnfollowup.local:Analyst#Vuln2026!" -X PATCH "https://localhost:8443/api/v1/remediaciones/$($rem.id)/verificar"

# Paso C: ADMIN distinto verifica -> 200 OK y hallazgo pasa a RESUELTO
curl.exe -k -u "admin@vulnfollowup.local:Admin#Vuln2026!" -X PATCH "https://localhost:8443/api/v1/remediaciones/$($rem.id)/verificar"

# 4. Evidencia Multipart SHA-256 (CP-EVI-01)
curl.exe -k -u "analyst@vulnfollowup.local:Analyst#Vuln2026!" `
  -F "archivo=@README.md" -F "hallazgoId=1" `
  "https://localhost:8443/api/v1/evidencias/upload"

# 5. Informes Concurrentes SSE y Métricas (CP-INF-01)
$inf = curl.exe -k -s -u "analyst@vulnfollowup.local:Analyst#Vuln2026!" -H "Content-Type: application/json" `
  -X POST "https://localhost:8443/api/v1/informes" -d '{\"formato\":\"PDF\",\"titulo\":\"Auditoria DORA\"}' | ConvertFrom-Json
curl.exe -k -s -u "viewer@vulnfollowup.local:Viewer#Vuln2026!" "https://localhost:8443/api/v1/informes/metricas"
Start-Sleep -Seconds 2
curl.exe -k -u "viewer@vulnfollowup.local:Viewer#Vuln2026!" "https://localhost:8443/api/v1/informes/$($inf.id)/descargar" --output informe.pdf

# 6. Importación JSON (Solo ADMIN): Caso negativo ANALYST (403), Sintaxis rota (400), Rollback VFU-ERR-0001 (202 -> FALLIDO)
curl.exe -k -i -u "analyst@vulnfollowup.local:Analyst#Vuln2026!" -F "file=@data/invalid/vulnerabilities_invalid_rollback.json" "https://localhost:8443/api/v1/importaciones/vulnerabilidades"
curl.exe -k -i -u "admin@vulnfollowup.local:Admin#Vuln2026!" -F "file=@data/invalid/vulnerabilities_malformed_syntax.json" "https://localhost:8443/api/v1/importaciones/vulnerabilidades"
$lote = curl.exe -k -s -u "admin@vulnfollowup.local:Admin#Vuln2026!" -F "file=@data/invalid/vulnerabilities_invalid_rollback.json" "https://localhost:8443/api/v1/importaciones/vulnerabilidades" | ConvertFrom-Json
Start-Sleep -Seconds 2
curl.exe -k -s -u "admin@vulnfollowup.local:Admin#Vuln2026!" "https://localhost:8443/api/v1/importaciones/$($lote.id)"
```

---

## 4. Ejecución Automatizada (Postman / Newman)
Para ejecutar la colección completa (`53` peticiones) de forma automatizada, consulta [`../../backend/tests/BACKEND-TESTS.md`](../../backend/tests/BACKEND-TESTS.md) o lanza el script [`../../scripts/run-postman-tests.ps1`](../../scripts/run-postman-tests.ps1) desde PowerShell.
