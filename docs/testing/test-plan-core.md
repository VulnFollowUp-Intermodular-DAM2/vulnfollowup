## 1. Entorno y Precondiciones

1. **Base de Datos**: PostgreSQL 16 en contenedor Docker (`vulnfollowup-postgres`) en estado *healthy*.
   ```bash
   docker compose up -d
   ```
2. **Datos Semilla y Secretos Locales**:
  - Migraciones `V001`–`V004` y semillas `S001`–`S004` cargadas.
  - Ficheros locales de secretos en `secrets/` (`db_password.txt`, `ssl_keystore_password.txt`) y certificado PKCS#12 (`keystore/localhost.p12`) generados mediante `scripts/generar-certificado-dev.ps1`.
3. **Usuarios y Credenciales Reales del Sistema (Semilla `S001`)**:
  - Administrador: `admin@vulnfollowup.local` · Clave: `Admin#Vuln2026!` (Rol `ADMIN`)
  - Analista: `analyst@vulnfollowup.local` · Clave: `Analyst#Vuln2026!` (Rol `ANALYST`)
  - Auditor/Observador DORA: `viewer@vulnfollowup.local` · Clave: `Viewer#Vuln2026!` (Rol `VIEWER`)
4. **Backend en Ejecución**: API REST segura activa en **`https://localhost:8443`** (URL base de la API: `https://localhost:8443/api/v1`).
   > **Nota TLS local**: Al tratarse de un certificado autofirmado de desarrollo, en llamadas por consola con `curl.exe` se utiliza la bandera `-k` (`--insecure`).

---

## 2. Matriz de Casos de Prueba

---

### CP-AUTH-01: Autenticación Exitosa (Login Correcto con Datos Reales S001)
- **Objetivo**: Verificar que un usuario con credenciales correctas inicia sesión satisfactoriamente y recibe el DTO de respuesta seguro sin hash de contraseña.
- **Método y URL**: `POST https://localhost:8443/api/v1/auth/login`
- **Headers**: `Content-Type: application/json`
- **Cuerpo de Petición (Request Body)**:
  ```json
  {
    "email": "analyst@vulnfollowup.local",
    "password": "Analyst#Vuln2026!"
  }
  ```
- **Resultado Esperado**:
  - Código HTTP: `200 OK`
  - Cuerpo de Respuesta:
    ```json
    {
      "id": 2,
      "nombreUsuario": "analyst_sec",
      "email": "analyst@vulnfollowup.local",
      "activo": true,
      "rol": "ANALYST"
    }
    ```
- **Criterio de Aceptación**: Se recibe `200 OK`, el campo `rol` es `ANALYST` y se garantiza que `passwordHash` **nunca** aparece en la respuesta JSON.

---





### CP-AUTH-02: Autenticación Fallida por Contraseña Errónea
- **Objetivo**: Comprobar que el sistema rechaza el intento de acceso con contraseña inválida y no expone detalles internos.
- **Método y URL**: `POST https://localhost:8443/api/v1/auth/login`
- **Headers**: `Content-Type: application/json`
- **Cuerpo de Petición (Request Body)**:
  ```json
  {
    "email": "analyst@vulnfollowup.local",
    "password": "PasswordTotalmenteErronea999!"
  }
  ```
- **Resultado Esperado**:
  - Código HTTP: `401 Unauthorized`
  - Cuerpo de Respuesta: Mensaje genérico de credenciales inválidas.
- **Criterio de Aceptación**: El acceso es denegado con código `401` y queda registrado en los logs de auditoría del servidor.

---




### CP-AUTH-03: Autenticación Fallida por Usuario Inexistente
- **Objetivo**: Comprobar el comportamiento cuando el email no existe en la base de datos.
- **Método y URL**: `POST https://localhost:8443/api/v1/auth/login`
- **Headers**: `Content-Type: application/json`
- **Cuerpo de Petición (Request Body)**:
  ```json
  {
    "email": "no_existo@vulnfollowup.local",
    "password": "CualquierPassword123!"
  }
  ```
