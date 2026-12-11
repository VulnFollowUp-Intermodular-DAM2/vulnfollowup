# Estrategia y Registros de Pruebas (`docs/testing/`)

## Propósito
Almacena los planes de prueba, casos de prueba funcionales y de seguridad, evidencias de verificación de Pull Requests y pruebas de concurrencia e importación JSON del proyecto **VulnFollowUp**.

## 1. Índice de Documentación, Suite Automatizada y Datasets de Prueba

| Recurso | Descripción | Estado |
| :--- | :--- | :---: |
| [**`test-plan-core.md`**](./test-plan-core.md) | **Plan Maestro de Pruebas del Núcleo Backend**: casos (`CP-AUTH`, `CP-ACT`, `CP-CON`, `CP-VULN`, `CP-HAL`, `CP-REM`, `CP-EVI`, `CP-INF`, `CP-RBAC`, `CP-IMP`) y guía con `curl.exe -k` sobre `https://localhost:8443`. | Activo |
| [**`../../backend/tests/BACKEND-TESTS.md`**](../../backend/tests/BACKEND-TESTS.md) | **Suite automatizada en Postman / Newman**: colección v2.1 ([`VulnFollowUp.postman_collection.json`](../../backend/tests/VulnFollowUp.postman_collection.json)), plantilla de entorno ([`VulnFollowUp-Local.postman_environment.example.json`](../../backend/tests/VulnFollowUp-Local.postman_environment.example.json)), evidencia de muestra ([`sample-evidence.txt`](../../backend/tests/sample-evidence.txt)) y ejecutor CLI ([`scripts/run-postman-tests.ps1`](../../scripts/run-postman-tests.ps1)). | Activo |
| [**`../architecture/use-cases.md`**](../architecture/use-cases.md) | Especificación base de Casos de Uso (`CU-01` a `CU-08`) con actores, flujos y excepciones HTTP. | Activo |
| [**`../architecture/use-cases-and-flows.md`**](../architecture/use-cases-and-flows.md) | Catálogo ampliado de Casos de Uso (`CU-01` a `CU-09`) y diagramas vectoriales `.svg` de flujos y secuencia. | Activo |
| [**`../architecture/user-role-model.md`**](../architecture/user-role-model.md) | Matriz de autorización RBAC (`ADMIN`, `ANALYST`, `VIEWER`) y diagramas de flujo por rol. | Activo |
| [**`../api/json-import-format.md`**](../api/json-import-format.md) | Especificación de contratos JSON, reglas CVSS v3.1/v4.0 e inventario de datasets de prueba. | Activo |
| [**`../../data/valid/DATA-VALID.md`**](../../data/valid/DATA-VALID.md) | Lotes JSON válidos (`providers.json`, `assets.json`, `vulnerabilities_valid.json`) para pruebas positivas. | Activo |
| [**`../../data/invalid/DATA-INVALID.md`**](../../data/invalid/DATA-INVALID.md) | Lotes JSON corruptos (`vulnerabilities_malformed_syntax.json`, `vulnerabilities_invalid_rollback.json`, `assets_invalid.json`, `providers_invalid.json`) para pruebas negativas y rollback. | Activo |

## 2. Resumen de Pruebas Documentadas y Verificadas

1. **Autenticación, BCrypt y Validación `@Valid` (`CP-AUTH-01` a `CP-AUTH-03` y suite Postman):**
   - Los casos manuales `CP-AUTH-01` a `CP-AUTH-03` verifican la salud del servicio (`GET /api/v1/health`), el inicio de sesión contra `POST https://localhost:8443/api/v1/auth/login` sin exponer `passwordHash` en `UsuarioResponseDto`, el rechazo `401 Unauthorized` ante credenciales erróneas/usuario inexistente y `400 Bad Request` en campos vacíos (`@Valid`).
   - Adicionalmente, la suite automatizada de Postman en [`backend/tests/`](../../backend/tests/BACKEND-TESTS.md) valida el login con los tres perfiles sintéticos (`ADMIN`, `ANALYST` y `VIEWER`).
2. **Seguridad TLS, XML/XSD y Control de Acceso RBAC (`CP-ACT-01`, `CP-RBAC-01`):**
   - Arranque validado con `infra-config/infraestructura.xml` + `secrets/*.txt` + `keystore/localhost.p12`.
   - Control estricto en `SecurityConfig`: `ADMIN` con acceso completo, `ANALYST` con `PUT /activos/{id}` + flujo de hallazgos/remediación (`403` en altas/bajas maestras e importaciones), `VIEWER` solo lectura (`403` en escrituras), anónimos `401`, y rutas inexistentes `403` (`anyRequest().denyAll()`).
3. **Proveedores, Contratos DORA, Remediaciones y Evidencias (`CP-CON-01/02`, `CP-REM-01/02`, `CP-EVI-01`):**
   - Consulta de alertas DORA (`/alertas-dora?dias=30`), transición de estados `V003` (`ABIERTO`, `EN_REVISION`, `EN_REMEDIACION`, `RESUELTO`, `FALSO_POSITIVO`, `RIESGO_ACEPTADO`), bloqueo de autoverificación con **`409 Conflict`** y subida multipart `/evidencias/upload` con cálculo `SHA-256`.
4. **Informes Concurrentes SSE (`CP-INF-01/02`):**
   - Solicitud en `POST /api/v1/informes` (`202 Accepted` o `429 Too Many Requests` si se satura `ArrayBlockingQueue(5)`), suscripción SSE `informe-listo` y descarga en `/descargar`.
5. **Importación Asíncrona `multipart/form-data` y Rollback JDBC (`CP-IMP-01/02`):**
   - Sintaxis JSON rota (`vulnerabilities_malformed_syntax.json`) rechazada de inmediato con **`400 Bad Request`** antes de crear el lote.
   - Lote mixto (`vulnerabilities_invalid_rollback.json`, exclusivo `ADMIN`) devuelve **`202 Accepted`**, falla en el registro **#5 (`VFU-ERR-0001`)** y ejecuta `conn.rollback()` pasando a **`FALLIDO`** con **0 registros corruptos** en PostgreSQL.
   - `/importaciones/activos` y `/importaciones/proveedores` quedan documentados como **`[ALCANCE FUTURO]`**.
6. **Integración multiplataforma y cobertura automatizada:**
   - Suite automatizada en Postman/Newman ([`backend/tests/`](../../backend/tests/BACKEND-TESTS.md)) ejecutable mediante [`scripts/run-postman-tests.ps1`](../../scripts/run-postman-tests.ps1), complementando las pruebas JUnit 5 del backend y la integración con `desktop-client`, `android-app` y PostgreSQL.