- **Resultado Esperado**:
  - Código HTTP: `401 Unauthorized`
- **Criterio de Aceptación**: Devuelve `401 Unauthorized` con el mismo mensaje genérico para evitar la enumeración de usuarios.

---





### CP-AUTH-04: Validación de Formato (@Valid y Bean Validation)
- **Objetivo**: Verificar que el backend valida la presencia y formato de los campos obligatorios antes de consultar PostgreSQL.
- **Método y URL**: `POST https://localhost:8443/api/v1/auth/login`
- **Headers**: `Content-Type: application/json`
- **Cuerpo de Petición (Request Body con campos vacíos)**:
  ```json
  {
    "email": "",
    "password": ""
  }
  ```
- **Resultado Esperado**:
  - Código HTTP: `400 Bad Request`
  - Cuerpo de Respuesta: Detalle de errores de validación de campos (`@NotBlank`, `@Email`).
- **Criterio de Aceptación**: La petición es rechazada en la capa de controlador antes de invocar al servicio.

---





### CP-ACT-01: Consulta del Catálogo Completo de Activos
- **Objetivo**: Verificar que el endpoint de inventario devuelve los activos registrados mediante la arquitectura de capas cerradas.
- **Método y URL**: `GET https://localhost:8443/api/v1/activos`
- **Headers**: Autenticación HTTP Basic (`-u analyst@vulnfollowup.local:Analyst#Vuln2026!`) y `Accept: application/json`
- **Resultado Esperado**:
  - Código HTTP: `200 OK`
  - Cuerpo de Respuesta: Arreglo JSON con los 10 activos cargados (`nombre`, `codigoInventario`, `tipoActivo`, `direccionIp`, `criticidad`, etc.).
- **Criterio de Aceptación**: Lista con los 10 registros de la base de datos.

---





### CP-ACT-02: Filtrado de Activos por Criticidad
- **Objetivo**: Verificar que el parámetro de consulta `criticidad` filtra correctamente en PostgreSQL.
- **Método y URL**: `GET https://localhost:8443/api/v1/activos?criticidad=CRITICA`
- **Headers**: Autenticado (`ADMIN`, `ANALYST` o `VIEWER`), `Accept: application/json`
- **Resultado Esperado**:
  - Código HTTP: `200 OK`
  - Cuerpo de Respuesta: Lista con únicamente los activos de criticidad `CRITICA`.
- **Criterio de Aceptación**: Todos los elementos devueltos cumplen `"criticidad": "CRITICA"`.

---




### CP-VULN-01: Consulta del Catálogo de Vulnerabilidades
- **Objetivo**: Verificar que el endpoint de vulnerabilidades devuelve el catálogo CVSS con vectores y severidades normalizadas.
- **Método y URL**: `GET https://localhost:8443/api/v1/vulnerabilidades`
- **Headers**: Autenticado (`ADMIN`, `ANALYST` o `VIEWER`), `Accept: application/json`
- **Resultado Esperado**:
  - Código HTTP: `200 OK`
  - Cuerpo de Respuesta: Arreglo JSON con el catálogo (`cveId`, `titulo`, `vectorCvss`, `puntuacionCvss`, `severidad`, etc.).
- **Criterio de Aceptación**: Código `200 OK` y formatos coherentes con CVSS v3.1 / v4.0.

---





### CP-HAL-01: Consulta de Hallazgos Operativos
- **Objetivo**: Verificar que se obtienen los hallazgos que vinculan activos y vulnerabilidades con sus estados reales de `V003`.
- **Método y URL**: `GET https://localhost:8443/api/v1/hallazgos`
- **Headers**: Autenticado (`ADMIN`, `ANALYST` o `VIEWER`), `Accept: application/json`
- **Resultado Esperado**:
  - Código HTTP: `200 OK`
  - Cuerpo de Respuesta: Lista de hallazgos con `id`, `activoId`, `vulnerabilidadId`, `estado` (`ABIERTO`, `EN_REVISION`, `EN_REMEDIACION`, `RESUELTO`, `FALSO_POSITIVO`, `RIESGO_ACEPTADO`) y `prioridad`.
- **Criterio de Aceptación**: Se devuelven los registros existentes con código `200 OK`.

---





### CP-RBAC-01: Control de Acceso Denegado a Perfil No Autorizado y Sin Credenciales
- **Objetivo**: Comprobar que un usuario `VIEWER` recibe `403 Forbidden` al intentar operaciones de escritura, y que una petición sin credenciales recibe `401 Unauthorized`.
- **Método y URL**: `POST https://localhost:8443/api/v1/proveedores` (o `POST https://localhost:8443/api/v1/importaciones/vulnerabilidades`)
- **Headers**:
  - Caso A: Autenticado como `VIEWER` (`viewer@vulnfollowup.local:Viewer#Vuln2026!`)
  - Caso B: Sin cabecera `Authorization`
- **Resultado Esperado**:
  - Caso A (`VIEWER`): `403 Forbidden`
  - Caso B (Anónimo): `401 Unauthorized`
- **Criterio de Aceptación**: Spring Security bloquea la operación antes de modificar la base de datos.

---






### CP-IMP-01: Rechazo de Sintaxis JSON Malformada (`multipart/form-data`)
- **Objetivo**: Comprobar que el backend rechaza un archivo con sintaxis JSON corrupta enviado como `multipart/form-data` en el campo `file`, sin insertar ningún registro en PostgreSQL.
- **Fichero de Prueba**: `data/invalid/vulnerabilities_malformed_syntax.json`
- **Método y URL**: `POST https://localhost:8443/api/v1/importaciones/vulnerabilidades`
- **Headers y Envío**: `Content-Type: multipart/form-data` (campo `file` mediante `curl.exe -k -F "file=@data/invalid/vulnerabilities_malformed_syntax.json"`) y credenciales `ADMIN` o `ANALYST`.
- **Resultado Esperado (Flujo Asíncrono V004)**:
  - **Paso 1 (Respuesta inmediata del controlador)**: Código HTTP **`202 Accepted`** con el DTO del lote creado en estado `EN_PROCESO` y su `id` asignado (o `400 Bad Request` si falla la lectura inicial del `MultipartFile`).
  - **Paso 2 (Consulta del resultado en `GET https://localhost:8443/api/v1/importaciones/{id}`)**: El hilo en segundo plano marca el lote con `estado: "FALLIDO"`, `registrosExito: 0` y detalle de error de sintaxis JSON (`Jackson`).
- **Garantía Transaccional**: La base de datos no llega a ejecutar inserciones ni mantiene bloqueos abiertos.

---




### CP-IMP-02: Flujo Asíncrono y Rollback Transaccional por Error Semántico (Lote Mixto)
- **Objetivo**: Verificar la ejecución asíncrona en segundo plano (`ExecutorService`) y la atomicidad transaccional manual JDBC (`conn.setAutoCommit(false)`, `conn.commit()`, `conn.rollback()`). El lote contiene 4 registros válidos (`VFU-TX-0001` a `VFU-TX-0004`) seguidos de 6 registros con fallos intencionados empezando por el registro **#5 (`VFU-ERR-0001`)**.
- **Fichero de Prueba**: `data/invalid/vulnerabilities_invalid_rollback.json` (10 registros: 4 válidos + 6 inválidos)
- **Método y URL**: `POST https://localhost:8443/api/v1/importaciones/vulnerabilidades`
- **Headers y Envío**: `Content-Type: multipart/form-data` (campo `file` mediante `curl.exe -k -F`) con usuario `ADMIN` o `ANALYST`.
- **Resultado Esperado (Flujo Real Asíncrono)**:
  1. **Respuesta inmediata (`POST`)**:
    - Código HTTP: **`202 Accepted`**
    - Cuerpo JSON inicial con el `id` del lote y `"estado": "EN_PROCESO"`.
  2. **Consulta posterior (`GET https://localhost:8443/api/v1/importaciones/{id}`)**:
    - Código HTTP: `200 OK`
    - Cuerpo JSON final con `"estado": "FALLIDO"`, `"totalRegistros": 10`, `"registrosExito": 0`, `"registrosError": 10` y mensaje de error señalando el **fallo #5 (`VFU-ERR-0001`: versión `4.0` declarada con vector `CVSS:3.1/...`)**.
- **Garantía Transaccional**: **0 vulnerabilidades insertadas en PostgreSQL**. Aunque los registros 1 al 4 eran válidos, la excepción en el registro #5 (`VFU-ERR-0001`) dispara `conn.rollback()`, revirtiendo el lote completo.

---





### CP-IMP-03: `[ALCANCE FUTURO]` Rechazo y Rollback en Importación de Activos
- **Estado de Implementación**: **`[ALCANCE FUTURO]`** — El endpoint `POST /api/v1/importaciones/activos` queda planificado como ampliación futura sobre la base transaccional de vulnerabilidades. El dataset de prueba ya está preparado en el repositorio.
- **Objetivo**: Verificar que un lote de activos con nulos obligatorios, bypass con espacios, inyecciones XSS/SQLi, códigos `UNIQUE` duplicados (`ACT-PAY-001`) o claves foráneas inexistentes provoca rollback completo.
- **Fichero de Prueba**: `data/invalid/assets_invalid.json` (8 registros)
- **Método y URL**: `POST https://localhost:8443/api/v1/importaciones/activos` (`multipart/form-data`, campo `file`)
- **Resultado Esperado**: `202 Accepted` ➔ consulta `GET /api/v1/importaciones/{id}` en estado `FALLIDO` y **0 activos corruptos insertados**.

---






### CP-IMP-04: `[ALCANCE FUTURO]` Rechazo y Rollback en Importación de Proveedores y Contratos
- **Estado de Implementación**: **`[ALCANCE FUTURO]`** — El endpoint `POST /api/v1/importaciones/proveedores` queda planificado como ampliación futura. El dataset de prueba ya está validado en el repositorio.
- **Objetivo**: Verificar que un lote con CIF duplicado (`B-98765432`), desbordamiento `VARCHAR(20)`, email malformado o fechas invertidas (`fecha_fin < fecha_inicio`) es revertido íntegramente.
- **Fichero de Prueba**: `data/invalid/providers_invalid.json` (6 registros)
- **Método y URL**: `POST https://localhost:8443/api/v1/importaciones/proveedores` (`multipart/form-data`, campo `file`)
- **Resultado Esperado**: `202 Accepted` ➔ consulta `GET /api/v1/importaciones/{id}` en estado `FALLIDO` y **0 proveedores/contratos corruptos insertados**.

---





## 4. Guía Rápida de Ejecución (PowerShell)
Para ejecutar y validar estos casos de prueba en la máquina local:
```powershell
# 1. Comprobar estado HTTPS del servidor (Healthcheck)
curl.exe -k "https://localhost:8443/api/v1/health"


# 2. Probar Login Correcto con credenciales reales S001 (CP-AUTH-01)
curl.exe -k -X POST "https://localhost:8443/api/v1/auth/login" `
  -H "Content-Type: application/json" `
  -d '{\"email\":\"analyst@vulnfollowup.local\",\"password\":\"Analyst#Vuln2026!\"}'


# 3. Probar Login Erróneo -> esperado HTTP 401 (CP-AUTH-02)
curl.exe -k -i -X POST "https://localhost:8443/api/v1/auth/login" `
  -H "Content-Type: application/json" `
  -d '{\"email\":\"analyst@vulnfollowup.local\",\"password\":\"PasswordErronea999!\"}'


# 4. Probar Validación @Valid con campos vacíos -> esperado HTTP 400 (CP-AUTH-04)
curl.exe -k -i -X POST "https://localhost:8443/api/v1/auth/login" `
  -H "Content-Type: application/json" `
  -d '{\"email\":\"\",\"password\":\"\"}'


# 5. Probar RBAC con HttpBasic: ADMIN/ANALYST (200), VIEWER en POST (403), Sin credenciales (401)
curl.exe -k -u "admin@vulnfollowup.local:Admin#Vuln2026!" "https://localhost:8443/api/v1/activos"
curl.exe -k -u "analyst@vulnfollowup.local:Analyst#Vuln2026!" "https://localhost:8443/api/v1/activos?criticidad=CRITICA"
curl.exe -k -u "analyst@vulnfollowup.local:Analyst#Vuln2026!" "https://localhost:8443/api/v1/vulnerabilidades"
curl.exe -k -i -u "viewer@vulnfollowup.local:Viewer#Vuln2026!" -X POST "https://localhost:8443/api/v1/proveedores"
curl.exe -k -i "https://localhost:8443/api/v1/activos"


# =============================================================================
# PRUEBAS DE IMPORTACIÓN ASÍNCRONA (multipart/form-data) Y ROLLBACK JDBC (V004)
# =============================================================================


# 6. Contar vulnerabilidades previas en el catálogo
$vulnsPrevias = (curl.exe -k -s -u "analyst@vulnfollowup.local:Analyst#Vuln2026!" "https://localhost:8443/api/v1/vulnerabilidades" | ConvertFrom-Json).Count
Write-Host "Vulnerabilidades antes de la prueba: $vulnsPrevias" -ForegroundColor Cyan


# 7. Lanzar importación de JSON malformado (CP-IMP-01) -> Devuelve 202 Accepted (o 400)
curl.exe -k -i -u "admin@vulnfollowup.local:Admin#Vuln2026!" `
  -F "file=@data/invalid/vulnerabilities_malformed_syntax.json" `
  "https://localhost:8443/api/v1/importaciones/vulnerabilidades"


# 8. Lanzar lote mixto de rollback (CP-IMP-02) -> Devuelve 202 Accepted + id del lote
$loteResp = curl.exe -k -s -u "admin@vulnfollowup.local:Admin#Vuln2026!" `
  -F "file=@data/invalid/vulnerabilities_invalid_rollback.json" `
  "https://localhost:8443/api/v1/importaciones/vulnerabilidades" | ConvertFrom-Json
Write-Host "Lote creado con ID: $($loteResp.id) | Estado inicial: $($loteResp.estado)" -ForegroundColor Yellow


# 9. Esperar 2 segundos a que termine el hilo en segundo plano y consultar el lote
Start-Sleep -Seconds 2
curl.exe -k -s -u "admin@vulnfollowup.local:Admin#Vuln2026!" "https://localhost:8443/api/v1/importaciones/$($loteResp.id)"


# 10. Verificar que la BD hizo ROLLBACK (0 registros insertados tras fallo #5 VFU-ERR-0001)
$vulnsPosteriores = (curl.exe -k -s -u "analyst@vulnfollowup.local:Analyst#Vuln2026!" "https://localhost:8443/api/v1/vulnerabilidades" | ConvertFrom-Json).Count
if ($vulnsPrevias -eq $vulnsPosteriores) {
    Write-Host "ROLLBACK EXITOSO: El catalogo sigue intacto ($vulnsPrevias == $vulnsPosteriores)" -ForegroundColor Green
} else {
    Write-Host "ERROR CRITICO: Variacion inesperada en PostgreSQL" -ForegroundColor Red
}


# 11. Consultar historial completo de lotes
curl.exe -k -s -u "admin@vulnfollowup.local:Admin#Vuln2026!" "https://localhost:8443/api/v1/importaciones"
```
